package com.hwt.temayapici.export

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import com.hwt.temayapici.data.MtzRepository
import java.io.File
import java.io.FileInputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

/** Direct local access to MIUI's public theme directories. */
object XiaomiThemesStorage {
    fun canRead(context: Context): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }

    fun canWrite(context: Context): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }

    fun requiresAllFilesAccess(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun allFilesAccessIntent(context: Context): Intent = Intent(
        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
        Uri.parse("package:${context.packageName}"),
    )

    fun createPendingFile(): File = File.createTempFile(
        "mtz-tema-",
        ".partial",
        themesFolder(),
    )

    fun publish(pendingFile: File, fileName: String): File {
        check(pendingFile.isFile && pendingFile.length() > 0L) {
            "Geçici MTZ dosyası oluşturulamadı."
        }
        val folders = themeFolders()
        val outputFile = File(folders.first(), fileName)
        runCatching {
            Files.move(
                pendingFile.toPath(),
                outputFile.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING,
            )
        }.getOrElse {
            Files.move(
                pendingFile.toPath(),
                outputFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
            )
        }
        check(outputFile.isFile && outputFile.length() > 0L) {
            "MTZ dosyası MIUI tema klasörüne taşınamadı."
        }
        outputFile.setReadable(true, false)
        // Telefonda MIUI/theme + MIUI/Themes ikisi birden varsa ROM sürümüne
        // göre Temalar uygulaması bunlardan yalnız birini tarar. Hangisinin
        // tarandığı cihaza göre değiştiği için çıktıyı var olan tüm tema
        // klasörlerine kopyala; biri görünmese öteki görünür.
        folders.drop(1).forEach { folder ->
            runCatching {
                val mirror = File(folder, fileName)
                outputFile.copyTo(mirror, overwrite = true)
                mirror.setReadable(true, false)
            }
        }
        return outputFile
    }

    fun notifyCreated(context: Context, outputFile: File) {
        // Birincil dosya + varsa diğer klasördeki aynaları tara.
        val targets = (listOf(outputFile) + themeFolders().map { File(it, outputFile.name) })
            .distinctBy { it.absolutePath.lowercase() }
            .filter { it.isFile }
        targets.forEach { file ->
            file.setReadable(true, false)
            MediaScannerConnection.scanFile(
                context,
                arrayOf(file.absolutePath),
                arrayOf("application/zip"),
                null,
            )
        }
        // Theme Manager, MediaStore taramasıyla yetinmeyip kendi klasör
        // izleyicisini kullanır. Dosya doğru klasörde olsa bile liste,
        // klasör tarama yayını gönderilmeden yenilenmez. Üç tetikleyici de
        // zararsızdır; ROM hangisini dinliyorsa o işe yarar.
        runCatching {
            context.sendBroadcast(
                Intent("miui.intent.action.MEDIA_SCANNER_SCAN_FOLDER").apply {
                    putExtra("miui.intent.extra.EXTRA_FILE_PATH", outputFile.parent)
                },
            )
        }
        runCatching {
            context.sendBroadcast(
                Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE).apply {
                    data = Uri.fromFile(outputFile)
                },
            )
        }
    }

    /**
     * Finds the most useful base theme automatically.
     *
     * A previous export is also an MTZ and is usually newer than the vendor
     * theme. Picking only by modification time therefore made the next run
     * use a tiny, already-edited archive (often with only a couple of icons).
     * Prefer the device's plural source folder, then score the actual MTZ
     * structure and use the timestamp only as a tie-breaker. This keeps the
     * full device theme as the editing source.
     */
    fun findCurrentMtz(): File? {
        val candidates = findMtzCandidates()
            .mapNotNull { file -> mtzCandidateScore(file)?.let { score -> file to score } }

        // The phone can contain the vendor/base MTZ in MIUI/Themes and a
        // previously exported copy in MIUI/theme.  Both archives may have
        // the same complete ZIP shape, so a content score alone can select
        // our own previous output (and carry its selected icon/wallpaper
        // overrides into the next project).  Prefer the plural Themes
        // directory as the device's source when it exists; fall back to the
        // lowercase directory on ROMs that only expose that one.
        return candidates.maxWithOrNull(
            compareBy<Pair<File, Int>> { sourceFolderPriority(it.first) }
                .thenBy { it.second }
                .thenBy { it.first.lastModified() },
        )?.first
    }

    private fun sourceFolderPriority(file: File): Int = when {
        file.parentFile?.name == "Themes" -> 3
        file.parentFile?.name.equals("themes", ignoreCase = true) -> 2
        file.parentFile?.name == "theme" -> 1
        else -> 0
    }

    private fun mtzCandidateScore(file: File): Int? = runCatching<Int?> {
        ZipFile(file).use { outer ->
            val names = outer.entries().asSequence()
                .filterNot { it.isDirectory }
                .map { MtzRepository.normalizeMtzEntryName(it.name).lowercase() }
                .toSet()
            if ("description.xml" !in names || "icons" !in names) return@use null

            var score = 10_000
            if ("com.miui.home" in names) score += 2_000
            if (names.any { it == "preview" || it.startsWith("preview/") }) score += 500
            if (names.any { it == "wallpaper" || it.startsWith("wallpaper/") }) score += 250

            // The icon archive is the best signal that this is a real vendor
            // base theme rather than an older export containing only selected
            // overrides. Count nested entries without extracting the archive.
            outer.getEntry("icons")?.let { iconsEntry ->
                var nestedCount = 0
                outer.getInputStream(iconsEntry).use { input ->
                    ZipInputStream(input).use { nested ->
                        while (nested.nextEntry != null && nestedCount < 2_000) {
                            nestedCount++
                            nested.closeEntry()
                        }
                    }
                }
                score += nestedCount.coerceAtMost(1_000)
            }
            // Prefer a complete source when otherwise-equivalent candidates
            // are present, while avoiding an unbounded file-size bias.
            score + (file.length() / (1024L * 1024L)).toInt().coerceAtMost(100)
        }
    }.getOrNull()

    private fun findMtzCandidates(): List<File> {
        val external = Environment.getExternalStorageDirectory()
        val roots = listOf(
            File(external, "MIUI/Themes"),
            File(external, "MIUI/theme"),
            File(external, "MIUI"),
            File(external, "Android/data/com.android.thememanager/files/MIUI"),
            File(external, "Download"),
            File(external, "Downloads"),
            File(external, "Themes"),
        ).filter { it.isDirectory }.distinctBy { it.absolutePath.lowercase() }

        return roots.asSequence()
            .flatMap { root ->
                runCatching {
                    root.walkTopDown()
                        .onEnter { directory -> directory.name !in setOf(".thumbnails", "cache") }
                        .maxDepth(6)
                        .filter { it.isFile && it.extension.equals("mtz", ignoreCase = true) }
                        .asSequence()
                }.getOrDefault(emptySequence())
            }
            .distinctBy { it.absolutePath.lowercase() }
            .toList()
    }

    /** Varsa `MIUI/theme` + `MIUI/Themes` ikisi birden; yoksa oluşturulan tek klasör. */
    fun themeFolders(): List<File> {
        val external = Environment.getExternalStorageDirectory()
        val existing = listOf(
            File(external, "MIUI/theme"),
            File(external, "MIUI/Themes"),
        ).filter { it.isDirectory }
        if (existing.isNotEmpty()) return existing
        val folder = File(external, "MIUI/theme")
        check(folder.isDirectory || folder.mkdirs()) {
            "MIUI/Themes klasörü oluşturulamadı."
        }
        return listOf(folder)
    }

    private fun themesFolder(): File = themeFolders().first()
}
