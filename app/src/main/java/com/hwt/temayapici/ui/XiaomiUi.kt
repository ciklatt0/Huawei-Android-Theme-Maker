package com.hwt.temayapici.ui

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hwt.temayapici.R
import com.hwt.temayapici.editor.EditorState
import com.hwt.temayapici.model.XiaomiPluginKind
import com.hwt.temayapici.model.XiaomiPluginResource
import com.hwt.temayapici.model.XiaomiPluginTarget
import com.hwt.temayapici.ui.common.FileChoice
import com.hwt.temayapici.ui.common.HexColorField
import com.hwt.temayapici.util.xiaomiPluginColorKey
import com.hwt.temayapici.util.xiaomiPluginFileKey

@Composable
fun XiaomiPluginsPage(
    state: EditorState,
    editPlugin: (XiaomiPluginTarget) -> Unit,
    chooseArchive: (XiaomiPluginKind) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Xiaomi eklentileri", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Varsayılan Xiaomi eklenti görselleri uygulamaya gömülmez. Aşağıdaki görsel yalnızca seçim önizlemesidir ve dışa aktarılmaz.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(XiaomiPluginKind.entries, key = { it.name }) { kind ->
            val target = state.xiaomiPlugins.firstOrNull { it.kind == kind }
                ?: XiaomiPluginTarget(
                    kind = kind,
                    pluginId = "placeholder",
                    outerEntryName = kind.defaultOuterEntryName,
                    available = false,
                )
            val selectedArchive = state.xiaomiPluginArchiveOverrides[kind]
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editPlugin(target) },
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.plugin_placeholder),
                        contentDescription = "${kind.title} için seçim önizlemesi",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(78.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(kind.title, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (target.available) {
                                "Kaynak: ${target.pluginId} · ${target.resources.size} dosya"
                            } else {
                                "Kaynakta hazır eklenti yok"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            if (selectedArchive == null) "Kendi eklentinizi seçebilirsiniz" else "Kullanıcı arşivi seçildi",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { editPlugin(target) }) { Text("Düzenle") }
                            OutlinedButton(onClick = { chooseArchive(kind) }) { Text("Arşiv seç") }
                        }
                    }
                }
            }
        }
        item {
            Text(
                "Saat, hava durumu ve takvim manifestleri kendi MIUI zaman güncellemelerini korur; seçilen fotoğraf bu mekaniklerle değiştirilmez.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun XiaomiPluginEditor(
    state: EditorState,
    target: XiaomiPluginTarget,
    onBack: () -> Unit,
    chooseArchive: (XiaomiPluginKind) -> Unit,
    chooseResourceFile: (XiaomiPluginResource) -> Unit,
) {
    val archive = state.xiaomiPluginArchiveOverrides[target.kind]
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            OutlinedButton(onClick = onBack) { Text("Eklenti listesine dön") }
        }
        item {
            Text(target.kind.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("${target.outerEntryName} · ${target.pluginId}")
            Spacer(Modifier.height(4.dp))
            Text(
                "Bu görsel yalnızca seçim önizlemesidir; kullanıcı bir dosya seçmedikçe MTZ içine yazılmaz.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Image(
                painter = painterResource(R.drawable.plugin_placeholder),
                contentDescription = "Eklenti placeholder önizlemesi",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(18.dp)),
            )
        }
        item {
            FileChoice(
                label = "Tam eklenti arşivi seç (ZIP)",
                value = archive,
                choose = { chooseArchive(target.kind) },
                clear = { state.xiaomiPluginArchiveOverrides.remove(target.kind) },
            )
        }
        if (target.resources.isEmpty()) {
            item {
                Text(
                    "Kaynak MTZ bu eklentinin iç dosyalarını listelemiyor. Tam eklenti arşivinizi seçerek ekleyebilirsiniz.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            item {
                Text("İç kaynaklar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Theme Studio benzeri düzenleme: görsel dosyaları seçebilir, XML renklerini paletten değiştirebilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(
                target.resources,
                key = { resource -> xiaomiPluginFileKey(resource.outerEntryName, resource.path) },
            ) { resource ->
                val fileKey = xiaomiPluginFileKey(resource.outerEntryName, resource.path)
                val selectedFile = state.xiaomiPluginFileOverrides[fileKey]
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(resource.path, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (resource.isImage) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (selectedFile == null) "Özgün görsel" else "Kullanıcı görseli seçildi",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedButton(onClick = { chooseResourceFile(resource) }) {
                                    Text(if (selectedFile == null) "Dosya ekle" else "Değiştir")
                                }
                                if (selectedFile != null) {
                                    Spacer(Modifier.width(6.dp))
                                    TextButton(onClick = { state.xiaomiPluginFileOverrides.remove(fileKey) }) {
                                        Text("Kaldır")
                                    }
                                }
                            }
                        }
                        resource.colors.forEach { color ->
                            val colorKey = xiaomiPluginColorKey(resource.outerEntryName, resource.path, color.name)
                            HexColorField(
                                value = state.xiaomiPluginColorOverrides[colorKey] ?: color.value,
                                onValueChange = { value -> state.xiaomiPluginColorOverrides[colorKey] = value },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(color.name) },
                                supportingText = { Text("Özgün: ${color.value}") },
                            )
                        }
                    }
                }
            }
        }
    }
}
