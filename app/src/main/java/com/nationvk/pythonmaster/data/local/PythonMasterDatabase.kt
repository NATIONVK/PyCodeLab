package com.nationvk.pythonmaster.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [UserProfileEntity::class],
    version = 1,
    exportSchema = true
)
abstract class PythonMasterDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
}
