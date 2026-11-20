package com.hwt.temayapici.util

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color

fun parseHexColor(value: String): Color? = runCatching {
    Color(AndroidColor.parseColor(value.trim()))
}.getOrNull()

data class Hsva(
    val hue: Float,
    val saturation: Float,
    val brightness: Float,
    val alpha: Float,
) {
    fun normalized(): Hsva = copy(
        hue = hue.coerceIn(0f, 360f),
        saturation = saturation.coerceIn(0f, 1f),
        brightness = brightness.coerceIn(0f, 1f),
        alpha = alpha.coerceIn(0f, 1f),
    )
}

fun hexToHsva(value: String): Hsva {
    val color = runCatching { AndroidColor.parseColor(value.trim()) }.getOrNull()
        ?: return Hsva(hue = 0f, saturation = 1f, brightness = 1f, alpha = 1f)
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(color, hsv)
    return Hsva(
        hue = hsv[0],
        saturation = hsv[1],
        brightness = hsv[2],
        alpha = AndroidColor.alpha(color) / 255f,
    )
}

fun hsvaToColor(hsva: Hsva): Color = Color(
    AndroidColor.HSVToColor(
        (hsva.alpha.coerceIn(0f, 1f) * 255).toInt(),
        floatArrayOf(hsva.hue, hsva.saturation, hsva.brightness),
    ),
)

fun hsvaToHex(hsva: Hsva): String = String.format(
    "#%08X",
    AndroidColor.HSVToColor(
        (hsva.alpha.coerceIn(0f, 1f) * 255).toInt(),
        floatArrayOf(hsva.hue, hsva.saturation, hsva.brightness),
    ),
)
