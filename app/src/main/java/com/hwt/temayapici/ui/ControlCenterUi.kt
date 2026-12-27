package com.hwt.temayapici.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hwt.temayapici.R
import com.hwt.temayapici.editor.CONTROL_CENTER_HIT_TARGETS
import com.hwt.temayapici.editor.ControlCenterHitTarget
import com.hwt.temayapici.editor.ControlCenterImageTarget
import com.hwt.temayapici.editor.EditorState
import com.hwt.temayapici.editor.controlCenterColor
import com.hwt.temayapici.editor.controlCenterTargets
import com.hwt.temayapici.editor.resolvedMediaImageTargets
import com.hwt.temayapici.editor.resolvedVolumePopupTargets
import com.hwt.temayapici.editor.resolvedVolumeSliderTrackTargets
import com.hwt.temayapici.editor.resolvedVolumeThumbTargets
import com.hwt.temayapici.editor.setControlCenterColor
import com.hwt.temayapici.editor.volumeColorSpecs
import com.hwt.temayapici.model.AppThemeInfo
import com.hwt.temayapici.ui.common.HexColorField
import com.hwt.temayapici.util.SYSTEM_UI_COMPONENT
import com.hwt.temayapici.util.appBackgroundKey

@Composable
fun ControlCenterPage(
    state: EditorState,
    chooseImage: (String, List<String>) -> Unit,
) {
    // EMUI keeps control-centre colors in both SystemUI and framework archives.
    // Present them as one editor so every matching theme.xml is updated together.
    val controlThemes = buildList {
        state.appThemes.firstOrNull { it.component.hwtEntryName == SYSTEM_UI_COMPONENT }?.let(::add)
        addAll(state.frameworkThemes)
    }.distinctBy { it.component.hwtEntryName }
    if (controlThemes.isEmpty()) {
        Text("Kontrol paneli için SystemUI renk kaynağı bu şablonda bulunamadı.")
        return
    }
    var selectedTarget by remember { mutableStateOf<ControlCenterHitTarget?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Kontrol paneli", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        item { VolumePopupEditor(state = state, themes = controlThemes, chooseImage = chooseImage) }
        item {
            ControlCenterReferenceImage(
                hitTargets = CONTROL_CENTER_HIT_TARGETS,
                selectedTarget = selectedTarget,
                onTargetPressed = { selectedTarget = it },
            )
        }
        selectedTarget?.let { target ->
            item(key = "inspector-${target.title}") {
                ControlCenterInspector(
                    state = state,
                    themes = controlThemes,
                    target = target,
                    chooseImage = chooseImage,
                )
            }
        }
    }
}

@Composable
fun ControlCenterReferenceImage(
    hitTargets: List<ControlCenterHitTarget>,
    selectedTarget: ControlCenterHitTarget?,
    onTargetPressed: (ControlCenterHitTarget) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1080f / 2340f)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Image(
            painter = painterResource(R.drawable.control_center_reference),
            contentDescription = "Kontrol paneli",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        hitTargets.forEach { target ->
            Box(
                modifier = Modifier
                    .offset(x = maxWidth * target.left, y = maxHeight * target.top)
                    .size(width = maxWidth * target.width, height = maxHeight * target.height)
                    .then(
                        if (target == selectedTarget) {
                            Modifier.border(2.dp, Color(0xFF2584FF), RoundedCornerShape(8.dp))
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onTargetPressed(target) },
            )
        }
    }
}

@Composable
fun ControlCenterInspector(
    state: EditorState,
    themes: List<AppThemeInfo>,
    target: ControlCenterHitTarget,
    chooseImage: (String, List<String>) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(target.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                target.colorSpecs.distinct().filter { spec ->
                    controlCenterTargets(themes, spec).isNotEmpty()
                }.forEach { spec ->
                    HexColorField(
                        value = controlCenterColor(state, themes, spec),
                        onValueChange = { value -> setControlCenterColor(state, themes, spec, value) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(spec.title) },
                    )
                }
                val imageTargets = when {
                    target.title in setOf("Medya", "Müzik tanıma", "Önceki parça", "Oynat", "Sonraki parça") ->
                        resolvedMediaImageTargets(themes, state.systemUiDrawables)

                    target.title == "Parlaklık" -> resolvedVolumeThumbTargets(themes, state.systemUiDrawables)

                    else -> target.imageResourcePaths.map { path ->
                        ControlCenterImageTarget(SYSTEM_UI_COMPONENT, path)
                    }
                }
                if (imageTargets.isNotEmpty()) {
                    imageTargets.forEach { imageTarget ->
                        ControlCenterImageTargetRow(state, imageTarget, chooseImage)
                    }
                } else if (target.imageResourcePaths.isNotEmpty()) {
                    Text(
                        "Bu temada bu alanın görsel dosyası yok. Arka planı üstteki renk ayarından değiştirebilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Dedicated volume panel: slider colours, thumb image and volume dialog drawables. */
@Composable
fun VolumePopupEditor(
    state: EditorState,
    themes: List<AppThemeInfo>,
    chooseImage: (String, List<String>) -> Unit,
) {
    val colorSpecs = volumeColorSpecs(themes)
    val trackTargets = resolvedVolumeSliderTrackTargets(themes, state.systemUiDrawables)
    val thumbTargets = resolvedVolumeThumbTargets(themes, state.systemUiDrawables)
    val popupTargets = resolvedVolumePopupTargets(state.popupTargets)
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Ses açma / kapama pop-up'ı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Ses çubuğunun noktası ve ses pop-up'ı bu temaya ait gerçek kaynaklardan değiştirilir.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            colorSpecs.forEach { spec ->
                HexColorField(
                    value = controlCenterColor(state, themes, spec),
                    onValueChange = { value -> setControlCenterColor(state, themes, spec, value) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(spec.title) },
                )
            }
            Text("Ses çubuğu arkaplanı (boş / inaktif)", fontWeight = FontWeight.SemiBold)
            trackTargets.forEach { target ->
                ControlCenterImageTargetRow(state, target, chooseImage)
            }
            Text("Ses çubuğu noktası (hareket / aktif)", fontWeight = FontWeight.SemiBold)
            thumbTargets.forEach { target ->
                ControlCenterImageTargetRow(state, target, chooseImage)
            }
            Text("Ses pop-up görseli", fontWeight = FontWeight.SemiBold)
            if (popupTargets.isEmpty()) {
                Text(
                    "Bu temada ses pop-up görseli bulunamadı. Renk ayarları yine uygulanır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                popupTargets.forEach { target ->
                    ControlCenterImageTargetRow(state, target, chooseImage)
                }
            }
        }
    }
}

@Composable
private fun ControlCenterImageTargetRow(
    state: EditorState,
    target: ControlCenterImageTarget,
    chooseImage: (String, List<String>) -> Unit,
) {
    val key = appBackgroundKey(target.component, target.path)
    val replaced = state.appBackgroundOverrides.containsKey(key)
    Card(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    target.path.substringAfterLast('/'),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    if (replaced) "Yeni görsel seçildi · ${target.component}" else target.component,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(onClick = { chooseImage(target.component, listOf(target.path)) }) {
                Text(if (replaced) "Değiştir" else "Görsel seç")
            }
            if (replaced) {
                Spacer(Modifier.width(6.dp))
                TextButton(onClick = { state.appBackgroundOverrides.remove(key) }) {
                    Text("Kaldır")
                }
            }
        }
    }
}

