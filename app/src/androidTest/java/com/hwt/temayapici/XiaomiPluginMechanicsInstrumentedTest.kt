package com.hwt.temayapici

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hwt.temayapici.model.XiaomiPluginKind
import com.hwt.temayapici.model.XiaomiPluginMechanics
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class XiaomiPluginMechanicsInstrumentedTest {
    @Test
    fun weatherChangesOnlyOnTheHalfHourBoundary() {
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
    fun homeClockUsesMinuteCadenceAndChargingUsesBatteryState() {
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
}
