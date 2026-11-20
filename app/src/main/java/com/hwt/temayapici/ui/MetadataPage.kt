package com.hwt.temayapici.ui

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hwt.temayapici.editor.EditorState
import com.hwt.temayapici.model.ThemeBrand
import com.hwt.temayapici.ui.common.FileChoice

@Composable
fun MetadataPage(
    state: EditorState,
    brand: ThemeBrand?,
    chooseHome: () -> Unit,
    chooseLock: () -> Unit,
) {
    val formatName = brand?.shortFormatName ?: "tema"
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                "Uygulama açılırken telefonda erişebildiği mevcut $formatName paketini otomatik bulur, geçici bir kopyasını oluşturur ve yalnızca bu kopyayı düzenler.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        item {
            if (state.sourcePackageName == null) {
                Text("Mevcut $formatName paketi aranıyor…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(
                    "Otomatik seçilen kaynak: ${state.sourcePackageName} · ${state.components.size} paket",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        item {
            OutlinedTextField(
                value = state.title,
                onValueChange = { state.title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Tema adı") },
                singleLine = true,
            )
        }
        item {
            FileChoice("Ana ekran arka planı", state.homeWallpaper, chooseHome) {
                state.homeWallpaper = null
            }
        }
        item {
            FileChoice("Kilit ekranı arka planı", state.lockWallpaper, chooseLock) {
                state.lockWallpaper = null
            }
        }
        item {
            OutlinedTextField(
                value = state.author,
                onValueChange = { state.author = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Yazar") },
                singleLine = true,
            )
        }
        item {
            OutlinedTextField(
                value = state.version,
                onValueChange = { state.version = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Sürüm") },
                singleLine = true,
            )
        }
    }
}
