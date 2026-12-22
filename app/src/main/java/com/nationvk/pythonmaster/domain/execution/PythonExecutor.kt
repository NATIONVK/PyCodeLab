package com.nationvk.pythonmaster.domain.execution

import com.nationvk.pythonmaster.domain.model.ExecutionResult

interface PythonExecutor {
    suspend fun execute(
        sourceCode: String,
        standardInput: String = ""
    ): ExecutionResult
}
