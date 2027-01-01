package com.nationvk.pythonmaster.feature.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nationvk.pythonmaster.feature.learn.CurriculumRepository
import com.nationvk.pythonmaster.feature.learn.LearningProgressViewModel
import com.nationvk.pythonmaster.feature.profile.ProfileViewModel

@Composable
fun DashboardScreen() {
    val context = LocalContext.current
    val levels = remember { runCatching { CurriculumRepository(context).loadLevels() }.getOrDefault(emptyList()) }
    val allLessons = remember(levels) { levels.flatMap { it.lessons } }
    val progressVm: LearningProgressViewModel = hiltViewModel()
    val completedCount by progressVm.completedCount.collectAsStateWithLifecycle()
    val completed by progressVm.completedLessons.collectAsStateWithLifecycle()
    val profileVm: ProfileViewModel = hiltViewModel()
    val insights by profileVm.insights.collectAsStateWithLifecycle()
    val profile by profileVm.profile.collectAsStateWithLifecycle()
    val prefs by profileVm.preferences.collectAsStateWithLifecycle()
    val bangla = prefs.language == "bn"
    val completedIds = remember(completed) { completed.map { it.lessonId }.toSet() }
    val nextLesson = remember(allLessons, completedIds) { allLessons.firstOrNull { it.id !in completedIds } }
    val nextLevel = remember(levels, nextLesson) { levels.firstOrNull { level -> level.lessons.any { it.id == nextLesson?.id } } }
    val ratio = if (allLessons.isEmpty()) 0f else (completedCount.toFloat() / allLessons.size).coerceIn(0f, 1f)
    val progress by animateFloatAsState(ratio, tween(850), label = "home-progress")
    val recent = remember(completed) { completed.sortedByDescending { it.completedAtEpochMillis }.take(4) }
    val lessonTitles = remember(allLessons) { allLessons.associate { it.id to it.title } }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        AnimatedVisibility(visible, enter = fadeIn(tween(350)) + slideInVertically(initialOffsetY = { -it / 10 })) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                val name = profile?.displayName.orEmpty()
                Text(
                    if (name.isBlank()) { if (bangla) "আবার স্বাগতম 👋" else "Welcome back 👋" }
                    else { if (bangla) "আবার স্বাগতম, $name 👋" else "Welcome back, $name 👋" },
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    if (bangla) "আজ একটু শিখুন, কিছু code লিখুন, আর এগিয়ে যান।"
                    else "Learn a little, write some code, and move one step forward today.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible, enter = fadeIn(tween(450, delayMillis = 70)) + slideInVertically(initialOffsetY = { it / 8 })) {
            Card(
                Modifier.fillMaxWidth().animateContentSize(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(if (bangla) "তোমার Learning Journey" else "YOUR LEARNING JOURNEY", style = MaterialTheme.typography.labelLarge)
                            Text("$completedCount / ${allLessons.size}", style = MaterialTheme.typography.headlineMedium)
                            Text(if (bangla) "টি Lesson সম্পন্ন" else "lessons completed")
                        }
                        Text(prefs.avatarEmoji, style = MaterialTheme.typography.displaySmall)
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                    )
                    Text("${(progress * 100).toInt()}% " + if (bangla) "সম্পন্ন" else "completed", style = MaterialTheme.typography.labelMedium)
                    if (nextLesson != null) {
                        Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.58f), shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(if (bangla) "পরের ধাপ" else "UP NEXT", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                                Text(nextLesson.title.text(bangla), style = MaterialTheme.typography.titleMedium)
                                nextLevel?.let { Text(it.title.text(bangla), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    } else {
                        Text(if (bangla) "সব Lesson শেষ! এবার নিজের Project তৈরি করো।" else "All lessons completed! Now build a project.")
                    }
                }
            }
        }

        AnimatedVisibility(visible, enter = fadeIn(tween(500, delayMillis = 130)) + slideInVertically(initialOffsetY = { it / 9 })) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                MetricCard(Modifier.weight(1f), "🔥", "${insights.currentStreakDays}", if (bangla) "দিনের Streak" else "Day streak")
                MetricCard(Modifier.weight(1f), "📅", "${insights.lessonsToday}", if (bangla) "আজকের Lesson" else "Lessons today")
                MetricCard(Modifier.weight(1f), "📚", "${insights.lessonsThisWeek}", if (bangla) "এই সপ্তাহে" else "This week")
            }
        }

        AnimatedVisibility(visible, enter = fadeIn(tween(550, delayMillis = 190)) + slideInVertically(initialOffsetY = { it / 10 })) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (bangla) "সাপ্তাহিক Activity" else "Weekly activity", style = MaterialTheme.typography.titleMedium)
                        Text(if (bangla) "${insights.activeDaysThisWeek}/7 দিন Active" else "${insights.activeDaysThisWeek}/7 active days", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelMedium)
                    }
                    WeeklyBars(insights.weeklyLessonCounts, bangla)
                    Text(
                        if (bangla) "Daily learning goal: ${prefs.dailyGoalMinutes} মিনিট"
                        else "Daily learning goal: ${prefs.dailyGoalMinutes} minutes",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        AnimatedVisibility(visible, enter = fadeIn(tween(600, delayMillis = 250)) + slideInVertically(initialOffsetY = { it / 10 })) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(if (bangla) "সাম্প্রতিক অগ্রগতি" else "RECENT PROGRESS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                if (recent.isEmpty()) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(if (bangla) "এখনো কোনো Lesson সম্পন্ন হয়নি" else "No lessons completed yet")
                            Text(
                                if (bangla) "Learn section থেকে প্রথম Lesson শুরু করো। ছোট একটি পদক্ষেপই শুরু।"
                                else "Start your first lesson from Learn. One small step is enough to begin.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                } else {
                    recent.forEach { item ->
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("✓", color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(lessonTitles[item.lessonId]?.text(bangla) ?: item.lessonId, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (item.quizCorrect) { if (bangla) "Quiz-এ সঠিক উত্তর" else "Quiz answered correctly" }
                                        else { if (bangla) "পাঠ সম্পন্ন" else "Lesson completed" },
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall
                                    )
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
private fun MetricCard(modifier: Modifier, emoji: String, value: String, label: String) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(emoji, style = MaterialTheme.typography.titleLarge)
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WeeklyBars(counts: List<Int>, bangla: Boolean) {
    val values = (0 until 7).map { counts.getOrElse(it) { 0 } }
    val maxValue = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    val dayLabels = if (bangla) listOf("১", "২", "৩", "৪", "৫", "৬", "৭") else listOf("1", "2", "3", "4", "5", "6", "7")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { index, count ->
            val fraction by animateFloatAsState(
                targetValue = count.toFloat() / maxValue,
                animationSpec = tween(650, delayMillis = index * 45),
                label = "weekly-bar-$index"
            )
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("$count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Box(Modifier.fillMaxWidth().height(54.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.fillMaxWidth(0.62f)
                            .fillMaxHeight(fraction.coerceAtLeast(if (count > 0) 0.08f else 0f))
                            .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
                Text(dayLabels[index], style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
