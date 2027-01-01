package com.nationvk.pythonmaster.feature.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nationvk.pythonmaster.data.backup.BackupRepository
import com.nationvk.pythonmaster.data.local.LessonProgressDao
import com.nationvk.pythonmaster.data.local.LessonProgressEntity
import com.nationvk.pythonmaster.data.local.UserProfileDao
import com.nationvk.pythonmaster.data.local.UserProfileEntity
import com.nationvk.pythonmaster.data.preferences.AppPreferences
import com.nationvk.pythonmaster.data.preferences.PreferencesStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LearningAchievement(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val unlocked: Boolean,
    val progress: Int,
    val target: Int
)

data class LearningInsights(
    val currentStreakDays: Int = 0,
    val activeDaysThisWeek: Int = 0,
    val lessonsThisWeek: Int = 0,
    val lessonsThisMonth: Int = 0,
    val lessonsToday: Int = 0,
    val weeklyLessonCounts: List<Int> = List(7) { 0 }
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileDao: UserProfileDao,
    private val progressDao: LessonProgressDao,
    private val preferencesStore: PreferencesStore,
    private val backupRepository: BackupRepository
) : ViewModel() {
    val profile = profileDao.observeProfile().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), null
    )
    val preferences = preferencesStore.preferences.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences()
    )
    val completedLessons = progressDao.observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val completedCount = progressDao.observeCompletedCount().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), 0
    )
    val insights = completedLessons.map(LearningInsightsCalculator::calculate).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), LearningInsights()
    )
    val achievements = completedLessons.map(AchievementCalculator::calculate).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    private val _backupMessage = MutableStateFlow<String?>(null)
    val backupMessage = _backupMessage.asStateFlow()
    private val _backupBusy = MutableStateFlow(false)
    val backupBusy = _backupBusy.asStateFlow()

    fun exportBackup(uri: Uri) = runBackupOperation {
        val summary = backupRepository.exportTo(uri)
        "Backup saved: ${summary.lessonCount} lessons, ${summary.quizAttemptCount} quiz attempts, ${summary.projectCount} projects."
    }

    fun restoreBackup(uri: Uri) = runBackupOperation {
        val summary = backupRepository.restoreFrom(uri)
        "Restore complete: ${summary.lessonCount} lessons, ${summary.quizAttemptCount} quiz attempts, ${summary.projectCount} projects. Reopen the app if a screen does not refresh."
    }

    fun clearBackupMessage() { _backupMessage.value = null }

    private fun runBackupOperation(operation: suspend () -> String) {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            _backupMessage.value = null
            try {
                _backupMessage.value = operation()
            } catch (error: Exception) {
                _backupMessage.value = "Backup operation failed: ${error.message ?: "Unknown error"}"
            } finally {
                _backupBusy.value = false
            }
        }
    }

    init {
        viewModelScope.launch {
            if (profileDao.observeProfile().first() == null) {
                profileDao.upsert(UserProfileEntity())
            }
        }
    }

    fun saveDisplayName(name: String) {
        val normalizedName = name.trim().take(40)
        if (normalizedName.isBlank()) return
        viewModelScope.launch {
            val current = profileDao.observeProfile().first() ?: UserProfileEntity()
            profileDao.upsert(current.copy(displayName = normalizedName))
        }
    }

    fun saveExperienceLevel(level: String) {
        if (level !in setOf("beginner", "intermediate", "advanced")) return
        viewModelScope.launch {
            val current = profileDao.observeProfile().first() ?: UserProfileEntity()
            profileDao.upsert(current.copy(experienceLevel = level))
        }
    }

    fun setLanguage(language: String) {
        if (language !in setOf("en", "bn")) return
        viewModelScope.launch { preferencesStore.setLanguage(language) }
    }

    fun setTheme(theme: String) {
        if (theme !in setOf("system", "dark", "light")) return
        viewModelScope.launch { preferencesStore.setTheme(theme) }
    }

    fun setAvatar(emoji: String) {
        if (emoji !in setOf("🐍", "🚀", "🧠", "💻", "🦉", "⚡", "🌟", "🎯")) return
        viewModelScope.launch { preferencesStore.setAvatarEmoji(emoji) }
    }

    fun setAccentColor(color: String) {
        if (color !in setOf("purple", "blue", "green", "pink", "amber")) return
        viewModelScope.launch { preferencesStore.setAccentColor(color) }
    }

    fun setDailyGoal(minutes: Int) {
        if (minutes !in setOf(15, 30, 45, 60)) return
        viewModelScope.launch {
            preferencesStore.setDailyGoal(minutes)
            val current = profileDao.observeProfile().first() ?: UserProfileEntity()
            profileDao.upsert(current.copy(dailyGoalMinutes = minutes))
        }
    }

}
