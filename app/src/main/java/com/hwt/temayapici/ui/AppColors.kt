package com.hwt.temayapici.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import com.hwt.temayapici.editor.appTitle
import com.hwt.temayapici.model.AppThemeInfo
import com.hwt.temayapici.model.PopupImageTarget
import com.hwt.temayapici.ui.common.HexColorField
import com.hwt.temayapici.util.SYSTEM_UI_COMPONENT
import com.hwt.temayapici.util.appBackgroundKey
import com.hwt.temayapici.util.colorOverrideKey
import com.hwt.temayapici.util.popupImageKey

@Composable
fun AppColorList(apps: List<AppThemeInfo>, onSelect: (AppThemeInfo) -> Unit) {
    var filter by remember { mutableStateOf("") }
    OutlinedTextField(filter, { filter = it }, Modifier.fillMaxWidth(), label = { Text("Paket ara") })
    Spacer(Modifier.height(8.dp))
    Text("Düzenlenebilir renk, arka plan veya kutucuk kaynağı içeren ${apps.size} paket listelenir.")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(
            apps.filter {
                it.component.hwtEntryName.contains(filter, true) ||
                    it.displayName?.contains(filter, true) == true
            },
            key = { it.component.hwtEntryName },
        ) { app ->
            Card(modifier = Modifier.fillMaxWidth().clickable { onSelect(app) }) {
                Column(Modifier.padding(12.dp)) {
                    Text(appTitle(app), fontWeight = FontWeight.SemiBold)
                    Text(
                        "${app.colors.size} renk kaynağı" +
                            if (app.backgroundResources.isNotEmpty()) {
                                if (app.component.hwtEntryName == SYSTEM_UI_COMPONENT) {
                                    " · ${app.backgroundResources.size} SystemUI görseli"
                                } else {
                                    " · ${app.backgroundResources.size} arka plan"
                                }
                            } else "",
                    )
                }
            }
        }
    }
}

@Composable
fun AppColorEditor(
    state: EditorState,
    app: AppThemeInfo,
    popupTargets: List<PopupImageTarget>,
    onBack: () -> Unit,
    editPopup: (PopupImageTarget) -> Unit,
    chooseBackground: (AppThemeInfo, String) -> Unit,
) {
    val isSystemUi = app.component.hwtEntryName == SYSTEM_UI_COMPONENT
    OutlinedButton(onClick = onBack) { Text("Paket listesine dön") }
    Spacer(Modifier.height(8.dp))
    Text("Renkler bu paketteki tüm theme.xml / theme_values.xml kaynaklarına uygulanır.")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (app.backgroundResources.isNotEmpty()) {
            item(key = "background-title") {
                Text(
                    if (isSystemUi) "SystemUI düzenlenebilir görselleri" else "Arka plan görselleri",
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            item(key = "background-help") {
                Text(
                    if (isSystemUi) {
                        "Hızlı ayarlar, parlaklık, ses ve medya gibi pop-up olmayan SystemUI drawable kaynakları burada değiştirilebilir."
                    } else {
                        "Bu uygulamanın desteklediği arka plan kaynaklarına kendi fotoğrafınızı yerleştirebilirsiniz."
                    },
                )
            }
            items(app.backgroundResources, key = { "background-$it" }) { resourcePath ->
                val key = appBackgroundKey(app.component.hwtEntryName, resourcePath)
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(resourcePath, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(if (state.appBackgroundOverrides.containsKey(key)) "Fotoğraf seçildi" else "Fotoğraf seçilmedi")
                        }
                        OutlinedButton(onClick = { chooseBackground(app, resourcePath) }) {
                            Text(if (state.appBackgroundOverrides.containsKey(key)) "Değiştir" else "Fotoğraf seç")
                        }
                        if (state.appBackgroundOverrides.containsKey(key)) {
                            Spacer(Modifier.width(6.dp))
                            OutlinedButton(onClick = { state.appBackgroundOverrides.remove(key) }) { Text("Kaldır") }
                        }
                    }
                }
            }
            item(key = "color-title") { HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp)) }
        }
        if (popupTargets.isNotEmpty()) {
            item(key = "popup-title") {
                Text("Kutucuklar", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
            }
            items(popupTargets, key = { target -> "popup-${popupImageKey(target.componentEntryName, target.resourcePath)}" }) { target ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            target.resourcePath,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OutlinedButton(onClick = { editPopup(target) }) {
                            Text("Düzenle")
                        }
                    }
                }
            }
            item(key = "popup-divider") { HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp)) }
        }
        itemsIndexed(app.colors, key = { index, color -> "${color.name}#$index" }) { _, color ->
            val key = colorOverrideKey(app.component.hwtEntryName, color.xmlPath, color.name)
            HexColorField(
                value = state.appColorOverrides[key] ?: color.value,
                onValueChange = { state.appColorOverrides[key] = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(color.name) },
                supportingText = { Text("${color.xmlPath} · Özgün: ${color.value}") },
                singleLine = true,
            )
        }
    }
}
