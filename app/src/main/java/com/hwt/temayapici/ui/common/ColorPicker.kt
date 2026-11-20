package com.hwt.temayapici.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hwt.temayapici.util.Hsva
import com.hwt.temayapici.util.hexToHsva
import com.hwt.temayapici.util.hsvaToColor
import com.hwt.temayapici.util.hsvaToHex
import com.hwt.temayapici.util.parseHexColor

@Composable
fun HexColorField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable () -> Unit,
    supportingText: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            label = label,
            supportingText = supportingText,
            placeholder = placeholder,
            singleLine = singleLine,
        )
        Spacer(Modifier.width(8.dp))
        HexPaletteButton(value = value, onValueSelected = onValueChange)
    }
}

@Composable
fun HexPaletteButton(value: String, onValueSelected: (String) -> Unit) {
    var paletteVisible by remember { mutableStateOf(false) }
    val swatchShape = RoundedCornerShape(8.dp)
    val previewColor = parseHexColor(value) ?: MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(swatchShape)
            .background(previewColor)
            .border(1.dp, MaterialTheme.colorScheme.outline, swatchShape)
            .clickable { paletteVisible = true },
        contentAlignment = Alignment.Center,
    ) {
        if (parseHexColor(value) == null) Text("?")
    }

    if (paletteVisible) {
        ColorPickerDialog(
            initialValue = value,
            onValueSelected = onValueSelected,
            onDismiss = { paletteVisible = false },
        )
    }
}

@Composable
fun ColorPickerDialog(
    initialValue: String,
    onValueSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var picked by remember { mutableStateOf(hexToHsva(initialValue)) }

    fun update(next: Hsva) {
        val normalized = next.normalized()
        picked = normalized
        onValueSelected(hsvaToHex(normalized))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Renk paleti") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(hsvaToColor(picked))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(hsvaToHex(picked), fontWeight = FontWeight.SemiBold)
                        Text("Ton, doygunluk, parlakl\u0131k ve saydaml\u0131k")
                    }
                }
                SaturationValuePlane(
                    hue = picked.hue,
                    saturation = picked.saturation,
                    brightness = picked.brightness,
                    onChanged = { saturation, brightness ->
                        update(picked.copy(saturation = saturation, brightness = brightness))
                    },
                )
                Text("Ton: ${picked.hue.toInt()}\u00B0")
                HueSlider(
                    hue = picked.hue,
                    onChanged = { hue -> update(picked.copy(hue = hue)) },
                )
                Text("Saydaml\u0131k: ${(picked.alpha * 100).toInt()}%")
                AlphaSlider(
                    hue = picked.hue,
                    saturation = picked.saturation,
                    brightness = picked.brightness,
                    alpha = picked.alpha,
                    onChanged = { alpha -> update(picked.copy(alpha = alpha)) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tamam") }
        },
    )
}

@Composable
fun SaturationValuePlane(
    hue: Float,
    saturation: Float,
    brightness: Float,
    onChanged: (saturation: Float, brightness: Float) -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .pointerInput(hue) {
                fun update(position: Offset) {
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val height = size.height.toFloat().coerceAtLeast(1f)
                    onChanged(
                        (position.x / width).coerceIn(0f, 1f),
                        (1f - position.y / height).coerceIn(0f, 1f),
                    )
                }
                detectDragGestures(
                    onDragStart = ::update,
                    onDrag = { change, _ -> update(change.position) },
                )
            },
    ) {
        drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val cursor = Offset(
            x = saturation * size.width,
            y = (1f - brightness) * size.height,
        )
        drawCircle(Color.White, 12f, cursor, style = Stroke(4f))
        drawCircle(Color.Black, 12f, cursor, style = Stroke(1f))
    }
}

@Composable
fun HueSlider(hue: Float, onChanged: (Float) -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .pointerInput(Unit) {
                fun update(position: Offset) {
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    onChanged((position.x / width * 360f).coerceIn(0f, 360f))
                }
                detectDragGestures(
                    onDragStart = ::update,
                    onDrag = { change, _ -> update(change.position) },
                )
            },
    ) {
        drawRect(
            Brush.horizontalGradient(
                listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red),
            ),
        )
        val cursor = Offset(hue / 360f * size.width, size.height / 2f)
        drawCircle(Color.White, 11f, cursor, style = Stroke(4f))
        drawCircle(Color.Black, 11f, cursor, style = Stroke(1f))
    }
}

@Composable
fun AlphaSlider(
    hue: Float,
    saturation: Float,
    brightness: Float,
    alpha: Float,
    onChanged: (Float) -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    val opaqueColor = hsvaToColor(Hsva(hue, saturation, brightness, 1f))
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .pointerInput(Unit) {
                fun update(position: Offset) {
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    onChanged((position.x / width).coerceIn(0f, 1f))
                }
                detectDragGestures(
                    onDragStart = ::update,
                    onDrag = { change, _ -> update(change.position) },
                )
            },
    ) {
        drawRect(Color(0xFFBDBDBD))
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, opaqueColor)))
        val cursor = Offset(alpha * size.width, size.height / 2f)
        drawCircle(Color.White, 11f, cursor, style = Stroke(4f))
        drawCircle(Color.Black, 11f, cursor, style = Stroke(1f))
    }
}
