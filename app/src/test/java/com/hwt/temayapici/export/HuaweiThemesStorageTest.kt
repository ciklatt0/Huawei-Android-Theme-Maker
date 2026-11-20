package com.hwt.temayapici.export

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.nio.file.Files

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
}
