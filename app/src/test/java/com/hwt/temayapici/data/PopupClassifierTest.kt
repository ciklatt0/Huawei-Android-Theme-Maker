package com.hwt.temayapici.data

import com.hwt.temayapici.model.PopupColorGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PopupClassifierTest {
    @Test
    fun classifiesSurfaceTextAccentPressed() {
        assertEquals(
            PopupColorGroup.SURFACE,
            PopupClassifier.classify("notification_material_background_color"),
        )
        assertEquals(PopupColorGroup.TEXT, PopupClassifier.classify("dialog_title_text_color"))
        assertEquals(PopupColorGroup.ACCENT, PopupClassifier.classify("dialog_button_tint"))
        assertEquals(PopupColorGroup.PRESSED_DIM, PopupClassifier.classify("notification_pressed_bg"))
    }

    @Test
    fun returnsNullOutsidePopupScope() {
        assertNull(PopupClassifier.classify("normal_color"))
        assertNull(PopupClassifier.classify("status_bar_icon"))
    }

    @Test
    fun popupBitmapScope() {
        assertTrue(PopupClassifier.isPopupBitmap("res/drawable-xxhdpi/volume_popup.9.png"))
        assertTrue(PopupClassifier.isPopupBitmap("res/drawable/dialog_background.png"))
        assertFalse(PopupClassifier.isPopupBitmap("res/drawable/shape_radius.png"))
        assertFalse(PopupClassifier.isPopupBitmap("res/drawable/icon.png"))
    }

    @Test
    fun backgroundClassifierFiltersButtonsAndIcons() {
        assertTrue(AppBackgroundClassifier.isBackgroundBitmap("res/drawable/bg_home.png"))
        assertTrue(AppBackgroundClassifier.isBackgroundBitmap("res/drawable/wallpaper.jpg"))
        assertFalse(AppBackgroundClassifier.isBackgroundBitmap("res/drawable/btn_bg.png"))
        assertFalse(AppBackgroundClassifier.isBackgroundBitmap("res/drawable/icon_bg.png"))
        assertFalse(AppBackgroundClassifier.isBackgroundBitmap("res/drawable/divider_line.png"))
    }

    @Test
    fun usablePhotoTargetMinSize() {
        assertTrue(AppBackgroundClassifier.isUsablePhotoTarget(64, 64))
        assertTrue(AppBackgroundClassifier.isUsablePhotoTarget(1080, 2340))
        assertFalse(AppBackgroundClassifier.isUsablePhotoTarget(63, 64))
        assertFalse(AppBackgroundClassifier.isUsablePhotoTarget(0, 0))
    }
}
