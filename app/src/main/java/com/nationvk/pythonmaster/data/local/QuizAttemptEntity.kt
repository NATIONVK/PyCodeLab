package com.nationvk.pythonmaster.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lessonId: String,
    val selectedIndex: Int,
    val correctIndex: Int,
    val isCorrect: Boolean,
    val attemptedAtEpochMillis: Long = System.currentTimeMillis()
)
