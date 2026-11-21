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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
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
import com.hwt.temayapici.editor.PopupElementCornerSelection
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text("Tüm uygulama ve framework pop-up'larına ortak tasarım uygulanır.")
        }
        item {
            Text("Kutu arka plan rengi", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            PopupColorField(state, PopupColorGroup.SURFACE)
        }
        item {
            Text("Köşe görselleri", fontWeight = FontWeight.SemiBold)
            Text("Seçilen fotoğraflar referanstaki gibi ortak pop-up kutusunun kenarlarına yerleştirilir.")
        }
        items(PopupCorner.entries, key = { it.name }) { corner ->
            val selected = state.popupCornerImages.containsKey(corner)
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(corner.title, fontWeight = FontWeight.SemiBold)
                        Text(if (selected) "Fotoğraf seçildi" else "Fotoğraf seçilmedi")
                    }
                    OutlinedButton(onClick = { chooseCorner(corner) }) {
                        Text(if (selected) "Değiştir" else "Fotoğraf seç")
                    }
                    if (selected) {
                        Spacer(Modifier.width(6.dp))
                        OutlinedButton(onClick = { state.popupCornerImages.remove(corner) }) { Text("Kaldır") }
                    }
                }
            }
        }
        item { Text("Diğer pop-up renkleri", fontWeight = FontWeight.SemiBold) }
        PopupColorGroup.entries.filterNot { it == PopupColorGroup.SURFACE }.forEach { group ->
            item(key = "popup-color-${group.name}") { PopupColorField(state, group) }
        }
        item { HorizontalDivider() }
        item {
            Text("Kare düzenleyicisi (${filteredDrawables.size}/${state.popupTargets.size})", fontWeight = FontWeight.SemiBold)
            Text("Her kaynakta yalnızca yuvarlatılmış kare rengi ve dört köşe fotoğrafı düzenlenir.")
        }
        item {
            OutlinedTextField(
                value = drawableFilter,
                onValueChange = { drawableFilter = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Paket veya görsel ara") },
                singleLine = true,
            )
        }
        items(filteredDrawables, key = { popupImageKey(it.componentEntryName, it.resourcePath) }) { target ->
            val key = popupImageKey(target.componentEntryName, target.resourcePath)
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(target.componentEntryName, fontWeight = FontWeight.SemiBold)
                        Text(target.resourcePath, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(onClick = { editDrawable(target) }) {
                        Text(if (state.popupDecorations.containsKey(key)) "Düzenle" else "Kareyi düzenle")
                    }
                }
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            OutlinedButton(onClick = onBack) { Text("Görsel listesine dön") }
        }
        item {
            Text(target.componentEntryName, fontWeight = FontWeight.SemiBold)
            Text(target.resourcePath)
        }
        item {
            Text("Kare düzenleyicisi", fontWeight = FontWeight.SemiBold)
            Text("Asıl drawable görseli değiştirilmez. Yalnızca arka plandaki yuvarlatılmış kare ve seçtiğiniz köşe fotoğrafları yazılır.")
        }
        item {
            HexColorField(
                value = decoration.backgroundColor.orEmpty(),
                onValueChange = { color ->
                    state.popupDecorations[key] = decoration.copy(
                        backgroundColor = color.takeIf { it.isNotBlank() },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Kutu arka plan rengi") },
                supportingText = { Text("Boş bırakırsan orijinal drawable korunur.") },
                singleLine = true,
            )
        }
        item { Text("Köşe fotoğrafları", fontWeight = FontWeight.SemiBold) }
        items(PopupCorner.entries, key = { it.name }) { corner ->
            val selected = decoration.cornerImages.containsKey(corner)
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(corner.title, fontWeight = FontWeight.SemiBold)
                        Text(if (selected) "Fotoğraf seçildi" else "Fotoğraf seçilmedi")
                    }
                    OutlinedButton(onClick = { chooseCorner(target, corner) }) {
                        Text(if (selected) "Değiştir" else "Fotoğraf seç")
                    }
                    if (selected) {
                        Spacer(Modifier.width(6.dp))
                        OutlinedButton(onClick = {
                            state.popupDecorations[key] = decoration.copy(
                                cornerImages = decoration.cornerImages - corner,
                            )
                        }) { Text("Kaldır") }
                    }
                }
            }
        }
        if (state.popupDecorations.containsKey(key)) {
            item {
                OutlinedButton(onClick = { state.popupDecorations.remove(key) }) {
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
