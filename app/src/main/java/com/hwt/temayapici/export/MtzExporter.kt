package com.hwt.temayapici.export

import android.content.ContentResolver
import android.net.Uri
import android.webkit.MimeTypeMap
import com.hwt.temayapici.data.MtzRepository
import com.hwt.temayapici.data.PopupClassifier
import com.hwt.temayapici.data.ThemeRepository
import com.hwt.temayapici.data.ThemeXml
import com.hwt.temayapici.model.ExportRequest
import com.hwt.temayapici.model.PopupColorGroup
import com.hwt.temayapici.model.TemplateComponent
import com.hwt.temayapici.model.XiaomiPluginKind
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Writer for MIUI/HyperOS MTZ archives. */
class MtzExporter(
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
            ZipOutputStream(stream).use { mtz ->
                val changedComponents = components.filter { requiresRewrite(it, request) }
                val replacements = linkedMapOf<String, ByteArray>()
                changedComponents.forEach { component ->
                    replacements[component.hwtEntryName] = rewriteComponent(component, request)
                }
                val pluginReplacements = createPluginReplacements(request)
                val pluginConfigReplacement = createPluginConfigReplacement(request)
                // Keep replacements at the same outer position as the base
                // MTZ.  Appending a changed `icons` archive or wallpaper at
                // the end produced a ZIP that was technically valid but did
                // not match the layout emitted by MIUI Theme Studio.
                val iconReplacement = request.iconOverrides
                    .takeIf { it.isNotEmpty() }
                    ?.let { createIconsArchive(request) }
                // MIUI, tema yazı tiplerini dış `fonts/` girdilerinden okur
                // (Theme Manager'daki Roboto-Regular birincil, Arial ve
                // DroidSans yedek). Kaynak MTZ'de fonts klasörü yoksa bile
                // seçim buradan eklenir.
                val fontReplacements = createFontReplacements(request)
                val consumedFonts = linkedSetOf<String>()
                var wroteIcons = false
                var wroteHomeWallpaper = false
                var wroteLockWallpaper = false
                var completed = 0
                var wrotePluginConfig = false
                repository.openBaseTheme().use { baseInput ->
                    ZipInputStream(baseInput).use { baseArchive ->
                        var entry = baseArchive.nextEntry
                        while (entry != null) {
                            val name = entry.name
                            val outputName = MtzRepository.normalizeMtzEntryName(name)
                            val replacement = replacements.remove(outputName)
                                ?: pluginReplacements.remove(outputName)
                            val isPluginConfig = outputName.equals("plugin_config.xml", ignoreCase = true)
                            val isIcons = outputName.equals("icons", ignoreCase = true)
                            val isHomeWallpaper = name.startsWith("wallpaper/default_wallpaper.", true)
                            val isLockWallpaper = name.startsWith("wallpaper/default_lock_wallpaper.", true)
                            val fontReplacement = fontReplacements.entries
                                .firstOrNull { it.key.equals(outputName, ignoreCase = true) }
                            val shouldSkip = outputName.equals("description.xml", ignoreCase = true) ||
                                (isPluginConfig && pluginConfigReplacement != null)
                            if (isIcons && iconReplacement != null) {
                                baseArchive.readBytes()
                                writeBytes(mtz, outputName, iconReplacement)
                                wroteIcons = true
                            } else if (fontReplacement != null) {
                                baseArchive.readBytes()
                                writeBytes(mtz, outputName, fontReplacement.value)
                                consumedFonts += fontReplacement.key.lowercase()
                            } else if (isHomeWallpaper && request.homeWallpaper != null) {
                                baseArchive.readBytes()
                                // Preserve the source filename (normally
                                // default_wallpaper.jpg) so MIUI resolves the
                                // known resource path instead of receiving a
                                // second, extension-dependent entry.
                                writeFromUri(mtz, outputName, request.homeWallpaper)
                                wroteHomeWallpaper = true
                            } else if (isLockWallpaper && request.lockWallpaper != null) {
                                baseArchive.readBytes()
                                writeFromUri(mtz, outputName, request.lockWallpaper)
                                wroteLockWallpaper = true
                            } else if (!shouldSkip) {
                                writeBytes(mtz, outputName, replacement ?: baseArchive.readBytes())
                                if (replacement != null) {
                                    completed++
                                    onProgress(completed, changedComponents.size)
                                }
                            } else if (!entry.isDirectory) {
                                if (isPluginConfig && pluginConfigReplacement != null) {
                                    writeBytes(mtz, outputName, pluginConfigReplacement)
                                    wrotePluginConfig = true
                                } else {
                                    baseArchive.readBytes()
                                }
                            }
                            baseArchive.closeEntry()
                            entry = baseArchive.nextEntry
                        }
                    }
                }
                replacements.forEach { (name, data) ->
                    writeBytes(mtz, name, data)
                    completed++
                    onProgress(completed, changedComponents.size)
                }
                pluginReplacements.forEach { (name, data) ->
                    writeBytes(mtz, name, data)
                    completed++
                    onProgress(completed, changedComponents.size)
                }
                if (pluginConfigReplacement != null && !wrotePluginConfig) {
                    writeBytes(mtz, "plugin_config.xml", pluginConfigReplacement)
                }
                if (iconReplacement != null && !wroteIcons) writeBytes(mtz, "icons", iconReplacement)
                fontReplacements
                    .filterKeys { it.lowercase() !in consumedFonts }
                    .forEach { (name, data) -> writeBytes(mtz, name, data) }
                request.homeWallpaper?.takeUnless { wroteHomeWallpaper }?.let { wallpaper ->
                    writeFromUri(mtz, "wallpaper/default_wallpaper.${extensionFor(wallpaper, "jpg")}", wallpaper)
                }
                request.lockWallpaper?.takeUnless { wroteLockWallpaper }?.let { wallpaper ->
                    writeFromUri(mtz, "wallpaper/default_lock_wallpaper.${extensionFor(wallpaper, "jpg")}", wallpaper)
                }
                // Match the trailing description.xml position used by the
                // device's working Theme Studio exports. Older Theme Manager
                // builds are stricter about this archive layout.
                writeBytes(mtz, "description.xml", descriptionXml(request).toByteArray(Charsets.UTF_8))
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
        return repository.hasMatchingPopupResource(component, checkColors, checkBitmaps)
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
                repository.openComponent(component).use { original ->
                    ZipInputStream(original).use { archive ->
                        var entry = archive.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory) {
                                val originalBytes = archive.readBytes()
                                val hasPopupFrame = request.popupColorOverrides.containsKey(PopupColorGroup.SURFACE) ||
                                    request.popupCornerImages.isNotEmpty()
                                val bytes = when {
                                    isThemeValuesEntry(entry.name) -> ThemeXml.apply(
                                        xml = originalBytes.toString(Charsets.UTF_8),
                                        individualOverrides = componentOverrides
                                            .filterKeys { it.startsWith("${entry.name}\u0003") }
                                            .mapKeys { (key, _) -> key.substringAfter('\u0003') },
                                        popupOverrides = request.popupColorOverrides,
                                    ).toByteArray(Charsets.UTF_8)

                                    componentPopupDecorations.containsKey(entry.name) ->
                                        componentPopupDecorations.getValue(entry.name).let { decoration ->
                                            ImageTransformer(contentResolver).popupDecoration(
                                                targetBytes = originalBytes,
                                                targetPath = entry.name,
                                                backgroundColor = decoration.backgroundColor,
                                                cornerImages = decoration.cornerImages,
                                            )
                                        }

                                    componentBackgroundOverrides.containsKey(entry.name) ->
                                        ImageTransformer(contentResolver).replacementFor(
                                            componentBackgroundOverrides.getValue(entry.name),
                                            originalBytes,
                                            entry.name,
                                        )

                                    PopupClassifier.isPopupBitmap(entry.name) && hasPopupFrame ->
                                        ImageTransformer(contentResolver).popupDecoration(
                                            targetBytes = originalBytes,
                                            targetPath = entry.name,
                                            backgroundColor = request.popupColorOverrides[PopupColorGroup.SURFACE],
                                            cornerImages = request.popupCornerImages,
                                        )

                                    else -> originalBytes
                                }
                                replacement.putNextEntry(ZipEntry(entry.name))
                                replacement.write(bytes)
                                replacement.closeEntry()
                            }
                            archive.closeEntry()
                            entry = archive.nextEntry
                        }
                    }
                }
            }
            output.toByteArray()
        }

    private fun createIconsArchive(request: ExportRequest): ByteArray = ByteArrayOutputStream().use { output ->
        ZipOutputStream(output).use { icons ->
            val replacements = request.iconOverrides
                .mapKeys { (packageName, _) -> "res/drawable-xxhdpi/$packageName.png" }
                .mapKeys { (path, _) -> path.lowercase() }
            val copied = linkedSetOf<String>()
            val sourceIcons = (repository as? MtzRepository)?.readOuterEntry("icons")
            val keepAllSourceIcons = request.iconPackageNames.isEmpty()
            val installedIconPaths = request.iconPackageNames
                .asSequence()
                .map { it.removeSuffix(".png").lowercase() }
                .map { "res/drawable-xxhdpi/$it.png" }
                .toSet()

            // MIUI expects the nested layout and the whole fancy_icons tree to
            // stay intact. The plain package PNGs are only needed for installed
            // apps, so unrelated ones are dropped to keep Theme Store indexing
            // fast. Empty iconPackageNames keeps the original archive intact.
            if (sourceIcons != null && isZipData(sourceIcons)) {
                ZipInputStream(ByteArrayInputStream(sourceIcons)).use { source ->
                    var entry = source.nextEntry
                    while (entry != null) {
                        val path = entry.name.replace('\\', '/')
                        val normalized = path.lowercase()
                        val replacement = replacements[normalized]
                        val keep = keepAllSourceIcons || entry.isDirectory ||
                            normalized.startsWith("fancy_icons/") ||
                            normalized in installedIconPaths || normalized in replacements
                        if (!entry.isDirectory && replacement != null && normalized !in copied) {
                            writeBytes(icons, path, iconBytes(request, replacement))
                            copied += normalized
                        } else if (keep && !copied.contains(normalized)) {
                            writeBytes(icons, path, if (entry.isDirectory) ByteArray(0) else source.readBytes())
                            copied += normalized
                        }
                        source.closeEntry()
                        entry = source.nextEntry
                    }
                }
            }

            // A source MTZ may not contain an icons archive at all. Add the
            // standard MIUI directories in that case, then append new icons.
            if ("res/" !in copied) writeBytes(icons, "res/", ByteArray(0))
            if ("res/drawable-xxhdpi/" !in copied) {
                writeBytes(icons, "res/drawable-xxhdpi/", ByteArray(0))
            }
            request.iconOverrides.toSortedMap().forEach { (packageName, iconUri) ->
                val path = "res/drawable-xxhdpi/$packageName.png"
                if (path.lowercase() !in copied) {
                    writeBytes(icons, path, iconBytes(request, iconUri))
                    copied += path.lowercase()
                }
            }
        }
        output.toByteArray()
    }

    /** Xiaomi'de maske sistemi yoktur; şekil seçildiyse PNG'ye işlenir. */
    private fun iconBytes(request: ExportRequest, iconUri: Uri): ByteArray {
        val style = request.iconFrameStyle ?: return ImageTransformer(contentResolver).iconPng(iconUri)
        return ImageTransformer(contentResolver).shapedIconPng(
            source = iconUri,
            style = style,
            frameColor = request.iconFrameColor,
            customImage = request.iconFrameImage,
            drawOutline = request.iconFrameOutline,
        )
    }

    /**
     * MIUI yazı tipini dış `fonts/` girdilerinden okur. Tek seçim, Theme
     * Manager'ın baktığı üç düzenli ağırlık yoluna da yazılır; yedek
     * (Fallback) dosyalarına dokunulmaz.
     */
    private fun createFontReplacements(request: ExportRequest): Map<String, ByteArray> {
        val regular = request.regularFont ?: request.boldFont ?: return emptyMap()
        val bold = request.boldFont ?: regular
        val regularBytes = readUriBytes(regular)
        val boldBytes = if (bold === regular) regularBytes else readUriBytes(bold)
        require(regularBytes.isNotEmpty() && boldBytes.isNotEmpty()) { "Yazı tipi dosyası okunamadı." }
        return mapOf(
            "fonts/Roboto-Regular.ttf" to regularBytes,
            "fonts/DroidSans.ttf" to regularBytes,
            "fonts/Arial.ttf" to regularBytes,
            "fonts/Roboto-Bold.ttf" to boldBytes,
            "fonts/DroidSans-Bold.ttf" to boldBytes,
        )
    }

    /**
     * Creates replacements for user-owned Xiaomi clock/lockscreen plug-ins.
     * The source archive is reused when only individual files/colors are edited;
     * selecting a complete archive replaces the corresponding extensionless MTZ
     * entry. No placeholder bitmap can reach this method because it is never put
     * in the override maps by the UI.
     */
    private fun createPluginReplacements(request: ExportRequest): LinkedHashMap<String, ByteArray> {
        val result = linkedMapOf<String, ByteArray>()
        val sourceRepository = repository as? MtzRepository
        val catalog = repository.scanXiaomiPlugins()

        val outerNames = linkedSetOf<String>()
        request.xiaomiPluginArchiveOverrides.keys.forEach { kind ->
            outerNames += pluginOuterName(kind, catalog)
        }
        request.xiaomiPluginFileOverrides.keys.forEach { key ->
            key.substringBefore('\u0000').takeIf(String::isNotBlank)?.let(outerNames::add)
        }
        request.xiaomiPluginColorOverrides.keys.forEach { key ->
            key.substringBefore('\u0000').takeIf(String::isNotBlank)?.let(outerNames::add)
        }

        outerNames.forEach { outerName ->
            val matchingKind = request.xiaomiPluginArchiveOverrides.keys.firstOrNull {
                pluginOuterName(it, catalog).equals(outerName, ignoreCase = true)
            }
            val completeArchive = matchingKind?.let { kind ->
                request.xiaomiPluginArchiveOverrides[kind]?.let(::readUriBytes)
            }
            if (completeArchive != null) {
                require(isZipData(completeArchive)) { "${matchingKind.title} için geçerli bir ZIP/MTZ eklentisi seçin." }
            }
            val original = completeArchive ?: sourceRepository?.readOuterEntry(outerName)
            if (original == null) return@forEach
            val hasResourceOverrides = request.xiaomiPluginFileOverrides.keys.any { key ->
                key.substringBefore('\u0000').equals(outerName, ignoreCase = true)
            } || request.xiaomiPluginColorOverrides.keys.any { key ->
                key.substringBefore('\u0000').equals(outerName, ignoreCase = true)
            }
            result[outerName] = if (hasResourceOverrides) {
                rewritePluginArchive(outerName, original, request)
            } else {
                original
            }
        }
        return result
    }

    private fun pluginOuterName(
        kind: XiaomiPluginKind,
        catalog: List<com.hwt.temayapici.model.XiaomiPluginTarget>,
    ): String = catalog.firstOrNull { it.kind == kind }?.outerEntryName
        ?.let(MtzRepository::normalizeMtzEntryName)
        ?: MtzRepository.normalizeMtzEntryName(kind.defaultOuterEntryName)

    private fun createPluginConfigReplacement(request: ExportRequest): ByteArray? {
        if (request.xiaomiPluginArchiveOverrides.isEmpty()) return null
        val sourceRepository = repository as? MtzRepository
        var xml = sourceRepository?.readRawEntry("plugin_config.xml")
            ?.toString(Charsets.UTF_8)
            ?.takeIf { it.contains("<PluginConfig", ignoreCase = true) }
            ?: """<?xml version="1.0" encoding="utf-8"?>
<PluginConfig>
</PluginConfig>
"""

        request.xiaomiPluginArchiveOverrides.forEach { (kind, uri) ->
            val archive = readUriBytes(uri)
            require(isZipData(archive)) { "${kind.title} için geçerli bir ZIP/MTZ eklentisi seçin." }
            val nodeName = derivePluginConfigNode(kind, archive)
            xml = appendPluginConfigNode(xml, kind, nodeName)
        }
        return xml.toByteArray(Charsets.UTF_8)
    }

    private fun derivePluginConfigNode(kind: XiaomiPluginKind, archive: ByteArray): String {
        val paths = ZipInputStream(ByteArrayInputStream(archive)).use { nested ->
            buildList {
                var entry = nested.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) add(entry.name.replace('\\', '/'))
                    nested.closeEntry()
                    entry = nested.nextEntry
                }
            }
        }
        val folder = when (kind) {
            XiaomiPluginKind.CHARGING,
            XiaomiPluginKind.LOCKSCREEN_CLOCK -> paths
                .map { it.split('/').filter(String::isNotBlank) }
                .firstOrNull { parts ->
                    parts.size > 1 && parts.first().equals("advance", ignoreCase = true)
                }
                ?.getOrNull(1)
            else -> paths
                .map { it.split('/').filter(String::isNotBlank) }
                .firstOrNull { parts -> parts.size > 1 }
                ?.firstOrNull()
        }?.removeSuffix("_src")?.takeIf { it.isNotBlank() }

        val safeFolder = folder?.replace(Regex("[^A-Za-z0-9_.-]"), "_")
        return when (kind) {
            XiaomiPluginKind.CHARGING -> "advance_${safeFolder ?: "UserCharging"}"
            XiaomiPluginKind.LOCKSCREEN_CLOCK -> "advance_${safeFolder ?: "UserLockscreenClock"}"
            XiaomiPluginKind.CALENDAR -> "clock_2x4_${safeFolder ?: "UserCalendar"}"
            XiaomiPluginKind.WEATHER -> "clock_2x4_${safeFolder ?: "UserWeather"}"
            XiaomiPluginKind.HOME_CLOCK -> "clock_2x4_${safeFolder ?: "UserClock"}"
        }
    }

    private fun appendPluginConfigNode(xml: String, kind: XiaomiPluginKind, nodeName: String): String {
        val section = when (kind) {
            XiaomiPluginKind.CHARGING,
            XiaomiPluginKind.LOCKSCREEN_CLOCK -> "lockscreen"
            XiaomiPluginKind.CALENDAR,
            XiaomiPluginKind.WEATHER,
            XiaomiPluginKind.HOME_CLOCK -> "desktopClock"
        }
        if (Regex("<$nodeName(?:\\s|/?>)", RegexOption.IGNORE_CASE).containsMatchIn(xml)) return xml
        val child = "    <$nodeName/>"
        val closing = Regex("</$section>", RegexOption.IGNORE_CASE)
        if (closing.containsMatchIn(xml)) {
            return closing.replaceFirst(xml, "$child\n  </$section>")
        }
        val selfClosing = Regex("<$section\\s*/>", RegexOption.IGNORE_CASE)
        if (selfClosing.containsMatchIn(xml)) {
            return selfClosing.replaceFirst(xml, "<$section>\n$child\n  </$section>")
        }
        val rootClosing = Regex("</PluginConfig>", RegexOption.IGNORE_CASE)
        return if (rootClosing.containsMatchIn(xml)) {
            rootClosing.replaceFirst(xml, "  <$section>\n$child\n  </$section>\n</PluginConfig>")
        } else {
            """<?xml version="1.0" encoding="utf-8"?>
<PluginConfig>
  <$section>
$child
  </$section>
</PluginConfig>
"""
        }
    }

    private fun rewritePluginArchive(
        outerName: String,
        original: ByteArray,
        request: ExportRequest,
    ): ByteArray = ByteArrayOutputStream().use { output ->
        ZipOutputStream(output).use { replacement ->
            ZipInputStream(ByteArrayInputStream(original)).use { archive ->
                var entry = archive.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val originalBytes = archive.readBytes()
                        val entryPath = entry.name.replace('\\', '/')
                        val fileKey = "${outerName}\u0000${entryPath}"
                        val colorPrefix = "${outerName}\u0000${entryPath}\u0003"
                        val colorOverrides = request.xiaomiPluginColorOverrides
                            .filterKeys { it.startsWith(colorPrefix) }
                            .mapKeys { (key, _) -> key.substringAfter(colorPrefix) }
                        val replacementUri = request.xiaomiPluginFileOverrides[fileKey]
                        val bytes = when {
                            replacementUri != null && isBitmapPath(entryPath) ->
                                ImageTransformer(contentResolver).replacementFor(
                                    replacementUri,
                                    originalBytes,
                                    entryPath,
                                )
                            colorOverrides.isNotEmpty() && entryPath.lowercase().endsWith(".xml") ->
                                ThemeXml.apply(
                                    xml = originalBytes.toString(Charsets.UTF_8),
                                    individualOverrides = colorOverrides,
                                    popupOverrides = emptyMap(),
                                ).toByteArray(Charsets.UTF_8)
                            else -> originalBytes
                        }
                        replacement.putNextEntry(ZipEntry(entry.name))
                        replacement.write(bytes)
                        replacement.closeEntry()
                    }
                    archive.closeEntry()
                    entry = archive.nextEntry
                }
            }
        }
        output.toByteArray()
    }

    private fun readUriBytes(uri: Uri): ByteArray =
        requireNotNull(contentResolver.openInputStream(uri)) { "Eklenti arşivi açılamadı: $uri" }.use { it.readBytes() }

    private fun isZipData(bytes: ByteArray): Boolean = bytes.size >= 4 &&
        bytes[0] == 0x50.toByte() && bytes[1] == 0x4b.toByte() &&
        ((bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()) ||
            (bytes[2] == 0x05.toByte() && bytes[3] == 0x06.toByte()) ||
            (bytes[2] == 0x07.toByte() && bytes[3] == 0x08.toByte()))

    private fun isBitmapPath(path: String): Boolean = path.lowercase().let {
        it.endsWith(".png") || it.endsWith(".jpg") || it.endsWith(".jpeg") || it.endsWith(".webp")
    }

    private fun isThemeValuesEntry(path: String): Boolean =
        path.equals("theme_values.xml", ignoreCase = true) ||
            path.endsWith("/theme_values.xml", ignoreCase = true) ||
            path.equals("theme.xml", ignoreCase = true) ||
            path.endsWith("/theme.xml", ignoreCase = true)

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

    private fun descriptionXml(request: ExportRequest): String {
        val title = request.metadata.title.ifBlank { "Yeni Xiaomi Teması" }
        val author = request.metadata.author.ifBlank { "Tema Yapıcı" }
        val version = request.metadata.version.ifBlank { "1.0" }
        val source = (repository as? MtzRepository)
            ?.readRawEntry("description.xml")
            ?.toString(Charsets.UTF_8)
            ?.takeIf {
                Regex("<(?:theme|MIUI-Theme)\\b", RegexOption.IGNORE_CASE).containsMatchIn(it)
            }
        if (source != null) {
            var xml = source
            xml = replaceDescriptionTag(xml, "version", version, cdata = true)
            xml = replaceDescriptionTag(xml, "author", author, cdata = true)
            xml = replaceDescriptionTag(xml, "designer", author, cdata = true)
            xml = replaceDescriptionTag(xml, "title", title, cdata = true)
            // Keep the source document's MIUI metadata layout intact.  In
            // particular, the working Theme Studio export uses a self-closing
            // <miuiAdapterVersion/> and has no <keywords> element.  Adding a
            // different adapter value made the MTZ look valid as a ZIP but
            // caused some Theme Manager builds to ignore it.
            return xml
        }

        // MIUI Theme Manager expects the lowercase <theme> schema and its
        // localized metadata collections. A short custom root is rejected on
        // several MIUI 12 builds even though it is valid XML.
        val cdataTitle = cdata(title)
        val cdataAuthor = cdata(author)
        val cdataVersion = cdata(version)
        return """<?xml version="1.0" encoding="UTF-8" standalone="no"?>
<theme>
<version>$cdataVersion</version>
<uiVersion>10</uiVersion>
<author>$cdataAuthor</author>
<designer>$cdataAuthor</designer>
<title>$cdataTitle</title>
<description><![CDATA[Created by HWT Tema Yapıcı]]></description>
<authors>
<author locale="en_US">$cdataAuthor</author>
<author locale="zh_CN">$cdataAuthor</author>
</authors>
<designers>
<designer locale="en_US">$cdataAuthor</designer>
<designer locale="zh_CN">$cdataAuthor</designer>
</designers>
<titles>
<title locale="en_US">$cdataTitle</title>
<title locale="zh_CN">$cdataTitle</title>
</titles>
<descriptions>
<description locale="en_US"><![CDATA[Created by HWT Tema Yapıcı]]></description>
<description locale="zh_CN"><![CDATA[Created by HWT Tema Yapıcı]]></description>
</descriptions>
<miuiAdapterVersion/>
</theme>
"""
    }

    private fun replaceDescriptionTag(xml: String, tag: String, value: String, cdata: Boolean): String {
        // Update both the root metadata and any locale-specific copies. Some
        // Xiaomi builds display the localized title/author, so leaving the
        // values from the source MTZ made a newly exported theme appear under
        // the old name (or be treated as a stale theme).
        val pattern = Regex(
            "<$tag(\\s+[^>]*)?>([\\s\\S]*?)</$tag>",
            RegexOption.IGNORE_CASE,
        )
        val body = if (cdata) cdata(value) else escapeXml(value)
        val matches = pattern.findAll(xml).toList()
        if (matches.isEmpty()) return xml
        var result = xml
        matches.asReversed().forEach { match ->
            val attributes = match.groups[1]?.value.orEmpty()
            result = result.replaceRange(match.range, "<$tag$attributes>$body</$tag>")
        }
        return result
    }

    private fun replaceOrInsertDescriptionTag(xml: String, tag: String, value: String): String {
        val element = Regex(
            "<$tag(?:\\s[^>]*)?>([\\s\\S]*?)</$tag>|<$tag\\s*/>",
            RegexOption.IGNORE_CASE,
        )
        val replacement = "<$tag>${escapeXml(value)}</$tag>"
        element.find(xml)?.let { match -> return xml.replaceRange(match.range, replacement) }
        val root = Regex("</(?:theme|MIUI-Theme)>", RegexOption.IGNORE_CASE)
        root.find(xml)?.let { match -> return xml.replaceRange(match.range, "$replacement\n${match.value}") }
        return xml
    }

    private fun cdata(value: String): String = "<![CDATA[${value.replace("]]>", "]]]]><![CDATA[>")}]]>"

    private fun escapeXml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
