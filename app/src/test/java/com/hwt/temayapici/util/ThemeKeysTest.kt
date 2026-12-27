package com.hwt.temayapici.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeKeysTest {
    @Test
    fun themeFileNameStripsExtensionAndIllegalChars() {
        assertEquals("Tema.hwt", themeFileName("Tema"))
        assertEquals("Tema.hwt", themeFileName("Tema.hwt"))
        assertEquals("Tema.hwt", themeFileName("Tema.HWT.hWt"))
        assertEquals("Te_ma.hwt", themeFileName("Te/ma"))
        assertEquals("Yeni-HWT-Tema.hwt", themeFileName("   "))
        assertEquals("Yeni-HWT-Tema.hwt", themeFileName(""))
    }

    @Test
    fun keysAreStableAndDistinct() {
        val color = colorOverrideKey("com.a", "theme.xml", "c")
        val bg = appBackgroundKey("com.a", "res/bg.png")
        val popup = popupImageKey("com.a", "res/popup.png")
        assertTrue(color.contains("\u0000"))
        assertTrue(bg.contains("\u0001"))
        assertTrue(popup.contains("\u0002"))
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
        assertEquals("Huawei/Themes", themeFolderLabel())
    }
}
