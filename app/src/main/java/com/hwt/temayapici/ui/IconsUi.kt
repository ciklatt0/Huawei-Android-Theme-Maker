package com.hwt.temayapici.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hwt.temayapici.R
import com.hwt.temayapici.editor.EditorState
import com.hwt.temayapici.editor.iconOverrideKey
import com.hwt.temayapici.editor.launcherIconBitmap
import com.hwt.temayapici.editor.selectedIconBitmap
import com.hwt.temayapici.editor.selectedWallpaperBitmap
import com.hwt.temayapici.model.IconFrameStyle
import com.hwt.temayapici.model.LauncherIconSlot
import com.hwt.temayapici.model.ThemeBrand
import com.hwt.temayapici.ui.common.HexColorField

private fun frameClipShape(style: IconFrameStyle?): Shape = when (style) {
    null -> RoundedCornerShape(12.dp)
    IconFrameStyle.NONE -> RoundedCornerShape(0.dp)
    IconFrameStyle.SQUARE -> RoundedCornerShape(0.dp)
    IconFrameStyle.ROUNDED -> RoundedCornerShape(12.dp)
    IconFrameStyle.CIRCLE -> CircleShape
    IconFrameStyle.SQUIRCLE -> RoundedCornerShape(22.dp)
    IconFrameStyle.CUSTOM -> RoundedCornerShape(12.dp)
}

@Composable
fun IconsPage(
    state: EditorState,
    brand: ThemeBrand,
    chooseIcon: (LauncherIconSlot) -> Unit,
    chooseFrame: () -> Unit,
    onFrameStyleChange: (IconFrameStyle?) -> Unit,
    onFrameColorChange: (String) -> Unit,
    iconFrameOutline: Boolean,
    onFrameOutlineChange: (Boolean) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var showFrameSettings by remember { mutableStateOf(false) }
    val visibleSlots = state.launcherSlots.filter { slot ->
        query.isBlank() || slot.label.contains(query, ignoreCase = true) || slot.packageName.contains(query, ignoreCase = true)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Uygulama ikonları", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        item {
            Text(
                "Mevcut uygulama ikonunu koruyabilir veya ${brand.shortFormatName} için yeni bir PNG seçebilirsiniz. Şekil sadece kırpar; çizgi ve arka plan kartı varsayılan olarak kapalıdır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            IconFrameEditor(
                brand = brand,
                style = state.iconFrameStyle,
                customImage = state.iconFrameImage,
                frameColor = state.iconFrameColor,
                drawOutline = iconFrameOutline,
                showFrameOptions = showFrameSettings,
                chooseCustomImage = chooseFrame,
                onStyleChange = onFrameStyleChange,
                onColorChange = onFrameColorChange,
                onOutlineChange = onFrameOutlineChange,
                onToggleFrameOptions = { showFrameSettings = !showFrameSettings },
            )
        }
        item {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("İkon opaklığı", fontWeight = FontWeight.SemiBold)
                Slider(
                    value = state.iconOpacity,
                    onValueChange = { state.iconOpacity = it },
                    valueRange = 0f..100f,
                    steps = 20,
                )
                Text(
                    "${state.iconOpacity.toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            IconPhonePreview(
                state = state,
                brand = brand,
                frameStyle = state.iconFrameStyle,
                frameColor = state.iconFrameColor,
                drawOutline = iconFrameOutline,
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Uygulama ya da paket ara") },
                singleLine = true,
            )
        }
        if (state.launcherSlots.isEmpty()) {
            item { Text("Bu telefonda launcher kısayolu bulunamadı.") }
        } else {
            item {
                Text(
                    "${visibleSlots.size} uygulama gösteriliyor · çıktı PNG 192 × 192",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            items(visibleSlots, key = { it.entryName }) { slot ->
                IconMappingCard(
                    slot = slot,
                    brand = brand,
                    selectedIcon = state.iconOverrides[iconOverrideKey(slot, brand)],
                    onChoose = { chooseIcon(slot) },
                )
            }
        }
    }
}

@Composable
fun IconFrameEditor(
    brand: ThemeBrand,
    style: IconFrameStyle?,
    customImage: Uri?,
    frameColor: String,
    drawOutline: Boolean,
    showFrameOptions: Boolean,
    chooseCustomImage: () -> Unit,
    onStyleChange: (IconFrameStyle?) -> Unit,
    onColorChange: (String) -> Unit,
    onOutlineChange: (Boolean) -> Unit,
    onToggleFrameOptions: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("İkon şekli", fontWeight = FontWeight.SemiBold)
            Text(
                when {
                    style == IconFrameStyle.NONE ->
                        "\"Yok\" varsayılandır: şekil uygulanmaz, seçtiğin PNG ham görsel olarak yazılır."

                    brand == ThemeBrand.HUAWEI ->
                        "Şekil sadece ikonu kırpar; arka plan kartı ve kontur çizgisi eklenmez."

                    else ->
                        "Şekil seçtiğin PNG'ye işlenir; arka plan kartı ve kontur çizgisi eklenmez."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val previewColor = runCatching {
                Color(android.graphics.Color.parseColor(frameColor))
            }.getOrDefault(Color(0xFF8AB4F8))
                .takeIf { it.alpha > 0.01f } ?: Color(0xFF8AB4F8)
            val previewShape = frameClipShape(style)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(previewShape)
                        .background(Color.Transparent)
                        .then(
                            if (drawOutline && style != null && style != IconFrameStyle.NONE) {
                                Modifier.border(2.dp, previewColor, previewShape)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Aa",
                        color = previewColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Şekil önizlemesi", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "Şekil kırpar; çizgi ayrı bir ayardır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            listOf(
                IconFrameStyle.NONE to IconFrameStyle.NONE.title,
                null to "Kaynak şekli",
                IconFrameStyle.SQUARE to IconFrameStyle.SQUARE.title,
                IconFrameStyle.ROUNDED to IconFrameStyle.ROUNDED.title,
                IconFrameStyle.CIRCLE to IconFrameStyle.CIRCLE.title,
                IconFrameStyle.SQUIRCLE to IconFrameStyle.SQUIRCLE.title,
            ).chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { (option, title) ->
                        val selected = style == option
                        if (selected) {
                            Button(
                                onClick = { onStyleChange(option) },
                                modifier = Modifier.weight(1f),
                            ) { Text(title) }
                        } else {
                            OutlinedButton(
                                onClick = { onStyleChange(option) },
                                modifier = Modifier.weight(1f),
                            ) { Text(title) }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (style != IconFrameStyle.NONE) {
                    OutlinedButton(onClick = chooseCustomImage) {
                        Text(if (customImage == null) "Özel şeffaf PNG" else "Özel PNG değiştir")
                    }
                }
                if (style != null) {
                    TextButton(onClick = { onStyleChange(null) }) { Text("Kaldır") }
                }
            }
            TextButton(onClick = onToggleFrameOptions) {
                Text(if (showFrameOptions) "Çerçeve ayarlarını gizle" else "Çerçeve ayarları (gelişmiş)")
            }
            if (showFrameOptions && style != IconFrameStyle.NONE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Çerçeve çiz", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Açıkken ince kontur ve arka plan kartı eklenir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = drawOutline, onCheckedChange = onOutlineChange)
                }
                if (style != null && drawOutline) {
                    HexColorField(
                        value = frameColor,
                        onValueChange = onColorChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Çerçeve rengi") },
                        supportingText = { Text("İnce bir kontur çizilir. Şeffaf renk çizgiyi gizler.") },
                    )
                }
            }
        }
    }
}

/** Theme Studio'daki canlı ikon alanından esinlenen, dışa aktarılmayan cihaz önizlemesi. */
@Composable
fun IconPhonePreview(
    state: EditorState,
    brand: ThemeBrand,
    frameStyle: IconFrameStyle?,
    frameColor: String,
    drawOutline: Boolean,
) {
    val context = LocalContext.current
    val previewSlots = state.launcherSlots.take(6)
    val wallpaperImage = remember(state.homeWallpaper) {
        state.homeWallpaper?.let { uri ->
            selectedWallpaperBitmap(context, uri)?.asImageBitmap()
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(218.dp)
                .clip(RoundedCornerShape(24.dp)),
        ) {
            if (wallpaperImage != null) {
                Image(
                    bitmap = wallpaperImage,
                    contentDescription = "Seçilen ev duvar kâğıdı önizlemesi",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.theme_preview_placeholder),
                    contentDescription = "Geçici telefon önizleme arka planı",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.26f)),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Telefon önizlemesi",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "Geçici görsel",
                        color = Color.White.copy(alpha = 0.84f),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                if (previewSlots.isEmpty()) {
                    Text(
                        "Önizleme için uygulama kısayolları yükleniyor…",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    previewSlots.chunked(3).forEach { rowSlots ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowSlots.forEach { slot ->
                                PhonePreviewIcon(
                                    slot = slot,
                                    replacement = state.iconOverrides[iconOverrideKey(slot, brand)],
                                    context = context,
                                    frameStyle = frameStyle,
                                    frameColor = frameColor,
                                    drawOutline = drawOutline,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(3 - rowSlots.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhonePreviewIcon(
    slot: LauncherIconSlot,
    replacement: Uri?,
    context: Context,
    frameStyle: IconFrameStyle? = null,
    frameColor: String = "#00000000",
    drawOutline: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val icon = remember(slot.entryName, replacement) {
        replacement?.let { selectedIconBitmap(context, it) } ?: launcherIconBitmap(context, slot)
    }
    val outlineColor = runCatching { Color(android.graphics.Color.parseColor(frameColor)) }
        .getOrDefault(Color.Transparent)
        .takeIf { it.alpha > 0.01f }
    val previewShape = frameClipShape(frameStyle)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(previewShape)
                .background(Color.Transparent)
                .then(
                    if (drawOutline && frameStyle != IconFrameStyle.NONE && outlineColor != null) {
                        Modifier.border(2.dp, outlineColor, previewShape)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon.asImageBitmap(),
                    contentDescription = "${slot.label} önizleme ikonu",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(4.dp),
                )
            }
        }
        Text(
            slot.label,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun IconMappingCard(
    slot: LauncherIconSlot,
    brand: ThemeBrand,
    selectedIcon: Uri?,
    onChoose: () -> Unit,
) {
    val context = LocalContext.current
    val existingIcon = remember(slot.entryName) { launcherIconBitmap(context, slot) }
    val replacementIcon = selectedIcon?.let { uri ->
        remember(uri) { selectedIconBitmap(context, uri) }
    }
    Card(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconSlot(
                    title = "Şu an",
                    bitmap = existingIcon,
                    onClick = null,
                )
                Text("→", fontSize = 26.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconSlot(
                    title = "Yeni",
                    bitmap = replacementIcon,
                    onClick = onChoose,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(slot.label, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (selectedIcon == null) "Yeni ikon eklemek için + alanına dokunun" else "Yeni ikon seçildi · değiştirmek için dokunun",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "${brand.shortFormatName} çıktısı: PNG · 192 × 192",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    slot.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun IconSlot(title: String, bitmap: Bitmap?, onClick: (() -> Unit)?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "$title ikon",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                )
            } else {
                Text("+", fontSize = 32.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}


