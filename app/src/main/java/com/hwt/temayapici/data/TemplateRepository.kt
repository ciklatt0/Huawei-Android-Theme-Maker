package com.hwt.temayapici.data

import android.graphics.BitmapFactory
import android.content.res.AssetManager
import com.hwt.temayapici.model.AppThemeInfo
import com.hwt.temayapici.model.PopupImageTarget
import com.hwt.temayapici.model.TemplateComponent
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Reads the HWT that is being edited.
 *
 * The asset constructor is kept only for the instrumentation catalogue tests and for
 * backwards compatibility. The application itself uses [fromHwt], which receives a
 * private working copy of the HWT selected on the device. This prevents the APK from
 * silently editing a bundled theme template.
 */
class TemplateRepository private constructor(
    private val assets: AssetManager?,
    private val sourceHwt: File?,
    private val sourceComponents: Map<String, File>,
    private val sourceComponentCatalog: List<TemplateComponent>?,
) : ThemeRepository {
    override val brand: com.hwt.temayapici.model.ThemeBrand = com.hwt.temayapici.model.ThemeBrand.HUAWEI

    /** True when this repository was created from the user's device HWT copy. */
    override val isDeviceSource: Boolean
        get() = sourceHwt != null

    constructor(assets: AssetManager) : this(
        assets = assets,
        sourceHwt = null,
        sourceComponents = emptyMap(),
        sourceComponentCatalog = null,
    )

    /** Builds a repository from an HWT copied to the app's temporary working directory. */
    companion object {
        private const val COMPONENT_LIST = "template/components.tsv"
        private const val DEFAULT_BASE_THEME = "template/default-base.hwt"
        private const val SYSTEM_UI_COMPONENT = "com.android.systemui"
        private const val FRAMEWORK_RES = "framework-res"
        private const val FRAMEWORK_RES_HWEXT = "framework-res-hwext"

        fun fromHwt(source: File, componentDirectory: File): TemplateRepository {
            require(source.isFile) { "HWT kaynak dosyası bulunamadı: ${source.absolutePath}" }
            componentDirectory.deleteRecursively()
            require(componentDirectory.mkdirs() || componentDirectory.isDirectory) {
                "HWT çalışma klasörü oluşturulamadı."
            }

            val files = linkedMapOf<String, File>()
            val components = mutableListOf<TemplateComponent>()
            val seenComponentNames = mutableSetOf<String>()
            FileInputStream(source).use { input ->
                ZipInputStream(input).use { archive ->
                    var entry = archive.nextEntry
                    var ordinal = 0
                    while (entry != null) {
                        if (!entry.isDirectory && isPackageEntry(entry.name)) {
                            val bytes = archive.readBytes()
                            if (isZipData(bytes)) {
                                val componentName = normalizeHwtEntryName(entry.name)
                                val dedupeKey = componentName.lowercase()
                                // Bazı HWT'ler aynı paketi iki kez veya yanına
                                // yedek .hwt dosyası koyar. İlk geçerli girdi kazanır.
                                if (dedupeKey !in seenComponentNames) {
                                    seenComponentNames += dedupeKey
                                    val componentFile = componentDirectory.resolve("component-$ordinal.bin")
                                    componentFile.outputStream().use { it.write(bytes) }
                                    files[componentName] = componentFile
                                    components += TemplateComponent(
                                        assetFileName = componentFile.name,
                                        hwtEntryName = componentName,
                                        isFramework = componentName.equals(FRAMEWORK_RES, ignoreCase = true) ||
                                            componentName.equals(FRAMEWORK_RES_HWEXT, ignoreCase = true),
                                    )
                                    ordinal++
                                }
                            }
                        }
                        archive.closeEntry()
                        entry = archive.nextEntry
                    }
                }
            }
            require(components.isNotEmpty()) {
                "Seçilen dosyada düzenlenebilir HWT paketleri bulunamadı."
            }
            return TemplateRepository(
                assets = null,
                sourceHwt = source,
                sourceComponents = files,
                sourceComponentCatalog = components,
            )
        }

        internal fun isPackageEntry(name: String): Boolean {
            val normalized = name.trim().replace('\\', '/')
            if (normalized.isBlank() || normalized == "description.xml" ||
                normalized.equals("icons", ignoreCase = true) ||
                normalized.equals("icons.zip", ignoreCase = true) ||
                normalized.startsWith("preview/", ignoreCase = true) ||
                normalized.startsWith("wallpaper/", ignoreCase = true) ||
                normalized.startsWith("unlock/", ignoreCase = true) ||
                normalized.startsWith("fonts/", ignoreCase = true)
            ) return false
            // Gerçek paketler HWT kökündedir. Alt klasördeki/yedek arşivler
            // (Spring.hwt içindeki “Yeni klasör (4).hwt” gibi) bileşen sanılmamalı.
            if (normalized.contains('/') || normalized.startsWith(".")) return false
            if (normalized.endsWith(".hwt", ignoreCase = true) ||
                normalized.endsWith(".mtz", ignoreCase = true) ||
                normalized.endsWith(".partial", ignoreCase = true)
            ) return false
            // HWT component entries are ZIP data even when their outer name has no extension.
            return true
        }

        private fun isZipData(bytes: ByteArray): Boolean = bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() && bytes[1] == 0x4b.toByte() &&
            ((bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()) ||
                (bytes[2] == 0x05.toByte() && bytes[3] == 0x06.toByte()) ||
                (bytes[2] == 0x07.toByte() && bytes[3] == 0x08.toByte()))

        fun normalizeHwtEntryName(name: String): String =
            name.replace(Regex("(?i)\\.zip$"), "")
    }

    override fun loadComponents(): List<TemplateComponent> = sourceComponentCatalog ?: requireNotNull(assets) {
        "Tema kaynağı seçilmedi."
    }.open(COMPONENT_LIST).bufferedReader(Charsets.UTF_8).useLines { lines ->
        lines.filter(String::isNotBlank).map { line ->
            val columns = line.split('\t')
            require(columns.size == 3) { "Invalid template component row: $line" }
            TemplateComponent(
                assetFileName = columns[0],
                hwtEntryName = columns[1],
                isFramework = columns[2] == "framework",
            )
        }.toList()
    }

    /** Scans both application and framework component archives for editable theme data. */
    override fun scanThemes(components: List<TemplateComponent>): List<AppThemeInfo> = components
        .asSequence()
        .mapNotNull { component ->
            val themeXmlEntries = openComponent(component).use(::findThemeXmlEntries)
            val backgroundResources = openComponent(component).use { input ->
                findEditableImageResources(component, input)
            }
            if (themeXmlEntries.isEmpty() && backgroundResources.isEmpty()) return@mapNotNull null
            AppThemeInfo(
                component = component,
                colors = themeXmlEntries.flatMap { (path, xml) -> ThemeXml.colors(xml, path) },
                backgroundResources = backgroundResources,
            )
        }
        .filter { it.colors.isNotEmpty() || it.backgroundResources.isNotEmpty() }
        .sortedBy { it.component.hwtEntryName.lowercase() }
        .toList()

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
    }.sortedWith(compareBy<PopupImageTarget> { it.componentEntryName }.thenBy { it.resourcePath })

    /**
     * Reference components stay out of a newly exported HWT unless a global popup edit
     * actually has a matching XML color or drawable in this particular component.
     */
    override fun hasMatchingPopupResource(
        component: TemplateComponent,
        checkColors: Boolean,
        checkBitmaps: Boolean,
    ): Boolean = openComponent(component).use { input ->
        ZipInputStream(input).use { archive ->
            var entry = archive.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    if (checkBitmaps && PopupClassifier.isPopupBitmap(entry.name)) return true
                    if (checkColors && entry.name.endsWith("theme.xml", ignoreCase = true)) {
                        val xml = archive.readBytes().toString(Charsets.UTF_8)
                        if (ThemeXml.colors(xml).any { PopupClassifier.classify(it.name) != null }) return true
                    }
                }
                archive.closeEntry()
                entry = archive.nextEntry
            }
            false
        }
    }

    override fun openComponent(component: TemplateComponent): InputStream = sourceComponents[component.hwtEntryName]
        ?.let(::FileInputStream)
        ?: requireNotNull(assets) { "Tema kaynağı seçilmedi." }
            .open("template/components/${component.assetFileName}")

    /** Opens the selected HWT working copy; the asset path remains only for legacy tests. */
    override fun openBaseTheme(): InputStream = sourceHwt?.let(::FileInputStream)
        ?: requireNotNull(assets) { "Tema kaynağı seçilmedi." }.open(DEFAULT_BASE_THEME)

    /** @deprecated use [openBaseTheme]. */
    @Deprecated("The editor now works from a selected device HWT")
    fun openDefaultBaseTheme(): InputStream = openBaseTheme()

    private fun findThemeXmlEntries(input: java.io.InputStream): List<Pair<String, String>> =
        ZipInputStream(input).use { archive ->
            buildList {
            var entry = archive.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && (entry.name == "theme.xml" || entry.name.endsWith("/theme.xml", true))) {
                    add(entry.name to archive.readBytes().toString(Charsets.UTF_8))
                }
                archive.closeEntry()
                entry = archive.nextEntry
            }
            }.sortedBy { it.first }
        }

    private fun findEditableImageResources(component: TemplateComponent, input: java.io.InputStream): List<String> =
        ZipInputStream(input).use { archive ->
            buildList {
                var entry = archive.nextEntry
                while (entry != null) {
                    val isSystemUi = component.hwtEntryName == SYSTEM_UI_COMPONENT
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

}
