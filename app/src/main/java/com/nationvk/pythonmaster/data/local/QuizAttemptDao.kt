package com.nationvk.pythonmaster.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuizAttemptDao {
    @Insert
    suspend fun insert(attempt: QuizAttemptEntity)

    @Query("SELECT * FROM quiz_attempts ORDER BY attemptedAtEpochMillis DESC")
    suspend fun getAllForBackup(): List<QuizAttemptEntity>

    @Query("DELETE FROM quiz_attempts")
    suspend fun deleteAllForRestore()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllForRestore(items: List<QuizAttemptEntity>)

    @Query("SELECT * FROM quiz_attempts ORDER BY attemptedAtEpochMillis DESC LIMIT 50")
    fun observeRecent(): Flow<List<QuizAttemptEntity>>

    @Query("SELECT COUNT(*) FROM quiz_attempts")
    fun observeAttemptCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM quiz_attempts WHERE isCorrect = 1")
    fun observeCorrectCount(): Flow<Int>
}
