package com.nationvk.pythonmaster.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface LessonProgressDao {
    @Query("SELECT * FROM lesson_progress ORDER BY completedAtEpochMillis DESC")
    fun observeAll(): Flow<List<LessonProgressEntity>>

    @Query("SELECT COUNT(*) FROM lesson_progress")
    fun observeCompletedCount(): Flow<Int>

    @Query("SELECT * FROM lesson_progress ORDER BY completedAtEpochMillis DESC")
    suspend fun getAllForBackup(): List<LessonProgressEntity>

    @Query("DELETE FROM lesson_progress")
    suspend fun deleteAllForRestore()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllForRestore(items: List<LessonProgressEntity>)

    @Upsert
    suspend fun markCompleted(progress: LessonProgressEntity)

    @Query("DELETE FROM lesson_progress WHERE lessonId = :lessonId")
    suspend fun resetLesson(lessonId: String)
}
