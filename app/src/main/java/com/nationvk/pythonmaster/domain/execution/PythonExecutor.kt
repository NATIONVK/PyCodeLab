package com.nationvk.pythonmaster.domain.execution

import com.nationvk.pythonmaster.domain.model.ExecutionResult

interface PythonExecutor {
    suspend fun execute(
        sourceCode: String,
        standardInput: String = ""
    ): ExecutionResult

    suspend fun executeProject(
        sourceCode: String,
        standardInput: String,
        projectFiles: Map<String, String>
    ): ExecutionResult = execute(sourceCode, standardInput)
}
