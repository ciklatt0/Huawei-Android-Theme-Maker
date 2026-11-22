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
import com.hwt.temayapici.model.PopupDecoration
import com.hwt.temayapici.model.TemplateComponent
import com.hwt.temayapici.model.IconFrameStyle
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private val HWT_ICON_PNG_SUFFIX = Regex("(\\.png)+$", RegexOption.IGNORE_CASE)

/**
 * ZipOutputStream aynı adı ikinci kez gördüğünde "duplicate entry" fırlatır.
 * Bu akış tekrar eden girdileri güvenle yok sayar: bayt yazımları ve
 * closeEntry() çağrısı no-op olur, arşiv bozulmaz.
 */
internal class DuplicateTolerantZipOutputStream(output: OutputStream) : ZipOutputStream(output) {
    private val written = HashSet<String>()
    private var skipping = false

    override fun putNextEntry(entry: ZipEntry?) {
        if (entry == null) {
            skipping = false
            super.putNextEntry(null)
            return
        }
        if (!written.add(entry.name)) {
            skipping = true
            return
        }
        skipping = false
        super.putNextEntry(entry)
    }

    override fun write(b: Int) {
        if (!skipping) super.write(b)
    }

    override fun write(b: ByteArray, off: Int, len: Int) {
        if (!skipping) super.write(b, off, len)
    }

    override fun closeEntry() {
        if (!skipping) super.closeEntry()
        skipping = false
    }
}

internal fun isHwtZipPayload(bytes: ByteArray): Boolean = bytes.size >= 4 &&
    bytes[0] == 0x50.toByte() && bytes[1] == 0x4b.toByte() &&
    ((bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()) ||
        (bytes[2] == 0x05.toByte() && bytes[3] == 0x06.toByte()) ||
        (bytes[2] == 0x07.toByte() && bytes[3] == 0x08.toByte()))

/** `pkg.png` ve `pkg.png.png` aynı ikon anahtarına düşer. */
internal fun normalizeHwtIconKey(key: String): String =
    key.replace(HWT_ICON_PNG_SUFFIX, "").lowercase()

internal fun <T> MutableMap<String, T>.removeIgnoringCase(key: String): T? {
    if (containsKey(key)) return remove(key)
    val matchingKey = keys.firstOrNull { it.equals(key, ignoreCase = true) } ?: return null
    return remove(matchingKey)
}

/** Belirli bir kutucuğa özel rengi döndürür; yoksa null (global yüzey kullanılmaz). */
internal fun popupDecorationBackground(decoration: PopupDecoration?, globalSurface: String?): String? =
    decoration?.backgroundColor?.takeIf { it.isNotBlank() }

/** Huawei/EMUI bu font girdilerini birebir bu casing ile arar. */
internal fun hwtFontSourcePaths(regularSelected: Boolean, boldSelected: Boolean): List<String> = buildList {
    if (regularSelected) {
        add("fonts/Roboto-Regular.ttf")
        add("fonts/DroidSans.ttf")
    }
    if (boldSelected) {
        add("fonts/Roboto-Bold.ttf")
        add("fonts/DroidSans-Bold.ttf")
    }
}

/**
 * Şekil her zaman maskeden gelir; arka plan kartı ve kontur yalnızca kullanıcı
 * çerçeveyi açıkça istediğinde yazılır.
 */
internal fun iconBackingShape(shape: IconFrameStyle?, drawOutline: Boolean): IconFrameStyle? =
    shape?.takeIf { drawOutline && it != IconFrameStyle.NONE }

/** Lowercase lookup key -> EMUI'nin beklediği gerçek ZIP giriş adı. */
internal fun hwtFontEntryName(normalizedPath: String): String = when (normalizedPath.lowercase()) {
    "fonts/roboto-regular.ttf" -> "fonts/Roboto-Regular.ttf"
    "fonts/droidsans.ttf" -> "fonts/DroidSans.ttf"
    "fonts/roboto-bold.ttf" -> "fonts/Roboto-Bold.ttf"
    "fonts/droidsans-bold.ttf" -> "fonts/DroidSans-Bold.ttf"
    else -> normalizedPath
}

/** Patches the source description instead of generating a new one from scratch. */
internal fun patchHwtDescriptionXml(
    original: String,
    title: String?,
    author: String?,
    version: String?,
    fontName: String?,
): String {
    var result = original
    fun replaceTag(tag: String, value: String?) {
        val newValue = value?.takeIf { it.isNotBlank() } ?: return
        val escaped = escapeHwtXml(newValue)
        val pattern = Regex("<($tag)\\b([^>]*)>([^<]*)</\\1>", RegexOption.IGNORE_CASE)
        result = if (pattern.containsMatchIn(result)) {
            pattern.replace(result) { match ->
                "<${match.groupValues[1]}${match.groupValues[2]}>$escaped</${match.groupValues[1]}>"
            }
        } else {
            insertBeforeHwtRootEnd(result, "<$tag>$escaped</$tag>")
        }
    }
    replaceTag("title", title)
    replaceTag("title-cn", title)
    replaceTag("author", author)
    replaceTag("designer", author)
    replaceTag("version", version)
    replaceTag("font", fontName)
    return result
}

private fun insertBeforeHwtRootEnd(xml: String, fragment: String): String {
    val selfClosing = Regex("<(HwTheme)\\b([^>]*)/>", RegexOption.IGNORE_CASE).find(xml)
    if (selfClosing != null) {
        return xml.replaceRange(
            selfClosing.range,
            "<${selfClosing.groupValues[1]}${selfClosing.groupValues[2]}>$fragment</${selfClosing.groupValues[1]}>",
        )
    }
    val closing = Regex("</\\s*HwTheme\\s*>", RegexOption.IGNORE_CASE).find(xml)
    return if (closing != null) {
        xml.substring(0, closing.range.first) + fragment + xml.substring(closing.range.first)
    } else {
        xml + fragment
    }
}

internal fun escapeHwtXml(value: String): String = value
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
    .replace("'", "&apos;")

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
        // Hedef dosyayı açmadan önce kaynağı doğrula; aksi halde hatalı bir
        // HWT mevcut çıktıyı truncate edip yarım dosya bırakıyor.
        val sourceScan = scanBaseTheme()
        check(sourceScan.hasHuaweiLauncher) {
            "Varsayılan HWT içinde geçerli com.huawei.android.launcher paketi bulunamadı."
        }
        check(sourceScan.hasFrameworkRes && sourceScan.hasFrameworkHwext) {
            "Themes uygulaması için geçerli framework-res ve framework-res-hwext paketleri gerekli."
        }

        val output = requireNotNull(contentResolver.openOutputStream(destination, "w")) {
            "Dışa aktarma dosyası açılamadı."
        }
        output.buffered().use { stream ->
            DuplicateTolerantZipOutputStream(stream).use { hwt ->
                val writtenHwtEntries = linkedSetOf<String>()
                fun writeHwt(name: String, bytes: ByteArray) {
                    // ZipOutputStream aynı adı ikinci kez gördüğünde tüm export'u patlatıyor.
                    if (writtenHwtEntries.add(name)) writeBytes(hwt, name, bytes)
                }
                fun writeHwtFromUri(name: String, uri: Uri) {
                    if (writtenHwtEntries.add(name)) writeFromUri(hwt, name, uri)
                }

                val changedComponents = components.filter { component -> requiresRewrite(component, request) }
                val replacements = linkedMapOf<String, ByteArray>()
                changedComponents.forEach { component ->
                    replacements[component.hwtEntryName] = rewriteComponent(component, request)
                }

                // Font yolları küçük harfe sabitlenir; kaynak HWT'deki yol büyük
                // harfli olsa bile aynı girdi yerinde değiştirilir, sona yeni
                // bir kopya eklenmez.
                val fontSources = buildFontSources(request)
                val copiedFontPaths = linkedSetOf<String>()
                val reportedFontPaths = linkedSetOf<String>()

                // EMUI `icons` arşivini kaynak HWT'deki konumunda okur. Sona
                // eklenen kopya launcher tarafından görülmez.
                val iconReplacement = if (request.iconOverrides.isNotEmpty() || request.iconFrameStyle != null) {
                    createIconsArchive(request)
                } else {
                    null
                }
                val imageTransformer = ImageTransformer(contentResolver)
                val totalWork = changedComponents.size + 1 /* description.xml */ +
                    (if (iconReplacement != null) 1 else 0) +
                    fontSources.size +
                    (if (request.homeWallpaper != null) 1 else 0) +
                    (if (request.lockWallpaper != null) 1 else 0)
                var completed = 0
                fun markComplete(count: Int = 1) {
                    completed += count
                    onProgress(completed.coerceAtMost(totalWork), totalWork)
                }

                var wroteDescription = false
                var wroteIcons = false
                var homeWallpaperWritten = false
                var lockWallpaperWritten = false
                var fallbackDescription: ByteArray? = null
                val writtenOuterEntries = linkedSetOf<String>()

                // The repository is backed by the user's copied device HWT. The APK no
                // longer supplies a default theme to mutate at runtime.
                repository.openBaseTheme().use { baseInput ->
                    ZipInputStream(baseInput).use { baseArchive ->
                        var entry = baseArchive.nextEntry
                        while (entry != null) {
                            val name = entry.name
                            val outputName = TemplateRepository.normalizeHwtEntryName(name)
                            val outerKey = outputName.lowercase()
                            if (outerKey in writtenOuterEntries) {
                                // Aynı girdi farklı casing'le tekrar göründüğünde ilk yazım korunur.
                                baseArchive.readBytes()
                            } else {
                                writtenOuterEntries += outerKey
                                val replacement = replacements.removeIgnoringCase(outputName)
                                val isIcons = outputName.equals("icons", ignoreCase = true)
                                val isDescription = outputName.equals("description.xml", ignoreCase = true)
                                val isFonts = outputName.equals("fonts/", ignoreCase = true) ||
                                    outputName.startsWith("fonts/", ignoreCase = true)
                                val isHomeWallpaperEntry = outputName.startsWith("wallpaper/", ignoreCase = true) &&
                                    outputName.contains("home_wallpaper", ignoreCase = true)
                                val isLockWallpaperEntry = outputName.startsWith("wallpaper/", ignoreCase = true) &&
                                    outputName.contains("unlock_wallpaper", ignoreCase = true)
                                when {
                                    isDescription -> {
                                        if (wroteDescription) {
                                            baseArchive.readBytes()
                                        } else {
                                            val original = baseArchive.readBytes()
                                            // Seçilen font varsa description.xml'deki <font> tag'ini de güncelle;
                                            // EMUI buna göre sistem fontunu / HWT içindeki fontu seçer.
                                            val fontName = request.regularFont?.let { uri ->
                                                contentResolver.query(
                                                    uri,
                                                    arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                                                    null,
                                                    null,
                                                    null,
                                                )?.use { cursor ->
                                                    if (cursor.moveToFirst()) {
                                                        val name = cursor.getString(
                                                            cursor.getColumnIndexOrThrow(
                                                                android.provider.OpenableColumns.DISPLAY_NAME
                                                            ),
                                                        )
                                                        name.removeSuffix(".ttf").removeSuffix(".otf")
                                                    } else null
                                                } ?: null
                                            } ?: null
                                            fallbackDescription = patchHwtDescriptionXml(
                                                original = original.toString(Charsets.UTF_8),
                                                title = request.metadata.title,
                                                author = request.metadata.author,
                                                version = request.metadata.version,
                                                fontName = fontName,
                                            ).toByteArray(Charsets.UTF_8)
                                            writeMissingFonts(
                                                writeEntry = { name, bytes -> writeHwt(name, bytes) },
                                                writeUri = { name, uri -> writeHwtFromUri(name, uri) },
                                                fontSources = fontSources,
                                                copied = copiedFontPaths,
                                            ).let(::markComplete)
                                            writeHwt(outputName, fallbackDescription!!)
                                            wroteDescription = true
                                            markComplete()
                                        }
                                    }

                                    isIcons && iconReplacement != null -> {
                                        if (wroteIcons) {
                                            baseArchive.readBytes()
                                        } else {
                                            baseArchive.readBytes()
                                            writeHwt(outputName, iconReplacement)
                                            wroteIcons = true
                                            markComplete()
                                        }
                                    }

                                    isFonts -> {
                                        val normalized = outputName.lowercase()
                                        val font = fontSources[normalized]
                                        when {
                                            font != null && normalized !in copiedFontPaths -> {
                                                // Kaynağın dosya adını/büyük-küçük harfini koru;
                                                // sadece arama anahtarı normalize edildi.
                                                writeHwtFromUri(outputName, font)
                                                copiedFontPaths += normalized
                                                if (normalized !in reportedFontPaths) {
                                                    reportedFontPaths += normalized
                                                    markComplete()
                                                }
                                            }

                                            entry.isDirectory -> {
                                                if (normalized !in copiedFontPaths) {
                                                    writeHwt(outputName, ByteArray(0))
                                                    copiedFontPaths += normalized
                                                } else {
                                                    baseArchive.readBytes()
                                                }
                                            }

                                            normalized !in copiedFontPaths -> {
                                                writeHwt(outputName, baseArchive.readBytes())
                                                copiedFontPaths += normalized
                                            }

                                            else -> baseArchive.readBytes()
                                        }
                                    }

                                    isHomeWallpaperEntry -> {
                                        if (request.homeWallpaper != null) {
                                            val original = baseArchive.readBytes()
                                            val wallpaper = requireNotNull(request.homeWallpaper)
                                            // Aynı girdi adını koru; EMUI duvar kâğıdını
                                            // uzantıya göre değil HWT içindeki yola göre arar.
                                            writeHwt(
                                                name,
                                                imageTransformer.replacementFor(wallpaper, original, name),
                                            )
                                            homeWallpaperWritten = true
                                        } else {
                                            // Kullanıcı duvar kâğıdı seçmemişse orijinali yaz
                                            val bytes = baseArchive.readBytes()
                                            writeHwt(outputName, bytes)
                                        }
                                        markComplete()
                                    }

                                    isLockWallpaperEntry -> {
                                        if (request.lockWallpaper != null) {
                                            val original = baseArchive.readBytes()
                                            val wallpaper = requireNotNull(request.lockWallpaper)
                                            writeHwt(
                                                name,
                                                imageTransformer.replacementFor(wallpaper, original, name),
                                            )
                                            lockWallpaperWritten = true
                                        } else {
                                            // Kullanıcı duvar kâğıdı seçmemişse orijinali yaz
                                            val bytes = baseArchive.readBytes()
                                            writeHwt(outputName, bytes)
                                        }
                                        markComplete()
                                    }

                                    else -> {
                                        val bytes = baseArchive.readBytes()
                                        writeHwt(outputName, replacement ?: bytes)
                                        if (replacement != null) markComplete()
                                    }
                                }
                            }
                            baseArchive.closeEntry()
                            entry = baseArchive.nextEntry
                        }
                    }
                }

                replacements.forEach { (name, data) ->
                    writeHwt(name, data)
                    markComplete()
                }
                if (iconReplacement != null && !wroteIcons) {
                    writeHwt("icons", iconReplacement)
                    markComplete()
                }
                writeMissingFonts(
                    writeEntry = { name, bytes -> writeHwt(name, bytes) },
                    writeUri = { name, uri -> writeHwtFromUri(name, uri) },
                    fontSources = fontSources,
                    copied = copiedFontPaths,
                ).let(::markComplete)
                if (request.homeWallpaper != null && !homeWallpaperWritten) {
                    val path = "wallpaper/home_wallpaper_0.${extensionFor(request.homeWallpaper!!, "png")}"
                    writeHwt(path, imageTransformer.replacementFor(
                        request.homeWallpaper!!,
                        HWT_WALLPAPER_FALLBACK_WIDTH,
                        HWT_WALLPAPER_FALLBACK_HEIGHT,
                        path,
                    ))
                    markComplete()
                }
                if (request.lockWallpaper != null && !lockWallpaperWritten) {
                    val path = "wallpaper/unlock_wallpaper_0.${extensionFor(request.lockWallpaper!!, "jpg")}"
                    writeHwt(path, imageTransformer.replacementFor(
                        request.lockWallpaper!!,
                        HWT_WALLPAPER_FALLBACK_WIDTH,
                        HWT_WALLPAPER_FALLBACK_HEIGHT,
                        path,
                    ))
                    markComplete()
                }
                if (!wroteDescription) {
                    writeHwt(
                        "description.xml",
                        fallbackDescription ?: fallbackDescriptionXml(request).toByteArray(Charsets.UTF_8),
                    )
                    markComplete()
                }
                onProgress(completed.coerceAtMost(totalWork), totalWork)
            }
        }
    }

    private fun readZipHeader(archive: ZipInputStream): ByteArray {
        val header = ByteArray(4)
        var offset = 0
        while (offset < header.size) {
            val read = archive.read(header, offset, header.size - offset)
            if (read < 0) break
            offset += read
        }
        return header.copyOf(offset)
    }

    /** One cheap pass gives us structural validation and exact wallpaper slots. */
    private fun scanBaseTheme(): OuterScan = repository.openBaseTheme().use { input ->
        ZipInputStream(input).use { archive ->
            val names = linkedSetOf<String>()
            var homeWallpaper: String? = null
            var lockWallpaper: String? = null
            var launcherPayload = false
            var frameworkResPayload = false
            var frameworkHwextPayload = false
            var entry = archive.nextEntry
            while (entry != null) {
                val normalized = TemplateRepository.normalizeHwtEntryName(entry.name).lowercase()
                if (!entry.isDirectory) {
                    names += normalized
                    val payload = readZipHeader(archive)
                    when (normalized) {
                        HUAWEI_LAUNCHER_ENTRY -> launcherPayload = isHwtZipPayload(payload)
                        FRAMEWORK_RES_ENTRY -> frameworkResPayload = isHwtZipPayload(payload)
                        FRAMEWORK_HWEXT_ENTRY -> frameworkHwextPayload = isHwtZipPayload(payload)
                    }
                    if (homeWallpaper == null && normalized.startsWith("wallpaper/home_wallpaper_0.")) {
                        homeWallpaper = entry.name
                    }
                    if (lockWallpaper == null && normalized.startsWith("wallpaper/unlock_wallpaper_0.")) {
                        lockWallpaper = entry.name
                    }
                }
                archive.closeEntry()
                entry = archive.nextEntry
            }
            OuterScan(
                names = names,
                homeWallpaperEntry = homeWallpaper,
                lockWallpaperEntry = lockWallpaper,
                launcherPayload = launcherPayload,
                frameworkResPayload = frameworkResPayload,
                frameworkHwextPayload = frameworkHwextPayload,
            )
        }
    }

    private data class OuterScan(
        val names: Set<String>,
        val homeWallpaperEntry: String?,
        val lockWallpaperEntry: String?,
        val launcherPayload: Boolean,
        val frameworkResPayload: Boolean,
        val frameworkHwextPayload: Boolean,
    ) {
        val hasHuaweiLauncher: Boolean get() = HUAWEI_LAUNCHER_ENTRY in names && launcherPayload
        val hasFrameworkRes: Boolean get() = FRAMEWORK_RES_ENTRY in names && frameworkResPayload
        val hasFrameworkHwext: Boolean get() = FRAMEWORK_HWEXT_ENTRY in names && frameworkHwextPayload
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

    private fun <T> Map<String, T>.valueForPath(path: String): T? {
        val baseName = path.substringAfterLast('/')
        return this[path] ?: entries.firstOrNull {
            it.key.equals(path, ignoreCase = true) || it.key.equals(baseName, ignoreCase = true)
        }?.value
    }

    private fun rewriteComponent(component: TemplateComponent, request: ExportRequest): ByteArray =
        ByteArrayOutputStream().use { output ->
            DuplicateTolerantZipOutputStream(output).use { replacement ->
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
                val transformer = ImageTransformer(contentResolver)
                repository.openComponent(component).use { original ->
                    ZipInputStream(original).use { archive ->
                        var entry = archive.nextEntry
                        while (entry != null) {
                            val normalizedEntry = entry.name.replace('\\', '/')
                            val dedupeKey = normalizedEntry.lowercase()
                            if (dedupeKey !in writtenEntries) {
                                if (entry.isDirectory) {
                                    // Dizin girdilerini koru; bazı EMUI sürümleri
                                    // boş olsalar bile bunların varlığını kontrol eder.
                                    replacement.putNextEntry(ZipEntry(entry.name))
                                    replacement.closeEntry()
                                    writtenEntries += dedupeKey
                                } else {
                                    val originalBytes = archive.readBytes()
                                    val imageOverride = componentBackgroundOverrides.valueForPath(entry.name)
                                    val baseBytes = imageOverride?.let { uri ->
                                        transformer.replacementFor(uri, originalBytes, entry.name)
                                    } ?: originalBytes
                                    val decoration = componentPopupDecorations.valueForPath(entry.name)
                                    // Global renk taban; kutucukta açıkça seçilen renk onu ezer.
                                    // Renk yoksa orijinal drawable çizilir, beyaz kart üretilmez.
                                    val decorationBackground = popupDecorationBackground(
                                        decoration = decoration,
                                        globalSurface = null,
                                    )
                                    val decorationCorners = decoration?.cornerImages.orEmpty()
                                    val hasDecoration = decoration != null &&
                                        (decorationBackground != null || decorationCorners.isNotEmpty())
                                    val hasPopupFrame = hasDecoration || decorationCorners.isNotEmpty()
                                    val bytes: ByteArray? = when {
                                        entry.name.endsWith("theme.xml", true) -> ThemeXml.apply(
                                            xml = originalBytes.toString(Charsets.UTF_8),
                                            individualOverrides = componentOverrides
                                                .filterKeys { it.startsWith("${entry.name}\u0003") }
                                                .mapKeys { (key, _) -> key.substringAfter('\u0003') },
                                            popupOverrides = request.popupColorOverrides,
                                        ).toByteArray(Charsets.UTF_8)

                                        hasDecoration -> transformer.popupDecoration(
                                            targetBytes = baseBytes,
                                            targetPath = entry.name,
                                            backgroundColor = decorationBackground,
                                            cornerImages = decorationCorners,
                                        )

                                        imageOverride != null && PopupClassifier.isPopupBitmap(entry.name) && hasPopupFrame ->
                                            transformer.popupDecoration(
                                                targetBytes = baseBytes,
                                                targetPath = entry.name,
                                                backgroundColor = request.popupColorOverrides[PopupColorGroup.SURFACE],
                                                cornerImages = request.popupCornerImages,
                                            )

                                        imageOverride != null -> baseBytes

                                        PopupClassifier.isPopupBitmap(entry.name) && hasPopupFrame ->
                                            transformer.popupDecoration(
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
                                        writtenEntries += dedupeKey
                                    }
                                }
                            } else if (!entry.isDirectory) {
                                archive.readBytes()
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
                    if (path.lowercase() !in writtenEntries) {
                        val (width, height) = missingImageSize(path)
                        val bytes = transformer.replacementFor(
                            source = uri,
                            targetWidth = width,
                            targetHeight = height,
                            targetPath = path,
                        )
                        replacement.putNextEntry(ZipEntry(path))
                        replacement.write(bytes)
                        replacement.closeEntry()
                        writtenEntries += path.lowercase()
                    }
                }
            }
            output.toByteArray()
        }

    private fun createIconsArchive(request: ExportRequest): ByteArray = ByteArrayOutputStream().use { output ->
        DuplicateTolerantZipOutputStream(output).use { icons ->
            val copied = linkedSetOf<String>()
            val sourceIcons = readBaseOuterEntry("icons")
            val transformer = ImageTransformer(contentResolver)
            val frameStyle = request.iconFrameStyle
            val backingShape = iconBackingShape(frameStyle, request.iconFrameOutline)
            val iconOpacity = request.iconOpacity
            // Şekil her zaman maskeden gelir; kart ve çizgi ayrı, varsayılan olarak kapalı.
            // icon_mask.png her zaman yazılmalı; EMUI bunu olmadan ikonu normalize edemiyor.
            val frameMask = transformer.iconMaskPng(frameStyle ?: IconFrameStyle.NONE, request.iconFrameImage)
            val frameBackground = backingShape?.let { transformer.iconBackgroundPng(it, request.iconFrameImage) }
            val outlineActive = request.iconFrameOutline
            val blankBackground = if (frameStyle != null && backingShape == null && outlineActive) {
                transformer.blankIconBackgroundPng()
            } else {
                null
            }
            val frameBorder = backingShape?.let {
                transformer.iconBorderPng(it, request.iconFrameColor, drawOutline = outlineActive)
            }
            val blankBorder = if (frameStyle != null && backingShape == null && outlineActive) {
                transformer.iconBorderPng(IconFrameStyle.NONE, request.iconFrameColor, false)
            } else {
                null
            }
            fun frameBytesFor(normalizedPath: String): ByteArray? = when {
                normalizedPath == "icon_mask.png" || normalizedPath == "icon_shortcut_mask.png" -> frameMask
                normalizedPath == "icon_border.png" -> if (outlineActive) frameBorder ?: blankBorder else null
                else -> null
            }
            fun backgroundBytesFor(normalizedPath: String, original: ByteArray): ByteArray? {
                if (frameStyle == null || !normalizedPath.startsWith("icon_background_") || !outlineActive) return null
                return when {
                    backingShape != null -> transformer.iconBackgroundPng(backingShape, request.iconFrameImage, original)
                    else -> transformer.blankIconBackgroundPng(original)
                }
            }
            fun backgroundBytesForMissing(normalizedPath: String): ByteArray? {
                if (frameStyle == null || !normalizedPath.startsWith("icon_background_") || !outlineActive) return null
                return frameBackground ?: blankBackground
            }
            // EMUI bazı paketleri `<pkg>.png`, bazıları `<pkg>.png.png` olarak
            // yazar. Seçilen ikon her iki girdiye de uygulanmalı.
            val replacements = linkedMapOf<String, Uri>()
            request.iconOverrides.forEach { (key, uri) ->
                val base = normalizeHwtIconKey(key)
                replacements["$base.png"] = uri
                replacements["$base.png.png"] = uri
            }
            val keepAllSourceIcons = request.iconPackageNames.isEmpty()
            val installedIconNames = request.iconPackageNames
                .asSequence()
                .map(::normalizeHwtIconKey)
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
                        if (entry.isDirectory) {
                            if (normalized !in copied) {
                                writeBytes(icons, path, ByteArray(0))
                                copied += normalized
                            }
                        } else {
                            val preserved = keepAllSourceIcons || normalized in preservedNames ||
                                normalized.startsWith("icon_background_") || normalized in installedIconNames ||
                                normalized in replacements
                            if (preserved && normalized !in copied) {
                                val originalBytes = source.readBytes()
                                var replacementBytes = backgroundBytesFor(normalized, originalBytes)
                                    ?: frameBytesFor(normalized)
                                    ?: replacements[normalized]?.let { uri ->
                                        transformer.iconPng(uri, frameMask)
                                    } ?: originalBytes
                                if (iconOpacity < 99.9f) {
                                    replacementBytes = transformer.applyOpacity(replacementBytes, iconOpacity)
                                }
                                writeBytes(icons, path, replacementBytes)
                                copied += normalized
                            }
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
                val bytes = backgroundBytesForMissing(path) ?: frameBytesFor(path)
                if (path !in copied && bytes != null) {
                    writeBytes(icons, path, bytes)
                    copied += path
                }
            }
            replacements.toSortedMap().forEach { (path, iconUri) ->
                if (path !in copied) {
                    var iconBytes = transformer.iconPng(iconUri, frameMask)
                    if (iconOpacity < 99.9f) {
                        iconBytes = transformer.applyOpacity(iconBytes, iconOpacity)
                    }
                    writeBytes(icons, path, iconBytes)
                    copied += path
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

    private fun isZipData(bytes: ByteArray): Boolean = isHwtZipPayload(bytes)

    private fun buildFontSources(request: ExportRequest): Map<String, Uri> {
        val result = linkedMapOf<String, Uri>()
        val regular = request.regularFont ?: request.boldFont
        val bold = request.boldFont ?: request.regularFont
        regular?.let { uri ->
            hwtFontSourcePaths(regularSelected = true, boldSelected = false).forEach { result[it.lowercase()] = uri }
        }
        bold?.let { uri ->
            hwtFontSourcePaths(regularSelected = false, boldSelected = true).forEach { result[it.lowercase()] = uri }
        }
        return result
    }

    /** Writes only font entries missing from the source archive, keeping their original position. */
    private fun writeMissingFonts(
        writeEntry: (String, ByteArray) -> Unit,
        writeUri: (String, Uri) -> Unit,
        fontSources: Map<String, Uri>,
        copied: MutableSet<String>,
    ): Int {
        if (fontSources.isEmpty()) return 0
        if ("fonts/" !in copied) {
            writeEntry("fonts/", ByteArray(0))
            copied += "fonts/"
        }
        var written = 0
        fontSources.forEach { (path, uri) ->
            if (path !in copied) {
                writeUri(hwtFontEntryName(path), uri)
                copied += path
                written++
            }
        }
        return written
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

    /** Only used when a malformed source HWT has no description.xml at all. */
    private fun fallbackDescriptionXml(request: ExportRequest): String {
        val title = escapeHwtXml(request.metadata.title.ifBlank { "Yeni HWT Tema" })
        val author = escapeHwtXml(request.metadata.author.ifBlank { "HWT Tema Yapıcı" })
        val version = escapeHwtXml(request.metadata.version.ifBlank { "12.0.0" })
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

    private companion object {
        const val HUAWEI_LAUNCHER_ENTRY = "com.huawei.android.launcher"
        const val FRAMEWORK_RES_ENTRY = "framework-res"
        const val FRAMEWORK_HWEXT_ENTRY = "framework-res-hwext"
    }
}
