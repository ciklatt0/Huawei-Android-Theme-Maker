package com.hwt.temayapici.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class HuaweiThemesStorageTest {
    @Test
    fun existingThemeNameIsNeverOverwritten() {
        val folder = Files.createTempDirectory("hwt-themes").toFile()
        try {
            File(folder, "Spring.hwt").createNewFile()
            assertEquals(
                File(folder, "Spring (2).hwt"),
                HuaweiThemesStorage.uniqueOutputFile(folder, "Spring.hwt"),
            )
            File(folder, "Spring (2).hwt").createNewFile()
            assertEquals(
                File(folder, "Spring (3).hwt"),
                HuaweiThemesStorage.uniqueOutputFile(folder, "Spring.hwt"),
            )
        } finally {
            folder.deleteRecursively()
        }
    }

    @Test
    fun onlyHwtShapedArchivesAreAcceptedAsSources() {
        val folder = Files.createTempDirectory("hwt-usable").toFile()
        val valid = File(folder, "valid.hwt")
        val random = File(folder, "random.hwt")
        val framework = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0, 0, 0, 0)
        try {
            valid.writeZip(
                "description.xml" to ByteArray(0),
                "icons" to ByteArray(0),
                "com.huawei.android.launcher" to ByteArray(0),
                "framework-res" to framework,
            )
            random.writeText("this is not a zip")
            assertTrue(HuaweiThemesStorage.isUsableHwt(valid))
            assertFalse(HuaweiThemesStorage.isUsableHwt(random))
            assertTrue(HuaweiThemesStorage.hasNonEmptyZipEntry(valid, "FRAMEWORK-RES"))
            assertFalse(HuaweiThemesStorage.hasNonEmptyZipEntry(valid, "framework-res-hwext"))
        } finally {
            folder.deleteRecursively()
        }
    }

    @Test
    fun frameworkOnlyArchiveIsStillAValidDonor() {
        val folder = Files.createTempDirectory("hwt-framework-donor").toFile()
        val donor = File(folder, "framework-only.hwt")
        val framework = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0, 0, 0, 0)
        try {
            donor.writeZip(
                "framework-res" to framework,
                "framework-res-hwext" to framework,
            )
            assertTrue(HuaweiThemesStorage.isFrameworkDonorCandidate(donor))
            assertFalse(HuaweiThemesStorage.isUsableHwt(donor))
            assertTrue(HuaweiThemesStorage.hasNonEmptyZipEntry(donor, "framework-res"))
            assertTrue(HuaweiThemesStorage.hasNonEmptyZipEntry(donor, "framework-res-hwext"))
        } finally {
            folder.deleteRecursively()
        }
    }

    @Test
    fun duplicateSourceEntryIsWrittenOnlyOnce() {
        val outputBytes = ByteArrayOutputStream()
        val writtenNames = HashSet<String>()
        ZipOutputStream(outputBytes).use { archive ->
            HuaweiThemesStorage.writeHwtEntryOnce(
                archive, writtenNames, "fonts/Roboto-Regular.ttf", "first".toByteArray(),
            )
            HuaweiThemesStorage.writeHwtEntryOnce(
                archive, writtenNames, "fonts/Roboto-Regular.ttf", "second".toByteArray(),
            )
        }
        val names = mutableListOf<String>()
        ZipInputStream(outputBytes.toByteArray().inputStream()).use { archive ->
            var entry = archive.nextEntry
            while (entry != null) {
                names += entry.name
                archive.closeEntry()
                entry = archive.nextEntry
            }
        }
        assertEquals(listOf("fonts/Roboto-Regular.ttf"), names)
    }

    private fun File.writeZip(vararg entries: Pair<String, ByteArray>) {
        ByteArrayOutputStream().use { bytes ->
            ZipOutputStream(bytes).use { archive ->
                entries.forEach { (name, data) ->
                    archive.putNextEntry(ZipEntry(name))
                    archive.write(data)
                    archive.closeEntry()
                }
            }
            writeBytes(bytes.toByteArray())
        }
    }
}
