package com.hwt.temayapici.util

import com.hwt.temayapici.model.ThemeBrand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeKeysTest {
    @Test
    fun themeFileNameStripsExtensionAndIllegalChars() {
        assertEquals("Tema.hwt", themeFileName("Tema", ThemeBrand.HUAWEI))
        assertEquals("Tema.hwt", themeFileName("Tema.hwt", ThemeBrand.HUAWEI))
        assertEquals("Tema.hwt", themeFileName("Tema.HWT.hWt", ThemeBrand.HUAWEI))
        assertEquals("Te_ma.mtz", themeFileName("Te/ma", ThemeBrand.XIAOMI))
        assertEquals("Yeni-HWT-Tema.hwt", themeFileName("   ", ThemeBrand.HUAWEI))
        assertEquals("Yeni-MTZ-Tema.mtz", themeFileName("", ThemeBrand.XIAOMI))
    }

    @Test
    fun keysAreStableAndDistinct() {
        val color = colorOverrideKey("com.a", "theme.xml", "c")
        val bg = appBackgroundKey("com.a", "res/bg.png")
        val popup = popupImageKey("com.a", "res/popup.png")
        assertTrue(color.contains("\u0000"))
        assertTrue(bg.contains("\u0001"))
        assertTrue(popup.contains("\u0002"))
        assertEquals(
            "lockscreen\u0000a/b.png",
            xiaomiPluginFileKey("lockscreen", "a/b.png"),
        )
        assertEquals(
            "lockscreen\u0000a/b.xml\u0003myColor",
            xiaomiPluginColorKey("lockscreen", "a/b.xml", "myColor"),
        )
    }

    @Test
    fun hexValidation() {
        assertTrue(isValidHexColor("#112233"))
        assertTrue(isValidHexColor("#11223344"))
        assertFalse(isValidHexColor("#123"))
        assertFalse(isValidHexColor("112233"))
        assertFalse(isValidHexColor(""))
    }

    @Test
    fun folderLabels() {
        assertEquals("Huawei/Themes", themeFolderLabel(ThemeBrand.HUAWEI))
        assertEquals("MIUI/theme", themeFolderLabel(ThemeBrand.XIAOMI))
    }
}
