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

data class ExecutionHistoryEntry(
    val sourceCode: String,
    val result: ExecutionResult,
    val executedAt: Long
)

data class EditorUiState(
    val sourceCode: String = "name = input(\"What is your name? \")\nprint(f\"Hello, {name}!\")",
    val savedSourceCode: String = "name = input(\"What is your name? \")\nprint(f\"Hello, {name}!\")",
    val standardInput: String = "Python Master",
    val isRunning: Boolean = false,
    val result: ExecutionResult? = null,
    val executionHistory: List<ExecutionHistoryEntry> = emptyList(),
    val projectName: String? = null,
    val projects: List<LocalProject> = emptyList(),
    val projectFiles: List<LocalProjectFile> = emptyList(),
    val activeFilePath: String = "main.py",
    val projectMessage: String? = null,
    val isProjectBusy: Boolean = false
) {
    val isDirty: Boolean get() = sourceCode != savedSourceCode
}

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val pythonExecutor: PythonExecutor,
    private val projectRepository: ProjectRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    init { refreshProjects() }

    fun updateCode(value: String) {
        _uiState.value = _uiState.value.copy(sourceCode = value, result = null)
    }

    fun updateInput(value: String) {
        _uiState.value = _uiState.value.copy(standardInput = value, result = null)
    }

    fun refreshProjects() {
        viewModelScope.launch {
            runCatching { projectRepository.listProjects() }
                .onSuccess { _uiState.value = _uiState.value.copy(projects = it) }
                .onFailure { _uiState.value = _uiState.value.copy(projectMessage = "Could not load projects: " + it.message) }
        }
    }

    private suspend fun saveActiveIfDirty(state: EditorUiState) {
        val name = state.projectName ?: return
        if (state.isDirty) {
            projectRepository.saveFile(LocalProject(name), state.activeFilePath, state.sourceCode)
        }
    }

    fun createProject(name: String) {
        if (_uiState.value.isProjectBusy) return
        viewModelScope.launch {
            val before = _uiState.value
            _uiState.value = before.copy(isProjectBusy = true, projectMessage = null)
            runCatching {
                saveActiveIfDirty(before)
                val project = projectRepository.createProject(name)
                Triple(project, projectRepository.readFile(project, "main.py"), projectRepository.listFiles(project))
            }.onSuccess { (project, source, files) ->
                _uiState.value = _uiState.value.copy(
                    sourceCode = source, savedSourceCode = source, projectName = project.name,
                    projects = projectRepository.listProjects(), projectFiles = files, activeFilePath = "main.py",
                    isProjectBusy = false, result = null, projectMessage = "Created project " + project.name + "."
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Project creation failed.")
            }
        }
    }

    fun openProject(project: LocalProject) {
        if (_uiState.value.isProjectBusy) return
        viewModelScope.launch {
            val before = _uiState.value
            _uiState.value = before.copy(isProjectBusy = true, projectMessage = null)
            runCatching {
                saveActiveIfDirty(before)
                Triple(projectRepository.readFile(project, "main.py"), projectRepository.listFiles(project), project.name)
            }.onSuccess { (source, files, name) ->
                _uiState.value = _uiState.value.copy(
                    sourceCode = source, savedSourceCode = source, projectName = name, projectFiles = files,
                    activeFilePath = "main.py", isProjectBusy = false, result = null,
                    projectMessage = "Opened " + name + "."
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Could not open project.")
            }
        }
    }

    fun createProjectFile(path: String) {
        val before = _uiState.value
        val projectName = before.projectName ?: run {
            _uiState.value = before.copy(projectMessage = "Create or open a project first.")
            return
        }
        if (before.isProjectBusy) return
        viewModelScope.launch {
            _uiState.value = before.copy(isProjectBusy = true, projectMessage = null)
            runCatching {
                saveActiveIfDirty(before)
                val project = LocalProject(projectName)
                val file = projectRepository.createFile(project, path)
                Triple(file, projectRepository.listFiles(project), projectRepository.readFile(project, file.relativePath))
            }.onSuccess { (file, files, source) ->
                _uiState.value = _uiState.value.copy(
                    activeFilePath = file.relativePath, sourceCode = source, savedSourceCode = source,
                    projectFiles = files, isProjectBusy = false, result = null,
                    projectMessage = "Created " + file.relativePath + "."
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Could not create file.")
            }
        }
    }

    fun duplicateActiveFile(newPath: String) {
        val before = _uiState.value
        val name = before.projectName ?: run {
            _uiState.value = before.copy(projectMessage = "Create or open a project first.")
            return
        }
        if (before.isProjectBusy) return
        viewModelScope.launch {
            _uiState.value = before.copy(isProjectBusy = true, projectMessage = null)
            runCatching {
                saveActiveIfDirty(before)
                val project = LocalProject(name)
                val duplicate = projectRepository.createFile(project, newPath)
                projectRepository.saveFile(project, duplicate.relativePath, before.sourceCode)
                duplicate to projectRepository.listFiles(project)
            }.onSuccess { (duplicate, files) ->
                _uiState.value = _uiState.value.copy(
                    activeFilePath = duplicate.relativePath,
                    sourceCode = before.sourceCode,
                    savedSourceCode = before.sourceCode,
                    projectFiles = files,
                    isProjectBusy = false,
                    result = null,
                    projectMessage = "Duplicated to " + duplicate.relativePath + "."
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(
                    isProjectBusy = false,
                    projectMessage = it.message ?: "Could not duplicate file."
                )
            }
        }
    }

    fun openProjectFile(file: LocalProjectFile) {
        val before = _uiState.value
        val name = before.projectName ?: return
        if (before.isProjectBusy || file.relativePath == before.activeFilePath) return
        viewModelScope.launch {
            _uiState.value = before.copy(isProjectBusy = true, projectMessage = null)
            runCatching {
                saveActiveIfDirty(before)
                projectRepository.readFile(LocalProject(name), file.relativePath)
            }.onSuccess { source ->
                _uiState.value = _uiState.value.copy(
                    sourceCode = source, savedSourceCode = source, activeFilePath = file.relativePath,
                    isProjectBusy = false, result = null, projectMessage = "Opened " + file.relativePath + "."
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
                    _uiState.value = _uiState.value.copy(
                        isProjectBusy = false, savedSourceCode = current.sourceCode,
                        projectMessage = "Saved " + name + "/" + current.activeFilePath + "."
                    )
                }.onFailure {
                    _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Save failed.")
                }
        }
    }

    fun renameActiveFile(newPath: String) {
        val before = _uiState.value
        val name = before.projectName ?: return
        if (before.isProjectBusy || before.activeFilePath == "main.py") {
            _uiState.value = before.copy(projectMessage = "Open a non-main Python file to rename it.")
            return
        }
        viewModelScope.launch {
            _uiState.value = before.copy(isProjectBusy = true, projectMessage = null)
            runCatching {
                saveActiveIfDirty(before)
                val renamed = projectRepository.renameFile(LocalProject(name), before.activeFilePath, newPath)
                projectRepository.listFiles(LocalProject(name)) to renamed
            }.onSuccess { (files, renamed) ->
                _uiState.value = _uiState.value.copy(
                    activeFilePath = renamed.relativePath, savedSourceCode = before.sourceCode,
                    projectFiles = files, isProjectBusy = false,
                    projectMessage = "Renamed file to " + renamed.relativePath + "."
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Rename failed.")
            }
        }
    }

    fun deleteActiveFile() {
        val before = _uiState.value
        val name = before.projectName ?: return
        if (before.isProjectBusy || before.activeFilePath == "main.py") {
            _uiState.value = before.copy(projectMessage = "The main.py entry file cannot be deleted.")
            return
        }
        viewModelScope.launch {
            _uiState.value = before.copy(isProjectBusy = true, projectMessage = null)
            runCatching {
                saveActiveIfDirty(before)
                val project = LocalProject(name)
                projectRepository.deleteFile(project, before.activeFilePath)
                projectRepository.readFile(project, "main.py") to projectRepository.listFiles(project)
            }.onSuccess { (mainSource, files) ->
                _uiState.value = _uiState.value.copy(
                    sourceCode = mainSource, savedSourceCode = mainSource, activeFilePath = "main.py",
                    projectFiles = files, isProjectBusy = false, result = null,
                    projectMessage = "Deleted the file. Returned to main.py."
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(isProjectBusy = false, projectMessage = it.message ?: "Delete failed.")
            }
        }
    }

    /**
     * Executes lesson-editor code as a standalone snippet.
     * Lesson execution must not accidentally run the currently opened project.
     */
    fun clearResult() {
        _uiState.value = _uiState.value.copy(result = null)
    }

    fun clearExecutionHistory() {
        _uiState.value = _uiState.value.copy(executionHistory = emptyList())
    }

    private fun publishExecution(sourceCode: String, result: ExecutionResult) {
        val current = _uiState.value
        val entry = ExecutionHistoryEntry(sourceCode, result, System.currentTimeMillis())
        _uiState.value = current.copy(
            isRunning = false,
            result = result,
            executionHistory = (listOf(entry) + current.executionHistory).take(MAX_HISTORY_ENTRIES)
        )
    }

    fun runLessonCode(sourceCode: String, standardInput: String) {
        val current = _uiState.value
        if (current.isRunning) return
        _uiState.value = current.copy(isRunning = true, result = null)
        viewModelScope.launch {
            val result = runCatching {
                pythonExecutor.execute(sourceCode, standardInput)
            }.getOrElse { failure ->
                ExecutionResult("", failure.message ?: "Could not execute lesson code.", "", 0, false)
            }
            publishExecution(sourceCode, result)
        }
    }

    fun runDebugCode() {
        val current = _uiState.value
        if (current.isRunning) return
        _uiState.value = current.copy(isRunning = true, result = null)
        viewModelScope.launch {
            val result = runCatching {
                pythonExecutor.trace(current.sourceCode, current.standardInput)
            }.getOrElse { failure ->
                ExecutionResult("", failure.message ?: "Could not trace Python code.", "", 0, false)
            }
            publishExecution(current.sourceCode, result)
        }
    }

    fun runCode() {
        val current = _uiState.value
        if (current.isRunning) return
        _uiState.value = current.copy(isRunning = true, result = null)
        viewModelScope.launch {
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
            publishExecution(current.sourceCode, result)
        }
    }
    private companion object {
        const val MAX_HISTORY_ENTRIES = 30
    }
}
