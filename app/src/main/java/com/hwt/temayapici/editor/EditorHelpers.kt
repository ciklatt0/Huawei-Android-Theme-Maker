package com.hwt.temayapici.editor

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.Size
import com.hwt.temayapici.model.AppThemeInfo
import com.hwt.temayapici.model.LauncherIconSlot
import com.hwt.temayapici.model.TemplateComponent
import com.hwt.temayapici.model.ThemeBrand

fun queryLauncherSlots(context: Context): List<LauncherIconSlot> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    @Suppress("DEPRECATION")
    return context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        .mapNotNull { resolveInfo ->
            val activity = resolveInfo.activityInfo ?: return@mapNotNull null
            val fullActivityName = if (activity.name.startsWith('.')) activity.packageName + activity.name else activity.name
            LauncherIconSlot(
                entryName = fullActivityName,
                label = resolveInfo.loadLabel(context.packageManager).toString(),
                packageName = activity.packageName,
            )
        }
        .distinctBy { it.entryName }
        .sortedBy { it.label.lowercase() }
}

fun resolveApplicationLabels(
    context: Context,
    components: List<TemplateComponent>,
): Map<String, String> = components
    .asSequence()
    .filterNot { it.isFramework }
    .mapNotNull { component ->
        runCatching {
            @Suppress("DEPRECATION")
            val applicationInfo = context.packageManager.getApplicationInfo(component.hwtEntryName, 0)
            val label = context.packageManager.getApplicationLabel(applicationInfo).toString().trim()
            component.hwtEntryName to label
        }.getOrNull()
    }
    .filter { (_, label) -> label.isNotBlank() }
    .toMap()

fun appTitle(app: AppThemeInfo): String = app.displayName
    ?.takeIf { it.isNotBlank() && !it.equals(app.component.hwtEntryName, ignoreCase = true) }
    ?.let { "$it — ${app.component.hwtEntryName}" }
    ?: app.component.hwtEntryName

/**
 * İkon arşivlerindeki birincil anahtar uygulama paketidir. Huawei'de ayrıca
 * launcher aktivitesinin tam adı da (`entryName`) aynı görselle yazılır;
 * çünkü EMUI bazı kısayolları aktivite adına göre çözer.
 */
fun iconOverrideKey(slot: LauncherIconSlot, brand: ThemeBrand): String = slot.packageName

fun isOpenTypeFont(context: Context, uri: Uri): Boolean = runCatching {
    val header = ByteArray(4)
    val length = requireNotNull(context.contentResolver.openInputStream(uri)).use { input -> input.read(header) }
    if (length != header.size) return@runCatching false
    val tag = header.toString(Charsets.US_ASCII)
    (header[0] == 0.toByte() && header[1] == 1.toByte() && header[2] == 0.toByte() && header[3] == 0.toByte()) ||
        tag == "OTTO" || tag == "true" || tag == "typ1"
}.getOrDefault(false)

/** App icon used by the visual app-background picker cards. */
fun applicationIconBitmap(context: Context, packageName: String): Bitmap? = runCatching {
    drawableToBitmap(context.packageManager.getApplicationIcon(packageName), 96)
}.getOrNull()

fun launcherIconBitmap(context: Context, slot: LauncherIconSlot): Bitmap? = runCatching {
    val packageManager = context.packageManager
    val drawable = runCatching {
        packageManager.getActivityIcon(ComponentName(slot.packageName, slot.entryName))
    }.getOrElse {
        packageManager.getApplicationIcon(slot.packageName)
    }
    drawableToBitmap(drawable, 128)
}.getOrNull()

fun selectedIconBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
    context.contentResolver.loadThumbnail(uri, Size(160, 160), null)
}.getOrElse {
    runCatching {
        requireNotNull(context.contentResolver.openInputStream(uri)).use(BitmapFactory::decodeStream)
    }.getOrNull()
}

/** Decodes a gallery image at preview resolution without loading the full-size bitmap. */
fun selectedWallpaperBitmap(context: Context, uri: Uri, maxDimension: Int = 960): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
    val sample = maxOf(1, (maxOf(bounds.outWidth, bounds.outHeight) + maxDimension - 1) / maxDimension)
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, options)
    }
}.getOrNull()

fun drawableToBitmap(drawable: Drawable, targetSize: Int): Bitmap {
    val width = drawable.intrinsicWidth.coerceAtLeast(targetSize)
    val height = drawable.intrinsicHeight.coerceAtLeast(targetSize)
    val side = maxOf(width, height)
    return Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).also { bitmap ->
        drawable.setBounds(0, 0, side, side)
        drawable.draw(android.graphics.Canvas(bitmap))
    }
}

/** Reads one drawable bitmap out of a theme component archive. */
fun decodeThemeDrawable(
    repository: com.hwt.temayapici.data.ThemeRepository,
    components: List<TemplateComponent>,
    componentEntryName: String,
    resourcePath: String,
): Bitmap? = runCatching {
    val component = components.firstOrNull {
        it.hwtEntryName.equals(componentEntryName, ignoreCase = true)
    } ?: return@runCatching null
    repository.openComponent(component).use { input ->
        java.util.zip.ZipInputStream(input).use { archive ->
            var entry = archive.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name == resourcePath) {
                    val bytes = archive.readBytes()
                    return@runCatching BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
                archive.closeEntry()
                entry = archive.nextEntry
            }
            null
        }
    }
}.getOrNull()

/**
 * Seçili duvar kağıtlarını Theme Manager'a ihtiyaç duymadan doğrudan
 * sisteme uygular. Renk/ikon/font sistem izniyle değişmez; ama duvar
 * kağıdı her ROM'da çalışır. Başarıda null, hatada mesaj döner.
 */
fun applyWallpapersDirectly(context: Context, home: Uri?, lock: Uri?): String? {
    if (home == null && lock == null) return "Önce Tema sayfasından duvar kağıdı seçin."
    return runCatching {
        val wallpapers = WallpaperManager.getInstance(context)
        home?.let { uri ->
            requireNotNull(context.contentResolver.openInputStream(uri)) { "Duvar kağıdı açılamadı." }
                .use { input ->
                    wallpapers.setStream(input, null, true, WallpaperManager.FLAG_SYSTEM)
                }
        }
        lock?.let { uri ->
            requireNotNull(context.contentResolver.openInputStream(uri)) { "Kilit duvar kağıdı açılamadı." }
                .use { input ->
                    wallpapers.setStream(input, null, true, WallpaperManager.FLAG_LOCK)
                }
        }
    }.exceptionOrNull()?.let { "Duvar kağıdı uygulanamadı: ${it.message ?: it.javaClass.simpleName}" }
}
