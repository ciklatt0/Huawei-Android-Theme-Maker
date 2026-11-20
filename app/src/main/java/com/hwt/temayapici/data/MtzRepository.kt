package com.hwt.temayapici.data

import android.graphics.BitmapFactory
import com.hwt.temayapici.model.AppThemeInfo
import com.hwt.temayapici.model.PopupImageTarget
import com.hwt.temayapici.model.TemplateComponent
import com.hwt.temayapici.model.ThemeBrand
import com.hwt.temayapici.model.ThemeColor
import com.hwt.temayapici.model.XiaomiPluginKind
import com.hwt.temayapici.model.XiaomiPluginResource
import com.hwt.temayapici.model.XiaomiPluginTarget
import java.io.File
import java.io.ByteArrayInputStream
import java.io.FileInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Reader for MIUI/HyperOS MTZ files.
 *
 * An MTZ is an outer ZIP whose extensionless component entries are ZIP archives
 * themselves. MIUI stores editable colors in theme_values.xml and resource aliases
 * in theme_fallback.xml; both are kept as ordinary component entries when exporting.
 */
class MtzRepository private constructor(
    private val sourceMtz: File,
    private val sourceComponents: Map<String, File>,
    private val sourceComponentCatalog: List<TemplateComponent>,
    private val sourcePluginCatalog: List<XiaomiPluginTarget>,
) : ThemeRepository {
    override val brand: ThemeBrand = ThemeBrand.XIAOMI
    override val isDeviceSource: Boolean = true

    companion object {
        private const val SYSTEM_UI_COMPONENT = "com.android.systemui"
        private const val FRAMEWORK_RES = "framework-res"

        fun fromMtz(source: File, componentDirectory: File): MtzRepository {
            require(source.isFile) { "MTZ kaynak dosyası bulunamadı: ${source.absolutePath}" }
            componentDirectory.deleteRecursively()
            require(componentDirectory.mkdirs() || componentDirectory.isDirectory) {
                "MTZ çalışma klasörü oluşturulamadı."
            }

            val files = linkedMapOf<String, File>()
            val components = mutableListOf<TemplateComponent>()
            FileInputStream(source).use { input ->
                ZipInputStream(input).use { archive ->
                    var entry = archive.nextEntry
                    var ordinal = 0
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val bytes = archive.readBytes()
                            val componentName = normalizeMtzEntryName(entry.name)
                            if (isZipData(bytes)) {
                                val componentFile = componentDirectory.resolve("component-$ordinal.bin")
                                componentFile.outputStream().use { it.write(bytes) }
                                files[componentName] = componentFile
                                if (isEditableComponent(componentName)) {
                                    components += TemplateComponent(
                                        assetFileName = componentFile.name,
                                        hwtEntryName = componentName,
                                        isFramework = isFrameworkComponent(componentName),
                                    )
                                }
                                ordinal++
                            }
                        }
                        archive.closeEntry()
                        entry = archive.nextEntry
                    }
                }
            }
            require(components.isNotEmpty()) {
                "Seçilen MTZ dosyasında düzenlenebilir Xiaomi paketleri bulunamadı."
            }
            return MtzRepository(
                sourceMtz = source,
                sourceComponents = files,
                sourceComponentCatalog = components.distinctBy { it.hwtEntryName },
                sourcePluginCatalog = scanPluginCatalog(source, files),
            )
        }

        private fun isEditableComponent(name: String): Boolean =
            name.startsWith("com.", ignoreCase = true) ||
                name.equals(FRAMEWORK_RES, ignoreCase = true) ||
                name.equals("framework", ignoreCase = true) ||
                name.equals("miui", ignoreCase = true) ||
                name.equals("android", ignoreCase = true)

        private fun isFrameworkComponent(name: String): Boolean =
            name.equals(FRAMEWORK_RES, ignoreCase = true) ||
                name.equals("framework", ignoreCase = true) ||
                name.equals("miui", ignoreCase = true) ||
                name.equals("android", ignoreCase = true)

        private fun isZipData(bytes: ByteArray): Boolean = bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() && bytes[1] == 0x4b.toByte() &&
            ((bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()) ||
                (bytes[2] == 0x05.toByte() && bytes[3] == 0x06.toByte()) ||
                (bytes[2] == 0x07.toByte() && bytes[3] == 0x08.toByte()))

        fun normalizeMtzEntryName(name: String): String =
            name.trim().replace('\\', '/').replace(Regex("(?i)\\.zip$"), "")

        private fun scanPluginCatalog(
            source: File,
            componentFiles: Map<String, File>,
        ): List<XiaomiPluginTarget> {
            val config = readRawOuterEntry(source, "plugin_config.xml")
                ?.toString(Charsets.UTF_8)
                .orEmpty()
            val discovered = mutableListOf<XiaomiPluginTarget>()
            listOf("lockscreen", "desktopClock").forEach { section ->
                val block = Regex(
                    "<$section\\b[^>]*>([\\s\\S]*?)</$section>",
                    RegexOption.IGNORE_CASE,
                ).find(config)?.groupValues?.getOrNull(1).orEmpty()
                Regex("<([A-Za-z0-9_.-]+)\\s*/?>")
                    .findAll(block)
                    .map { it.groupValues[1] }
                    .filterNot { it.equals(section, ignoreCase = true) }
                    .forEach { pluginId ->
                        pluginKinds(section, pluginId).forEach { kind ->
                            val outer = kind.defaultOuterEntryName
                            val archive = componentFiles.entries
                                .firstOrNull { (name, _) -> name.equals(outer, ignoreCase = true) }
                                ?.value
                            val prefix = archive?.let { resourcePrefixFor(it, pluginId, section) }
                            discovered += XiaomiPluginTarget(
                                kind = kind,
                                pluginId = pluginId,
                                outerEntryName = outer,
                                resourcePrefix = prefix,
                                resources = if (archive != null && prefix != null) {
                                    scanPluginResources(outer, pluginId, archive, prefix)
                                } else {
                                    emptyList()
                                },
                            )
                        }
                    }
            }
            // These top-level markers are present in common MIUI themes even
            // when the concrete clock archive has no named entry for them.
            listOf(
                "iconCalendar" to XiaomiPluginKind.CALENDAR,
                "iconWeather" to XiaomiPluginKind.WEATHER,
                "iconClock" to XiaomiPluginKind.HOME_CLOCK,
            ).forEach { (marker, kind) ->
                if (Regex("<$marker\\s*/?>", RegexOption.IGNORE_CASE).containsMatchIn(config) &&
                    discovered.none { it.kind == kind }) {
                    discovered += XiaomiPluginTarget(
                        kind = kind,
                        pluginId = marker,
                        outerEntryName = kind.defaultOuterEntryName,
                        resourcePrefix = null,
                    )
                }
            }
            if (discovered.isEmpty()) {
                // A few vendor MTZs omit plugin_config.xml. Keep useful editor
                // targets when their conventional nested archives are present.
                if (componentFiles.keys.any { it.equals("lockscreen", ignoreCase = true) }) {
                    discovered += XiaomiPluginTarget(
                        kind = XiaomiPluginKind.CHARGING,
                        pluginId = "lockscreen",
                        outerEntryName = "lockscreen",
                        resourcePrefix = null,
                    )
                }
                if (componentFiles.keys.any { it.equals("clock_2x4", ignoreCase = true) }) {
                    discovered += XiaomiPluginTarget(
                        kind = XiaomiPluginKind.HOME_CLOCK,
                        pluginId = "clock_2x4",
                        outerEntryName = "clock_2x4",
                        resourcePrefix = null,
                    )
                }
            }
            return discovered
                .distinctBy { "${it.kind.name}\\u0000${it.pluginId}\\u0000${it.outerEntryName}" }
                .sortedWith(compareBy<XiaomiPluginTarget> { it.kind.ordinal }.thenBy { it.pluginId.lowercase() })
        }

        private fun pluginKinds(section: String, pluginId: String): List<XiaomiPluginKind> {
            val id = pluginId.lowercase()
            return if (section.equals("desktopClock", ignoreCase = true)) {
                buildList {
                    if ("weather" in id) add(XiaomiPluginKind.WEATHER)
                    if ("calendar" in id || "date" in id) add(XiaomiPluginKind.CALENDAR)
                    if ("clock" in id || "time" in id || isEmpty()) add(XiaomiPluginKind.HOME_CLOCK)
                }
            } else {
                buildList {
                    if (listOf("charg", "battery", "power").any(id::contains)) add(XiaomiPluginKind.CHARGING)
                    if (listOf("clock", "time", "date").any(id::contains)) add(XiaomiPluginKind.LOCKSCREEN_CLOCK)
                }
            }
        }

        private fun readRawOuterEntry(source: File, wantedName: String): ByteArray? =
            FileInputStream(source).use { input ->
                ZipInputStream(input).use { archive ->
                    var entry = archive.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && normalizeMtzEntryName(entry.name).equals(wantedName, ignoreCase = true)) {
                            return@use archive.readBytes()
                        }
                        archive.closeEntry()
                        entry = archive.nextEntry
                    }
                    null
                }
            }

        private fun resourcePrefixFor(
            archiveFile: File,
            pluginId: String,
            section: String,
        ): String? {
            val entries = FileInputStream(archiveFile).use { input ->
                ZipInputStream(input).use { archive ->
                    buildList {
                        var entry = archive.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory) add(entry.name.replace('\\', '/'))
                            archive.closeEntry()
                            entry = archive.nextEntry
                        }
                    }
                }
            }
            // Most vendor resources use *_src folders, while a few clock
            // variants (ClockCircleClock/ClockCircleTime) omit that suffix.
            // Build all directory prefixes so both layouts can be edited.
            val prefixes = entries
                .flatMap { path ->
                    val segments = path.split('/').filter(String::isNotBlank)
                    (1 until segments.size).map { count ->
                        segments.take(count).joinToString("/", postfix = "/")
                    }
                }
                .distinct()
            if (prefixes.isEmpty()) return null
            val idPart = pluginId.substringAfterLast('_')
                .lowercase()
                .removePrefix("xf")
            val sectionPart = section.lowercase()
            return prefixes.maxByOrNull { prefix ->
                val folder = prefix.trimEnd('/').substringAfterLast('/').removeSuffix("_src").lowercase()
                var score = 0
                if (idPart.isNotBlank() && (folder.contains(idPart) || idPart.contains(folder))) score += 8
                if (sectionPart == "lockscreen" && folder.contains("charg")) score += 2
                if (sectionPart == "desktopclock" && (folder.contains("clock") || folder.contains("weather"))) score += 2
                score
            }?.takeIf { prefix ->
                val folder = prefix.trimEnd('/').substringAfterLast('/').lowercase()
                idPart.isBlank() || folder.contains(idPart) || idPart.contains(folder) || prefixes.size == 1
            }
        }

        private fun scanPluginResources(
            outerEntryName: String,
            pluginId: String,
            archiveFile: File,
            prefix: String,
        ): List<XiaomiPluginResource> = FileInputStream(archiveFile).use { input ->
            ZipInputStream(input).use { archive ->
                buildList {
                    var entry = archive.nextEntry
                    while (entry != null && size < 500) {
                        if (!entry.isDirectory && entry.name.replace('\\', '/').startsWith(prefix)) {
                            val path = entry.name.replace('\\', '/')
                            val lower = path.lowercase()
                            val isImage = lower.endsWith(".png") || lower.endsWith(".jpg") ||
                                lower.endsWith(".jpeg") || lower.endsWith(".webp")
                            val bytes = if (isImage) null else archive.readBytes()
                            val colors = bytes
                                ?.takeIf { lower.endsWith(".xml") }
                                ?.toString(Charsets.UTF_8)
                                ?.let { ThemeXml.colors(it, path) }
                                ?: emptyList<ThemeColor>()
                            add(
                                XiaomiPluginResource(
                                    outerEntryName = outerEntryName,
                                    pluginId = pluginId,
                                    path = path,
                                    isImage = isImage,
                                    colors = colors,
                                ),
                            )
                        }
                        archive.closeEntry()
                        entry = archive.nextEntry
                    }
                }.sortedBy { it.path }
            }
        }
    }

    override fun loadComponents(): List<TemplateComponent> = sourceComponentCatalog

    override fun scanThemes(components: List<TemplateComponent>): List<AppThemeInfo> = components
        .asSequence()
        .mapNotNull { component ->
            val valueEntries = openComponent(component).use(::findThemeValueEntries)
            val backgroundResources = openComponent(component).use { input ->
                findEditableImageResources(component, input)
            }
            if (valueEntries.isEmpty() && backgroundResources.isEmpty()) return@mapNotNull null
            AppThemeInfo(
                component = component,
                colors = valueEntries.flatMap { (path, xml) -> ThemeXml.colors(xml, path) },
                backgroundResources = backgroundResources,
            )
        }
        .filter { it.colors.isNotEmpty() || it.backgroundResources.isNotEmpty() }
        .sortedBy { it.component.hwtEntryName.lowercase() }
        .toList()

    override fun scanPopupImageTargets(components: List<TemplateComponent>): List<PopupImageTarget> = buildList {
        components.forEach { component ->
            openComponent(component).use { input ->
                ZipInputStream(input).use { archive ->
                    var entry = archive.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && PopupClassifier.isPopupBitmap(entry.name)) {
                            add(PopupImageTarget(component.hwtEntryName, entry.name))
                        }
                        archive.closeEntry()
                        entry = archive.nextEntry
                    }
                }
            }
        }
    }.distinct().sortedWith(compareBy<PopupImageTarget> { it.componentEntryName }.thenBy { it.resourcePath })

    override fun hasMatchingPopupResource(
        component: TemplateComponent,
        checkColors: Boolean,
        checkBitmaps: Boolean,
    ): Boolean = openComponent(component).use { input ->
        ZipInputStream(input).use { archive ->
            var entry = archive.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    if (checkBitmaps && PopupClassifier.isPopupBitmap(entry.name)) return@use true
                    if (checkColors && isThemeValuesEntry(entry.name)) {
                        val xml = archive.readBytes().toString(Charsets.UTF_8)
                        if (ThemeXml.colors(xml, entry.name).any { PopupClassifier.classify(it.name) != null }) {
                            return@use true
                        }
                    }
                }
                archive.closeEntry()
                entry = archive.nextEntry
            }
            false
        }
    }

    override fun openComponent(component: TemplateComponent): InputStream =
        sourceComponents[component.hwtEntryName]?.let(::FileInputStream)
            ?: error("MTZ paketi bulunamadı: ${component.hwtEntryName}")

    override fun scanDrawableBitmaps(component: TemplateComponent): List<String> =
        openComponent(component).use { input ->
            ZipInputStream(input).use { archive ->
                buildList {
                    var entry = archive.nextEntry
                    while (entry != null && size < 2000) {
                        if (!entry.isDirectory &&
                            PopupClassifier.isThemeDrawableBitmap(entry.name) &&
                            !PopupClassifier.isPopupBitmap(entry.name)
                        ) {
                            add(entry.name)
                        }
                        archive.closeEntry()
                        entry = archive.nextEntry
                    }
                }.distinct().sorted()
            }
        }

    override fun openBaseTheme(): InputStream = FileInputStream(sourceMtz)

    /** Returns the original nested archive bytes for Xiaomi plug-in editing. */
    fun readOuterEntry(entryName: String): ByteArray? =
        sourceComponents.entries
            .firstOrNull { (name, _) -> name.equals(normalizeMtzEntryName(entryName), ignoreCase = true) }
            ?.value
            ?.readBytes()

    /** Returns a non-archive MTZ entry such as plugin_config.xml, when present. */
    fun readRawEntry(entryName: String): ByteArray? = readRawOuterEntry(sourceMtz, entryName)

    override fun scanXiaomiPlugins(): List<XiaomiPluginTarget> = sourcePluginCatalog

    private fun findThemeValueEntries(input: InputStream): List<Pair<String, String>> =
        ZipInputStream(input).use { archive ->
            buildList {
                var entry = archive.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && isThemeValuesEntry(entry.name)) {
                        add(entry.name to archive.readBytes().toString(Charsets.UTF_8))
                    }
                    archive.closeEntry()
                    entry = archive.nextEntry
                }
            }.sortedBy { it.first }
        }

    private fun findEditableImageResources(component: TemplateComponent, input: InputStream): List<String> =
        ZipInputStream(input).use { archive ->
            buildList {
                var entry = archive.nextEntry
                while (entry != null) {
                    val isSystemUi = component.hwtEntryName.equals(SYSTEM_UI_COMPONENT, ignoreCase = true)
                    val isEditable = if (isSystemUi) {
                        PopupClassifier.isThemeDrawableBitmap(entry.name) && !PopupClassifier.isPopupBitmap(entry.name)
                    } else {
                        AppBackgroundClassifier.isBackgroundBitmap(entry.name)
                    }
                    if (!entry.isDirectory && isEditable) {
                        val bytes = archive.readBytes()
                        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                        if (AppBackgroundClassifier.isUsablePhotoTarget(options.outWidth, options.outHeight)) {
                            add(entry.name)
                        }
                    }
                    archive.closeEntry()
                    entry = archive.nextEntry
                }
            }.distinct().sorted()
        }

    private fun isThemeValuesEntry(path: String): Boolean =
        path.equals("theme_values.xml", ignoreCase = true) ||
            path.endsWith("/theme_values.xml", ignoreCase = true) ||
            path.equals("theme.xml", ignoreCase = true) ||
            path.endsWith("/theme.xml", ignoreCase = true)
}
