package com.nationvk.pythonmaster.feature.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EditorScreen(viewModel: EditorViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fileMessage by remember { mutableStateOf<String?>(null) }
    var newProjectName by remember { mutableStateOf("") }
    var newFilePath by remember { mutableStateOf("utils.py") }
    var renameFilePath by remember { mutableStateOf("") }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Unable to open the selected file.")
                }
            }.onSuccess {
                viewModel.updateCode(it)
                fileMessage = "File imported into the active editor."
            }.onFailure {
                fileMessage = "Import failed: " + (it.message ?: "unknown error")
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/x-python")) { uri ->
        if (uri != null) scope.launch {
            val code = state.sourceCode
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(code) }
                        ?: error("Unable to write to the selected location.")
                }
            }.onSuccess {
                fileMessage = "Python file exported successfully."
            }.onFailure {
                fileMessage = "Export failed: " + (it.message ?: "unknown error")
            }
        }
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete project file?") },
            text = { Text("This permanently deletes " + state.activeFilePath + " from this project. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmation = false
                    viewModel.deleteActiveFile()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) { Text("Cancel") }
            }
        )
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Python Workspace", style = MaterialTheme.typography.headlineMedium)
        Text("Embedded Python 3.12 • Offline execution", color = MaterialTheme.colorScheme.secondary)
        Text("CodeMirror 6 • Python syntax • Autocomplete • Multiple open tabs", color = MaterialTheme.colorScheme.secondary)

        Text("Local Projects", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = newProjectName,
            onValueChange = { newProjectName = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("New project name") },
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { viewModel.createProject(newProjectName); newProjectName = "" },
                enabled = newProjectName.isNotBlank() && !state.isProjectBusy
            ) { Text("Create") }
            Button(
                onClick = viewModel::saveProject,
                enabled = state.projectName != null && !state.isProjectBusy
            ) { Text(if (state.isProjectBusy) "Working…" else "Save active file") }
        }
        Text(
            state.projectName?.let { "Active project: " + it + "/main.py" } ?: "No project opened",
            color = MaterialTheme.colorScheme.secondary
        )
        if (state.projects.isNotEmpty()) {
            Text("Open project", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.projects.forEach { project ->
                    Button(onClick = { viewModel.openProject(project) }, enabled = !state.isProjectBusy) {
                        Text(project.name)
                    }
                }
            }
        }
        if (state.projectName != null) {
            Text("Project files", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = newFilePath,
                onValueChange = { newFilePath = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("New file path, e.g. utils.py or tools/helper.py") },
                singleLine = true
            )
            Button(onClick = { viewModel.createProjectFile(newFilePath) }, enabled = !state.isProjectBusy) {
                Text("Create Python file")
            }
            state.projectFiles.forEach { file ->
                Button(
                    onClick = { viewModel.openProjectFile(file) },
                    enabled = !state.isProjectBusy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (file.relativePath == state.activeFilePath) "● " + file.relativePath else file.relativePath) }
            }
            Text(
                "Active file: " + state.activeFilePath + if (state.isDirty) " • Unsaved changes" else " • Saved",
                color = if (state.isDirty) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
            )
            if (state.activeFilePath != "main.py") {
                OutlinedTextField(
                    value = renameFilePath,
                    onValueChange = { renameFilePath = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Rename active file to") },
                    placeholder = { Text("modules/helper.py") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.renameActiveFile(renameFilePath); renameFilePath = "" },
                        enabled = renameFilePath.isNotBlank() && !state.isProjectBusy
                    ) { Text("Rename file") }
                    Button(
                        onClick = { showDeleteConfirmation = true },
                        enabled = !state.isProjectBusy
                    ) { Text("Delete active file") }
                }
            }
        }
        state.projectMessage?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { importLauncher.launch(arrayOf("text/*", "application/octet-stream")) }) {
                Text("Import .py")
            }
            Button(onClick = { exportLauncher.launch(state.activeFilePath.substringAfterLast("/")) }) {
                Text("Export .py")
            }
        }
        fileMessage?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }

        Text("Security: Python code runs inside the app process, not an isolated sandbox. Run only code you trust.",
            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)

        EditorCodeEditor(sourceCode = state.sourceCode, onCodeChange = viewModel::updateCode)

        OutlinedTextField(
            value = state.standardInput,
            onValueChange = viewModel::updateInput,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Standard input (one line per input() call)") },
            minLines = 2
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::runCode, enabled = !state.isRunning) {
                if (state.isRunning) CircularProgressIndicator() else Text("Run Python")
            }
            OutlinedButton(onClick = viewModel::clearResult, enabled = state.result != null && !state.isRunning) {
                Text("Clear output")
            }
        }

        state.result?.let { result ->
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (result.success) "Execution completed" else "Execution failed",
                        color = if (result.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text("Execution time: " + result.executionTimeMs + " ms")
                    if (result.output.isNotEmpty()) {
                        Text("OUTPUT", style = MaterialTheme.typography.labelLarge)
                        Text(result.output, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (result.stderr.isNotEmpty()) {
                        Text("STDERR", style = MaterialTheme.typography.labelLarge)
                        Text(result.stderr, color = MaterialTheme.colorScheme.error)
                    }
                    result.error?.let { error ->
                        Text("TRACEBACK", style = MaterialTheme.typography.labelLarge)
                        Text(error, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
