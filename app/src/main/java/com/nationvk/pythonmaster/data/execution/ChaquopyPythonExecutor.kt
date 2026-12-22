package com.nationvk.pythonmaster.data.execution

import android.content.Context
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.nationvk.pythonmaster.domain.execution.PythonExecutor
import com.nationvk.pythonmaster.domain.model.ExecutionResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChaquopyPythonExecutor @Inject constructor(
    @ApplicationContext private val context: Context
) : PythonExecutor {

    private val executionMutex = Mutex()

    override suspend fun execute(
        sourceCode: String,
        standardInput: String
    ): ExecutionResult = withContext(Dispatchers.IO) {
        if (sourceCode.isBlank()) {
            return@withContext ExecutionResult(
                output = "",
                error = "Write some Python code before running it.",
                stderr = "",
                executionTimeMs = 0,
                success = false
            )
        }

        executionMutex.withLock {
            val startedAt = System.nanoTime()
            try {
                if (!Python.isStarted()) {
                    Python.start(AndroidPlatform(context))
                }

                val module = Python.getInstance().getModule("python_master.runtime")
                val rawResult = module.callAttr(
                    "execute",
                    sourceCode,
                    standardInput,
                    MAX_OUTPUT_CHARACTERS
                ).toJava(String::class.java)

                val payload = JSONObject(rawResult)
                ExecutionResult(
                    output = payload.optString("output"),
                    error = payload.optString("error").takeIf { it.isNotBlank() && it != "null" },
                    stderr = payload.optString("stderr"),
                    executionTimeMs = (System.nanoTime() - startedAt) / 1_000_000,
                    success = payload.optBoolean("success", false)
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                ExecutionResult(
                    output = "",
                    error = failure.message ?: "Python runtime could not execute this program.",
                    stderr = "",
                    executionTimeMs = (System.nanoTime() - startedAt) / 1_000_000,
                    success = false
                )
            }
        }
    }

    override suspend fun executeProject(
        sourceCode: String,
        standardInput: String,
        projectFiles: Map<String, String>
    ): ExecutionResult = withContext(Dispatchers.IO) {
        executionMutex.withLock {
            val startedAt = System.nanoTime()
            try {
                if (!Python.isStarted()) Python.start(AndroidPlatform(context))
                val module = Python.getInstance().getModule("python_master.runtime")
                val filesJson = JSONObject(projectFiles).toString()
                val rawResult = module.callAttr(
                    "execute_project", sourceCode, standardInput, filesJson, MAX_OUTPUT_CHARACTERS
                ).toJava(String::class.java)
                val payload = JSONObject(rawResult)
                ExecutionResult(
                    output = payload.optString("output"),
                    error = payload.optString("error").takeIf { it.isNotBlank() && it != "null" },
                    stderr = payload.optString("stderr"),
                    executionTimeMs = (System.nanoTime() - startedAt) / 1_000_000,
                    success = payload.optBoolean("success", false)
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                ExecutionResult("", failure.message ?: "Python project execution failed.", "",
                    (System.nanoTime() - startedAt) / 1_000_000, false)
            }
        }
    }

    private companion object {
        const val MAX_OUTPUT_CHARACTERS = 100_000
    }
}
