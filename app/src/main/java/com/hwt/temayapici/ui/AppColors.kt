package com.hwt.temayapici.ui

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hwt.temayapici.editor.EditorState
import com.hwt.temayapici.editor.appTitle
import com.hwt.temayapici.editor.applicationIconBitmap
import com.hwt.temayapici.editor.selectedWallpaperBitmap
import com.hwt.temayapici.model.AppThemeInfo
import com.hwt.temayapici.model.PopupImageTarget
import com.hwt.temayapici.ui.common.ColorPickerDialog
import com.hwt.temayapici.ui.common.HexColorField
import com.hwt.temayapici.util.SYSTEM_UI_COMPONENT
import com.hwt.temayapici.util.appBackgroundKey
import com.hwt.temayapici.util.colorOverrideKey
import com.hwt.temayapici.util.isValidHexColor
import com.hwt.temayapici.util.popupImageKey

@Composable
fun AppColorList(apps: List<AppThemeInfo>, onSelect: (AppThemeInfo) -> Unit) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("") }
    OutlinedTextField(filter, { filter = it }, Modifier.fillMaxWidth(), label = { Text("Uygulama ara") })
    Spacer(Modifier.height(8.dp))
    Text("Uygulamaları seçerek tek fotoğraf ve tek renk ayarlayabilirsin.")
    Spacer(Modifier.height(8.dp))
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(
            apps.filter {
                it.component.hwtEntryName.contains(filter, true) ||
                    it.displayName?.contains(filter, true) == true
            },
            key = { it.component.hwtEntryName },
        ) { app ->
            val icon = remember(app.component.hwtEntryName) {
                applicationIconBitmap(context, app.component.hwtEntryName)
            }
            Card(modifier = Modifier.fillMaxWidth().clickable { onSelect(app) }) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(bitmap = icon, size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(appTitle(app), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(
                                if (app.backgroundResources.isNotEmpty()) "${app.backgroundResources.size} arka plan" else null,
                                if (app.colors.isNotEmpty()) "renkler" else null,
                                if (app.component.hwtEntryName == SYSTEM_UI_COMPONENT) "sistem" else null,
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    chooseAllBackgrounds: (AppThemeInfo) -> Unit,
) {
    val context = LocalContext.current
    var advanced by remember { mutableStateOf(false) }
    var colorPickerOpen by remember { mutableStateOf(false) }
    var draftColor by remember(app.component.hwtEntryName) {
        mutableStateOf(app.colors.firstOrNull()?.value ?: "#FFFFFF")
    }

    val appIcon = remember(app.component.hwtEntryName) {
        applicationIconBitmap(context, app.component.hwtEntryName)
    }
    val photoUri = app.backgroundResources.firstNotNullOfOrNull { resourcePath ->
        state.appBackgroundOverrides[appBackgroundKey(app.component.hwtEntryName, resourcePath)]
    }
    val appliedColorCount = app.colors.count { color ->
        state.appColorOverrides.containsKey(
            colorOverrideKey(app.component.hwtEntryName, color.xmlPath, color.name),
        )
    }
    val appliedTextColor = app.colors.firstOrNull()?.let { color ->
        state.appColorOverrides[colorOverrideKey(app.component.hwtEntryName, color.xmlPath, color.name)] ?: color.value
    } ?: "#FFFFFF"
    val previewTextColor = runCatching { Color(android.graphics.Color.parseColor(appliedTextColor)) }
        .getOrDefault(Color.White)

    fun applyColor(color: String) {
        if (!isValidHexColor(color)) return
        app.colors.forEach { colorItem ->
            state.appColorOverrides[colorOverrideKey(app.component.hwtEntryName, colorItem.xmlPath, colorItem.name)] = color
        }
    }

    fun resetColors() {
        app.colors.forEach { colorItem ->
            state.appColorOverrides.remove(colorOverrideKey(app.component.hwtEntryName, colorItem.xmlPath, colorItem.name))
        }
    }

    OutlinedButton(onClick = onBack) { Text("← Uygulamalar") }
    Spacer(Modifier.height(8.dp))
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(bitmap = appIcon, size = 52.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(appTitle(app), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Fotoğraf ve renk seçimi bu uygulamaya uygulanır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Spacer(Modifier.height(10.dp))

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "phone-preview") {
            PackagePhonePreview(
                title = appTitle(app),
                icon = appIcon,
                photoUri = photoUri,
                textColor = previewTextColor,
            )
        }
        if (app.backgroundResources.isNotEmpty()) {
            item(key = "photo") {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Arka plan fotoğrafı", fontWeight = FontWeight.SemiBold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BackgroundPhoto(photoUri)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (photoUri != null) "Fotoğraf eklendi" else "Henüz fotoğraf yok",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    "Seçtiğin fotoğraf bu uygulamanın tüm arka planlarına koyulur.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { chooseAllBackgrounds(app) }) {
                                Text(if (photoUri != null) "Değiştir" else "Fotoğraf seç")
                            }
                            if (photoUri != null) {
                                OutlinedButton(onClick = {
                                    app.backgroundResources.forEach { resourcePath ->
                                        state.appBackgroundOverrides.remove(
                                            appBackgroundKey(app.component.hwtEntryName, resourcePath),
                                        )
                                    }
                                }) {
                                    Text("Kaldır")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (app.colors.isNotEmpty()) {
            item(key = "color") {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Renk", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Tek renk seç, hepsine uygula. ${app.colors.size} ayrı renk girmen gerekmez.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HexColorField(
                            value = draftColor,
                            onValueChange = { draftColor = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Uygulama rengi") },
                        )
                        if (!isValidHexColor(draftColor)) {
                            Text("Geçerli bir hex renk gir (örn. #3B82F6)", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { colorPickerOpen = true }) { Text("Palet") }
                            OutlinedButton(onClick = { applyColor(draftColor) }, enabled = isValidHexColor(draftColor)) {
                                Text("Uygula")
                            }
                            if (appliedColorCount > 0) {
                                OutlinedButton(onClick = { resetColors() }) { Text("Varsayılana dön") }
                            }
                        }
                        Text(
                            if (appliedColorCount > 0) "$appliedColorCount renk değiştirildi" else "Henüz renk değiştirilmedi",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (popupTargets.isNotEmpty()) {
            item(key = "popup") {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Kutucuklar", fontWeight = FontWeight.SemiBold)
                        popupTargets.forEach { target ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    target.resourcePath.substringAfterLast('/'),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                TextButton(onClick = { editPopup(target) }) { Text("Düzenle") }
                            }
                        }
                    }
                }
            }
        }

        item(key = "advanced-toggle") {
            TextButton(onClick = { advanced = !advanced }) {
                Text(if (advanced) "Gelişmişi gizle" else "Gelişmiş ayarlar")
            }
        }

        if (advanced) {
            if (app.backgroundResources.isNotEmpty()) {
                item(key = "advanced-photo-title") {
                    Text("Arka plan kaynakları", fontWeight = FontWeight.SemiBold)
                }
                items(app.backgroundResources, key = { "advanced-bg-$it" }) { resourcePath ->
                    val key = appBackgroundKey(app.component.hwtEntryName, resourcePath)
                    val uri = state.appBackgroundOverrides[key]
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            BackgroundPhoto(uri)
                            Spacer(Modifier.width(12.dp))
                            Text(resourcePath, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            OutlinedButton(onClick = { chooseBackground(app, resourcePath) }) { Text("Seç") }
                            if (uri != null) {
                                TextButton(onClick = { state.appBackgroundOverrides.remove(key) }) { Text("Kaldır") }
                            }
                        }
                    }
                }
            }
            if (app.colors.isNotEmpty()) {
                item(key = "advanced-color-title") {
                    Text("Tek tek renkler", fontWeight = FontWeight.SemiBold)
                }
                items(app.colors.count(), key = { "advanced-color-$it" }) { index ->
                    val color = app.colors[index]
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

        item(key = "bottom-space") { Spacer(Modifier.height(24.dp)) }
    }

    if (colorPickerOpen) {
        ColorPickerDialog(
            initialValue = draftColor,
            onValueSelected = { draftColor = it },
            onDismiss = { colorPickerOpen = false },
        )
    }
}

@Composable
private fun AppIcon(bitmap: android.graphics.Bitmap?, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Uygulama ikonu",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text("?", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BackgroundPhoto(uri: Uri?) {
    val context = LocalContext.current
    val bitmap = remember(uri) { uri?.let { selectedWallpaperBitmap(context, it, 160) } }
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Seçilen arka plan fotoğrafı",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PackagePhonePreview(
    title: String,
    icon: android.graphics.Bitmap?,
    photoUri: Uri?,
    textColor: Color,
) {
    val context = LocalContext.current
    val wallpaper = remember(photoUri) { photoUri?.let { selectedWallpaperBitmap(context, it, 360) } }
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Örnek telefon", fontWeight = FontWeight.SemiBold)
            Text(
                "Seçtiğin fotoğraf ve renk burada anında görünür.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF15171C)),
            ) {
                if (wallpaper != null) {
                    Image(
                        bitmap = wallpaper.asImageBitmap(),
                        contentDescription = "Paket arka planı önizlemesi",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.18f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppIcon(bitmap = icon, size = 44.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        title,
                        color = textColor,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
