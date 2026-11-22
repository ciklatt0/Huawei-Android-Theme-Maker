package com.hwt.temayapici.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hwt.temayapici.editor.EditorState
import com.hwt.temayapici.model.PopupColorGroup
import com.hwt.temayapici.model.PopupCorner
import com.hwt.temayapici.model.PopupDecoration
import com.hwt.temayapici.model.PopupImageTarget
import com.hwt.temayapici.ui.common.HexColorField
import com.hwt.temayapici.util.popupImageKey

@Composable
fun PopupPage(
    state: EditorState,
    editDrawable: (PopupImageTarget) -> Unit,
    chooseCorner: (PopupCorner) -> Unit,
) {
    var drawableFilter by remember { mutableStateOf("") }
    val filteredDrawables = state.popupTargets.filter { target ->
        target.componentEntryName.contains(drawableFilter, ignoreCase = true) ||
            target.resourcePath.contains(drawableFilter, ignoreCase = true)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Pop-up Ayarları",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Her pop-up için ayrı arka plan rengi ve köşe fotoğrafı seçebilirsiniz. " +
                        "Boş bırakılan alanlar orijinal drawable'ı korur.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Köşe fotoğrafları (genel)",
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PopupCorner.entries.forEach { corner ->
                        val selected = state.popupCornerImages.containsKey(corner)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                corner.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            OutlinedButton(
                                onClick = { chooseCorner(corner) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(if (selected) "Değiştir" else "Seç")
                            }
                            if (selected) {
                                TextButton(
                                    onClick = { state.popupCornerImages.remove(corner) },
                                ) {
                                    Text("Kaldır")
                                }
                            }
                        }
                    }
                }
            }
        }
        item { HorizontalDivider() }
        item {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Kare düzenleyicisi (${filteredDrawables.size}/${state.popupTargets.size})",
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Her görsel için arka plan rengi ve köşe fotoğrafı seçin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            OutlinedTextField(
                value = drawableFilter,
                onValueChange = { drawableFilter = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                label = { Text("Paket veya görsel ara") },
                singleLine = true,
            )
        }
        items(
            count = filteredDrawables.size,
            key = { index -> popupImageKey(filteredDrawables[index].componentEntryName, filteredDrawables[index].resourcePath) },
        ) { index ->
            val target = filteredDrawables[index]
            val key = popupImageKey(target.componentEntryName, target.resourcePath)
            val hasDecoration = state.popupDecorations.containsKey(key)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(target.componentEntryName, fontWeight = FontWeight.SemiBold)
                            Text(
                                target.resourcePath,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = { editDrawable(target) },
                            modifier = Modifier.width(120.dp),
                        ) {
                            Text(if (hasDecoration) "Düzenle" else "Düzenle")
                        }
                    }
                }
            }
        }
        if (filteredDrawables.isEmpty() && drawableFilter.isNotBlank()) {
            item {
                Text(
                    "Eşleşen görsel bulunamadı.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
    }
}

@Composable
fun PopupDrawableEditor(
    state: EditorState,
    target: PopupImageTarget,
    onBack: () -> Unit,
    chooseCorner: (PopupImageTarget, PopupCorner) -> Unit,
) {
    val key = popupImageKey(target.componentEntryName, target.resourcePath)
    val decoration = state.popupDecorations[key] ?: PopupDecoration()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = onBack) { Text("Geri") }
                Spacer(Modifier.weight(1f))
                Text(target.componentEntryName, fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            Text(target.resourcePath, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 14.dp))
        }
        item { HorizontalDivider() }
        item {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Kutu arka plan rengi", fontWeight = FontWeight.SemiBold)
                HexColorField(
                    value = decoration.backgroundColor.orEmpty(),
                    onValueChange = { color ->
                        state.popupDecorations[key] = decoration.copy(
                            backgroundColor = color.takeIf { it.isNotBlank() },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Renk kodu") },
                    supportingText = { Text("Boş bırakırsan orijinal drawable korunur.") },
                    singleLine = true,
                )
            }
        }
        item {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Köşe fotoğrafları", fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PopupCorner.entries.forEach { corner ->
                        val selected = decoration.cornerImages.containsKey(corner)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                corner.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            OutlinedButton(
                                onClick = { chooseCorner(target, corner) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(if (selected) "Değiştir" else "Seç")
                            }
                            if (selected) {
                                TextButton(
                                    onClick = {
                                        state.popupDecorations[key] = decoration.copy(
                                            cornerImages = decoration.cornerImages - corner,
                                        )
                                    },
                                ) {
                                    Text("Kaldır")
                                }
                            }
                        }
                    }
                }
            }
        }
        if (state.popupDecorations.containsKey(key)) {
            item {
                OutlinedButton(
                    onClick = { state.popupDecorations.remove(key) },
                    modifier = Modifier.padding(horizontal = 14.dp),
                ) {
                    Text("Özgün drawable'a dön")
                }
            }
        }
    }
}

@Composable
fun PopupColorField(state: EditorState, group: PopupColorGroup) {
    HexColorField(
        value = state.popupColorOverrides[group] ?: "",
        onValueChange = { value ->
            if (value.isBlank()) state.popupColorOverrides.remove(group) else state.popupColorOverrides[group] = value
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(group.title) },
        placeholder = { Text("Değiştirmemek için boş bırakın") },
        singleLine = true,
    )
}
