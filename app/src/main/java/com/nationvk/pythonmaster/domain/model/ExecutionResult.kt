package com.nationvk.pythonmaster.domain.model

data class ExecutionResult(
    val output: String,
    val error: String?,
    val stderr: String,
    val executionTimeMs: Long,
    val success: Boolean
)
