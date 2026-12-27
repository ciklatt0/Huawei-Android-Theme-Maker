package com.hwt.temayapici.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hwt.temayapici.editor.EditorState

@Composable
fun ExportPage(
    state: EditorState,
    startExport: () -> Unit,
    openThemesApp: (() -> Unit)? = null,
    applyWallpapers: (() -> Unit)? = null,
) {
    Text("Uygula düğmesi, seçtiğiniz HWT kopyasını düzenleyip sonucu otomatik olarak ilgili tema klasörüne kaydeder.")
    Spacer(Modifier.height(12.dp))
    Text("Klasör seçmeniz gerekmez.")
    Spacer(Modifier.height(8.dp))
    Button(onClick = startExport, enabled = !state.exporting && state.components.isNotEmpty()) {
        Text(if (state.exporting) "Uygulanıyor…" else "Uygula")
    }
    if ((state.homeWallpaper != null || state.lockWallpaper != null) && applyWallpapers != null) {
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = applyWallpapers, enabled = !state.exporting) {
            Text("Duvar kağıtlarını hemen uygula")
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Duvar kağıtları Theme Manager beklenmeden doğrudan uygulanır.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (state.exporting) {
        Spacer(Modifier.height(12.dp))
        CircularProgressIndicator()
        Text("${state.exportProgress.first} / ${state.exportProgress.second} dosya hazırlandı")
    }
    state.exportResult?.let {
        Spacer(Modifier.height(12.dp))
        Text(it, color = if (it.startsWith("Kaydedildi")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        if (it.startsWith("Kaydedildi") && openThemesApp != null) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = openThemesApp) {
                Text("Temalar uygulamasında aç")
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Listede yoksa Temalar içindeki İçe aktar bölümünden dosyayı seçin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

