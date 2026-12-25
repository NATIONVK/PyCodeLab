package com.nationvk.pythonmaster.domain.model

data class ExecutionTraceEvent(
    val type: String,
    val line: Int,
    val function: String,
    val variables: Map<String, String>,
    val exception: String? = null
)

data class ExecutionResult(
    val output: String,
    val error: String?,
    val stderr: String,
    val executionTimeMs: Long,
    val success: Boolean,
    val trace: List<ExecutionTraceEvent> = emptyList(),
    val traceTruncated: Boolean = false
)
