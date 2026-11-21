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
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import com.hwt.temayapici.data.TemplateRepository

/** Direct local access to the standard Huawei theme folder. */
object HuaweiThemesStorage {
    private val REQUIRED_FRAMEWORKS = setOf("framework-res", "framework-res-hwext")
    private const val LAUNCHER_ENTRY = "com.huawei.android.launcher"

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
        "hwt-tema-",
        ".partial",
        themesFolder(),
    )

    fun publish(pendingFile: File, fileName: String): File {
        check(pendingFile.isFile && pendingFile.length() > 0L) {
            "Geçici HWT dosyası oluşturulamadı."
        }
        val folder = themesFolder()
        val outputFile = uniqueOutputFile(folder, fileName)
        runCatching {
            Files.move(pendingFile.toPath(), outputFile.toPath(), StandardCopyOption.ATOMIC_MOVE)
        }.getOrElse {
            Files.move(pendingFile.toPath(), outputFile.toPath())
        }
        check(outputFile.isFile && outputFile.length() > 0L) {
            "HWT dosyası Huawei/Themes klasörüne taşınamadı."
        }
        return outputFile
    }

    /** Never overwrite an existing theme; the source HWT may live under the same name. */
    internal fun uniqueOutputFile(folder: File, fileName: String): File {
        val dot = fileName.lastIndexOf('.')
        val base = if (dot > 0) fileName.substring(0, dot) else fileName
        val extension = if (dot > 0) fileName.substring(dot) else ".hwt"
        var candidate = File(folder, "$base$extension")
        var suffix = 2
        while (candidate.exists()) {
            candidate = File(folder, "$base ($suffix)$extension")
            suffix++
        }
        return candidate
    }

    fun notifyCreated(context: Context, outputFile: File) {
        outputFile.setReadable(true, false)
        MediaScannerConnection.scanFile(
            context,
            arrayOf(outputFile.absolutePath),
            arrayOf("application/zip"),
            null,
        )
        // Huawei Temalar uygulaması liste yenilemeyi dosya taramasına bağlar.
        runCatching {
            context.sendBroadcast(
                Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE).apply {
                    data = Uri.fromFile(outputFile)
                },
            )
        }
    }

    /**
     * Finds the most likely currently available HWT without asking the user to pick a
     * file. Huawei does not expose the active theme through a public Android API, so
     * this searches the public Huawei/theme locations and prefers a recent file in a
     * Themes directory.
     */
    fun findCurrentHwt(): File? {
        return findHwtCandidates()
            .filter(::isUsableHwt)
            .maxWithOrNull(
                compareBy<File> {
                    if (it.parentFile?.name.equals("Themes", ignoreCase = true)) 1 else 0
                }.thenBy { it.lastModified() },
            )
    }

    /** Rejects random/corrupt .hwt files before they are used as an edit source. */
    internal fun isUsableHwt(file: File): Boolean {
        if (!file.isFile || file.length() <= 64L || !file.name.endsWith(".hwt", ignoreCase = true)) return false
        val names = outerEntryNames(file)
        return "description.xml" in names && "icons" in names && LAUNCHER_ENTRY in names
    }

    /**
     * Framework donor'lar edit source gibi davranmak zorunda değil; sadece gerçek bir
     * HWT dosyası ve framework paketleri yeterli. description/icons/launcher zorunluluğu
     * geçerli donor'ları gereksiz yere eliyordu.
     */
    internal fun isFrameworkDonorCandidate(file: File): Boolean =
        file.isFile && file.length() > 64L && file.name.endsWith(".hwt", ignoreCase = true)

    /**
     * Copies the selected HWT into the session workspace and adds only missing
     * framework-res packages from another local HWT. No icons, previews or app packages
     * are imported from the fallback; this is solely to satisfy Themes' framework check.
     */
    fun prepareWorkingCopy(source: File, destination: File): File {
        val missing = REQUIRED_FRAMEWORKS - outerEntryNames(source)
        val fallback = if (missing.isEmpty()) null else findFrameworkSourceHwt(source)
        destination.parentFile?.mkdirs()
        if (fallback == null) {
            source.copyTo(destination, overwrite = true)
            return destination
        }

        FileInputStream(source).use { sourceInput ->
            ZipInputStream(sourceInput).use { sourceArchive ->
                FileOutputStream(destination).use { destinationOutput ->
                    ZipOutputStream(destinationOutput).use { output ->
                        val copied = mutableSetOf<String>()
                        val writtenEntryNames = HashSet<String>()
                        copyHwtEntries(sourceArchive, output, writtenEntryNames) { name ->
                            copied += TemplateRepository.normalizeHwtEntryName(name)
                        }

                        FileInputStream(fallback).use { fallbackInput ->
                            ZipInputStream(fallbackInput).use { fallbackArchive ->
                                var fallbackEntry = fallbackArchive.nextEntry
                                while (fallbackEntry != null) {
                                    val normalized = TemplateRepository.normalizeHwtEntryName(fallbackEntry.name)
                                    if (!fallbackEntry.isDirectory && normalized in missing && normalized !in copied) {
                                        val bytes = fallbackArchive.readBytes()
                                        writeHwtEntryOnce(output, writtenEntryNames, normalized, bytes)
                                        copied += normalized
                                    }
                                    fallbackArchive.closeEntry()
                                    fallbackEntry = fallbackArchive.nextEntry
                                }
                            }
                        }
                    }
                }
            }
        }
        return destination
    }

    /**
     * ZipOutputStream aynı adı iki kez gördüğünde "duplicate entry" ile patlıyor.
     * Kaynak HWT'de aynı ad tekrar ederse baytları yutup ikinci yazımı atlıyoruz.
     */
    internal fun writeHwtEntryOnce(
        output: ZipOutputStream,
        writtenNames: MutableSet<String>,
        name: String,
        bytes: ByteArray,
    ) {
        if (!writtenNames.add(name)) return
        output.putNextEntry(ZipEntry(name))
        output.write(bytes)
        output.closeEntry()
    }

    internal fun copyHwtEntries(
        source: ZipInputStream,
        output: ZipOutputStream,
        writtenNames: MutableSet<String>,
        onEntry: (String) -> Unit = {},
    ) {
        var entry = source.nextEntry
        while (entry != null) {
            val name = entry.name
            // Atlanan girdinin baytlarını da tüketmeliyiz; aksi halde sonraki
            // girdinin içeriği önceki entry'ye yazılır ve arşiv bozulur.
            val bytes = if (entry.isDirectory) ByteArray(0) else source.readBytes()
            writeHwtEntryOnce(output, writtenNames, name, bytes)
            onEntry(name)
            source.closeEntry()
            entry = source.nextEntry
        }
    }

    private fun findFrameworkSourceHwt(excluding: File): File? = findHwtCandidates()
        .filter(::isFrameworkDonorCandidate)
        .filterNot { it.absolutePath.equals(excluding.absolutePath, ignoreCase = true) }
        .filter { candidate ->
            val names = outerEntryNames(candidate)
            REQUIRED_FRAMEWORKS.all { required -> required in names && hasNonEmptyZipEntry(candidate, required) }
        }
        .maxByOrNull(File::lastModified)

    internal fun hasNonEmptyZipEntry(file: File, entryName: String): Boolean = runCatching {
        FileInputStream(file).use { input ->
            ZipInputStream(input).use { archive ->
                var entry = archive.nextEntry
                var found = false
                while (entry != null && !found) {
                    if (!entry.isDirectory &&
                        TemplateRepository.normalizeHwtEntryName(entry.name).equals(entryName, ignoreCase = true)
                    ) {
                        val bytes = archive.readBytes()
                        found = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4b.toByte()
                    }
                    archive.closeEntry()
                    entry = archive.nextEntry
                }
                found
            }
        }
    }.getOrDefault(false)

    private fun outerEntryNames(file: File): Set<String> = runCatching {
        FileInputStream(file).use { input ->
            ZipInputStream(input).use { archive ->
                buildSet {
                    var entry = archive.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            add(TemplateRepository.normalizeHwtEntryName(entry.name).lowercase())
                        }
                        archive.closeEntry()
                        entry = archive.nextEntry
                    }
                }
            }
        }
    }.getOrDefault(emptySet())

    private fun findHwtCandidates(): List<File> {
        val external = Environment.getExternalStorageDirectory()
        val roots = listOf(
            File(external, "Huawei/Themes"),
            File(external, "Huawei"),
            File(external, "Themes"),
            File(external, "Download"),
            File(external, "Downloads"),
        ).filter { it.isDirectory }.distinctBy { it.absolutePath.lowercase() }

        return roots.asSequence()
            .flatMap { root ->
                runCatching {
                    root.walkTopDown()
                        .onEnter { directory ->
                            !directory.name.equals("Android", ignoreCase = true) &&
                                !directory.name.equals(".thumbnails", ignoreCase = true) &&
                                !directory.name.equals("cache", ignoreCase = true)
                        }
                        .maxDepth(4)
                        .filter {
                            it.isFile && it.extension.equals("hwt", ignoreCase = true) &&
                                !it.name.endsWith(".partial", ignoreCase = true)
                        }
                        .asSequence()
                }.getOrDefault(emptySequence())
            }
            .distinctBy { it.absolutePath.lowercase() }
            .toList()
    }

    private fun themesFolder(): File {
        val folder = File(Environment.getExternalStorageDirectory(), "Huawei/Themes")
        check(folder.isDirectory || folder.mkdirs()) {
            "Huawei/Themes klasörü oluşturulamadı."
        }
        return folder
    }
}
