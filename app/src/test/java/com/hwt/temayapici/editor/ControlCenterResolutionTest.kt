package com.hwt.temayapici.editor

import com.hwt.temayapici.model.AppThemeInfo
import com.hwt.temayapici.model.PopupImageTarget
import com.hwt.temayapici.model.TemplateComponent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlCenterResolutionTest {
    private val systemUi = TemplateComponent("a", "com.android.systemui", false)
    private val framework = TemplateComponent("b", "framework-res-hwext", true)

    @Test
    fun mediaImageComesFromTheLoadedTheme() {
        val themes = listOf(
            AppThemeInfo(
                component = systemUi,
                colors = emptyList(),
                backgroundResources = listOf("res/drawable-xxhdpi/media_center_card_bg.png"),
            ),
        )
        val targets = resolvedMediaImageTargets(themes, emptyList())
        assertEquals(1, targets.size)
        assertEquals("com.android.systemui", targets[0].component)
        assertTrue(targets[0].path.contains("media_center"))
    }

    @Test
    fun volumeThumbHasFallbackWhenSourceOmitsIt() {
        val targets = resolvedVolumeThumbTargets(emptyList(), emptyList())
        assertTrue(targets.isNotEmpty())
        assertTrue(targets.any { it.path.contains("seekbar_thumb") })
    }

    @Test
    fun brightnessThumbFromHuaweiIsEditable() {
        val targets = resolvedVolumeThumbTargets(
            emptyList(),
            listOf("res/drawable-xxhdpi/hwseekbar_slider_selector_thumb_emui.png"),
        )
        assertTrue(targets.any { it.path.contains("hwseekbar_slider_selector_thumb_emui") })
    }

    @Test
    fun volumePopupTargetsAreFilteredByResourceName() {
        val targets = resolvedVolumePopupTargets(
            listOf(
                PopupImageTarget("com.android.systemui", "res/drawable/volume_dialog_bg.png"),
                PopupImageTarget("com.android.systemui", "res/drawable/wifi_popup_bg.png"),
            ),
        )
        assertEquals(1, targets.size)
        assertTrue(targets[0].path.contains("volume"))
    }
}
