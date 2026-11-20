package com.hwt.temayapici.editor

import com.hwt.temayapici.model.PopupColorGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorValidationTest {
    @Test
    fun emptyStateIsValid() {
        val state = EditorState()
        assertTrue(isRequestValid(state))
        assertTrue(invalidColorEntries(state).isEmpty())
    }

    @Test
    fun invalidHexIsReported() {
        val state = EditorState()
        state.appColorOverrides["com.a\u0000theme.xml\u0003c"] = "red"
        state.iconFrameColor = "#ZZZ"
        val invalid = invalidColorEntries(state)
        assertEquals(2, invalid.size)
        assertTrue(invalid.any { it.contains("Uygulama rengi") })
        assertTrue(invalid.any { it.contains("İkon çerçeve") })
    }

    @Test
    fun popupGroupInvalidReported() {
        val state = EditorState()
        state.popupColorOverrides[PopupColorGroup.SURFACE] = "#123"
        val invalid = invalidColorEntries(state)
        assertEquals(1, invalid.size)
        assertTrue(invalid[0].contains("Pop-up"))
    }
}
