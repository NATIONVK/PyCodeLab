package com.nationvk.pythonmaster.feature.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun EditorScreen(viewModel: EditorViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Python Workspace", style = MaterialTheme.typography.headlineMedium)
        Text("Embedded Python 3.12 • Offline execution", color = MaterialTheme.colorScheme.secondary)

        OutlinedTextField(
            value = state.sourceCode,
            onValueChange = viewModel::updateCode,
            modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp),
            label = { Text("Python code") },
            minLines = 8,
            textStyle = MaterialTheme.typography.bodyMedium
        )

        OutlinedTextField(
            value = state.standardInput,
            onValueChange = viewModel::updateInput,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Standard input (one line per input() call)") },
            minLines = 2
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = viewModel::runCode, enabled = !state.isRunning) {
                if (state.isRunning) {
                    CircularProgressIndicator()
                } else {
                    Text("Run Python")
                }
            }
        }

        state.result?.let { result ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (result.success) "Execution completed" else "Execution failed",
                        color = if (result.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text("Execution time: ${result.executionTimeMs} ms")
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
