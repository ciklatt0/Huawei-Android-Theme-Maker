package com.hwt.temayapici.editor

import com.hwt.temayapici.model.AppThemeInfo
import com.hwt.temayapici.model.PopupImageTarget
import com.hwt.temayapici.model.ThemeColor
import com.hwt.temayapici.model.ThemeBrand
import com.hwt.temayapici.util.SYSTEM_UI_COMPONENT

data class ControlCenterColorSpec(
    val title: String,
    val description: String,
    val colorNames: Set<String>,
)

data class ControlCenterHitTarget(
    val title: String,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val colorSpecs: List<ControlCenterColorSpec>,
    val imageResourcePaths: List<String> = emptyList(),
)

val CONTROL_CENTER_COLORS = listOf(
    ControlCenterColorSpec(
        title = "Panel arka planı",
        description = "Kontrol panelinin ana yüzeyi ve bulanık arka planı.",
        colorNames = setOf(
            "qs_customize_background_color1",
            "notification_background_color_without_alpha",
            "wallpaper_blur_default_mask",
            "window_blur_twice_view_mask",
            "emui_color_bg",
            "emui_color_subbg",
            "control_center_card_bg_cover",
            "media_center_card_bg",
        ),
    ),
    ControlCenterColorSpec(
        title = "Cam / karartma",
        description = "Panel üzerindeki yarı saydam katman. Alfa değerini paletten değiştirebilirsiniz.",
        colorNames = setOf(
            "notification_material_background_dimmed_color",
            "notification_material_background_color",
            "emui_dialog_bg",
            "emui_dialog_bg_blur",
            "emui_card_panel_bg",
            "emui_card_bg",
            "volume_background_color",
            "volume_background_lower_color",
            "volume_progress_back_color",
        ),
    ),
    ControlCenterColorSpec(
        title = "Etkin düğme ve kaydırıcı",
        description = "Açık kısayollar, parlaklık çizgisi, ses denetimi ve vurgu rengi.",
        colorNames = setOf(
            "hw_settings_content_normal",
            "volume_line_color",
            "volume_slider_inactive",
            "systemui_expand_traffic_text_color",
            "ripple_drawable_dark_color",
            "volume_image_color",
            "volume_unfocus",
            "emui_primary",
            "emui_secondary",
            "emui_selector_color_primary",
            "emui_selector_color_secondary",
            "notification_button_pressed_bg_color",
            "color_primary",
            "color_secondary",
            "emui_accent",
            "emui_functional_blue",
            "emui_switch_bg_on",
            "emui_progress",
            "edit_line_color",
            "emui_text_primary",
            "emui_color_fg",
            "emui_color_fg_inverse",
        ),
    ),
    ControlCenterColorSpec(
        title = "Etkin simge",
        description = "Açık durumdaki hızlı ayar simgelerinin ön plan rengi.",
        colorNames = setOf("qs_tile_tint_on", "emui_bottombar_icon_on", "emui_bottombar_text_on"),
    ),
    ControlCenterColorSpec(
        title = "Pasif kutucuk",
        description = "Kapalı durumdaki hızlı ayar kutucuklarının tonu.",
        colorNames = setOf(
            "hw_settings_bg_color_selector",
            "emui_control_normal",
            "emui_control_hover",
            "switch_track_off_bg_emui",
            "switch_off_disable_emui",
        ),
    ),
)

val CONTROL_CENTER_MEDIA_BACKGROUND = listOf("res/drawable-xxhdpi/media_center_card_bg.png")
val CONTROL_CENTER_SLIDER_THUMB = listOf(
    "res/drawable-xxhdpi/hwseekbar_slider_selector_thumb_emui.png",
    "res/drawable-xxhdpi/ic_seekbar_thumb.png",
)

/** Coordinates are proportional to the supplied 1080 × 2340 Control Panel reference image. */
val CONTROL_CENTER_HIT_TARGETS = listOf(
    ControlCenterHitTarget("Ayarlar", .68f, .105f, .11f, .05f, listOf(CONTROL_CENTER_COLORS[0], CONTROL_CENTER_COLORS[1])),
    ControlCenterHitTarget("Düzenle", .83f, .105f, .10f, .05f, listOf(CONTROL_CENTER_COLORS[0])),
    ControlCenterHitTarget("Medya", .065f, .172f, .42f, .185f, listOf(CONTROL_CENTER_COLORS[1], CONTROL_CENTER_COLORS[2]), CONTROL_CENTER_MEDIA_BACKGROUND),
    ControlCenterHitTarget("Müzik tanıma", .375f, .188f, .08f, .04f, listOf(CONTROL_CENTER_COLORS[2]), CONTROL_CENTER_MEDIA_BACKGROUND),
    ControlCenterHitTarget("Önceki parça", .10f, .312f, .08f, .04f, listOf(CONTROL_CENTER_COLORS[2]), CONTROL_CENTER_MEDIA_BACKGROUND),
    ControlCenterHitTarget("Oynat", .24f, .312f, .08f, .04f, listOf(CONTROL_CENTER_COLORS[2]), CONTROL_CENTER_MEDIA_BACKGROUND),
    ControlCenterHitTarget("Sonraki parça", .38f, .312f, .08f, .04f, listOf(CONTROL_CENTER_COLORS[2]), CONTROL_CENTER_MEDIA_BACKGROUND),
    ControlCenterHitTarget("Wi‑Fi", .518f, .172f, .416f, .085f, listOf(CONTROL_CENTER_COLORS[2], CONTROL_CENTER_COLORS[3])),
    ControlCenterHitTarget("Wi‑Fi ağı menüsü", .87f, .195f, .07f, .045f, listOf(CONTROL_CENTER_COLORS[2], CONTROL_CENTER_COLORS[3])),
    ControlCenterHitTarget("Bluetooth", .518f, .272f, .416f, .085f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("Fener", .102f, .393f, .163f, .12f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("Sessiz", .314f, .393f, .163f, .12f, listOf(CONTROL_CENTER_COLORS[2], CONTROL_CENTER_COLORS[3])),
    ControlCenterHitTarget("Otomatik döndür", .526f, .393f, .163f, .12f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("Uçak modu", .738f, .393f, .163f, .12f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("Mobil veri", .102f, .517f, .163f, .11f, listOf(CONTROL_CENTER_COLORS[2], CONTROL_CENTER_COLORS[3])),
    ControlCenterHitTarget("Konum", .314f, .517f, .163f, .11f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("Ekran görüntüsü", .526f, .517f, .163f, .11f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("Kişisel erişim noktası", .738f, .517f, .163f, .11f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("Ekran kaydı", .102f, .637f, .163f, .11f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("Göz konforu", .314f, .637f, .163f, .11f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("Quick Share", .526f, .637f, .163f, .11f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("Koyu mod", .738f, .637f, .163f, .11f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("Rahatsız etme", .102f, .756f, .163f, .11f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("Ultra güç tasarrufu", .314f, .756f, .163f, .11f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("NFC", .526f, .756f, .163f, .11f, listOf(CONTROL_CENTER_COLORS[2], CONTROL_CENTER_COLORS[3])),
    ControlCenterHitTarget("Hesap makinesi", .738f, .756f, .163f, .11f, listOf(CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("Parlaklık", .09f, .87f, .82f, .08f, listOf(CONTROL_CENTER_COLORS[2]), CONTROL_CENTER_SLIDER_THUMB),
)

/** MIUI uses a different resource vocabulary for the same quick-settings surfaces. */
val XIAOMI_CONTROL_CENTER_COLORS = listOf(
    ControlCenterColorSpec(
        title = "Panel arka planı",
        description = "MIUI bildirim ve kontrol paneli yüzeyleri.",
        colorNames = setOf(
            "notification_panel_background_keyguard",
            "qs_customize_background_color1",
            "qs_brightness_background_color",
            "notification_guts_bg_color",
            "recent_menu_bg_color",
            "qs_detail_item_primary_text_color",
        ),
    ),
    ControlCenterColorSpec(
        title = "Cam / karartma",
        description = "MIUI panelinin saydam karartma ve bölücü katmanları.",
        colorNames = setOf(
            "recent_dock_view_background_color",
            "qs_panel_expand_indicator_color",
            "qs_divider_color",
            "fold_dividing_line_color",
            "mask_view_pressed",
        ),
    ),
    ControlCenterColorSpec(
        title = "Etkin düğme ve kaydırıcı",
        description = "MIUI açık kısayol, parlaklık ve ilerleme renkleri.",
        colorNames = setOf(
            "qs_brightness_progress_color",
            "notification_actions_button_color",
            "recent_tick_anim_color",
            "sliding_button_bar_on_light",
            "sliding_btn_slider_on_normal_color_light",
            "progressPrimaryColor",
            "seekbar_progress_color",
        ),
    ),
    ControlCenterColorSpec(
        title = "Etkin simge",
        description = "Açık durumdaki MIUI kısayol simgeleri.",
        colorNames = setOf(
            "qs_tile_icon_enabled_color",
            "qs_tile_icon_bg_enabled_color",
            "qs_detail_item_selected_color",
        ),
    ),
    ControlCenterColorSpec(
        title = "Pasif kutucuk",
        description = "Kapalı durumdaki MIUI kısayol kutucukları.",
        colorNames = setOf(
            "qs_tile_icon_disabled_color",
            "qs_tile_icon_bg_disabled_color",
            "qs_tile_label_text_color_secondary",
            "qs_tile_label_text_color",
        ),
    ),
)

val XIAOMI_CONTROL_CENTER_HIT_TARGETS = listOf(
    ControlCenterHitTarget("MIUI medya paneli", .06f, .17f, .42f, .19f, listOf(XIAOMI_CONTROL_CENTER_COLORS[0], XIAOMI_CONTROL_CENTER_COLORS[1])),
    ControlCenterHitTarget("MIUI Wi-Fi / Bluetooth", .51f, .17f, .42f, .19f, listOf(XIAOMI_CONTROL_CENTER_COLORS[2], XIAOMI_CONTROL_CENTER_COLORS[3])),
    ControlCenterHitTarget("MIUI hızlı ayarlar", .06f, .29f, .88f, .47f, listOf(XIAOMI_CONTROL_CENTER_COLORS[2], XIAOMI_CONTROL_CENTER_COLORS[3], XIAOMI_CONTROL_CENTER_COLORS[4])),
    ControlCenterHitTarget("MIUI parlaklık", .08f, .80f, .84f, .12f, listOf(XIAOMI_CONTROL_CENTER_COLORS[2])),
)

fun controlCenterColorSpecs(brand: ThemeBrand): List<ControlCenterColorSpec> =
    if (brand == ThemeBrand.XIAOMI) XIAOMI_CONTROL_CENTER_COLORS else CONTROL_CENTER_COLORS

fun controlCenterHitTargets(brand: ThemeBrand): List<ControlCenterHitTarget> =
    if (brand == ThemeBrand.XIAOMI) XIAOMI_CONTROL_CENTER_HIT_TARGETS else CONTROL_CENTER_HIT_TARGETS

fun controlCenterTargets(
    themes: List<AppThemeInfo>,
    spec: ControlCenterColorSpec,
): List<Pair<AppThemeInfo, ThemeColor>> {
    val names = spec.colorNames.mapTo(hashSetOf()) { it.lowercase() }
    return themes.flatMap { theme ->
        theme.colors
            .filter { color -> color.name.lowercase() in names }
            .map { color -> theme to color }
    }
}

fun controlCenterColor(
    state: EditorState,
    themes: List<AppThemeInfo>,
    spec: ControlCenterColorSpec,
): String {
    val targets = controlCenterTargets(themes, spec)
    return targets.firstNotNullOfOrNull { (theme, color) ->
        state.appColorOverrides[com.hwt.temayapici.util.colorOverrideKey(theme.component.hwtEntryName, color.xmlPath, color.name)]
    } ?: targets.firstOrNull()?.second?.value ?: "#FFFFFFFF"
}

fun setControlCenterColor(
    state: EditorState,
    themes: List<AppThemeInfo>,
    spec: ControlCenterColorSpec,
    value: String,
) {
    controlCenterTargets(themes, spec).forEach { (theme, color) ->
        state.appColorOverrides[com.hwt.temayapici.util.colorOverrideKey(theme.component.hwtEntryName, color.xmlPath, color.name)] = value
    }
}

fun resetControlCenterColor(
    state: EditorState,
    themes: List<AppThemeInfo>,
    spec: ControlCenterColorSpec,
) {
    controlCenterTargets(themes, spec).forEach { (theme, color) ->
        state.appColorOverrides.remove(com.hwt.temayapici.util.colorOverrideKey(theme.component.hwtEntryName, color.xmlPath, color.name))
    }
}

/** A drawable that can be replaced in a specific component archive. */
data class ControlCenterImageTarget(val component: String, val path: String)

private val MEDIA_IMAGE_PATTERN = Regex(
    "(?i)(media_center|media|music|album|artwork|cover|control_center).*(bg|background|card|panel)|" +
        "(bg|background|card|panel).*(media|music|album|control_center)|" +
        "(?i)(music_bg|media_bg|album_bg|control_center_bg|music_panel|media_panel)",
)
private val VOLUME_THUMB_PATTERN = Regex(
    "(?i)(ic_seekbar_thumb|hwseekbar_slider_selector_thumb_emui|" +
        "scrubber_control_(normal|pressed|disabled)_emui|volume.*(thumb|knob|dot)|" +
        "volume.*(slider|seekbar).*thumb)",
)
private val VOLUME_SLIDER_TRACK_PATTERN = Regex(
    "(?i)(volume|seekbar|slider).*(track|progress|back|background|line|bar)|" +
        "(track|progress|back|background|line|bar).*(volume|seekbar|slider)",
)
private val VOLUME_POPUP_PATTERN = Regex("(?i)volume|sound|audio|ringer|vibrate")
private const val FRAMEWORK_HWEXT_COMPONENT = "framework-res-hwext"

/**
 * Music-card images differ per HWT. Resolve them from the loaded template instead of
 * always writing to one hard-coded SystemUI path that most themes do not contain.
 */
fun resolvedMediaImageTargets(
    themes: List<AppThemeInfo>,
    systemUiDrawables: List<String>,
): List<ControlCenterImageTarget> = buildList {
    themes.forEach { theme ->
        theme.backgroundResources.forEach { path ->
            if (MEDIA_IMAGE_PATTERN.containsMatchIn(path)) {
                add(ControlCenterImageTarget(theme.component.hwtEntryName, path))
            }
        }
    }
    systemUiDrawables.forEach { path ->
        if (MEDIA_IMAGE_PATTERN.containsMatchIn(path)) {
            add(ControlCenterImageTarget(SYSTEM_UI_COMPONENT, path))
        }
    }
}.dedupeImageTargets()

/** The volume slider thumb is a small drawable, not a background resource. */
fun resolvedVolumeThumbTargets(
    themes: List<AppThemeInfo>,
    systemUiDrawables: List<String>,
): List<ControlCenterImageTarget> = buildList {
    systemUiDrawables.forEach { path ->
        if (VOLUME_THUMB_PATTERN.containsMatchIn(path)) {
            add(ControlCenterImageTarget(SYSTEM_UI_COMPONENT, path))
        }
    }
    themes.forEach { theme ->
        theme.backgroundResources.forEach { path ->
            if (VOLUME_THUMB_PATTERN.containsMatchIn(path)) {
                add(ControlCenterImageTarget(theme.component.hwtEntryName, path))
            }
        }
    }
}.ifEmpty {
    // Known EMUI paths. The exporter creates them when the source theme omits them.
    listOf(
        ControlCenterImageTarget(SYSTEM_UI_COMPONENT, "res/drawable-xxhdpi/ic_seekbar_thumb.png"),
        ControlCenterImageTarget(FRAMEWORK_HWEXT_COMPONENT, "res/drawable-xxhdpi/scrubber_control_normal_emui.png"),
    )
}.dedupeImageTargets()

fun resolvedVolumeSliderTrackTargets(
    themes: List<AppThemeInfo>,
    systemUiDrawables: List<String>,
): List<ControlCenterImageTarget> = buildList {
    systemUiDrawables.forEach { path ->
        if (VOLUME_SLIDER_TRACK_PATTERN.containsMatchIn(path)) {
            add(ControlCenterImageTarget(SYSTEM_UI_COMPONENT, path))
        }
    }
    themes.forEach { theme ->
        theme.backgroundResources.forEach { path ->
            if (VOLUME_SLIDER_TRACK_PATTERN.containsMatchIn(path)) {
                add(ControlCenterImageTarget(theme.component.hwtEntryName, path))
            }
        }
    }
}.dedupeImageTargets()

fun resolvedVolumePopupTargets(popupTargets: List<PopupImageTarget>): List<ControlCenterImageTarget> = buildList {
    popupTargets.forEach { target ->
        if (VOLUME_POPUP_PATTERN.containsMatchIn(target.resourcePath)) {
            add(ControlCenterImageTarget(target.componentEntryName, target.resourcePath))
        }
    }
}.dedupeImageTargets()

fun volumeColorSpecs(themes: List<AppThemeInfo>): List<ControlCenterColorSpec> =
    listOf(CONTROL_CENTER_COLORS[1], CONTROL_CENTER_COLORS[2])
        .filter { spec -> controlCenterTargets(themes, spec).isNotEmpty() }

private fun List<ControlCenterImageTarget>.dedupeImageTargets(): List<ControlCenterImageTarget> =
    sortedWith(compareBy({ it.component }, { it.path }))
        .distinctBy { "${it.component}\u0001${it.path.substringBeforeLast('.')}" }
