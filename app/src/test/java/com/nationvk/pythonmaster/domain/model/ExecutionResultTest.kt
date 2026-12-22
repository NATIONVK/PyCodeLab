package com.nationvk.pythonmaster.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExecutionResultTest {
    @Test
    fun successfulExecutionCanContainOutputAndDuration() {
        val result = ExecutionResult("Hello\n", null, "", 12, true)
        assertTrue(result.success)
        assertEquals("Hello\n", result.output)
        assertEquals(12L, result.executionTimeMs)
    }

    @Test
    fun failedExecutionRetainsErrorDetails() {
        val result = ExecutionResult("", "SyntaxError", "", 3, false)
        assertFalse(result.success)
        assertEquals("SyntaxError", result.error)
    }
}
