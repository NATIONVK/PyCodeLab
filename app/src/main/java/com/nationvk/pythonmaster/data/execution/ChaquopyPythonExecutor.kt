package com.nationvk.pythonmaster.data.execution

import android.content.Context
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.nationvk.pythonmaster.domain.execution.PythonExecutor
import com.nationvk.pythonmaster.domain.model.ExecutionResult
import com.nationvk.pythonmaster.domain.model.ExecutionTraceEvent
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

    override suspend fun execute(sourceCode: String, standardInput: String): ExecutionResult =
        withContext(Dispatchers.IO) {
            if (sourceCode.isBlank()) return@withContext emptyCodeResult()
            executionMutex.withLock {
                val startedAt = System.nanoTime()
                try {
                    val module = runtimeModule()
                    val raw = module.callAttr("execute", sourceCode, standardInput, MAX_OUTPUT_CHARACTERS)
                        .toJava(String::class.java)
                    parseResult(raw, startedAt)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    failureResult(failure, startedAt, "Python runtime could not execute this program.")
                }
            }
        }

    override suspend fun trace(sourceCode: String, standardInput: String): ExecutionResult =
        withContext(Dispatchers.IO) {
            if (sourceCode.isBlank()) return@withContext emptyCodeResult()
            executionMutex.withLock {
                val startedAt = System.nanoTime()
                try {
                    val raw = runtimeModule().callAttr(
                        "trace_execute", sourceCode, standardInput, MAX_OUTPUT_CHARACTERS, MAX_TRACE_STEPS
                    ).toJava(String::class.java)
                    parseResult(raw, startedAt)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    failureResult(failure, startedAt, "Python execution trace could not be created.")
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
                val raw = runtimeModule().callAttr(
                    "execute_project", sourceCode, standardInput, JSONObject(projectFiles).toString(),
                    MAX_OUTPUT_CHARACTERS
                ).toJava(String::class.java)
                parseResult(raw, startedAt)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                failureResult(failure, startedAt, "Python project execution failed.")
            }
        }
    }

    private fun runtimeModule() : com.chaquo.python.PyObject {
        if (!Python.isStarted()) Python.start(AndroidPlatform(context))
        return Python.getInstance().getModule("python_master.runtime")
    }

    private fun parseResult(raw: String, startedAt: Long): ExecutionResult {
        val payload = JSONObject(raw)
        val events = mutableListOf<ExecutionTraceEvent>()
        val array = payload.optJSONArray("trace")
        if (array != null) {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val variablesJson = item.optJSONObject("variables") ?: JSONObject()
                val variables = buildMap {
                    val keys = variablesJson.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        put(key, variablesJson.optString(key))
                    }
                }
                events += ExecutionTraceEvent(
                    type = item.optString("type", "line"),
                    line = item.optInt("line", 0),
                    function = item.optString("function", "<module>"),
                    variables = variables,
                    exception = item.optString("exception").takeIf { it.isNotBlank() && it != "null" }
                )
            }
        }
        return ExecutionResult(
            output = payload.optString("output"),
            error = payload.optString("error").takeIf { it.isNotBlank() && it != "null" },
            stderr = payload.optString("stderr"),
            executionTimeMs = (System.nanoTime() - startedAt) / 1_000_000,
            success = payload.optBoolean("success", false),
            trace = events,
            traceTruncated = payload.optBoolean("trace_truncated", false)
        )
    }

    private fun emptyCodeResult() = ExecutionResult(
        output = "", error = "Write some Python code before running it.", stderr = "",
        executionTimeMs = 0, success = false
    )

    private fun failureResult(failure: Exception, startedAt: Long, fallback: String) = ExecutionResult(
        output = "", error = failure.message ?: fallback, stderr = "",
        executionTimeMs = (System.nanoTime() - startedAt) / 1_000_000, success = false
    )

    private companion object {
        const val MAX_OUTPUT_CHARACTERS = 100_000
        const val MAX_TRACE_STEPS = 500
    }
}
