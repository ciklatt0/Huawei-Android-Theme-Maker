package com.hwt.temayapici.model

import org.junit.Assert.assertEquals
import org.junit.Test

class XiaomiPluginMechanicsTest {
    @Test
    fun weatherChangesOnlyOnHalfHourBoundary() {
        assertEquals(
            0,
            XiaomiPluginMechanics.activeVariantIndex(
                XiaomiPluginKind.WEATHER,
                variantCount = 4,
                epochMillis = 29 * 60_000L,
            ),
        )
        assertEquals(
            1,
            XiaomiPluginMechanics.activeVariantIndex(
                XiaomiPluginKind.WEATHER,
                variantCount = 4,
                epochMillis = 30 * 60_000L,
            ),
        )
    }

    @Test
    fun homeClockMinuteCadenceAndChargingBatteryState() {
        assertEquals(
            7,
            XiaomiPluginMechanics.activeVariantIndex(
                XiaomiPluginKind.HOME_CLOCK,
                variantCount = 12,
                epochMillis = 7 * 60_000L,
            ),
        )
        assertEquals(
            3,
            XiaomiPluginMechanics.activeVariantIndex(
                XiaomiPluginKind.CHARGING,
                variantCount = 10,
                epochMillis = 0L,
                batteryState = 83,
            ),
        )
    }

    @Test
    fun singleVariantAlwaysZero() {
        assertEquals(
            0,
            XiaomiPluginMechanics.activeVariantIndex(
                XiaomiPluginKind.HOME_CLOCK,
                variantCount = 1,
                epochMillis = 999_999L,
            ),
        )
    }

    @Test
    fun defaultRulesMatchReadme() {
        // saatler dakika, hava 30dk, takvim günlük, şarj pil durumu
        assertEquals(1, XiaomiPluginMechanics.HOME_CLOCK_REFRESH_MINUTES)
        assertEquals(30, XiaomiPluginMechanics.WEATHER_REFRESH_MINUTES)
        assertEquals(60, XiaomiPluginMechanics.CALENDAR_REFRESH_MINUTES)
    }
}
