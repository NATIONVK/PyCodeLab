package com.nationvk.pythonmaster.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nationvk.pythonmaster.data.local.LessonProgressDao
import com.nationvk.pythonmaster.data.local.UserProfileDao
import com.nationvk.pythonmaster.data.local.UserProfileEntity
import com.nationvk.pythonmaster.data.preferences.AppPreferences
import com.nationvk.pythonmaster.data.preferences.PreferencesStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    val completedCount = progressDao.observeCompletedCount().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), 0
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

    fun setDailyGoal(minutes: Int) {
        viewModelScope.launch {
            preferencesStore.setDailyGoal(minutes)
            val current = profile.value ?: UserProfileEntity()
            profileDao.upsert(current.copy(dailyGoalMinutes = minutes))
        }
    }
}
