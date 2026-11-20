package com.hwt.temayapici.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XiaomiTilesTest {
    private val drawables = listOf(
        "res/drawable-xxhdpi/ic_qs_wifi_on.png",
        "res/drawable-xxhdpi/ic_qs_wifi_off.png",
        "res/drawable-xxhdpi/ic_qs_bluetooth_on.png",
        "res/drawable-xxhdpi/ic_qs_flashlight_on.png",
        "res/drawable-xxhdpi/volume_popup.9.png",
        "res/drawable-xxhdpi/shape_radius.png",
    )

    @Test
    fun wifiMatchesOnlyWifi() {
        val spec = XIAOMI_TILES.first { it.title == "Wi-Fi" }
        val matched = matchTileDrawables(drawables, spec)
        assertEquals(2, matched.size)
        assertTrue(matched.all { "wifi" in it })
    }

    @Test
    fun keywordsAreCaseInsensitive() {
        val spec = XiaomiTileSpec("Test", listOf("WiFi"))
        assertEquals(2, matchTileDrawables(drawables, spec).size)
    }

    @Test
    fun emptyWhenNoMatch() {
        val spec = XIAOMI_TILES.first { it.title == "NFC" }
        assertTrue(matchTileDrawables(drawables, spec).isEmpty())
    }

    @Test
    fun everyTileHasKeywords() {
        assertTrue(XIAOMI_TILES.size >= 10)
        XIAOMI_TILES.forEach { assertTrue(it.keywords.isNotEmpty()) }
    }
}
