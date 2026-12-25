package com.nationvk.pythonmaster.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nationvk.pythonmaster.data.local.LessonProgressDao
import com.nationvk.pythonmaster.data.local.LessonProgressEntity
import com.nationvk.pythonmaster.data.local.UserProfileDao
import com.nationvk.pythonmaster.data.local.UserProfileEntity
import com.nationvk.pythonmaster.data.preferences.AppPreferences
import com.nationvk.pythonmaster.data.preferences.PreferencesStore
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    private val preferencesStore: PreferencesStore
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
    val insights = completedLessons.map(::calculateInsights).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), LearningInsights()
    )

    init {
        viewModelScope.launch {
            if (profileDao.observeProfile().first() == null) {
                profileDao.upsert(UserProfileEntity())
            }
        }
    }

    fun saveDisplayName(name: String) {
        viewModelScope.launch {
            val current = profile.value ?: UserProfileEntity()
            profileDao.upsert(current.copy(displayName = name.trim().take(40)))
        }
    }

    fun saveExperienceLevel(level: String) {
        if (level !in setOf("beginner", "intermediate", "advanced")) return
        viewModelScope.launch {
            val current = profile.value ?: UserProfileEntity()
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
        viewModelScope.launch { preferencesStore.setAvatarEmoji(emoji) }
    }

    fun setDailyGoal(minutes: Int) {
        if (minutes !in setOf(15, 30, 45, 60)) return
        viewModelScope.launch {
            preferencesStore.setDailyGoal(minutes)
            val current = profile.value ?: UserProfileEntity()
            profileDao.upsert(current.copy(dailyGoalMinutes = minutes))
        }
    }

    private fun calculateInsights(items: List<LessonProgressEntity>): LearningInsights {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        fun dateOf(item: LessonProgressEntity): LocalDate =
            Instant.ofEpochMilli(item.completedAtEpochMillis).atZone(zone).toLocalDate()

        val dates = items.map(::dateOf).toSet()
        var streak = 0
        var cursor = today
        if (cursor !in dates) cursor = cursor.minusDays(1)
        while (cursor in dates) {
            streak++
            cursor = cursor.minusDays(1)
        }

        val weekStart = today.minusDays(6)
        val monthStart = today.withDayOfMonth(1)
        val weekly = items.filter { !dateOf(it).isBefore(weekStart) && !dateOf(it).isAfter(today) }
        val counts = (0..6).map { offset ->
            val day = weekStart.plusDays(offset.toLong())
            weekly.count { dateOf(it) == day }
        }
        return LearningInsights(
            currentStreakDays = streak,
            activeDaysThisWeek = dates.count { !it.isBefore(weekStart) && !it.isAfter(today) },
            lessonsThisWeek = weekly.size,
            lessonsThisMonth = items.count { !dateOf(it).isBefore(monthStart) && !dateOf(it).isAfter(today) },
            lessonsToday = items.count { dateOf(it) == today },
            weeklyLessonCounts = counts
        )
    }
}
