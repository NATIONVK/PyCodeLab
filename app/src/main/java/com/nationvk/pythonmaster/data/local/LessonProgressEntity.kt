package com.nationvk.pythonmaster.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val completedAtEpochMillis: Long = System.currentTimeMillis(),
    val quizCorrect: Boolean = false
)
