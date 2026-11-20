package com.hwt.temayapici.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HwtExporterHelpersTest {
    @Test
    fun fontSourcePathsAreCanonicalLowercase() {
        assertEquals(
            listOf("fonts/roboto-regular.ttf", "fonts/droidsans.ttf"),
            hwtFontSourcePaths(regularSelected = true, boldSelected = false),
        )
        assertEquals(
            listOf("fonts/roboto-bold.ttf", "fonts/droidsans-bold.ttf"),
            hwtFontSourcePaths(regularSelected = false, boldSelected = true),
        )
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
    fun descriptionPatchCanInsertMissingTags() {
        val patched = patchHwtDescriptionXml(
            original = """<HwTheme><screen>FHD</screen></HwTheme>""",
            title = "Yeni",
            author = null,
            version = "1.0",
        )
        assertTrue(patched.contains("<title>Yeni</title>"))
        assertTrue(patched.contains("<version>1.0</version>"))
        assertTrue(patched.contains("<screen>FHD</screen>"))
    }
}
