package com.nationvk.pythonmaster.feature.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorUiStateTest {
    @Test
    fun starterCodeUsesRealLineBreaks() {
        val state = EditorUiState()
        assertTrue(state.sourceCode.contains('\n'))
        assertFalse(state.sourceCode.contains("\\n"))
        assertEquals(state.sourceCode, state.savedSourceCode)
        assertFalse(state.isDirty)
    }

    @Test
    fun editingSourceMarksStateDirty() {
        val state = EditorUiState().copy(sourceCode = "print(42)")
        assertTrue(state.isDirty)
    }

    @Test
    fun changingInputDoesNotChangeSavedCodeSnapshot() {
        val state = EditorUiState().copy(standardInput = "Joy")
        assertEquals(state.sourceCode, state.savedSourceCode)
        assertFalse(state.isDirty)
    }
}
