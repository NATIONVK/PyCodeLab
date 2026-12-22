package com.nationvk.pythonmaster.feature.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nationvk.pythonmaster.domain.execution.PythonExecutor
import com.nationvk.pythonmaster.domain.model.ExecutionResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EditorUiState(
    val sourceCode: String = "name = input(\"What is your name? \")\nprint(f\"Hello, {name}!\")",
    val standardInput: String = "Python Master",
    val isRunning: Boolean = false,
    val result: ExecutionResult? = null
)

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val pythonExecutor: PythonExecutor
) : ViewModel() {
    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    fun updateCode(value: String) {
        _uiState.value = _uiState.value.copy(sourceCode = value)
    }

    fun updateInput(value: String) {
        _uiState.value = _uiState.value.copy(standardInput = value)
    }

    fun runCode() {
        val current = _uiState.value
        if (current.isRunning) return

        viewModelScope.launch {
            _uiState.value = current.copy(isRunning = true, result = null)
            val result = pythonExecutor.execute(
                sourceCode = current.sourceCode,
                standardInput = current.standardInput
            )
            _uiState.value = _uiState.value.copy(isRunning = false, result = result)
        }
    }
}
