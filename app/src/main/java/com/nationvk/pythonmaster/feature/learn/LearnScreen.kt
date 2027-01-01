package com.nationvk.pythonmaster.feature.learn

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nationvk.pythonmaster.feature.editor.EditorCodeEditor
import com.nationvk.pythonmaster.feature.editor.EditorViewModel

@Composable
fun LearnScreen() {
    val context = LocalContext.current
    val progressViewModel: LearningProgressViewModel = hiltViewModel()
    val editorViewModel: EditorViewModel = hiltViewModel()
    val completed by progressViewModel.completedLessons.collectAsStateWithLifecycle()
    val editor by editorViewModel.uiState.collectAsStateWithLifecycle()
    val completedIds = remember(completed) { completed.map { it.lessonId }.toSet() }
    val levels = remember { runCatching { CurriculumRepository(context).loadLevels() }.getOrDefault(emptyList()) }
    var bangla by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<Lesson?>(null) }
    var showSolution by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf<Int?>(null) }
    var showLineDetails by remember { mutableStateOf(false) }
    val allLessons = remember(levels) { levels.flatMap { it.lessons } }
    val selectedIndex = remember(selected, allLessons) { allLessons.indexOfFirst { it.id == selected?.id } }
    val nextLesson = allLessons.getOrNull(selectedIndex + 1)

    fun openLesson(lesson: Lesson) {
        selected = lesson
        showSolution = false
        answer = null
        showLineDetails = false
        editorViewModel.updateCode(lesson.exercise.starterCode)
        editorViewModel.updateInput("")
    }

    if (selected != null) {
        val lesson = selected!!
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(260)) + slideInVertically(
                initialOffsetY = { it / 14 },
                animationSpec = tween(260)
            ),
            label = "lesson-screen-enter"
        ) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                OutlinedButton(onClick = { selected = null; showSolution = false; answer = null }) {
                    Text(if (bangla) "← পাঠসমূহ" else "← Lessons")
                }
                Text(lesson.title.text(bangla), style = MaterialTheme.typography.headlineSmall)
                Text(lesson.durationMinutes.toString() + " min • " + lesson.topic, color = MaterialTheme.colorScheme.secondary)
            }
            if (lesson.learningObjectives.isNotEmpty()) item {
                LessonSection(if (bangla) "এই পাঠ শেষে যা শিখবেন" else "Learning objectives",
                    lesson.learningObjectives.mapIndexed { i, x -> "• " + x.text(bangla) }.joinToString("\n"))
            }
            item { LessonSection(if (bangla) "সংজ্ঞা" else "Definition", lesson.definition.text(bangla)) }
            item { LessonSection(if (bangla) "ধাপে ধাপে ব্যাখ্যা" else "Step-by-step explanation", lesson.explanation.text(bangla)) }
            if (lesson.keyPoints.isNotEmpty()) item {
                LessonSection(if (bangla) "গুরুত্বপূর্ণ বিষয়" else "Key concepts",
                    lesson.keyPoints.mapIndexed { index, point -> "${index + 1}. ${point.text(bangla)}" }.joinToString("\n"))
            }
            if (lesson.requiredConcepts.isNotEmpty()) item {
                LessonSection(if (bangla) "প্রয়োজনীয় Python Concepts" else "Required Python concepts",
                    lesson.requiredConcepts.joinToString("\n") { "• " + it })
            }
            if (lesson.developmentSteps.isNotEmpty()) item {
                LessonSection(if (bangla) "ধাপে ধাপে Project Development" else "Step-by-step project development",
                    lesson.developmentSteps.mapIndexed { index, step -> (index + 1).toString() + ". " + step.text(bangla) }.joinToString("\n"))
            }
            item { LessonSection("Syntax", lesson.syntax, true) }
            item { LessonSection(if (bangla) "সম্পূর্ণ Code Example" else "Complete code example", lesson.example, true) }
            if (lesson.lineByLine.isNotEmpty()) item {
                Card(Modifier.fillMaxWidth().animateContentSize()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (bangla) "Line-by-line explanation" else "Line-by-line explanation", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = { showLineDetails = !showLineDetails }) {
                            Text(if (showLineDetails) "Hide details" else "Explain every line")
                        }
                        AnimatedVisibility(showLineDetails, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                lesson.lineByLine.forEachIndexed { index, line ->
                                    key(index) {
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Line ${index + 1}", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelSmall)
                                            Text(line.code.ifBlank { " " }, style = MaterialTheme.typography.bodyMedium)
                                            Text(line.explanation.text(bangla), style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (lesson.visualFlow.isNotEmpty()) item {
                LessonSection(if (bangla) "Visual learning flow" else "Visual learning flow",
                    lesson.visualFlow.mapIndexed { i, step -> "●  ${i + 1}. ${step.text(bangla)}" }.joinToString("\n"))
            }
            item { LessonSection("Expected output", lesson.expectedOutput, true) }
            if (lesson.codeExamples.isNotEmpty()) item {
                Card(Modifier.fillMaxWidth().animateContentSize()) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (bangla) "আরও Code Examples" else "More code examples",
                            style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (bangla) "প্রথমে ছোট উদাহরণ, তারপর ধীরে ধীরে বড়। আগে নিজে code-টা বোঝার চেষ্টা কর, দরকার হলে ব্যাখ্যা খুলে দেখ।"
                            else "Start small and gradually move to longer examples. Try to understand the code first, then open the explanation.",
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        lesson.codeExamples.forEachIndexed { index, sample ->
                            key(index) {
                            CodeExampleCard(
                                index = index,
                                sample = sample,
                                bangla = bangla,
                                onLoad = {
                                    editorViewModel.updateCode(sample.code)
                                    editorViewModel.updateInput("")
                                }
                            )
                            }
                        }
                    }
                }
            }
            item { LessonSection(if (bangla) "বাস্তব প্রয়োগ" else "Real-world use", lesson.realWorld.text(bangla)) }
            item { LessonSection(if (bangla) "সাধারণ ভুল" else "Common mistakes", lesson.mistakes.joinToString("\n") { "• " + it.text(bangla) }) }

            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (bangla) "Live Python Editor" else "Live Python Editor", style = MaterialTheme.typography.titleLarge)
                        Text("Offline Python 3.12 • CodeMirror 6", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { editorViewModel.updateCode(lesson.example) }) { Text(if (bangla) "Example নিন" else "Load example") }
                            OutlinedButton(onClick = { editorViewModel.updateCode(lesson.exercise.starterCode) }) { Text(if (bangla) "Reset" else "Reset") }
                        }
                        EditorCodeEditor(
                            sourceCode = editor.sourceCode,
                            onCodeChange = editorViewModel::updateCode,
                            modifier = Modifier.fillMaxWidth().height(280.dp)
                        )
                        OutlinedTextField(
                            value = editor.standardInput,
                            onValueChange = editorViewModel::updateInput,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(if (bangla) "Program input (যদি প্রয়োজন হয়)" else "Program input (if required)") },
                            minLines = 1
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { editorViewModel.runLessonCode(editor.sourceCode, editor.standardInput) }, enabled = !editor.isRunning) {
                                if (editor.isRunning) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Text("▶ Run Python")
                            }
                            OutlinedButton(onClick = { editorViewModel.updateCode("") }) { Text("Clear") }
                        }
                        editor.result?.let { result ->
                            HorizontalDivider()
                            Text(if (result.success) "Execution completed" else "Execution failed",
                                color = if (result.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.titleSmall)
                            Text("Time: ${result.executionTimeMs} ms", color = MaterialTheme.colorScheme.secondary)
                            if (result.output.isNotEmpty()) {
                                Text("OUTPUT", style = MaterialTheme.typography.labelMedium)
                                Text(result.output, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (result.stderr.isNotEmpty()) Text(result.stderr, color = MaterialTheme.colorScheme.error)
                            result.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (bangla) "Practice task" else "Practice task", style = MaterialTheme.typography.titleMedium)
                        Text(lesson.exercise.prompt.text(bangla))
                        Text("Starter code", style = MaterialTheme.typography.labelMedium)
                        Text(lesson.exercise.starterCode, style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = { showSolution = !showSolution }) { Text(if (showSolution) "Hide solution" else "Show solution") }
                        AnimatedVisibility(showSolution, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                            Text(lesson.exercise.solution, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (lesson.practiceChallenges.isNotEmpty()) item {
                LessonSection(if (bangla) "Practice challenges" else "Practice challenges",
                    lesson.practiceChallenges.joinToString("\n") { "• " + it.text(bangla) })
            }
            item {
                LessonSection("Quick check", lesson.quiz.question.text(bangla))
                lesson.quiz.options.forEachIndexed { index, option ->
                    OutlinedButton(onClick = { answer = index }, modifier = Modifier.fillMaxWidth()) {
                        Text((if (answer == index) "◉  " else "○  ") + option.text(bangla))
                    }
                }
                if (answer != null) {
                    val correct = answer == lesson.quiz.correctIndex
                    Text(if (correct) "Correct! ✓" else "Not quite. Try again.",
                        color = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    if (correct) Text(lesson.quiz.explanation.text(bangla))
                }
            }
            item {
                val isCompleted = lesson.id in completedIds
                Button(onClick = { progressViewModel.markCompleted(lesson.id, answer == lesson.quiz.correctIndex) },
                    modifier = Modifier.fillMaxWidth(), enabled = !isCompleted) {
                    Text(if (isCompleted) { if (bangla) "পাঠ সম্পন্ন হয়েছে ✓" else "Lesson completed ✓" }
                    else { if (bangla) "পাঠ সম্পন্ন হিসেবে চিহ্নিত করুন" else "Mark lesson complete" })
                }
            }
            item {
                if (nextLesson != null) Button(onClick = { openLesson(nextLesson) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (bangla) "পরবর্তী পাঠ  →" else "Next lesson  →")
                } else OutlinedButton(onClick = { selected = null; showSolution = false; answer = null }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (bangla) "সব পাঠের তালিকায় ফিরুন" else "Back to all lessons")
                }
            }
        }
        }
    } else {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(220)) + slideInVertically(
                initialOffsetY = { -it / 18 },
                animationSpec = tween(220)
            ),
            label = "level-list-enter"
        ) {
        LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("LEARN PYTHON", color = MaterialTheme.colorScheme.secondary)
                        Text(if (bangla) "শেখার যাত্রা শুরু করুন" else "Your learning path", style = MaterialTheme.typography.headlineSmall)
                    }
                    OutlinedButton(onClick = { bangla = !bangla }) { Text(if (bangla) "বাংলা" else "English") }
                }
                Text(if (bangla) "১০টি ধাপে Python শিখুন, ভিত্তি থেকে স্বাধীন project development পর্যন্ত।" else "Ten learning stages, from fundamentals to independent project development.")
            }
            if (levels.isEmpty()) item {
                AnimatedVisibility(visible = true, enter = fadeIn(tween(180)) + expandVertically(tween(220))) {
                    Card(Modifier.fillMaxWidth().animateContentSize(tween(200))) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("Curriculum could not be loaded.", style = MaterialTheme.typography.titleSmall)
                            Text("Check the bundled learning content and reopen the Learn section.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            itemsIndexed(levels, key = { _, level -> level.id }) { index, level ->
                var cardVisible by remember(level.id) { mutableStateOf(false) }
                LaunchedEffect(level.id) { cardVisible = true }
                AnimatedVisibility(
                    visible = cardVisible,
                    enter = fadeIn(tween(320, delayMillis = index * 55)) +
                        slideInVertically(
                            initialOffsetY = { it / 5 },
                            animationSpec = tween(320, delayMillis = index * 55)
                        ),
                    label = "level-card-${level.id}"
                ) {
                Card(Modifier.fillMaxWidth().animateContentSize()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("LEVEL " + level.number, color = MaterialTheme.colorScheme.secondary)
                        Text(level.title.text(bangla), style = MaterialTheme.typography.titleLarge)
                        Text(level.description.text(bangla))
                        Text("${level.lessons.size} lessons", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelMedium)
                        level.lessons.forEach { lesson ->
                            key(lesson.id) {
                                OutlinedButton(onClick = { openLesson(lesson) }, modifier = Modifier.fillMaxWidth()) {
                                    Text((if (lesson.id in completedIds) "✓  " else "") + lesson.title.text(bangla) + " · " + lesson.durationMinutes + " min")
                                }
                            }
                        }
                    }
                }
                }
            }
        }
        }
    }
}

@Composable
private fun LessonSection(title: String, body: String, code: Boolean = false) {
    var expanded by remember(title, body) { mutableStateOf(true) }
    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = if (code) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(if (expanded) "⌃" else "⌄", color = MaterialTheme.colorScheme.secondary)
            }
            AnimatedVisibility(visible = expanded, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                Text(body, style = if (code) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge)
            }
        }
    }
}


@Composable
private fun CodeExampleCard(
    index: Int,
    sample: LessonCodeExample,
    bangla: Boolean,
    onLoad: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                text = "${index + 1}. ${sample.title.text(bangla)}",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                if (bangla) "প্রথমে Code দেখো, তারপর নিচে ব্যাখ্যাটি পড়ো।" else "Read the code first, then follow the explanation below.",
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.bodySmall
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = sample.code,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (bangla) "ব্যাখ্যা" else "Explanation",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(sample.explanation.text(bangla), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(
                if (bangla) "Expected Output" else "Expected output",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    sample.expectedOutput,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            OutlinedButton(onClick = onLoad, modifier = Modifier.fillMaxWidth()) {
                Text(if (bangla) "এই Code-টা Editor-এ নাও" else "Load this code in editor")
            }
        }
    }
}
