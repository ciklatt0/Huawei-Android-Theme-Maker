package com.hwt.temayapici.model

/**
 * Xiaomi MTZ plug-in families.  The editor never ships Xiaomi's copyrighted
 * artwork; these values only describe where a user supplied plug-in belongs.
 */
enum class XiaomiPluginKind(
    val title: String,
    val defaultOuterEntryName: String,
) {
    CHARGING("Batarya şarj animasyonu", "lockscreen"),
    CALENDAR("Takvim eklentisi", "clock_2x4"),
    WEATHER("Hava durumu eklentisi", "clock_2x4"),
    LOCKSCREEN_CLOCK("Kilit ekranı saati", "lockscreen"),
    HOME_CLOCK("Ana ekran saati", "clock_2x4"),
}

/** Update triggers understood by the MIUI plug-in manifests. */
enum class XiaomiPluginUpdateMode {
    BATTERY_STATE,
    MINUTE_INTERVAL,
    CALENDAR_DAY,
    WEATHER_INTERVAL,
}

data class PluginRotationRule(
    val mode: XiaomiPluginUpdateMode,
    val intervalMinutes: Int = 1,
    val startMinute: Int = 0,
)

/** A file inside a nested Xiaomi plug-in archive. */
data class XiaomiPluginResource(
    val outerEntryName: String,
    val pluginId: String,
    val path: String,
    val isImage: Boolean,
    val colors: List<ThemeColor> = emptyList(),
)

/**
 * A plug-in discovered from plugin_config.xml and its nested manifest.
 * [rotationRule] is intentionally data-only: it is not exposed as a UI
 * setting yet, but keeps the time/battery mechanics available for export and
 * future previews.
 */
data class XiaomiPluginTarget(
    val kind: XiaomiPluginKind,
    val pluginId: String,
    val outerEntryName: String,
    val resourcePrefix: String? = null,
    val resources: List<XiaomiPluginResource> = emptyList(),
    val available: Boolean = true,
    val rotationRule: PluginRotationRule = XiaomiPluginMechanics.defaultRule(kind),
)

/**
 * Small, deterministic helpers mirroring the triggers used by MIUI manifests:
 * battery animations follow battery state, clocks refresh each minute, dates
 * change once a day, and weather data refreshes on a half-hour cadence.  The
 * selected placeholder/image itself is never rotated by these helpers.
 */
object XiaomiPluginMechanics {
    const val WEATHER_REFRESH_MINUTES: Int = 30
    const val HOME_CLOCK_REFRESH_MINUTES: Int = 1
    const val CALENDAR_REFRESH_MINUTES: Int = 60

    fun defaultRule(kind: XiaomiPluginKind): PluginRotationRule = when (kind) {
        XiaomiPluginKind.CHARGING -> PluginRotationRule(XiaomiPluginUpdateMode.BATTERY_STATE)
        XiaomiPluginKind.CALENDAR -> PluginRotationRule(
            mode = XiaomiPluginUpdateMode.CALENDAR_DAY,
            intervalMinutes = CALENDAR_REFRESH_MINUTES,
        )
        XiaomiPluginKind.WEATHER -> PluginRotationRule(
            mode = XiaomiPluginUpdateMode.WEATHER_INTERVAL,
            intervalMinutes = WEATHER_REFRESH_MINUTES,
        )
        XiaomiPluginKind.LOCKSCREEN_CLOCK,
        XiaomiPluginKind.HOME_CLOCK -> PluginRotationRule(
            mode = XiaomiPluginUpdateMode.MINUTE_INTERVAL,
            intervalMinutes = HOME_CLOCK_REFRESH_MINUTES,
        )
    }

    /**
     * Returns the variant index for a manifest's variant list.  This is kept
     * pure so it can be unit tested without a device, clock service, or UI.
     */
    fun activeVariantIndex(
        kind: XiaomiPluginKind,
        variantCount: Int,
        epochMillis: Long = System.currentTimeMillis(),
        batteryState: Int? = null,
    ): Int {
        if (variantCount <= 1) return 0
        val rule = defaultRule(kind)
        val raw = when (rule.mode) {
            XiaomiPluginUpdateMode.BATTERY_STATE -> batteryState?.coerceAtLeast(0)?.toLong() ?: 0L
            XiaomiPluginUpdateMode.MINUTE_INTERVAL,
            XiaomiPluginUpdateMode.WEATHER_INTERVAL -> {
                val interval = rule.intervalMinutes.coerceAtLeast(1).toLong()
                (epochMillis.coerceAtLeast(0L) / 60_000L) / interval
            }
            XiaomiPluginUpdateMode.CALENDAR_DAY -> epochMillis.coerceAtLeast(0L) / 86_400_000L
        }
        return Math.floorMod(raw, variantCount.toLong()).toInt()
    }
}
