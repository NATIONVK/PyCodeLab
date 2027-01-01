package com.nationvk.pythonmaster.feature.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
 import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val IdeBackground = Color(0xFF101116)
private val IdeSurface = Color(0xFF202330)
private val IdePanel = Color(0xFF111318)
private val IdeAccent = Color(0xFF8B5CF6)
private val IdeText = Color(0xFFE6E8EF)

@Composable
fun EditorScreen(onBack: () -> Unit = {}, viewModel: EditorViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activePanel by remember { mutableStateOf("OUTPUT") }
    var terminalHeight by remember { mutableStateOf(176f) }
    var showProjects by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showCreateProject by remember { mutableStateOf(false) }
    var showCreateFile by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showDuplicate by remember { mutableStateOf(false) }
    var showExplorer by remember { mutableStateOf(false) }
    var fileSearch by remember { mutableStateOf("") }
    var duplicatePath by remember { mutableStateOf("") }
    var newProjectName by remember { mutableStateOf("") }
    var newFilePath by remember { mutableStateOf("utils.py") }
    var renamePath by remember { mutableStateOf("") }
    var fileMessage by remember { mutableStateOf<String?>(null) }
    var traceIndex by remember { mutableStateOf(0) }
    var breakpoints by remember { mutableStateOf(setOf<Int>()) }
    var watchInput by remember { mutableStateOf("") }
    var watchedVariables by remember { mutableStateOf(setOf<String>()) }
    var screenEntered by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { screenEntered = true }
    val screenProgress by animateFloatAsState(targetValue = if (screenEntered) 1f else 0f, animationSpec = tween(360), label = "editor-screen-enter")

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Unable to open the selected file.")
                }
            }.onSuccess { viewModel.updateCode(it); fileMessage = "Imported into the active editor." }
                .onFailure { fileMessage = "Import failed: " + (it.message ?: "unknown error") }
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
            }.onSuccess { fileMessage = "Python file exported." }
                .onFailure { fileMessage = "Export failed: " + (it.message ?: "unknown error") }
        }
    }

    AnimatedVisibility(visible = showCreateProject, enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180)), exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.96f, animationSpec = tween(130))) {
        AlertDialog(
        onDismissRequest = { showCreateProject = false },
        title = { Text("Create project") },
        text = { OutlinedTextField(value = newProjectName, onValueChange = { newProjectName = it }, label = { Text("Project name") }, singleLine = true) },
        confirmButton = {
            TextButton(enabled = newProjectName.isNotBlank() && !state.isProjectBusy, onClick = {
                viewModel.createProject(newProjectName); newProjectName = ""; showCreateProject = false
            }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = { showCreateProject = false }) { Text("Cancel") } }
    )
    }
    AnimatedVisibility(visible = showCreateFile, enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180)), exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.96f, animationSpec = tween(130))) {
        AlertDialog(
        onDismissRequest = { showCreateFile = false },
        title = { Text("New Python file") },
        text = { OutlinedTextField(value = newFilePath, onValueChange = { newFilePath = it }, label = { Text("File path") }, placeholder = { Text("helpers/math_tools.py") }, singleLine = true) },
        confirmButton = {
            TextButton(enabled = newFilePath.isNotBlank() && !state.isProjectBusy, onClick = {
                viewModel.createProjectFile(newFilePath); newFilePath = "utils.py"; showCreateFile = false
            }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = { showCreateFile = false }) { Text("Cancel") } }
    )
    }
    AnimatedVisibility(visible = showRename, enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180)), exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.96f, animationSpec = tween(130))) {
        AlertDialog(
        onDismissRequest = { showRename = false },
        title = { Text("Rename file") },
        text = { OutlinedTextField(value = renamePath, onValueChange = { renamePath = it }, label = { Text("New path") }, singleLine = true) },
        confirmButton = {
            TextButton(enabled = renamePath.isNotBlank() && !state.isProjectBusy, onClick = {
                viewModel.renameActiveFile(renamePath); renamePath = ""; showRename = false
            }) { Text("Rename") }
        },
        dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancel") } }
    )
    }
    AnimatedVisibility(visible = showDuplicate, enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180)), exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.96f, animationSpec = tween(130))) {
        AlertDialog(
        onDismissRequest = { showDuplicate = false },
        title = { Text("Duplicate " + state.activeFilePath) },
        text = { OutlinedTextField(value = duplicatePath, onValueChange = { duplicatePath = it }, label = { Text("New file path") }, singleLine = true) },
        confirmButton = { TextButton(enabled = duplicatePath.isNotBlank() && !state.isProjectBusy, onClick = { viewModel.duplicateActiveFile(duplicatePath); duplicatePath = ""; showDuplicate = false }) { Text("Duplicate") } },
        dismissButton = { TextButton(onClick = { showDuplicate = false }) { Text("Cancel") } }
    )
    }
    AnimatedVisibility(visible = showDelete, enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180)), exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.96f, animationSpec = tween(130))) {
        AlertDialog(
        onDismissRequest = { showDelete = false },
        title = { Text("Delete ${state.activeFilePath}?") },
        text = { Text("This permanently removes this project file.") },
        confirmButton = { TextButton(onClick = { viewModel.deleteActiveFile(); showDelete = false }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } }
    )
    }


    Column(Modifier.fillMaxSize().graphicsLayer { alpha = screenProgress; translationY = (1f - screenProgress) * 16.dp.toPx() }.background(IdeBackground)) {
        Row(
            Modifier.fillMaxWidth().background(IdeSurface).padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IdeButton("‹", onBack, compact = true)
            Column(Modifier.weight(1f)) {
                Text(state.projectName ?: "Python Workspace", color = IdeText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Crossfade(targetState = state.isDirty, animationSpec = tween(140), label = "editor-save-state") { dirty ->
                    Text(state.activeFilePath + if (dirty) "  • Unsaved" else "  • Saved",
                        color = if (dirty) Color(0xFFFBBF24) else Color(0xFF9CA3AF), fontSize = 10.sp, maxLines = 1)
                }
            }
            AnimatedVisibility(
                visible = state.isProjectBusy,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(100))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.height(12.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFFA78BFA)
                    )
                    Text("Working…", color = Color(0xFFC4B5FD), fontSize = 9.sp)
                }
            }
            IdeButton("Save", viewModel::saveProject, enabled = state.projectName != null && !state.isProjectBusy)
            IdeButton(if (state.isRunning) "Running…" else "▶ Run", {
                activePanel = "OUTPUT"; viewModel.runCode()
            }, enabled = !state.isRunning, accent = true)
            Column {
                IdeButton("⋮", { showMore = true }, compact = true)
                DropdownMenu(expanded = showMore, onDismissRequest = { showMore = false }) {
                    DropdownMenuItem(text = { Text("New project") }, onClick = { showMore = false; showCreateProject = true })
                    DropdownMenuItem(text = { Text("New Python file") }, enabled = state.projectName != null, onClick = { showMore = false; showCreateFile = true })
                    DropdownMenuItem(text = { Text("Import .py") }, onClick = { showMore = false; importLauncher.launch(arrayOf("text/*", "application/octet-stream")) })
                    DropdownMenuItem(text = { Text("Export .py") }, onClick = { showMore = false; exportLauncher.launch(state.activeFilePath.substringAfterLast("/")) })
                    DropdownMenuItem(text = { Text("Duplicate active file") }, enabled = state.projectName != null && !state.isProjectBusy, onClick = { showMore = false; duplicatePath = "copy_" + state.activeFilePath.substringAfterLast("/"); showDuplicate = true })
                    DropdownMenuItem(text = { Text("Rename active file") }, enabled = state.projectName != null && state.activeFilePath != "main.py", onClick = { showMore = false; renamePath = state.activeFilePath; showRename = true })
                    DropdownMenuItem(text = { Text("Delete active file") }, enabled = state.projectName != null && state.activeFilePath != "main.py", onClick = { showMore = false; showDelete = true })
                }
            }
        }

        Row(Modifier.fillMaxWidth().background(Color(0xFF181B25)).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IdeButton(state.projectName ?: "Projects", { showProjects = true }, compact = true)
            Text("›", color = Color.Gray)
            Text(state.activeFilePath, color = IdeText, fontSize = 11.sp, maxLines = 1, modifier = Modifier.weight(1f))
            if (state.projectName != null) IdeButton("+ File", { showCreateFile = true }, compact = true)
        }
        DropdownMenu(expanded = showProjects, onDismissRequest = { showProjects = false }, modifier = Modifier.animateContentSize(tween(180))) {
            if (state.projects.isEmpty()) DropdownMenuItem(text = { Text("No saved projects") }, onClick = { showProjects = false })
            state.projects.forEach { project ->
                DropdownMenuItem(modifier = Modifier.animateContentSize(tween(160)), text = { Text(project.name) }, onClick = { viewModel.openProject(project); showProjects = false })
            }
            DropdownMenuItem(text = { Text("+ Create project") }, onClick = { showProjects = false; showCreateProject = true })
        }

        if (state.projectName != null) {
            Row(Modifier.fillMaxWidth().background(Color(0xFF171923)).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IdeButton(if (showExplorer) "Hide Explorer" else "Explorer", { showExplorer = !showExplorer }, compact = true)
                Text(state.projectFiles.size.toString() + " Python files", color = Color(0xFF9CA3AF), fontSize = 10.sp)
                Spacer(Modifier.weight(1f))
                IdeButton("+ File", { showCreateFile = true }, compact = true)
            }
            AnimatedVisibility(visible = showExplorer, enter = fadeIn(tween(180)) + expandVertically(tween(220)), exit = fadeOut(tween(140)) + shrinkVertically(tween(180))) {
                Column(Modifier.fillMaxWidth().height(150.dp).background(Color(0xFF151821)).verticalScroll(rememberScrollState()).padding(7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(value = fileSearch, onValueChange = { fileSearch = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search project files") })
                    val visibleFiles = remember(state.projectFiles, fileSearch) {
                        val query = fileSearch.trim()
                        state.projectFiles.filter { it.relativePath.contains(query, ignoreCase = true) }
                    }
                    AnimatedVisibility(visible = visibleFiles.isEmpty(), enter = fadeIn(tween(150)), exit = fadeOut(tween(100))) {
                        Text("No matching Python files.", color = Color(0xFF9CA3AF), fontSize = 11.sp)
                    }
                    visibleFiles.forEach { file ->
                        val depth = file.relativePath.count { character -> character == '/' }
                        val selected by animateFloatAsState(
                            targetValue = if (file.relativePath == state.activeFilePath) 1f else 0f,
                            animationSpec = tween(160),
                            label = "project-file-selection"
                        )
                        Surface(modifier = Modifier.fillMaxWidth(),
                            color = androidx.compose.ui.graphics.lerp(Color.Transparent, Color(0xFF343044), selected),
                            shape = RoundedCornerShape(5.dp), onClick = { viewModel.openProjectFile(file) }) {
                            Row(Modifier.fillMaxWidth().padding(start = (8 + depth * 14).dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text("PY", color = Color(0xFFA78BFA), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("  " + file.relativePath.substringAfterLast("/"), color = IdeText, fontSize = 11.sp)
                                Spacer(Modifier.weight(1f))
                                Text(file.relativePath, color = Color(0xFF777D8E), fontSize = 9.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        if (state.projectFiles.isNotEmpty()) Row(
            Modifier.fillMaxWidth().background(Color(0xFF171923)).horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            state.projectFiles.forEach { file ->
                Surface(
                    color = if (file.relativePath == state.activeFilePath) Color(0xFF343044) else Color(0xFF202330),
                    shape = RoundedCornerShape(6.dp),
                    onClick = { viewModel.openProjectFile(file) }
                ) {
                    Text(file.relativePath.substringAfterLast("/"),
                        color = if (file.relativePath == state.activeFilePath) Color(0xFFC4B5FD) else IdeText,
                        fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                }
            }
        }

        BoxEditorArea(
            sourceCode = state.sourceCode,
            onCodeChange = viewModel::updateCode,
            modifier = Modifier.weight(1f),
            debuggerLine = state.result?.trace?.getOrNull(traceIndex)?.line,
            breakpoints = breakpoints,
            onBreakpointToggle = { line -> breakpoints = if (line in breakpoints) breakpoints - line else breakpoints + line }
        )

        Column(Modifier.fillMaxWidth().background(IdePanel)) {
            Surface(
                modifier = Modifier.fillMaxWidth().height(12.dp).pointerInput(Unit) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        terminalHeight = (terminalHeight - dragAmount).coerceIn(112f, 420f)
                    }
                },
                color = IdePanel
            ) {
                Text("━━━━", color = Color(0xFF625D70), fontSize = 9.sp)
            }
            AnimatedVisibility(
                visible = state.isRunning || state.result != null,
                enter = fadeIn(tween(140)) + expandVertically(tween(160)),
                exit = fadeOut(tween(100)) + shrinkVertically(tween(120))
            ) {
                Column(
                    Modifier.fillMaxWidth().background(Color(0xFF171923)).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (state.isRunning) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.height(14.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFFA78BFA)
                            )
                            Text("Running Python 3.12…", color = Color(0xFFC4B5FD), fontSize = 10.sp)
                        }
                        androidx.compose.material3.LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFF8B5CF6),
                            trackColor = Color(0xFF303442)
                        )
                    } else {
                        val result = state.result
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(
                                if (result?.success == true) "✓" else "✕",
                                color = if (result?.success == true) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (result?.success == true) "Execution completed" else "Execution failed",
                                color = if (result?.success == true) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            result?.let { Text("${it.executionTimeMs} ms", color = Color(0xFF9CA3AF), fontSize = 10.sp) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().background(IdeSurface).padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("OUTPUT", "TERMINAL", "ERRORS", "DEBUG", "INPUT", "HISTORY").forEach { tab ->
                        Surface(color = if (activePanel == tab) Color(0xFF343044) else Color.Transparent,
                            shape = RoundedCornerShape(5.dp), onClick = { activePanel = tab }) {
                            Text(tab, color = if (activePanel == tab) Color(0xFFC4B5FD) else Color(0xFF9CA3AF),
                                fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp))
                        }
                    }
                }
                if (activePanel == "DEBUG") IdeButton("Trace", {
                    traceIndex = 0
                    viewModel.runDebugCode()
                }, enabled = !state.isRunning, compact = true, accent = true)
                IdeButton("Clear", {
                    if (activePanel == "HISTORY") viewModel.clearExecutionHistory() else viewModel.clearResult()
                }, compact = true)
            }
            Surface(Modifier.fillMaxWidth().height(terminalHeight.dp).animateContentSize(tween(220)), color = IdePanel) {
                when (activePanel) {
                    "INPUT" -> Column(Modifier.fillMaxSize().padding(8.dp)) {
                        OutlinedTextField(value = state.standardInput, onValueChange = viewModel::updateInput,
                            modifier = Modifier.fillMaxWidth().weight(1f), label = { Text("Standard input • one line per input() call") }, minLines = 2)
                        Text("প্রতিটি input() পরের লাইনের মান পড়বে। একাধিক input() থাকলে প্রতিটির মান আলাদা লাইনে লিখুন।",
                            color = Color(0xFF9CA3AF), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                    "ERRORS" -> TerminalText(state.result?.error ?: state.result?.stderr ?: "No errors.", state.result?.success == false)
                    "DEBUG" -> {
                        val trace = state.result?.trace.orEmpty()
                        val currentIndex = traceIndex.coerceIn(0, (trace.size - 1).coerceAtLeast(0))
                        val currentEvent = trace.getOrNull(currentIndex)
                        val nextBreakpointIndex = remember(trace, currentIndex, breakpoints) {
                            (currentIndex + 1 until trace.size).firstOrNull {
                                trace[it].type == "line" && trace[it].line in breakpoints
                            }
                        }
                        val previousBreakpointIndex = remember(trace, currentIndex, breakpoints) {
                            (currentIndex - 1 downTo 0).firstOrNull {
                                trace[it].type == "line" && trace[it].line in breakpoints
                            }
                        }
                        val callStack = remember(trace, currentIndex) {
                            buildList {
                                trace.take(currentIndex + 1).forEach { event ->
                                    when (event.type) {
                                        "call" -> add(event.function)
                                        "return" -> if (isNotEmpty()) removeAt(lastIndex)
                                    }
                                }
                            }
                        }
                        Column(Modifier.fillMaxSize().padding(8.dp)) {
                            Text("TRACE REPLAY  •  ${trace.size} events  •  ${breakpoints.size} breakpoints",
                                color = Color(0xFFA78BFA), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            if (trace.isEmpty()) {
                                Text(if (state.isRunning) "Tracing Python execution…" else "Tap Trace to record execution. Step controls inspect the recorded run, not a live paused process.",
                                    color = Color(0xFFCBD5E1), fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp))
                            } else {
                                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    IdeButton("Into", { traceIndex = (currentIndex + 1).coerceAtMost(trace.lastIndex) }, enabled = currentIndex < trace.lastIndex, compact = true, accent = true)
                                    IdeButton("Over", {
                                        val function = currentEvent?.function
                                        val next = (currentIndex + 1 until trace.size).firstOrNull { trace[it].function == function && trace[it].type == "line" }
                                        traceIndex = next ?: trace.lastIndex
                                    }, enabled = currentIndex < trace.lastIndex, compact = true)
                                    IdeButton("Out", {
                                        val parentFunction = callStack.getOrNull(callStack.lastIndex - 1) ?: "<module>"
                                        val next = (currentIndex + 1 until trace.size).firstOrNull {
                                            trace[it].type == "line" && trace[it].function == parentFunction
                                        }
                                        traceIndex = next ?: trace.lastIndex
                                    }, enabled = currentIndex < trace.lastIndex && callStack.isNotEmpty(), compact = true)
                                    IdeButton("Next BP", {
                                        nextBreakpointIndex?.let { traceIndex = it }
                                    }, enabled = nextBreakpointIndex != null, compact = true)
                                    IdeButton("Prev BP", {
                                        previousBreakpointIndex?.let { traceIndex = it }
                                    }, enabled = previousBreakpointIndex != null, compact = true)
                                }
                                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IdeButton("Reset", { traceIndex = 0 }, enabled = currentIndex > 0, compact = true)
                                    IdeButton("◀ Back", { traceIndex = (currentIndex - 1).coerceAtLeast(0) }, enabled = currentIndex > 0, compact = true)
                                    IdeButton("Next ▶", { traceIndex = (currentIndex + 1).coerceAtMost(trace.lastIndex) }, enabled = currentIndex < trace.lastIndex, compact = true)
                                    IdeButton("Clear BP", { breakpoints = emptySet() }, enabled = breakpoints.isNotEmpty(), compact = true)
                                    currentEvent?.let { event ->
                                        IdeButton(if (event.line in breakpoints) "Remove BP" else "Set BP", {
                                            breakpoints = if (event.line in breakpoints) breakpoints - event.line else breakpoints + event.line
                                        }, compact = true)
                                    }
                                }
                                currentEvent?.let { event ->
                                    Text("Event ${currentIndex + 1}/${trace.size}  •  ${event.type.uppercase()}  •  ${event.function}()  •  Line ${event.line}",
                                        color = Color(0xFFFBBF24), fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                                    Row(Modifier.fillMaxWidth().weight(1f).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                                            Text("CALL STACK", color = Color(0xFFA78BFA), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            if (callStack.isEmpty()) Text("Global scope", color = Color(0xFF9CA3AF), fontSize = 10.sp)
                                            callStack.forEachIndexed { index, function ->
                                                Text((if (index == callStack.lastIndex) "▸ " else "  ") + function + "()",
                                                    color = if (index == callStack.lastIndex) Color(0xFFFBBF24) else IdeText,
                                                    fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                                            }
                                            Text("WATCH", color = Color(0xFFA78BFA), fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(top = 10.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                OutlinedTextField(value = watchInput, onValueChange = { watchInput = it },
                                                    modifier = Modifier.weight(1f), singleLine = true, placeholder = { Text("variable name") })
                                                IdeButton("+", {
                                                    val name = watchInput.trim()
                                                    if (name.matches(Regex("[A-Za-z_][A-Za-z0-9_]*"))) watchedVariables = watchedVariables + name
                                                    watchInput = ""
                                                }, enabled = watchInput.isNotBlank(), compact = true)
                                            }
                                            watchedVariables.forEach { name ->
                                                Text("$name = ${event.variables[name] ?: "<not in this frame>"}",
                                                    color = Color(0xFF93C5FD), fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                                            }
                                        }
                                        Column(Modifier.weight(1.15f).verticalScroll(rememberScrollState())) {
                                            Text("LOCAL VARIABLES", color = Color(0xFFA78BFA), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            if (event.variables.isEmpty()) Text("No local variables.", color = Color(0xFF9CA3AF), fontSize = 10.sp)
                                            event.variables.forEach { (name, value) ->
                                                Text("$name = $value", color = IdeText, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                                            }
                                            event.exception?.let { Text("Exception: $it", color = Color(0xFFFCA5A5), fontSize = 10.sp) }
                                            if (state.result?.traceTruncated == true) Text("Trace capped at 500 events.", color = Color(0xFFFBBF24), fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "HISTORY" -> TerminalText(
                        remember(state.executionHistory) {
                        state.executionHistory.mapIndexed { index, entry ->
                            val result = entry.result
                            buildString {
                                append("#").append(index + 1).append(if (result.success) "  ✓ " else "  ✕ ")
                                append(result.executionTimeMs).append(" ms\n")
                                if (result.output.isNotBlank()) append(result.output).append("\n")
                                if (result.stderr.isNotBlank()) append("[stderr]\n").append(result.stderr).append("\n")
                                if (!result.error.isNullOrBlank()) append("[traceback]\n").append(result.error).append("\n")
                                append("[code]\n").append(entry.sourceCode.take(500))
                            }
                        }.joinToString("\n\n").ifBlank { "No execution history yet. Run a Python program to create the first entry." }
                        })
                    "TERMINAL" -> TerminalText(
                        remember(state.result) {
                            (state.result?.output.orEmpty() + if (state.result?.stderr.orEmpty().isNotBlank()) "\n" + state.result?.stderr.orEmpty() else "")
                                .ifBlank { "Python 3.12 • Local offline runtime\nRun a program to see its output here." }
                        })
                    else -> {
                        val result = state.result
                        TerminalText(when {
                            state.isRunning -> "Executing Python code…"
                            result == null -> "Python 3.12 • Offline execution\nPress Run to execute the current file."
                            result.output.isNotBlank() -> result.output + "\n\n" + if (result.success) "✓ Completed in ${result.executionTimeMs} ms" else "✕ Execution failed"
                            result.success -> "✓ Completed in ${result.executionTimeMs} ms\nProgram finished without printed output."
                            else -> "Execution failed. Open the Errors tab for traceback."
                        }, result?.success == false)
                    }
                }
            }
        }
        (fileMessage ?: state.projectMessage)?.let {
            Text(it, color = Color(0xFFB8A6F6), fontSize = 10.sp,
                modifier = Modifier.fillMaxWidth().background(IdeSurface).padding(horizontal = 10.dp, vertical = 4.dp), maxLines = 2)
        }
    }
}

@Composable
private fun BoxEditorArea(
    sourceCode: String,
    onCodeChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    debuggerLine: Int? = null,
    breakpoints: Set<Int> = emptySet(),
    onBreakpointToggle: (Int) -> Unit = {}
) {
    Surface(modifier = modifier.fillMaxWidth(), color = Color(0xFF171923)) {
        EditorCodeEditor(sourceCode, onCodeChange, Modifier.fillMaxSize(), editorHeight = null, debuggerLine = debuggerLine, breakpoints = breakpoints, onBreakpointToggle = onBreakpointToggle)
    }
}

@Composable
private fun TerminalText(text: String, error: Boolean = false) {
    val scrollState = rememberScrollState()
    LaunchedEffect(text) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }
    Column(Modifier.fillMaxSize().verticalScroll(scrollState).padding(horizontal = 12.dp, vertical = 9.dp)) {
        Crossfade(targetState = text, animationSpec = tween(120), label = "terminal-output-change") { displayedText ->
            Text(displayedText, color = if (error) Color(0xFFFCA5A5) else Color(0xFFD1D5DB),
                fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun IdeButton(label: String, onClick: () -> Unit, enabled: Boolean = true, compact: Boolean = false, accent: Boolean = false) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val interaction by interactionSource.interactions.collectAsState(initial = null)
    val pressed = interaction is androidx.compose.foundation.interaction.PressInteraction.Press
    val pressScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = tween(110),
        label = "ide-button-press"
    )
    Button(onClick = onClick, enabled = enabled, interactionSource = interactionSource,
        modifier = Modifier.graphicsLayer { scaleX = pressScale; scaleY = pressScale },
        contentPadding = if (compact) androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 5.dp)
            else androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 7.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (accent) IdeAccent else Color(0xFF303442),
            contentColor = Color.White, disabledContainerColor = Color(0xFF292D38), disabledContentColor = Color(0xFF858A98)),
        shape = RoundedCornerShape(7.dp)) {
        Text(label, fontSize = if (compact) 11.sp else 12.sp, maxLines = 1)
    }
}
