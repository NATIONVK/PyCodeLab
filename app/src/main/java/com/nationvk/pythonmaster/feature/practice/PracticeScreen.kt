package com.nationvk.pythonmaster.feature.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nationvk.pythonmaster.feature.learn.CurriculumRepository
import com.nationvk.pythonmaster.feature.learn.Lesson

@Composable
fun PracticeScreen() {
    val context = LocalContext.current
    val viewModel: PracticeViewModel = hiltViewModel()
    val attempts by viewModel.attemptCount.collectAsStateWithLifecycle()
    val correct by viewModel.correctCount.collectAsStateWithLifecycle()
    val levels = remember { runCatching { CurriculumRepository(context).loadLevels() }.getOrDefault(emptyList()) }
    val lessons = remember(levels) { levels.flatMap { it.lessons } }
    var selectedLesson by remember { mutableStateOf<Lesson?>(null) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var submitted by remember { mutableStateOf(false) }

    if (selectedLesson == null) {
        LazyColumn(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Practice & Assessment", style = MaterialTheme.typography.headlineMedium)
                Text("Attempts: $attempts   •   Correct: $correct")
                Text("Accuracy: " + if (attempts == 0) "0%" else "${correct * 100 / attempts}%")
            }
            if (lessons.isEmpty()) item { Text("No published quizzes are available yet.") }
            items(lessons, key = { it.id }) { lesson ->
                Card {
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
    } else {
        val lesson = selectedLesson!!
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
    }
}
