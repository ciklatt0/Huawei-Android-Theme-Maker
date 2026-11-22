package com.hwt.temayapici.editor

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hwt.temayapici.model.AppThemeInfo
import com.hwt.temayapici.model.ExportRequest
import com.hwt.temayapici.model.IconFrameStyle
import com.hwt.temayapici.model.LauncherIconSlot
import com.hwt.temayapici.model.PopupColorGroup
import com.hwt.temayapici.model.PopupCorner
import com.hwt.temayapici.model.PopupDecoration
import com.hwt.temayapici.model.PopupImageTarget
import com.hwt.temayapici.model.TemplateComponent
import com.hwt.temayapici.model.ThemeBrand
import com.hwt.temayapici.model.ThemeMetadata
import com.hwt.temayapici.model.XiaomiPluginKind
import com.hwt.temayapici.model.XiaomiPluginTarget
import com.hwt.temayapici.util.isValidHexColor

class EditorState {
    var brand by mutableStateOf<ThemeBrand?>(null)
    var loading by mutableStateOf(false)
    var failure by mutableStateOf<String?>(null)
    var sourcePackageName by mutableStateOf<String?>(null)
    var sourceLoaded by mutableStateOf(false)
    var components by mutableStateOf<List<TemplateComponent>>(emptyList())
    var appThemes by mutableStateOf<List<AppThemeInfo>>(emptyList())
    var frameworkThemes by mutableStateOf<List<AppThemeInfo>>(emptyList())
    var popupTargets by mutableStateOf<List<PopupImageTarget>>(emptyList())
    var launcherSlots by mutableStateOf<List<LauncherIconSlot>>(emptyList())
    var xiaomiPlugins by mutableStateOf<List<XiaomiPluginTarget>>(emptyList())
    /** SystemUI drawable bitmap paths for Xiaomi per-tile icon editing. */
    var systemUiDrawables by mutableStateOf<List<String>>(emptyList())

    var title by mutableStateOf("Yeni Tema")
    // Yazar el ile girilmiyor; her temada otomatik olarak bu isim yazılır.
    var author by mutableStateOf("littleottomanciklat")
    var version by mutableStateOf("12.0.0")
    var homeWallpaper by mutableStateOf<Uri?>(null)
    var lockWallpaper by mutableStateOf<Uri?>(null)
    var regularFont by mutableStateOf<Uri?>(null)
    var boldFont by mutableStateOf<Uri?>(null)
    // Varsayılan "Yok": maske/arka plan/çerçeve eklenmez, seçilen PNG ham görsel olarak yazılır.
    var iconFrameStyle by mutableStateOf<IconFrameStyle?>(IconFrameStyle.NONE)
    var iconFrameImage by mutableStateOf<Uri?>(null)
    var iconFrameColor by mutableStateOf("#00000000")
    var iconFrameOutline by mutableStateOf(false)
    // Tüm ikonların opaklığı (%0-%100). Varsayılan 100 = değişiklik yok.
    var iconOpacity by mutableStateOf(100f)

    val appColorOverrides = mutableStateMapOf<String, String>()
    val appBackgroundOverrides = mutableStateMapOf<String, Uri>()
    val popupColorOverrides = mutableStateMapOf<PopupColorGroup, String>()
    val popupDecorations = mutableStateMapOf<String, PopupDecoration>()
    val popupCornerImages = mutableStateMapOf<PopupCorner, Uri>()
    val iconOverrides = mutableStateMapOf<String, Uri>()
    val xiaomiPluginArchiveOverrides = mutableStateMapOf<XiaomiPluginKind, Uri>()
    val xiaomiPluginFileOverrides = mutableStateMapOf<String, Uri>()
    val xiaomiPluginColorOverrides = mutableStateMapOf<String, String>()

    var exporting by mutableStateOf(false)
    var exportProgress by mutableStateOf(0 to 0)
    var exportResult by mutableStateOf<String?>(null)

    fun clearPackageEdits() {
        failure = null
        appColorOverrides.clear()
        appBackgroundOverrides.clear()
        popupColorOverrides.clear()
        popupDecorations.clear()
        popupCornerImages.clear()
        iconOverrides.clear()
        iconFrameStyle = IconFrameStyle.NONE
        iconFrameImage = null
        iconFrameColor = "#00000000"
        iconFrameOutline = false
        iconOpacity = 100f
        xiaomiPluginArchiveOverrides.clear()
        xiaomiPluginFileOverrides.clear()
        xiaomiPluginColorOverrides.clear()
        exportResult = null
    }
}

data class LoadedTemplate(
    val brand: ThemeBrand,
    val components: List<TemplateComponent>,
    val appThemes: List<AppThemeInfo>,
    val frameworkThemes: List<AppThemeInfo>,
    val popupTargets: List<PopupImageTarget>,
    val launcherSlots: List<LauncherIconSlot>,
    val xiaomiPlugins: List<XiaomiPluginTarget>,
    val systemUiDrawables: List<String> = emptyList(),
)

data class AppBackgroundSelection(
    val component: String,
    val resourcePath: String,
    /** One picked photo can be written to every background resource of an app. */
    val resourcePaths: List<String> = listOf(resourcePath),
)

data class PopupElementCornerSelection(
    val decorationKey: String,
    val corner: PopupCorner,
)

fun EditorState.asExportRequest() = ExportRequest(
    metadata = ThemeMetadata(title, author, version),
    appColorOverrides = appColorOverrides.toMap(),
    appBackgroundOverrides = appBackgroundOverrides.toMap(),
    popupColorOverrides = popupColorOverrides.toMap(),
    popupDecorations = popupDecorations.toMap(),
    popupCornerImages = popupCornerImages.toMap(),
    iconOverrides = iconOverrides.toMap(),
    iconFrameStyle = iconFrameStyle,
    iconFrameImage = iconFrameImage,
    iconFrameColor = iconFrameColor,
    iconFrameOutline = iconFrameOutline,
    iconOpacity = iconOpacity,
    regularFont = regularFont,
    boldFont = boldFont,
    homeWallpaper = homeWallpaper,
    lockWallpaper = lockWallpaper,
    xiaomiPluginArchiveOverrides = xiaomiPluginArchiveOverrides.toMap(),
    xiaomiPluginFileOverrides = xiaomiPluginFileOverrides.toMap(),
    xiaomiPluginColorOverrides = xiaomiPluginColorOverrides.toMap(),
    iconPackageNames = buildSet {
        launcherSlots.forEach { slot ->
            add(slot.packageName)
            add(slot.entryName)
        }
    },
)

fun isRequestValid(state: EditorState): Boolean =
    invalidColorEntries(state).isEmpty()

/** Returns human-readable descriptions of invalid hex fields for export errors. */
fun invalidColorEntries(state: EditorState, maxShown: Int = 5): List<String> = buildList {
    state.appColorOverrides.forEach { (key, value) ->
        if (!isValidHexColor(value)) add("Uygulama rengi [$key] = \"$value\"")
    }
    state.popupColorOverrides.forEach { (group, value) ->
        if (!isValidHexColor(value)) add("Pop-up ${group.title} = \"$value\"")
    }
    state.popupDecorations.forEach { (key, decoration) ->
        val color = decoration.backgroundColor
        if (color != null && !isValidHexColor(color)) add("Kutucuk [$key] = \"$color\"")
    }
    val checksFrameColor = state.iconFrameOutline &&
        state.iconFrameStyle != null &&
        state.iconFrameStyle != IconFrameStyle.NONE
    if (checksFrameColor && !isValidHexColor(state.iconFrameColor)) {
        add("İkon çerçeve rengi = \"${state.iconFrameColor}\"")
    }
}.take(maxShown)
