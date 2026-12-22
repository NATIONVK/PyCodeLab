package com.nationvk.pythonmaster.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "",
    val preferredLanguage: String = "en",
    val dailyGoalMinutes: Int = 30,
    val experienceLevel: String = "beginner",
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)
