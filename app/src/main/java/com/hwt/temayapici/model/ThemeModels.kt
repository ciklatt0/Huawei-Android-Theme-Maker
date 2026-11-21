package com.hwt.temayapici.model

import android.net.Uri

data class TemplateComponent(
    val assetFileName: String,
    val hwtEntryName: String,
    val isFramework: Boolean,
)

data class ThemeColor(
    val name: String,
    val value: String,
    /** Component archive path, including nested SystemUI framework theme XML files. */
    val xmlPath: String = "theme.xml",
)

data class AppThemeInfo(
    val component: TemplateComponent,
    val colors: List<ThemeColor>,
    val backgroundResources: List<String> = emptyList(),
    /** Gerçek cihazda yüklüyse PackageManager'dan alınan görünen uygulama adı. */
    val displayName: String? = null,
)

data class PopupImageTarget(
    val componentEntryName: String,
    val resourcePath: String,
)

enum class PopupCorner(val title: String) {
    TOP_START("Sol üst"),
    TOP_END("Sağ üst"),
    BOTTOM_START("Sol alt"),
    BOTTOM_END("Sağ alt"),
}

data class PopupDecoration(
    /** null = arka plan rengi ayarlanmadı; orijinal drawable korunur. */
    val backgroundColor: String? = null,
    val cornerImages: Map<PopupCorner, Uri> = emptyMap(),
)

data class LauncherIconSlot(
    val entryName: String,
    val label: String,
    val packageName: String,
)

/** Huawei's launcher applies these masks to every icon in the nested icons archive. */
enum class IconFrameStyle(val title: String) {
    NONE("Yok"),
    SQUARE("Kare"),
    ROUNDED("Yuvarlatılmış"),
    CIRCLE("Daire"),
    SQUIRCLE("Squircle"),
    CUSTOM("Özel PNG"),
}

data class ThemeMetadata(
    val title: String,
    val author: String,
    val version: String,
)

data class ExportRequest(
    val metadata: ThemeMetadata,
    val appColorOverrides: Map<String, String>,
    val appBackgroundOverrides: Map<String, Uri>,
    val popupColorOverrides: Map<PopupColorGroup, String>,
    val popupDecorations: Map<String, PopupDecoration>,
    val popupCornerImages: Map<PopupCorner, Uri>,
    val iconOverrides: Map<String, Uri>,
    /** null keeps the source mask; NONE neutralizes it; other values apply a shape. */
    val iconFrameStyle: IconFrameStyle? = null,
    val iconFrameImage: Uri? = null,
    val iconFrameColor: String = "#00000000",
    /** Draws a thin outline over the shape. Shape and mask stay active when false. */
    val iconFrameOutline: Boolean = false,
    /** Tüm ikonların opaklığı (%0-%100). Varsayılan 100. */
    val iconOpacity: Float = 100f,
    val regularFont: Uri?,
    val boldFont: Uri?,
    val homeWallpaper: Uri?,
    val lockWallpaper: Uri?,
    /** Complete user-owned Xiaomi plug-in archives, keyed by their family. */
    val xiaomiPluginArchiveOverrides: Map<XiaomiPluginKind, Uri> = emptyMap(),
    /** Individual files inside nested Xiaomi plug-in archives. */
    val xiaomiPluginFileOverrides: Map<String, Uri> = emptyMap(),
    /** Individual XML color overrides: outer\u0000innerPath\u0003colorName. */
    val xiaomiPluginColorOverrides: Map<String, String> = emptyMap(),
    /** Installed launcher packages/activities; keeps exported icon archives small. */
    val iconPackageNames: Set<String> = emptySet(),
)

enum class PopupColorGroup(val title: String) {
    SURFACE("Arka plan / yüzey"),
    TEXT("Metin"),
    ACCENT("Vurgu"),
    PRESSED_DIM("Basılı / karartma"),
}
