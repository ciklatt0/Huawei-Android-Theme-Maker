package com.hwt.temayapici.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class TemplateRepositoryTest {
    @Test
    fun nestedArchivesAndAliasesAreNotComponents() {
        assertTrue(TemplateRepository.isPackageEntry("com.example.app"))
        assertFalse(TemplateRepository.isPackageEntry("Yeni klasör (4).hwt"))
        assertFalse(TemplateRepository.isPackageEntry("backup/com.example.app"))
        assertFalse(TemplateRepository.isPackageEntry("wallpaper/home_wallpaper_0.jpg"))
    }

    @Test
    fun duplicateNormalizedComponentsAreKeptOnlyOnce() {
        val folder = Files.createTempDirectory("hwt-components").toFile()
        val source = File(folder, "source.hwt")
        val componentDirectory = File(folder, "components")
        val zipMagic = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
        try {
            ByteArrayOutputStream().use { bytes ->
                ZipOutputStream(bytes).use { archive ->
                    archive.putNextEntry(ZipEntry("com.example.app")); archive.write(zipMagic); archive.closeEntry()
                    archive.putNextEntry(ZipEntry("COM.EXAMPLE.APP")); archive.write(zipMagic); archive.closeEntry()
                    archive.putNextEntry(ZipEntry("Yeni klasör (4).hwt")); archive.write(zipMagic); archive.closeEntry()
                    archive.putNextEntry(ZipEntry("description.xml")); archive.write("x".toByteArray()); archive.closeEntry()
                }
                source.writeBytes(bytes.toByteArray())
            }
            val repository = TemplateRepository.fromHwt(source, componentDirectory)
            val components = repository.loadComponents()
            assertEquals(1, components.size)
            assertEquals("com.example.app", components.single().hwtEntryName)
        } finally {
            folder.deleteRecursively()
        }
    }
}
