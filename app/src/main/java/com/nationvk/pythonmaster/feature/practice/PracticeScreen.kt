package com.nationvk.pythonmaster.feature.practice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nationvk.pythonmaster.feature.editor.EditorCodeEditor
import com.nationvk.pythonmaster.feature.editor.EditorViewModel
import com.nationvk.pythonmaster.feature.learn.CurriculumRepository
import com.nationvk.pythonmaster.feature.learn.Lesson

private data class PracticeSnippet(val title: String, val code: String, val input: String = "")

private val practiceSnippets = listOf(
    PracticeSnippet("Input and output", "name = input(\"What is your name? \")\nprint(f\"Hello, {name}!\")", "Python Master"),
    PracticeSnippet("Conditionals", "number = int(input(\"Enter a number: \"))\nif number % 2 == 0:\n    print(\"Even number\")\nelse:\n    print(\"Odd number\")", "7"),
    PracticeSnippet("Loops", "for number in range(1, 6):\n    print(number, \"squared =\", number ** 2)"),
    PracticeSnippet("Functions", "def calculate_total(price, quantity):\n    return price * quantity\n\nprint(\"Total:\", calculate_total(125, 3))"),
    PracticeSnippet("Lists", "tasks = [\"Study Python\", \"Practise coding\"]\ntasks.append(\"Build a project\")\nfor index, task in enumerate(tasks, start=1):\n    print(index, task)")
)

@Composable
fun PracticeScreen() {
    val context = LocalContext.current
    val viewModel: PracticeViewModel = hiltViewModel()
    val editorViewModel: EditorViewModel = hiltViewModel()
    val attempts by viewModel.attemptCount.collectAsStateWithLifecycle()
    val correct by viewModel.correctCount.collectAsStateWithLifecycle()
    val editor by editorViewModel.uiState.collectAsStateWithLifecycle()
    val levels = remember(context) { runCatching { CurriculumRepository(context).loadLevels() }.getOrDefault(emptyList()) }
    val lessons = remember(levels) { levels.flatMap { it.lessons } }
    var selectedLesson by remember { mutableStateOf<Lesson?>(null) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var submitted by remember { mutableStateOf(false) }
    var codingMode by remember { mutableStateOf(true) }
    var screenEntered by remember { mutableStateOf(false) }
    val screenProgress by animateFloatAsState(if (screenEntered) 1f else 0f, tween(380), label = "practice-screen-enter")

    LaunchedEffect(Unit) {
        screenEntered = true
        editorViewModel.updateCode(practiceSnippets.first().code)
        editorViewModel.updateInput(practiceSnippets.first().input)
    }

    if (selectedLesson != null) {
        val lesson = selectedLesson!!
        Column(Modifier.fillMaxSize().graphicsLayer { alpha = screenProgress; translationY = (1f - screenProgress) * 18.dp.toPx() }.verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { selectedLesson = null; submitted = false }) { Text("← All quizzes") }
            Text(lesson.title.en, style = MaterialTheme.typography.headlineSmall)
            Text(lesson.quiz.question.en, style = MaterialTheme.typography.titleMedium)
            lesson.quiz.options.forEachIndexed { index, option ->
                OutlinedButton(onClick = { if (!submitted) selectedAnswer = index }, modifier = Modifier.fillMaxWidth()) {
                    Text((if (selectedAnswer == index) "◉  " else "○  ") + option.en)
                }
            }
            if (submitted) {
                val isCorrect = selectedAnswer == lesson.quiz.correctIndex
                Text(if (isCorrect) "Correct answer!" else "Incorrect. Review the explanation.",
                    color = if (isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                Text(lesson.quiz.explanation.en)
                Button(onClick = { selectedLesson = null; submitted = false }) { Text("Back to quizzes") }
            } else {
                Button(
                    onClick = {
                        viewModel.submit(lesson.id, selectedAnswer, lesson.quiz.correctIndex)
                        submitted = true
                    },
                    enabled = selectedAnswer >= 0,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Submit answer") }
            }
        }
    } else {
        Column(Modifier.fillMaxSize().graphicsLayer { alpha = screenProgress; translationY = (1f - screenProgress) * 18.dp.toPx() }.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Practice Lab", style = MaterialTheme.typography.headlineMedium)
            Text("Write Python, run it offline, inspect output and errors, then practise with quizzes.",
                color = MaterialTheme.colorScheme.secondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (codingMode) Button(onClick = { codingMode = true }) { Text("Code Terminal") }
                else OutlinedButton(onClick = { codingMode = true }) { Text("Code Terminal") }
                if (!codingMode) Button(onClick = { codingMode = false }) { Text("Quizzes") }
                else OutlinedButton(onClick = { codingMode = false }) { Text("Quizzes") }
            }
            AnimatedVisibility(modifier = Modifier.weight(1f), visible = codingMode, enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 18 }, exit = fadeOut(tween(140)) + slideOutVertically(tween(140)) { it / 24 }) {
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Card(Modifier.animateContentSize(tween(220))) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Quick-start examples", style = MaterialTheme.typography.titleMedium)
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    practiceSnippets.forEach { snippet ->
                                        key(snippet.title) {
                                        OutlinedButton(onClick = {
                                            editorViewModel.updateCode(snippet.code)
                                            editorViewModel.updateInput(snippet.input)
                                        }) { Text(snippet.title) }
                                        }
                                    }
                                }
                                Text("Choose an example or write your own code below.", color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                    item {
                        Card {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Python Editor", style = MaterialTheme.typography.titleLarge)
                                    Text("Python 3.12", color = MaterialTheme.colorScheme.secondary)
                                }
                                EditorCodeEditor(
                                    sourceCode = editor.sourceCode,
                                    onCodeChange = editorViewModel::updateCode,
                                    modifier = Modifier.fillMaxWidth(),
                                    editorHeight = 360.dp
                                )
                                OutlinedTextField(
                                    value = editor.standardInput,
                                    onValueChange = editorViewModel::updateInput,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Program input (one line per input() call)") },
                                    minLines = 2
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { editorViewModel.runLessonCode(editor.sourceCode, editor.standardInput) },
                                        enabled = !editor.isRunning
                                    ) {
                                        if (editor.isRunning) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                        else Text("▶ Run")
                                    }
                                    OutlinedButton(onClick = { editorViewModel.updateCode(""); editorViewModel.updateInput("") }) {
                                        Text("Clear")
                                    }
                                    OutlinedButton(onClick = {
                                        editorViewModel.updateCode(practiceSnippets.first().code)
                                        editorViewModel.updateInput(practiceSnippets.first().input)
                                    }) { Text("Reset") }
                                }
                            }
                        }
                    }
                    item {
                        Card {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Run Console", style = MaterialTheme.typography.titleLarge)
                                    OutlinedButton(onClick = { editorViewModel.clearResult() }, enabled = editor.result != null && !editor.isRunning) { Text("Clear output") }
                                }
                                Text("OUTPUT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                val result = editor.result
                                if (editor.isRunning) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text("Running Python code…")
                                    }
                                } else if (result == null) {
                                    Text("Your program output will appear here after you press Run.",
                                        color = MaterialTheme.colorScheme.secondary)
                                } else {
                                    Text(if (result.success) "Process finished successfully" else "Process finished with errors",
                                        color = if (result.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                    Text(result.output.ifBlank { "(no output)" }, style = MaterialTheme.typography.bodyMedium)
                                    if (result.stderr.isNotBlank()) {
                                        Text("STDERR", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                                        Text(result.stderr, color = MaterialTheme.colorScheme.error)
                                    }
                                    result.error?.let {
                                        Text("TRACEBACK", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                                        Text(it, color = MaterialTheme.colorScheme.error)
                                    }
                                    Text("Execution time: ${result.executionTimeMs} ms", color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                    item {
                        Text("Runs locally with the embedded Python runtime. No internet connection is required.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            AnimatedVisibility(modifier = Modifier.weight(1f), visible = !codingMode, enter = fadeIn(tween(220)) + expandVertically(tween(220)), exit = fadeOut(tween(140)) + shrinkVertically(tween(180))) {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Card(Modifier.animateContentSize(tween(220))) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Practice progress", style = MaterialTheme.typography.titleMedium)
                                Text("Attempts: $attempts   •   Correct: $correct")
                                Text("Accuracy: " + if (attempts == 0) "0%" else "${correct * 100 / attempts}%")
                            }
                        }
                    }
                    if (lessons.isEmpty()) item {
                        AnimatedVisibility(visible = true, enter = fadeIn(tween(180)) + expandVertically(tween(220))) {
                            Card(Modifier.fillMaxWidth().animateContentSize(tween(200))) {
                                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("No published quizzes are available yet.", style = MaterialTheme.typography.titleSmall)
                                    Text("New quizzes will appear here when the curriculum is available.",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    items(lessons, key = { it.id }) { lesson ->
                        Card(Modifier.animateContentSize(tween(220))) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(lesson.title.en, style = MaterialTheme.typography.titleMedium)
                                Text(lesson.topic)
                                OutlinedButton(onClick = {
                                    selectedLesson = lesson
                                    selectedAnswer = -1
                                    submitted = false
                                }) { Text("Start quiz") }
                            }
                        }
                    }
                }
            }
        }
    }
}
