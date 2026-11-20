package com.hwt.temayapici.data

import com.hwt.temayapici.model.PopupColorGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeXmlTest {
    @Test
    fun colorsParsesNameValueAndPath() {
        val xml = """<resources><color name="a">#112233</color><color name="b">#FFF</color></resources>"""
        val colors = ThemeXml.colors(xml, "theme_values.xml")
        assertEquals(2, colors.size)
        assertEquals("a", colors[0].name)
        assertEquals("#112233", colors[0].value)
        assertEquals("theme_values.xml", colors[0].xmlPath)
    }

    @Test
    fun applyKeepsCommentsAndUnrelatedTags() {
        val xml = """
            <resources>
                <!-- yorum -->
                <color name="normal_color">#010101</color>
                <color name="notification_material_background_color">#FFFFFF</color>
                <string name="untouched">Merhaba</string>
            </resources>
        """.trimIndent()
        val updated = ThemeXml.apply(
            xml = xml,
            individualOverrides = mapOf("normal_color" to "#112233"),
            popupOverrides = mapOf(PopupColorGroup.SURFACE to "#445566"),
        )
        assertTrue(updated.contains("normal_color\">#112233"))
        assertTrue(updated.contains("notification_material_background_color\">#445566"))
        assertTrue(updated.contains("<!-- yorum -->"))
        assertTrue(updated.contains("<string name=\"untouched\">Merhaba</string>"))
    }

    @Test
    fun applyIgnoresUnknownOverride() {
        val xml = """<resources><color name="a">#111111</color></resources>"""
        val updated = ThemeXml.apply(xml, mapOf("missing" to "#222222"), emptyMap())
        assertTrue(updated.contains("#111111"))
        assertFalse(updated.contains("#222222"))
    }

    @Test
    fun individualColorBeatsPopupGroupOverride() {
        val xml = """<resources><color name="popup_background_color">#111111</color></resources>"""
        val updated = ThemeXml.apply(
            xml = xml,
            individualOverrides = mapOf("popup_background_color" to "#AAAAAA"),
            popupOverrides = mapOf(PopupColorGroup.SURFACE to "#BBBBBB"),
        )
        assertTrue(updated.contains("popup_background_color\">#AAAAAA"))
        assertFalse(updated.contains("#BBBBBB"))
    }
}
