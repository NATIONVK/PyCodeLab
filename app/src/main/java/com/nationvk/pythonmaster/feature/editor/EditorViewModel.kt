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
    val result: ExecutionResult? = null,
    val projectName: String? = null,
    val projects: List<LocalProject> = emptyList(),
    val projectFiles: List<LocalProjectFile> = emptyList(),
    val activeFilePath: String = "main.py",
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

    init { refreshProjects() }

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
                .onFailure { _uiState.value = _uiState.value.copy(projectMessage = "Could not load projects: " + it.message) }
        }
    }

    fun createProject(name: String) {
        if (_uiState.value.isProjectBusy) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProjectBusy = true, projectMessage = null)
            runCatching {
                val project = projectRepository.createProject(name)
                Triple(project, projectRepository.readFile(project, "main.py"), projectRepository.listFiles(project))
            }.onSuccess { (project, source, files) ->
                _uiState.value = _uiState.value.copy(
                    sourceCode = source, projectName = project.name, projects = projectRepository.listProjects(),
                    projectFiles = files, activeFilePath = "main.py", isProjectBusy = false, result = null,
                    projectMessage = "Created project " + project.name + "."
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Project creation failed.")
            }
        }
    }

    fun openProject(project: LocalProject) {
        if (_uiState.value.isProjectBusy) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProjectBusy = true, projectMessage = null)
            runCatching {
                Triple(projectRepository.readFile(project, "main.py"), projectRepository.listFiles(project), project.name)
            }.onSuccess { (source, files, name) ->
                _uiState.value = _uiState.value.copy(
                    sourceCode = source, projectName = name, projectFiles = files, activeFilePath = "main.py",
                    isProjectBusy = false, result = null, projectMessage = "Opened " + name + "."
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Could not open project.")
            }
        }
    }

    fun createProjectFile(path: String) {
        val current = _uiState.value
        val projectName = current.projectName ?: run {
            _uiState.value = current.copy(projectMessage = "Create or open a project first.")
            return
        }
        if (current.isProjectBusy) return
        viewModelScope.launch {
            _uiState.value = current.copy(isProjectBusy = true, projectMessage = null)
            runCatching {
                val project = LocalProject(projectName)
                val file = projectRepository.createFile(project, path)
                val files = projectRepository.listFiles(project)
                file to files
            }.onSuccess { (file, files) ->
                _uiState.value = _uiState.value.copy(
                    activeFilePath = file.relativePath, sourceCode = "", projectFiles = files,
                    isProjectBusy = false, result = null, projectMessage = "Created " + file.relativePath + "."
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Could not create file.")
            }
        }
    }

    fun openProjectFile(file: LocalProjectFile) {
        val current = _uiState.value
        val name = current.projectName ?: return
        if (current.isProjectBusy) return
        viewModelScope.launch {
            _uiState.value = current.copy(isProjectBusy = true, projectMessage = null)
            runCatching { projectRepository.readFile(LocalProject(name), file.relativePath) }
                .onSuccess { source ->
                    _uiState.value = _uiState.value.copy(
                        sourceCode = source, activeFilePath = file.relativePath, isProjectBusy = false,
                        result = null, projectMessage = "Opened " + file.relativePath + "."
                    )
                }.onFailure {
                    _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Could not open file.")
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
            runCatching { projectRepository.saveFile(LocalProject(name), current.activeFilePath, current.sourceCode) }
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = "Saved " + name + "/" + current.activeFilePath + ".")
                }.onFailure {
                    _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Save failed.")
                }
        }
    }

    fun runCode() {
        val current = _uiState.value
        if (current.isRunning) return
        viewModelScope.launch {
            _uiState.value = current.copy(isRunning = true, result = null)
            val result = runCatching {
                val projectName = current.projectName
                if (projectName == null) {
                    pythonExecutor.execute(current.sourceCode, current.standardInput)
                } else {
                    val project = LocalProject(projectName)
                    val files = projectRepository.listFiles(project)
                    val sources = files.associate { file ->
                        file.relativePath to projectRepository.readFile(project, file.relativePath)
                    }.toMutableMap()
                    sources[current.activeFilePath] = current.sourceCode
                    val mainSource = if (current.activeFilePath == "main.py") current.sourceCode
                        else sources["main.py"] ?: error("Project main.py was not found.")
                    pythonExecutor.executeProject(mainSource, current.standardInput, sources)
                }
            }.getOrElse { failure ->
                ExecutionResult("", failure.message ?: "Could not prepare project execution.", "", 0, false)
            }
            _uiState.value = _uiState.value.copy(isRunning = false, result = result)
        }
    }
}
