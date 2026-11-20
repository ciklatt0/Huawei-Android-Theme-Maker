package com.hwt.temayapici.export

import android.content.ContentResolver
import android.net.Uri
import android.webkit.MimeTypeMap
import com.hwt.temayapici.data.PopupClassifier
import com.hwt.temayapici.data.TemplateRepository
import com.hwt.temayapici.data.ThemeRepository
import com.hwt.temayapici.data.ThemeXml
import com.hwt.temayapici.model.ExportRequest
import com.hwt.temayapici.model.PopupColorGroup
import com.hwt.temayapici.model.TemplateComponent
import com.hwt.temayapici.model.IconFrameStyle
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class HwtExporter(
    private val repository: ThemeRepository,
    private val contentResolver: ContentResolver,
) {
    fun export(
        components: List<TemplateComponent>,
        request: ExportRequest,
        destination: Uri,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
    ) {
        val output = requireNotNull(contentResolver.openOutputStream(destination, "w")) {
            "Dışa aktarma dosyası açılamadı."
        }
        output.buffered().use { stream ->
            ZipOutputStream(stream).use { hwt ->
                val descriptionBytes = descriptionXml(request).toByteArray(Charsets.UTF_8)
                val changedComponents = components.filter { component -> requiresRewrite(component, request) }
                val replacements = linkedMapOf<String, ByteArray>()
                changedComponents.forEach { component ->
                    replacements[component.hwtEntryName] = rewriteComponent(component, request)
                }

                // Font dosyaları görseller gibi kaynak HWT'deki yerinde yazılmalı.
                // Sona eklenen fonts/ girdilerini EMUI okumuyor; kaynakta yoksa
                // description.xml'in hemen önüne yerleştiriyoruz.
                val fontSources = linkedMapOf<String, Uri>()
                (request.regularFont ?: request.boldFont)?.let { font ->
                    listOf("fonts/Roboto-Regular.ttf", "fonts/DroidSans.ttf")
                        .forEach { fontSources[it] = font }
                }
                (request.boldFont ?: request.regularFont)?.let { font ->
                    listOf("fonts/Roboto-Bold.ttf", "fonts/DroidSans-Bold.ttf")
                        .forEach { fontSources[it] = font }
                }
                val copiedFontPaths = linkedSetOf<String>()
                var wroteDescription = false

                // MIUI'de olduğu gibi EMUI de `icons` arşivini kaynak HWT'deki
                // konumunda bekler. Değiştirilmiş arşivi en sona eklemek ZIP'ı
                // geçerli kılsa bile launcher eski girdiyi okumaya devam eder.
                val iconReplacement = if (request.iconOverrides.isNotEmpty() || request.iconFrameStyle != null) {
                    createIconsArchive(request)
                } else {
                    null
                }
                var wroteIcons = false
                var completed = 0
                var hasHuaweiLauncher = false
                var hasFrameworkRes = false
                var hasFrameworkHwext = false

                // The repository is backed by the user's copied device HWT. The APK no
                // longer supplies a default theme to mutate at runtime.
                repository.openBaseTheme().use { baseInput ->
                    ZipInputStream(baseInput).use { baseArchive ->
                        var entry = baseArchive.nextEntry
                        while (entry != null) {
                            val name = entry.name
                            val outputName = TemplateRepository.normalizeHwtEntryName(name)
                            if (outputName == HUAWEI_LAUNCHER_ENTRY) hasHuaweiLauncher = true
                            if (outputName == FRAMEWORK_RES_ENTRY) hasFrameworkRes = true
                            if (outputName == FRAMEWORK_HWEXT_ENTRY) hasFrameworkHwext = true
                            val replacement = replacements.remove(outputName)
                            val isIcons = outputName.equals("icons", ignoreCase = true)
                            val isDescription = outputName.equals("description.xml", ignoreCase = true)
                            val isFonts = outputName.equals("fonts/", ignoreCase = true) ||
                                outputName.startsWith("fonts/", ignoreCase = true)
                            val skipWallpaper =
                                (request.homeWallpaper != null && name.startsWith("wallpaper/home_wallpaper_0.")) ||
                                    (request.lockWallpaper != null && name.startsWith("wallpaper/unlock_wallpaper_0."))
                            when {
                                isDescription -> {
                                    baseArchive.readBytes()
                                    writeMissingFonts(hwt, fontSources, copiedFontPaths)
                                    writeBytes(hwt, outputName, descriptionBytes)
                                    wroteDescription = true
                                }

                                isIcons && iconReplacement != null -> {
                                    baseArchive.readBytes()
                                    writeBytes(hwt, outputName, iconReplacement)
                                    wroteIcons = true
                                }

                                isFonts -> {
                                    val normalized = outputName.lowercase()
                                    val font = fontSources[normalized]
                                    when {
                                        font != null && normalized !in copiedFontPaths -> {
                                            // Kullanıcı fontunu kaynağın kendi yerine yaz; daha sonra
                                            // description.xml'de aynı yol tekrar yazılmasın.
                                            writeFromUri(hwt, normalized, font)
                                            copiedFontPaths += normalized
                                        }

                                        entry.isDirectory -> {
                                            if (normalized !in copiedFontPaths) {
                                                writeBytes(hwt, outputName, ByteArray(0))
                                                copiedFontPaths += normalized
                                            } else {
                                                baseArchive.readBytes()
                                            }
                                        }

                                        normalized !in copiedFontPaths -> {
                                            writeBytes(hwt, outputName, baseArchive.readBytes())
                                            copiedFontPaths += normalized
                                        }

                                        else -> baseArchive.readBytes()
                                    }
                                }

                                !skipWallpaper -> {
                                    writeBytes(hwt, outputName, replacement ?: baseArchive.readBytes())
                                    if (replacement != null) {
                                        completed++
                                        onProgress(completed, changedComponents.size)
                                    }
                                }

                                !entry.isDirectory -> baseArchive.readBytes()
                            }
                            baseArchive.closeEntry()
                            entry = baseArchive.nextEntry
                        }
                    }
                }
                check(hasHuaweiLauncher) {
                    "Varsayılan HWT içinde com.huawei.android.launcher bulunamadı."
                }
                check(hasFrameworkRes && hasFrameworkHwext) {
                    "Themes uygulaması için framework-res ve framework-res-hwext paketleri gerekli."
                }

                replacements.forEach { (name, data) ->
                    writeBytes(hwt, name, data)
                    completed++
                    onProgress(completed, changedComponents.size)
                }
                if (iconReplacement != null && !wroteIcons) {
                    writeBytes(hwt, "icons", iconReplacement)
                }
                writeMissingFonts(hwt, fontSources, copiedFontPaths)
                request.homeWallpaper?.let { wallpaper ->
                    writeFromUri(hwt, "wallpaper/home_wallpaper_0.${extensionFor(wallpaper, "png")}", wallpaper)
                }
                request.lockWallpaper?.let { wallpaper ->
                    writeFromUri(hwt, "wallpaper/unlock_wallpaper_0.${extensionFor(wallpaper, "jpg")}", wallpaper)
                }
                if (!wroteDescription) writeBytes(hwt, "description.xml", descriptionBytes)
            }
        }
    }

    private fun requiresRewrite(component: TemplateComponent, request: ExportRequest): Boolean {
        val hasDirectChange =
            request.appColorOverrides.keys.any { it.startsWith("${component.hwtEntryName}\u0000") } ||
            request.appBackgroundOverrides.keys.any { it.startsWith("${component.hwtEntryName}\u0001") } ||
            request.popupDecorations.keys.any { it.startsWith("${component.hwtEntryName}\u0002") }
        if (hasDirectChange) return true

        val checkColors = request.popupColorOverrides.isNotEmpty()
        val checkBitmaps = request.popupColorOverrides.containsKey(PopupColorGroup.SURFACE) ||
            request.popupCornerImages.isNotEmpty()
        if (!checkColors && !checkBitmaps) return false
        return repository.hasMatchingPopupResource(
            component = component,
            checkColors = checkColors,
            checkBitmaps = checkBitmaps,
        )
    }

    private fun rewriteComponent(component: TemplateComponent, request: ExportRequest): ByteArray =
        ByteArrayOutputStream().use { output ->
            ZipOutputStream(output).use { replacement ->
                val componentOverrides = request.appColorOverrides
                    .filterKeys { it.startsWith("${component.hwtEntryName}\u0000") }
                    .mapKeys { (key, _) -> key.substringAfter('\u0000') }
                val componentBackgroundOverrides = request.appBackgroundOverrides
                    .filterKeys { it.startsWith("${component.hwtEntryName}\u0001") }
                    .mapKeys { (key, _) -> key.substringAfter('\u0001') }
                val componentPopupDecorations = request.popupDecorations
                    .filterKeys { it.startsWith("${component.hwtEntryName}\u0002") }
                    .mapKeys { (key, _) -> key.substringAfter('\u0002') }
                val writtenEntries = mutableSetOf<String>()
                repository.openComponent(component).use { original ->
                    ZipInputStream(original).use { archive ->
                        var entry = archive.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory) {
                                val originalBytes = archive.readBytes()
                                val hasPopupFrame = request.popupColorOverrides.containsKey(PopupColorGroup.SURFACE) ||
                                    request.popupCornerImages.isNotEmpty()
                                val imageOverride = componentBackgroundOverrides[entry.name]
                                val baseBytes = imageOverride?.let { uri ->
                                    ImageTransformer(contentResolver).replacementFor(uri, originalBytes, entry.name)
                                } ?: originalBytes
                                val bytes: ByteArray? = when {
                                    entry.name.endsWith("theme.xml", true) -> ThemeXml.apply(
                                        xml = originalBytes.toString(Charsets.UTF_8),
                                        individualOverrides = componentOverrides
                                            .filterKeys { it.startsWith("${entry.name}\u0003") }
                                            .mapKeys { (key, _) -> key.substringAfter('\u0003') },
                                        popupOverrides = request.popupColorOverrides,
                                    ).toByteArray(Charsets.UTF_8)

                                    componentPopupDecorations.containsKey(entry.name) ->
                                        componentPopupDecorations.getValue(entry.name).let { decoration ->
                                            ImageTransformer(contentResolver).popupDecoration(
                                                targetBytes = baseBytes,
                                                targetPath = entry.name,
                                                backgroundColor = decoration.backgroundColor,
                                                cornerImages = decoration.cornerImages,
                                            )
                                        }

                                    imageOverride != null && PopupClassifier.isPopupBitmap(entry.name) && hasPopupFrame ->
                                        ImageTransformer(contentResolver).popupDecoration(
                                            targetBytes = baseBytes,
                                            targetPath = entry.name,
                                            backgroundColor = request.popupColorOverrides[PopupColorGroup.SURFACE],
                                            cornerImages = request.popupCornerImages,
                                        )

                                    imageOverride != null -> baseBytes

                                    PopupClassifier.isPopupBitmap(entry.name) && hasPopupFrame ->
                                        ImageTransformer(contentResolver).popupDecoration(
                                            targetBytes = baseBytes,
                                            targetPath = entry.name,
                                            backgroundColor = request.popupColorOverrides[PopupColorGroup.SURFACE],
                                            cornerImages = request.popupCornerImages,
                                        )

                                    else -> baseBytes
                                }
                                bytes?.let { value ->
                                    replacement.putNextEntry(ZipEntry(entry.name))
                                    replacement.write(value)
                                    replacement.closeEntry()
                                    writtenEntries += entry.name
                                }
                            }
                            archive.closeEntry()
                            entry = archive.nextEntry
                        }
                    }
                }

                // Some stock HWTs do not carry the optional control-centre media drawable at
                // all. If the user selected a replacement for such a path, add a valid image
                // entry instead of silently dropping the edit.
                componentBackgroundOverrides.forEach { (path, uri) ->
                    if (path !in writtenEntries) {
                        val (width, height) = missingImageSize(path)
                        val bytes = ImageTransformer(contentResolver).replacementFor(
                            source = uri,
                            targetWidth = width,
                            targetHeight = height,
                            targetPath = path,
                        )
                        replacement.putNextEntry(ZipEntry(path))
                        replacement.write(bytes)
                        replacement.closeEntry()
                        writtenEntries += path
                    }
                }
            }
            output.toByteArray()
        }

    private fun createIconsArchive(request: ExportRequest): ByteArray = ByteArrayOutputStream().use { output ->
        ZipOutputStream(output).use { icons ->
            val copied = linkedSetOf<String>()
            val sourceIcons = readBaseOuterEntry("icons")
            val transformer = ImageTransformer(contentResolver)
            val frameStyle = request.iconFrameStyle
            val frameMask = frameStyle?.let { transformer.iconMaskPng(it, request.iconFrameImage) }
            val frameBackground = frameStyle?.let { transformer.iconBackgroundPng(it, request.iconFrameImage) }
            val frameBorder = frameStyle?.let {
                transformer.iconBorderPng(it, request.iconFrameColor, request.iconFrameOutline)
            }
            fun frameBytesFor(normalizedPath: String): ByteArray? = when {
                frameStyle == null -> null
                normalizedPath == "icon_mask.png" || normalizedPath == "icon_shortcut_mask.png" -> frameMask
                // Temalarda icon_background_02.png gibi ek katmanlar olabiliyor;
                // seçilen şeklin (veya "Yok"un) hepsine uygulanması lazım.
                normalizedPath.startsWith("icon_background_") -> frameBackground
                normalizedPath == "icon_border.png" -> frameBorder
                else -> null
            }
            val replacements = request.iconOverrides
                .mapKeys { (packageName, _) -> "$packageName.png".lowercase() }
            val keepAllSourceIcons = request.iconPackageNames.isEmpty()
            val installedIconNames = request.iconPackageNames
                .asSequence()
                .map { it.removeSuffix(".png").lowercase() }
                .flatMap { sequenceOf("$it.png", "$it.png.png") }
                .toSet()

            // Theme Store indekslemesi arşivdeki girdi sayısına göre uzuyor.
            // kaynak HWT'deki 2604 paket ikonunun tamamını kopyalamak çıktıyı
            // gereksiz yere ~17 MB şişiriyor. Kurulu uygulamaların ve seçilen
            // ikonların dosyalarını yazmak tema görünümünü koruyor.
            val preservedNames = setOf(
                "config.xml",
                "icon_mask.png",
                "icon_shortcut_mask.png",
                "icon_background_01.png",
                "icon_border.png",
                "folder_icon_cover.png",
                "sym.def.app.icon.png",
            )
            if (sourceIcons != null && isZipData(sourceIcons)) {
                ZipInputStream(ByteArrayInputStream(sourceIcons)).use { source ->
                    var entry = source.nextEntry
                    while (entry != null) {
                        val path = entry.name.replace('\\', '/')
                        val normalized = path.lowercase()
                        val preserved = keepAllSourceIcons || normalized in preservedNames ||
                            normalized.startsWith("icon_background_") || normalized in installedIconNames
                        if (!entry.isDirectory && preserved && normalized !in copied) {
                            val replacement = frameBytesFor(normalized)?.let { bytes ->
                                path to bytes
                            } ?: replacements[normalized]?.let { uri ->
                                path to transformer.iconPng(uri, frameMask)
                            } ?: (path to source.readBytes())
                            writeBytes(icons, replacement.first, replacement.second)
                            copied += normalized
                        }
                        source.closeEntry()
                        entry = source.nextEntry
                    }
                }
            }

            // config.xml is optional in older Huawei themes, but adding it is
            // safe and keeps the generated archive compatible with Theme Studio.
            if ("config.xml" !in copied) {
                writeBytes(
                    icons,
                    "config.xml",
                    """<?xml version="1.0" encoding="utf-8"?><HwTheme><useavgcolor>true</useavgcolor></HwTheme>"""
                        .toByteArray(Charsets.UTF_8),
                )
            }
            listOf(
                "icon_mask.png",
                "icon_shortcut_mask.png",
                "icon_background_01.png",
                "icon_border.png",
            ).forEach { path ->
                val bytes = frameBytesFor(path)
                if (path !in copied && bytes != null) {
                    writeBytes(icons, path, bytes)
                    copied += path
                }
            }
            request.iconOverrides.toSortedMap().forEach { (packageName, iconUri) ->
                val path = "$packageName.png"
                if (path.lowercase() !in copied) {
                    writeBytes(icons, path, transformer.iconPng(iconUri, frameMask))
                    copied += path.lowercase()
                }
            }
        }
        output.toByteArray()
    }

    private fun readBaseOuterEntry(wantedName: String): ByteArray? =
        repository.openBaseTheme().use { input ->
            ZipInputStream(input).use { archive ->
                var entry = archive.nextEntry
                while (entry != null) {
                    val normalized = TemplateRepository.normalizeHwtEntryName(entry.name)
                    if (!entry.isDirectory && normalized.equals(wantedName, ignoreCase = true)) {
                        return@use archive.readBytes()
                    }
                    archive.closeEntry()
                    entry = archive.nextEntry
                }
                null
            }
        }

    private fun isZipData(bytes: ByteArray): Boolean = bytes.size >= 4 &&
        bytes[0] == 0x50.toByte() && bytes[1] == 0x4b.toByte() &&
        ((bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()) ||
            (bytes[2] == 0x05.toByte() && bytes[3] == 0x06.toByte()) ||
            (bytes[2] == 0x07.toByte() && bytes[3] == 0x08.toByte()))

    /** Writes only font entries missing from the source archive, keeping their original position. */
    private fun writeMissingFonts(
        zip: ZipOutputStream,
        fontSources: Map<String, Uri>,
        copied: MutableSet<String>,
    ) {
        if (fontSources.isEmpty()) return
        if ("fonts/" !in copied) {
            writeBytes(zip, "fonts/", ByteArray(0))
            copied += "fonts/"
        }
        fontSources.forEach { (path, uri) ->
            if (path !in copied) {
                writeFromUri(zip, path, uri)
                copied += path
            }
        }
    }

    private fun writeFromUri(zip: ZipOutputStream, name: String, source: Uri) {
        zip.putNextEntry(ZipEntry(name))
        requireNotNull(contentResolver.openInputStream(source)) { "Görsel açılamadı: $source" }.use { it.copyTo(zip) }
        zip.closeEntry()
    }

    private fun writeBytes(zip: ZipOutputStream, name: String, bytes: ByteArray) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(bytes)
        zip.closeEntry()
    }

    private fun extensionFor(uri: Uri, fallback: String): String = contentResolver.getType(uri)
        ?.let(MimeTypeMap.getSingleton()::getExtensionFromMimeType)
        ?.lowercase()
        ?.takeIf { it in setOf("png", "jpg", "jpeg", "webp") }
        ?: fallback

    private fun isImageEntry(path: String): Boolean = path.endsWith(".png", true) ||
        path.endsWith(".webp", true) ||
        path.endsWith(".jpg", true) ||
        path.endsWith(".jpeg", true)

    private fun missingImageSize(path: String): Pair<Int, Int> = when {
        path.endsWith("media_center_card_bg.png", ignoreCase = true) -> 602 to 602
        path.endsWith("control_center_card_bg_cover.png", ignoreCase = true) -> 602 to 602
        path.endsWith("ic_seekbar_thumb.png", ignoreCase = true) ||
            path.contains("scrubber_control", ignoreCase = true) -> 84 to 84
        else -> 512 to 512
    }

    private fun descriptionXml(request: ExportRequest): String {
        val title = escapeXml(request.metadata.title.ifBlank { "Yeni HWT Tema" })
        val author = escapeXml(request.metadata.author.ifBlank { "HWT Tema Yapıcı" })
        val version = escapeXml(request.metadata.version.ifBlank { "12.0.0" })
        return """<?xml version="1.0" encoding="UTF-8"?>
<HwTheme>
    <title>$title</title>
    <title-cn>$title</title-cn>
    <author>$author</author>
    <designer>$author</designer>
    <screen>FHD</screen>
    <version>$version</version>
    <font>Default</font>
    <font-cn>默认</font-cn>
</HwTheme>
"""
    }

    private fun escapeXml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private companion object {
        const val HUAWEI_LAUNCHER_ENTRY = "com.huawei.android.launcher"
        const val FRAMEWORK_RES_ENTRY = "framework-res"
        const val FRAMEWORK_HWEXT_ENTRY = "framework-res-hwext"
    }
}
