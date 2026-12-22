package com.nationvk.pythonmaster.di

import android.content.Context
import androidx.room.Room
import com.nationvk.pythonmaster.data.local.PythonMasterDatabase
import com.nationvk.pythonmaster.data.local.UserProfileDao
import com.nationvk.pythonmaster.data.local.LessonProgressDao
import com.nationvk.pythonmaster.data.local.QuizAttemptDao
import com.nationvk.pythonmaster.data.local.MIGRATION_1_2
import com.nationvk.pythonmaster.data.local.MIGRATION_2_3
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PythonMasterDatabase =
        Room.databaseBuilder(
            context,
            PythonMasterDatabase::class.java,
            "python_master.db"
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()

    @Provides
    fun provideUserProfileDao(database: PythonMasterDatabase): UserProfileDao =
        database.userProfileDao()

    @Provides
    fun provideLessonProgressDao(database: PythonMasterDatabase): LessonProgressDao =
        database.lessonProgressDao()

    @Provides
    fun provideQuizAttemptDao(database: PythonMasterDatabase): QuizAttemptDao =
        database.quizAttemptDao()
}
