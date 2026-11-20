package com.hwt.temayapici

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hwt.temayapici.data.PopupClassifier
import com.hwt.temayapici.data.TemplateRepository
import com.hwt.temayapici.data.ThemeXml
import com.hwt.temayapici.export.HwtExporter
import com.hwt.temayapici.model.ExportRequest
import com.hwt.temayapici.model.PopupColorGroup
import com.hwt.temayapici.model.ThemeMetadata
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TemplateCatalogInstrumentedTest {
    @Test
    fun selectedDeviceHwtIsTheOnlyPackageSource() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = createSourceHwt(context)
        val repository = TemplateRepository.fromHwt(source, File(context.cacheDir, "source-components-test"))
        val components = repository.loadComponents()

        assertEquals(4, components.size)
        assertEquals(2, components.count { !it.isFramework })
        assertEquals(2, components.count { it.isFramework })
        assertTrue(repository.isDeviceSource)
        assertTrue(components.none { it.hwtEntryName.endsWith(".zip") })
        assertFalse(components.any { it.hwtEntryName == "icons" })
    }

    @Test
    fun popupAndAppColorEditsPreserveUnrelatedXml() {
        val xml = """
            <resources>
                <color name="normal_color">#010101</color>
                <color name="notification_material_background_color">#FFFFFF</color>
                <string name="untouched">Merhaba</string>
            </resources>
        """.trimIndent()

        val updated = ThemeXml.apply(
            xml = xml,
            individualOverrides = mapOf("normal_color" to "#112233"),
            popupOverrides = mapOf(PopupColorGroup.SURFACE to "#445566"),
        )

        assertTrue(updated.contains("normal_color\">#112233"))
        assertTrue(updated.contains("notification_material_background_color\">#445566"))
        assertTrue(updated.contains("<string name=\"untouched\">Merhaba</string>"))
        assertTrue(PopupClassifier.isPopupBitmap("res/drawable-xxhdpi/volume_popup.9.png"))
        assertFalse(PopupClassifier.isPopupBitmap("res/drawable/shape_radius.png"))
    }

    @Test
    fun unchangedThemeExportsTheSelectedDeviceCopy() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = createSourceHwt(context)
        val repository = TemplateRepository.fromHwt(source, File(context.cacheDir, "source-components-export-test"))
        val output = File(context.cacheDir, "unchanged-theme.hwt")
        output.delete()

        HwtExporter(repository, context.contentResolver).export(
            components = repository.loadComponents(),
            request = ExportRequest(
                metadata = ThemeMetadata("Boş", "Test", "1.0"),
                appColorOverrides = emptyMap(),
                appBackgroundOverrides = emptyMap(),
                popupColorOverrides = emptyMap(),
                popupDecorations = emptyMap(),
                popupCornerImages = emptyMap(),
                iconOverrides = emptyMap(),
                regularFont = null,
                boldFont = null,
                homeWallpaper = null,
                lockWallpaper = null,
            ),
            destination = Uri.fromFile(output),
        )

        val entries = FileInputStream(output).use { input ->
            ZipInputStream(input).use { archive ->
                buildList {
                    var entry = archive.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) add(entry.name)
                        archive.closeEntry()
                        entry = archive.nextEntry
                    }
                }
            }
        }
        assertTrue(entries.contains("description.xml"))
        assertTrue(entries.contains("com.android.contacts"))
        assertTrue(entries.contains("com.android.systemui"))
        assertTrue(entries.contains("com.huawei.android.launcher"))
        assertTrue(entries.contains("com.huawei.aod"))
        assertTrue(entries.contains("wallpaper/home_wallpaper_0.jpg"))
        assertTrue(entries.contains("unlock/theme.xml"))
        assertFalse(entries.contains("icons"))
    }

    private fun createSourceHwt(context: android.content.Context): File {
        val output = File(context.cacheDir, "selected-source-test.hwt")
        output.delete()
        FileOutputStream(output).use { file ->
            ZipOutputStream(file).use { hwt ->
                writeEntry(hwt, "description.xml", "<HwTheme><title>Test</title></HwTheme>".toByteArray())
                writeEntry(hwt, "wallpaper/home_wallpaper_0.jpg", byteArrayOf(1, 2, 3))
                writeEntry(hwt, "unlock/theme.xml", "<resources/>".toByteArray())
                listOf(
                    "com.android.contacts" to false,
                    "com.android.systemui" to false,
                    "framework-res" to true,
                    "framework-res-hwext" to true,
                ).forEach { (name, _) ->
                    val nested = ByteArrayOutputStream()
                    ZipOutputStream(nested).use { packageZip ->
                        val xml = if (name == "com.android.systemui") {
                            "<resources><color name=\"notification_material_background_color\">#FFFFFF</color></resources>"
                        } else {
                            "<resources><color name=\"normal_color\">#FFFFFF</color></resources>"
                        }
                        writeEntry(packageZip, "theme.xml", xml.toByteArray())
                    }
                    writeEntry(hwt, name, nested.toByteArray())
                }
            }
        }
        return output
    }

    private fun writeEntry(zip: ZipOutputStream, name: String, bytes: ByteArray) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(bytes)
        zip.closeEntry()
    }
}
