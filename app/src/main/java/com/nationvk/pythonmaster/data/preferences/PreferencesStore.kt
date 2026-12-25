package com.nationvk.pythonmaster.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.pythonMasterDataStore by preferencesDataStore(name = "python_master_preferences")

data class AppPreferences(
    val language: String = "en",
    val theme: String = "system",
    val dailyGoalMinutes: Int = 30,
    val avatarEmoji: String = "🐍",
    val accentColor: String = "purple"
)

@Singleton
class PreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val DAILY_GOAL = intPreferencesKey("daily_goal_minutes")
        val AVATAR_EMOJI = stringPreferencesKey("avatar_emoji")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
    }

    val preferences: Flow<AppPreferences> = context.pythonMasterDataStore.data.map { values ->
        AppPreferences(
            language = values[Keys.LANGUAGE] ?: "en",
            theme = values[Keys.THEME] ?: "system",
            dailyGoalMinutes = values[Keys.DAILY_GOAL] ?: 30,
            avatarEmoji = values[Keys.AVATAR_EMOJI] ?: "🐍",
            accentColor = values[Keys.ACCENT_COLOR] ?: "purple"
        )
    }

    suspend fun setLanguage(language: String) {
        context.pythonMasterDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setTheme(theme: String) {
        context.pythonMasterDataStore.edit { it[Keys.THEME] = theme }
    }

    suspend fun setAvatarEmoji(emoji: String) {
        require(emoji in setOf("🐍", "🚀", "🧠", "💻", "🦉", "⚡", "🌟", "🎯"))
        context.pythonMasterDataStore.edit { it[Keys.AVATAR_EMOJI] = emoji }
    }

    suspend fun setAccentColor(color: String) {
        require(color in setOf("purple", "blue", "green", "pink", "amber"))
        context.pythonMasterDataStore.edit { it[Keys.ACCENT_COLOR] = color }
    }

    suspend fun restorePreferences(preferences: AppPreferences) {
        require(preferences.language in setOf("en", "bn"))
        require(preferences.theme in setOf("system", "dark", "light"))
        require(preferences.dailyGoalMinutes in setOf(15, 30, 45, 60))
        require(preferences.avatarEmoji in setOf("🐍", "🚀", "🧠", "💻", "🦉", "⚡", "🌟", "🎯"))
        require(preferences.accentColor in setOf("purple", "blue", "green", "pink", "amber"))
        context.pythonMasterDataStore.edit {
            it[Keys.LANGUAGE] = preferences.language
            it[Keys.THEME] = preferences.theme
            it[Keys.DAILY_GOAL] = preferences.dailyGoalMinutes
            it[Keys.AVATAR_EMOJI] = preferences.avatarEmoji
            it[Keys.ACCENT_COLOR] = preferences.accentColor
        }
    }

    suspend fun setDailyGoal(minutes: Int) {
        require(minutes in setOf(15, 30, 45, 60))
        context.pythonMasterDataStore.edit { it[Keys.DAILY_GOAL] = minutes }
    }
}
