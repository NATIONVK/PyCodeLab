package com.nationvk.pythonmaster.feature.learn

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun LearnScreen() {
    val context = LocalContext.current
    val progressViewModel: LearningProgressViewModel = hiltViewModel()
    val completed by progressViewModel.completedLessons.collectAsStateWithLifecycle()
    val completedIds = remember(completed) { completed.map { it.lessonId }.toSet() }
    val levels = remember { runCatching { CurriculumRepository(context).loadLevels() }.getOrDefault(emptyList()) }
    var bangla by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<Lesson?>(null) }
    var showSolution by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf<Int?>(null) }
    val allLessons = remember(levels) { levels.flatMap { it.lessons } }
    val selectedIndex = remember(selected, allLessons) { allLessons.indexOfFirst { it.id == selected?.id } }
    val nextLesson = allLessons.getOrNull(selectedIndex + 1)

    if (selected != null) {
        val lesson = selected!!
        LazyColumn(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                OutlinedButton(onClick = { selected = null; showSolution = false; answer = null }) {
                    Text(if (bangla) "← পাঠসমূহ" else "← Lessons")
                }
                Text(lesson.title.text(bangla), style = MaterialTheme.typography.headlineMedium)
                Text(lesson.durationMinutes.toString() + " min • " + lesson.topic)
            }
            item { LessonSection(if (bangla) "সংজ্ঞা" else "Definition", lesson.definition.text(bangla)) }
            item { LessonSection(if (bangla) "সহজ ব্যাখ্যা" else "Explanation", lesson.explanation.text(bangla)) }
            if (lesson.keyPoints.isNotEmpty()) {
                item {
                    LessonSection(
                        if (bangla) "গুরুত্বপূর্ণ বিষয়" else "Key concepts",
                        lesson.keyPoints.mapIndexed { index, point -> "${index + 1}. ${point.text(bangla)}" }.joinToString("\n")
                    )
                }
            }
            item { LessonSection("Syntax", lesson.syntax, true) }
            item { LessonSection(if (bangla) "উদাহরণ" else "Example", lesson.example, true) }
            item { LessonSection("Expected output", lesson.expectedOutput, true) }
            item {
                val isCompleted = lesson.id in completedIds
                Button(onClick = { progressViewModel.markCompleted(lesson.id, answer == lesson.quiz.correctIndex) }, modifier = Modifier.fillMaxWidth(), enabled = !isCompleted) {
                    Text(if (isCompleted) { if (bangla) "পাঠ সম্পন্ন হয়েছে ✓" else "Lesson completed ✓" } else { if (bangla) "পাঠ সম্পন্ন হিসেবে চিহ্নিত করুন" else "Mark lesson complete" })
                }
            }
            item { LessonSection(if (bangla) "বাস্তব প্রয়োগ" else "Real-world use", lesson.realWorld.text(bangla)) }
            item { LessonSection(if (bangla) "সাধারণ ভুল" else "Common mistakes", lesson.mistakes.joinToString("\n") { "• " + it.text(bangla) }) }
            item {
                LessonSection(if (bangla) "অনুশীলন" else "Exercise", lesson.exercise.prompt.text(bangla))
                LessonSection("Starter code", lesson.exercise.starterCode, true)
                OutlinedButton(onClick = { showSolution = !showSolution }) { Text(if (showSolution) "Hide solution" else "Show solution") }
                if (showSolution) LessonSection("Solution", lesson.exercise.solution, true)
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
                if (nextLesson != null) {
                    Button(
                        onClick = {
                            selected = nextLesson
                            showSolution = false
                            answer = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (bangla) "পরবর্তী পাঠ  →" else "Next lesson  →")
                    }
                } else {
                    OutlinedButton(
                        onClick = { selected = null; showSolution = false; answer = null },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (bangla) "সব পাঠের তালিকায় ফিরুন" else "Back to all lessons")
                    }
                }
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("LEARN PYTHON", color = MaterialTheme.colorScheme.secondary)
                        Text(if (bangla) "শেখার যাত্রা শুরু করুন" else "Your learning path", style = MaterialTheme.typography.headlineSmall)
                    }
                    OutlinedButton(onClick = { bangla = !bangla }) { Text(if (bangla) "বাংলা" else "English") }
                }
                Text(if (bangla) "৮টি ধাপে Python শিখুন, শূন্য থেকে বাস্তব project পর্যন্ত।" else "Eight learning stages, from zero to practical projects.")
            }
            if (levels.isEmpty()) item { Text("Curriculum could not be loaded.") }
            items(levels, key = { it.id }) { level ->
                Card(modifier = Modifier.fillMaxWidth().animateContentSize()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("LEVEL " + level.number, color = MaterialTheme.colorScheme.secondary)
                        Text(level.title.text(bangla), style = MaterialTheme.typography.titleLarge)
                        Text(level.description.text(bangla))
                        if (level.lessons.isEmpty()) {
                            Text(if (bangla) "এই level-এর lesson পরবর্তী update-এ যুক্ত হবে।" else "Lessons planned for a later content update.")
                        } else level.lessons.forEach { lesson ->
                            OutlinedButton(onClick = { selected = lesson }, modifier = Modifier.fillMaxWidth()) {
                                Text((if (lesson.id in completedIds) "✓  " else "") + lesson.title.text(bangla) + " · " + lesson.durationMinutes + " min")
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
