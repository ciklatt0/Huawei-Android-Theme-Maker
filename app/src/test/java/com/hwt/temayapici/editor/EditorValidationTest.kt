package com.hwt.temayapici.editor

import com.hwt.temayapici.model.IconFrameStyle
import com.hwt.temayapici.model.PopupColorGroup
import com.hwt.temayapici.model.PopupDecoration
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
    fun iconsAreFramelessByDefault() {
        val state = EditorState()
        assertEquals(IconFrameStyle.NONE, state.iconFrameStyle)
        assertEquals(IconFrameStyle.NONE, state.asExportRequest().iconFrameStyle)
        state.iconFrameStyle = IconFrameStyle.CIRCLE
        state.clearPackageEdits()
        assertEquals(IconFrameStyle.NONE, state.iconFrameStyle)
    }

    @Test
    fun clearingEditsAlsoClearsStaleFailure() {
        val state = EditorState()
        state.failure = "eski hata"
        state.clearPackageEdits()
        assertTrue(state.failure == null)
    }

    @Test
    fun invalidHexIsReported() {
        val state = EditorState()
        state.appColorOverrides["com.a\u0000theme.xml\u0003c"] = "red"
        state.iconFrameStyle = IconFrameStyle.ROUNDED
        state.iconFrameOutline = true
        state.iconFrameColor = "#ZZZ"
        val invalid = invalidColorEntries(state)
        assertEquals(2, invalid.size)
        assertTrue(invalid.any { it.contains("Uygulama rengi") })
        assertTrue(invalid.any { it.contains("İkon çerçeve") })
    }

    @Test
    fun invalidFrameColorIgnoredWhenOutlineIsOff() {
        val state = EditorState()
        state.iconFrameStyle = IconFrameStyle.CIRCLE
        state.iconFrameOutline = false
        state.iconFrameColor = "#ZZZ"
        assertTrue(invalidColorEntries(state).isEmpty())
    }

    @Test
    fun invalidFrameColorIgnoredWhenFrameIsNone() {
        val state = EditorState()
        state.iconFrameStyle = IconFrameStyle.NONE
        state.iconFrameOutline = true
        state.iconFrameColor = "#ZZZ"
        assertTrue(invalidColorEntries(state).isEmpty())
    }

    @Test
    fun popupGroupInvalidReported() {
        val state = EditorState()
        state.popupColorOverrides[PopupColorGroup.SURFACE] = "#123"
        val invalid = invalidColorEntries(state)
        assertEquals(1, invalid.size)
        assertTrue(invalid[0].contains("Pop-up"))
    }

    @Test
    fun emptyPopupTileBackgroundIsValid() {
        val state = EditorState()
        state.popupDecorations["kutu"] = PopupDecoration(backgroundColor = null)
        assertTrue(invalidColorEntries(state).isEmpty())

        state.popupDecorations["kutu"] = PopupDecoration(backgroundColor = "#ZZZ")
        assertEquals(1, invalidColorEntries(state).size)
    }
}
