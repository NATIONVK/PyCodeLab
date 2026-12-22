package com.nationvk.pythonmaster.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface LessonProgressDao {
    @Query("SELECT * FROM lesson_progress ORDER BY completedAtEpochMillis DESC")
    fun observeAll(): Flow<List<LessonProgressEntity>>

    @Query("SELECT COUNT(*) FROM lesson_progress")
    fun observeCompletedCount(): Flow<Int>

    @Upsert
    suspend fun markCompleted(progress: LessonProgressEntity)

    @Query("DELETE FROM lesson_progress WHERE lessonId = :lessonId")
    suspend fun resetLesson(lessonId: String)
}
