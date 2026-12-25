package com.nationvk.pythonmaster.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.nationvk.pythonmaster.feature.learn.CurriculumRepository
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nationvk.pythonmaster.feature.learn.LearningProgressViewModel
import com.nationvk.pythonmaster.feature.profile.ProfileViewModel

@Composable
fun DashboardScreen() {
    val context = LocalContext.current
    val lessonTitles = remember { runCatching { CurriculumRepository(context).loadLevels().flatMap { it.lessons }.associate { it.id to it.title.bn } }.getOrDefault(emptyMap()) }
    val progressViewModel: LearningProgressViewModel = hiltViewModel()
    val completedCount = progressViewModel.completedCount.collectAsStateWithLifecycle()
    val completed = progressViewModel.completedLessons.collectAsStateWithLifecycle()
    val profileViewModel: ProfileViewModel = hiltViewModel()
    val insights = profileViewModel.insights.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("PYTHON MASTER", style = MaterialTheme.typography.headlineMedium)
        Text("LEARN. CODE. PRACTICE. BUILD.", color = MaterialTheme.colorScheme.secondary)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("🔥 Learning streak: ${insights.value.currentStreakDays} days", style = MaterialTheme.typography.titleMedium)
                Text("${insights.value.lessonsThisWeek} lessons completed this week • ${insights.value.activeDaysThisWeek} active days")
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your learning journey", style = MaterialTheme.typography.titleLarge)
                Text("${completedCount.value} lessons completed", style = MaterialTheme.typography.headlineSmall)
                Text(if (completedCount.value == 0) "Complete a lesson in Learn to start building your learning record."
                    else "Your completed lessons are saved locally on this device.")
            }
        }
        Text("RECENTLY COMPLETED", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        if (completed.value.isEmpty()) {
            Text("No completed lessons yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            completed.value.take(5).forEach { item ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(lessonTitles[item.lessonId] ?: item.lessonId, style = MaterialTheme.typography.titleMedium)
                        Text(if (item.quizCorrect) "Quiz answered correctly" else "Lesson marked complete")
                    }
                }
            }
        }
    }
}
