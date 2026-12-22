package com.nationvk.pythonmaster.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [UserProfileEntity::class, LessonProgressEntity::class],
    version = 2,
    exportSchema = true
)
abstract class PythonMasterDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun lessonProgressDao(): LessonProgressDao
}
