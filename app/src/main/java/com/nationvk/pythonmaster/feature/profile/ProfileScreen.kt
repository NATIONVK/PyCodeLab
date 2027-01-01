package com.nationvk.pythonmaster.feature.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val learnerAvatars = listOf("🐍", "🚀", "🧠", "💻", "🦉", "⚡", "🌟", "🎯")

@Composable
fun ProfileScreen(viewModel: ProfileViewModel = hiltViewModel()) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val completedCount by viewModel.completedCount.collectAsStateWithLifecycle()
    val insights by viewModel.insights.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val backupMessage by viewModel.backupMessage.collectAsStateWithLifecycle()
    val backupBusy by viewModel.backupBusy.collectAsStateWithLifecycle()
    val createBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }
    val restoreBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.restoreBackup(uri)
    }
    var showNameDialog by remember { mutableStateOf(false) }
    var showRestoreWarning by remember { mutableStateOf(false) }
    var draftName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var screenEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { screenEntered = true }
    val screenProgress by animateFloatAsState(
        targetValue = if (screenEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "profile-screen-enter"
    )
    val learningProgress by animateFloatAsState(
        targetValue = (completedCount / 53f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "profile-learning-progress"
    )

    Column(Modifier.fillMaxSize().graphicsLayer {
        alpha = screenProgress
        translationY = (1f - screenProgress) * 22.dp.toPx()
    }.verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("প্রোফাইল ও সেটিংস", style = MaterialTheme.typography.headlineMedium)
        Text("তোমার শেখার অগ্রগতি এবং অ্যাপের পছন্দগুলো নিয়ন্ত্রণ করো।",
            color = MaterialTheme.colorScheme.onSurfaceVariant)

        Card(Modifier.animateContentSize(animationSpec = tween(260))) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(preferences.avatarEmoji, style = MaterialTheme.typography.displayMedium)
                    Column(Modifier.weight(1f)) {
                        Text("LEARNER PROFILE", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(profile?.displayName?.takeIf { it.isNotBlank() } ?: "শিক্ষার্থীর নাম যোগ করো",
                            style = MaterialTheme.typography.headlineSmall)
                        Text((profile?.experienceLevel ?: "beginner").replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text("তোমার Avatar", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    learnerAvatars.forEach { avatar ->
                        FilterChip(selected = preferences.avatarEmoji == avatar,
                            onClick = { viewModel.setAvatar(avatar) }, label = { Text(avatar, style = MaterialTheme.typography.titleLarge) })
                    }
                }
                TextButton(onClick = { draftName = profile?.displayName.orEmpty(); showNameDialog = true }) {
                    Text("নাম পরিবর্তন")
                }
            }
        }

        Card {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("শেখার অগ্রগতি", style = MaterialTheme.typography.titleLarge)
                Text("$completedCount / 53টি Lesson সম্পন্ন", style = MaterialTheme.typography.headlineSmall)
                LinearProgressIndicator(
                    progress = { learningProgress },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("সম্পূর্ণ সিলেবাসের ${((completedCount / 53f).coerceIn(0f, 1f) * 100).toInt()}% শেষ হয়েছে")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InsightTile("🔥", "${insights.currentStreakDays}", "Day streak", Modifier.weight(1f))
                    InsightTile("📅", "${insights.activeDaysThisWeek}/7", "Active days", Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InsightTile("☀️", "${insights.lessonsToday}", "আজ", Modifier.weight(1f))
                    InsightTile("📘", "${insights.lessonsThisWeek}", "এই সপ্তাহ", Modifier.weight(1f))
                    InsightTile("🏆", "${insights.lessonsThisMonth}", "এই মাস", Modifier.weight(1f))
                }
            }
        }

        Card {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("সাপ্তাহিক শেখার activity", style = MaterialTheme.typography.titleMedium)
                Text("গত ৭ দিনে সম্পন্ন lesson", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                val today = java.time.LocalDate.now()
                insights.weeklyLessonCounts.forEachIndexed { index, count ->
                    val day = today.minusDays((6 - index).toLong())
                    val dayLabel = when (index) {
                        6 -> "আজ"
                        5 -> "গতকাল"
                        else -> day.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(dayLabel, modifier = Modifier.width(68.dp), style = MaterialTheme.typography.labelSmall)
                        LinearProgressIndicator(
                            progress = { if (insights.weeklyLessonCounts.maxOrNull() == 0) 0f else count.toFloat() / insights.weeklyLessonCounts.maxOrNull()!!.toFloat() },
                            modifier = Modifier.weight(1f).height(8.dp)
                        )
                        Text(count.toString(), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        Card {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("অর্জনসমূহ", style = MaterialTheme.typography.titleLarge)
                    Text("${achievements.count { it.unlocked }}/${achievements.size} অর্জিত",
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                achievements.forEach { achievement ->
                    val safeTarget = achievement.target.coerceAtLeast(1)
                    val progressPercent = (achievement.progress.coerceIn(0, safeTarget) * 100) / safeTarget
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(achievement.emoji, style = MaterialTheme.typography.headlineSmall)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(achievement.title, style = MaterialTheme.typography.titleSmall)
                                if (achievement.unlocked) {
                                    Text("✓ অর্জিত", style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Text(achievement.description, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LinearProgressIndicator(
                                progress = { progressPercent / 100f },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                if (achievement.unlocked) "সম্পন্ন • 100%"
                                else "${achievement.progress}/${achievement.target} • ${progressPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (achievement.unlocked) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        ProfileSettingsSection("অভিজ্ঞতার স্তর", "তোমার বর্তমান Python দক্ষতা বেছে নাও।") {
            ChoiceRow(listOf("beginner" to "Beginner", "intermediate" to "Intermediate", "advanced" to "Advanced"),
                profile?.experienceLevel ?: "beginner", viewModel::saveExperienceLevel)
        }
        ProfileSettingsSection("অ্যাপের ভাষা", "পছন্দের interface language বেছে নাও।") {
            ChoiceRow(listOf("en" to "English", "bn" to "বাংলা"), preferences.language, viewModel::setLanguage)
            Text("ভাষার পছন্দ সংরক্ষিত হচ্ছে। সব screen-এর অনুবাদ integration এখনো সম্পূর্ণ হয়নি।",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ProfileSettingsSection("Appearance", "System, Dark অথবা Light theme বেছে নাও।") {
            ChoiceRow(listOf("system" to "System", "dark" to "Dark", "light" to "Light"),
                preferences.theme, viewModel::setTheme)
        }
        ProfileSettingsSection("Theme accent", "অ্যাপের primary colour নিজের পছন্দমতো বেছে নাও।") {
            ChoiceRow(listOf("purple" to "Purple", "blue" to "Blue", "green" to "Green",
                "pink" to "Pink", "amber" to "Amber"), preferences.accentColor, viewModel::setAccentColor)
        }
        ProfileSettingsSection("দৈনিক শেখার লক্ষ্য", "প্রতিদিন কত মিনিট Python শিখবে?") {
            ChoiceRow(listOf("15" to "15 min", "30" to "30 min", "45" to "45 min", "60" to "60 min"),
                preferences.dailyGoalMinutes.toString(), { viewModel.setDailyGoal(it.toInt()) })
            Text("লক্ষ্যটি সংরক্ষিত হয়। প্রকৃত study minutes মাপার session timer এখনো যুক্ত হয়নি।",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Card {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Backup & Restore", style = MaterialTheme.typography.titleLarge)
                Text("তোমার profile, lesson progress, quiz history, Python projects ও app preferences একটি JSON backup file-এ সংরক্ষণ করতে পারবে।",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(
                    onClick = { createBackupLauncher.launch("python-master-backup.json") },
                    enabled = !backupBusy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Create backup") }
                OutlinedButton(
                    onClick = { showRestoreWarning = true },
                    enabled = !backupBusy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Restore from backup") }
                AnimatedVisibility(visible = backupBusy, enter = fadeIn(tween(140)), exit = fadeOut(tween(100))) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text("Processing backup...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                backupMessage?.let { message ->
                    Text(message, style = MaterialTheme.typography.bodySmall,
                        color = if (message.startsWith("Backup operation failed")) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary)
                }
                Text("Restore করলে বর্তমান learning progress ও quiz history backup-এর data দিয়ে replace হবে। আগে backup তৈরি করে রাখো।",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }

        Card(Modifier.animateContentSize(animationSpec = tween(260)), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("ডেটা ও প্রাইভেসি", style = MaterialTheme.typography.titleMedium)
                Text("Profile ও preferences এই device-এ localভাবে সংরক্ষিত হয়। App data clear বা uninstall করলে backup ছাড়া এগুলো হারিয়ে যেতে পারে।",
                    style = MaterialTheme.typography.bodySmall)
                Text("Streak ও activity lesson completion-এর তারিখ থেকে হিসাব করা হয়, screen time থেকে নয়।",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    AnimatedVisibility(visible = showNameDialog, enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180)), exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.96f, animationSpec = tween(130))) {

        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("তোমার নাম") },
            text = { OutlinedTextField(value = draftName, onValueChange = { draftName = it.take(40) },
                label = { Text("Display name") }, singleLine = true) },
            confirmButton = { TextButton(enabled = draftName.isNotBlank(), onClick = {
                viewModel.saveDisplayName(draftName)
                showNameDialog = false
            }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showNameDialog = false }) { Text("Cancel") } }
        )
    }
    }

    AnimatedVisibility(visible = showRestoreWarning, enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180)), exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.96f, animationSpec = tween(130))) {

        AlertDialog(
            onDismissRequest = { showRestoreWarning = false },
            title = { Text("Restore backup?") },
            text = { Text("বর্তমান lesson progress, quiz history ও Python projects backup-এর data দিয়ে replace হবে। আগে বর্তমান data backup করে রেখেছ তো?") },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreWarning = false
                    restoreBackupLauncher.launch(arrayOf("application/json", "text/*"))
                }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreWarning = false }) { Text("Cancel") }
            }
        )
    }
    }
}

@Composable
private fun InsightTile(emoji: String, value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(emoji)
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ProfileSettingsSection(title: String, subtitle: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.animateContentSize(animationSpec = tween(240))) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

@Composable
private fun ChoiceRow(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { (value, label) ->
            FilterChip(selected = selected == value, onClick = { onSelect(value) }, label = { Text(label) })
        }
    }
}
