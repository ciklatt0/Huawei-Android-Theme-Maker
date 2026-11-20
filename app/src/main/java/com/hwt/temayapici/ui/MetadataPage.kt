package com.hwt.temayapici.ui

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hwt.temayapici.editor.EditorState
import com.hwt.temayapici.editor.selectedWallpaperBitmap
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
        item { WallpaperPreviewRow(homeUri = state.homeWallpaper, lockUri = state.lockWallpaper) }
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

@Composable
private fun WallpaperPreviewRow(homeUri: Uri?, lockUri: Uri?) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Duvar kağıdı önizlemesi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "Anlık",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WallpaperPreviewTile(
                    title = "Ana ekran",
                    uri = homeUri,
                    showClock = false,
                    modifier = Modifier.weight(1f),
                )
                WallpaperPreviewTile(
                    title = "Kilit ekranı",
                    uri = lockUri,
                    showClock = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun WallpaperPreviewTile(
    title: String,
    uri: Uri?,
    showClock: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bitmap = remember(uri) { uri?.let { selectedWallpaperBitmap(context, it) } }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 16f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1B1C20)),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "$title duvar kağıdı önizlemesi",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.24f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.36f),
                                ),
                            ),
                        ),
                )
                if (showClock) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(top = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            "09:41",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Light,
                        )
                        Text(
                            "Kaydırarak aç",
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            } else {
                Text(
                    "Görsel seçilmedi",
                    color = Color.White.copy(alpha = 0.66f),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        Text(
            text = if (uri == null) title else "$title ✓",
            style = MaterialTheme.typography.labelMedium,
            color = if (uri == null) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.primary
            },
            maxLines = 1,
        )
    }
}
