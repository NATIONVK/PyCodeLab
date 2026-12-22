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

    val sourceCode: String = "name = input(\"What is your name? \")\nprint(f\"Hello, {name}!\")",
    val sourceCode: String = "name = input(\"What is your name? \\")\nprint(f\"Hello, {name}!\")",
    val standardInput: String = "Python Master",
    val isRunning: Boolean = false,
    val result: ExecutionResult? = null,
    val projectName: String? = null,
    val projects: List<LocalProject> = emptyList(),
    val projectMessage: String? = null,
    val isProjectBusy: Boolean = false
)

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val pythonExecutor: PythonExecutor,
    private val projectRepository: ProjectRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    init {
        refreshProjects()
    }

    fun updateCode(value: String) {
        _uiState.value = _uiState.value.copy(sourceCode = value)
    }

    fun updateInput(value: String) {
        _uiState.value = _uiState.value.copy(standardInput = value)
    }

    fun refreshProjects() {
        viewModelScope.launch {
            runCatching { projectRepository.listProjects() }
                .onSuccess { _uiState.value = _uiState.value.copy(projects = it) }
                .onFailure { _uiState.value = _uiState.value.copy(projectMessage = "Could not load projects: ${it.message}") }
        }
    }

    fun createProject(name: String) {
        if (_uiState.value.isProjectBusy) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProjectBusy = true, projectMessage = null)
            runCatching { projectRepository.createProject(name) }
                .onSuccess { project ->
                    val source = runCatching { projectRepository.readMainFile(project) }.getOrDefault("")
                    _uiState.value = _uiState.value.copy(
                        sourceCode = source,
                        projectName = project.name,
                        projects = projectRepository.listProjects(),
                        isProjectBusy = false,
                        result = null,
                        projectMessage = "Created project ${project.name}."
                    )
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Project creation failed.")
                }
        }
    }

    fun openProject(project: LocalProject) {
        if (_uiState.value.isProjectBusy) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProjectBusy = true, projectMessage = null)
            runCatching { projectRepository.readMainFile(project) }
                .onSuccess { source ->
                    _uiState.value = _uiState.value.copy(
                        sourceCode = source,
                        projectName = project.name,
                        isProjectBusy = false,
                        result = null,
                        projectMessage = "Opened ${project.name}."
                    )
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Could not open project.")
                }
        }
    }

    fun saveProject() {
        val current = _uiState.value
        val name = current.projectName ?: run {
            _uiState.value = current.copy(projectMessage = "Create or open a project before saving.")
            return
        }
        if (current.isProjectBusy) return
        viewModelScope.launch {
            _uiState.value = current.copy(isProjectBusy = true, projectMessage = null)
            runCatching { projectRepository.saveMainFile(LocalProject(name), current.sourceCode) }
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = "Saved ${name}/main.py.")
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Save failed.")
                }
        }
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
