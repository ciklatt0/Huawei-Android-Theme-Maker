package com.hwt.temayapici.export

import com.hwt.temayapici.model.IconFrameStyle
import com.hwt.temayapici.model.PopupDecoration
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

class HwtExporterHelpersTest {
    @Test
    fun fontSourcePathsUseHuaweiCasing() {
        assertEquals(
            listOf("fonts/Roboto-Regular.ttf", "fonts/DroidSans.ttf"),
            hwtFontSourcePaths(regularSelected = true, boldSelected = false),
        )
        assertEquals(
            listOf("fonts/Roboto-Bold.ttf", "fonts/DroidSans-Bold.ttf"),
            hwtFontSourcePaths(regularSelected = false, boldSelected = true),
        )
        assertEquals("fonts/Roboto-Regular.ttf", hwtFontEntryName("fonts/roboto-regular.ttf"))
        assertEquals("fonts/DroidSans-Bold.ttf", hwtFontEntryName("fonts/DroidSans-Bold.ttf".lowercase()))
    }

    @Test
    fun shapeDoesNotForceIconBackingOrOutline() {
        assertEquals(null, iconBackingShape(IconFrameStyle.CIRCLE, drawOutline = false))
        assertEquals(IconFrameStyle.CIRCLE, iconBackingShape(IconFrameStyle.CIRCLE, drawOutline = true))
        assertEquals(null, iconBackingShape(null, drawOutline = true))
        assertEquals(null, iconBackingShape(IconFrameStyle.NONE, drawOutline = true))
    }

    @Test
    fun duplicateZipEntryNeverThrowsAndKeepsFirstPayload() {
        val output = ByteArrayOutputStream()
        DuplicateTolerantZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry("fonts/Roboto-Regular.ttf"))
            zip.write("first".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("fonts/Roboto-Regular.ttf"))
            zip.write("second".toByteArray())
            zip.closeEntry()
        }
        val entries = mutableListOf<Pair<String, String>>()
        ZipInputStream(output.toByteArray().inputStream()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries += entry.name to String(zip.readBytes())
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        assertEquals(listOf("fonts/Roboto-Regular.ttf" to "first"), entries)
    }

    @Test
    fun descriptionPatchKeepsSourceMetadataAndUnknownTags() {
        val source = """
            <?xml version="1.0" encoding="UTF-8"?>
            <HwTheme>
                <title>Spring</title>
                <title-cn>Spring</title-cn>
                <author>EMUI THEME</author>
                <designer>EMUI THEME</designer>
                <screen>FHD</screen>
                <version>11</version>
                <font>Default</font>
                <font-cn>默认</font-cn>
                <briefinfo>korunacak</briefinfo>
            </HwTheme>
        """.trimIndent()
        val patched = patchHwtDescriptionXml(
            original = source,
            title = "Benim & Temam",
            author = "Kanka",
            version = "12.0.0",
            fontName = null,
        )
        assertTrue(patched.contains("<title>Benim &amp; Temam</title>"))
        assertTrue(patched.contains("<title-cn>Benim &amp; Temam</title-cn>"))
        assertTrue(patched.contains("<author>Kanka</author>"))
        assertTrue(patched.contains("<designer>Kanka</designer>"))
        assertTrue(patched.contains("<version>12.0.0</version>"))
        assertTrue(patched.contains("<screen>FHD</screen>"))
        assertTrue(patched.contains("<font>Default</font>"))
        assertTrue(patched.contains("<briefinfo>korunacak</briefinfo>"))
    }

    @Test
    fun descriptionPatchUpdatesFontTag() {
        val source = """
            <?xml version="1.0" encoding="UTF-8"?>
            <HwTheme>
                <title>Spring</title>
                <font>Default</font>
            </HwTheme>
        """.trimIndent()
        val patched = patchHwtDescriptionXml(
            original = source,
            title = null,
            author = null,
            version = null,
            fontName = "Roboto-Regular",
        )
        assertTrue(patched.contains("<font>Roboto-Regular</font>"))
    }

    @Test
    fun descriptionPatchCanInsertMissingTags() {
        val patched = patchHwtDescriptionXml(
            original = """<HwTheme><screen>FHD</screen></HwTheme>""",
            title = "Yeni",
            author = null,
            version = "1.0",
            fontName = null,
        )
        assertTrue(patched.contains("<title>Yeni</title>"))
        assertTrue(patched.contains("<version>1.0</version>"))
        assertTrue(patched.contains("<screen>FHD</screen>"))
    }

    @Test
    fun popupDecorationWithoutColorNeverFallsBackToWhite() {
        // Global yüzey rengi asla düşmez; sadece kendi rengi varsa kullanılır.
        assertNull(popupDecorationBackground(PopupDecoration(), null))
        assertNull(popupDecorationBackground(PopupDecoration(), "#FF112233"))
        assertEquals(
            "#FF445566",
            popupDecorationBackground(PopupDecoration(backgroundColor = "#FF445566"), "#FF112233"),
        )
        // Kullanıcının bilinçli beyaz seçimi korunur.
        assertEquals("#FFFFFFFF", popupDecorationBackground(PopupDecoration(backgroundColor = "#FFFFFFFF"), null))
    }

    @Test
    fun replacementLookupFindsDifferentCasing() {
        val replacements = linkedMapOf("Foo.apk" to byteArrayOf(1, 2))
        assertArrayEquals(byteArrayOf(1, 2), replacements.removeIgnoringCase("foo.apk"))
        assertTrue(replacements.isEmpty())
    }

    @Test
    fun iconKeyStripsRepeatedPngSuffix() {
        assertEquals("pkg", normalizeHwtIconKey("pkg.png"))
        assertEquals("pkg", normalizeHwtIconKey("pkg.PNG.PNG"))
        assertEquals("com.x.app", normalizeHwtIconKey("com.x.app.png.png"))
    }

    @Test
    fun structuralValidationRequiresZipPayload() {
        assertTrue(isHwtZipPayload(byteArrayOf(0x50, 0x4B, 0x03, 0x04)))
        assertTrue(isHwtZipPayload(byteArrayOf(0x50, 0x4B, 0x05, 0x06)))
        assertFalse(isHwtZipPayload(byteArrayOf()))
        assertFalse(isHwtZipPayload("not zip".toByteArray()))
    }
}
