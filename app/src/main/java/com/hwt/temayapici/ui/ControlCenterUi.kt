package com.hwt.temayapici.ui

import android.graphics.Bitmap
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hwt.temayapici.R
import com.hwt.temayapici.editor.ControlCenterColorSpec
import com.hwt.temayapici.editor.ControlCenterHitTarget
import com.hwt.temayapici.editor.ControlCenterImageTarget
import com.hwt.temayapici.editor.EditorState
import com.hwt.temayapici.editor.XIAOMI_TILES
import com.hwt.temayapici.editor.controlCenterColor
import com.hwt.temayapici.editor.controlCenterColorSpecs
import com.hwt.temayapici.editor.controlCenterHitTargets
import com.hwt.temayapici.editor.controlCenterTargets
import com.hwt.temayapici.editor.matchTileDrawables
import com.hwt.temayapici.editor.resolvedMediaImageTargets
import com.hwt.temayapici.editor.resolvedVolumePopupTargets
import com.hwt.temayapici.editor.resolvedVolumeSliderTrackTargets
import com.hwt.temayapici.editor.resolvedVolumeThumbTargets
import com.hwt.temayapici.editor.setControlCenterColor
import com.hwt.temayapici.editor.volumeColorSpecs
import com.hwt.temayapici.model.AppThemeInfo
import com.hwt.temayapici.model.ThemeBrand
import com.hwt.temayapici.ui.common.HexColorField
import com.hwt.temayapici.util.SYSTEM_UI_COMPONENT
import com.hwt.temayapici.util.appBackgroundKey

@Composable
fun ControlCenterPage(
    state: EditorState,
    brand: ThemeBrand,
    chooseImage: (String, List<String>) -> Unit,
    decodeDrawable: (String, String) -> Bitmap? = { _, _ -> null },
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
    if (brand == ThemeBrand.XIAOMI) {
        XiaomiTilesPage(
            state = state,
            themes = controlThemes,
            chooseImage = chooseImage,
            decodeDrawable = decodeDrawable,
        )
        return
    }
    val hitTargets = controlCenterHitTargets(brand)
    var selectedTarget by remember { mutableStateOf<ControlCenterHitTarget?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Kontrol paneli", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        if (brand == ThemeBrand.HUAWEI) {
            item { VolumePopupEditor(state = state, themes = controlThemes, chooseImage = chooseImage) }
        }
        item {
            ControlCenterReferenceImage(
                hitTargets = hitTargets,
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

/** MIUI hızlı ayar kutucukları: ekran görüntüsündeki gibi kutucuk ızgarası. */
@Composable
fun XiaomiTilesPage(
    state: EditorState,
    themes: List<AppThemeInfo>,
    chooseImage: (String, List<String>) -> Unit,
    decodeDrawable: (String, String) -> Bitmap?,
) {
    val specs = controlCenterColorSpecs(ThemeBrand.XIAOMI)
    val panelSpecs = specs.take(2)
    val tileSpecs = specs.drop(2)
    var selectedTile by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Kontrol paneli", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Panel", fontWeight = FontWeight.SemiBold)
                    panelSpecs.filter { spec ->
                        controlCenterTargets(themes, spec).isNotEmpty()
                    }.forEach { spec ->
                        HexColorField(
                            value = controlCenterColor(state, themes, spec),
                            onValueChange = { value -> setControlCenterColor(state, themes, spec, value) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(spec.title) },
                        )
                    }
                }
            }
        }
        item {
            Text(
                "${XIAOMI_TILES.size} kutucuk · kaynağında görseli olmayan kutucukta yalnız renk düzenlenir",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        XIAOMI_TILES.chunked(3).forEach { row ->
            item(key = "tile-row-${row.first().title}") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { tile ->
                        val matched = matchTileDrawables(state.systemUiDrawables, tile)
                        val preview = matched.firstOrNull()?.let { path ->
                            remember(path) { decodeDrawable(SYSTEM_UI_COMPONENT, path) }
                        }
                        val selected = selectedTile == tile.title
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTile = tile.title },
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(8.dp)
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                2.dp,
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(8.dp),
                                            )
                                        } else {
                                            Modifier
                                        },
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TileIconPreview(preview = preview, title = tile.title)
                                Text(
                                    tile.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    if (matched.isEmpty()) "görsel yok" else "${matched.size} görsel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        selectedTile?.let { title ->
            val tile = XIAOMI_TILES.first { it.title == title }
            item(key = "tile-inspector-$title") {
                XiaomiTileInspector(
                    state = state,
                    themes = themes,
                    title = title,
                    drawables = matchTileDrawables(state.systemUiDrawables, tile).take(50),
                    colorSpecs = tileSpecs,
                    chooseImage = chooseImage,
                    decodeDrawable = decodeDrawable,
                )
            }
        }
    }
}

@Composable
private fun TileIconPreview(preview: Bitmap?, title: String) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (preview != null) {
            Image(
                bitmap = preview.asImageBitmap(),
                contentDescription = "$title kutucuk ikonu",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(8.dp),
            )
        } else {
            Text(
                title.firstOrNull()?.toString() ?: "?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun XiaomiTileInspector(
    state: EditorState,
    themes: List<AppThemeInfo>,
    title: String,
    drawables: List<String>,
    colorSpecs: List<ControlCenterColorSpec>,
    chooseImage: (String, List<String>) -> Unit,
    decodeDrawable: (String, String) -> Bitmap?,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (drawables.isEmpty()) {
                Text(
                    "Bu kutucuğun görseli kaynak temada bulunamadı; renkleri aşağıdan düzenleyebilirsin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text("Kutucuk görselleri", fontWeight = FontWeight.SemiBold)
                drawables.forEach { path ->
                    val key = appBackgroundKey(SYSTEM_UI_COMPONENT, path)
                    val replaced = state.appBackgroundOverrides.containsKey(key)
                    val preview = remember(path, replaced) {
                        if (replaced) null else decodeDrawable(SYSTEM_UI_COMPONENT, path)
                    }
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TileIconPreview(preview = preview, title = path)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    path.substringAfterLast('/'),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    if (replaced) "Yeni görsel seçildi" else "Özgün görsel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(onClick = { chooseImage(SYSTEM_UI_COMPONENT, listOf(path)) }) {
                                Text(if (replaced) "Değiştir" else "Dosya ekle")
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
            }
            colorSpecs.filter { spec ->
                controlCenterTargets(themes, spec).isNotEmpty()
            }.forEach { spec ->
                HexColorField(
                    value = controlCenterColor(state, themes, spec),
                    onValueChange = { value -> setControlCenterColor(state, themes, spec, value) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(spec.title) },
                )
            }
        }
    }
}










