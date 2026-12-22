package com.nationvk.pythonmaster.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS lesson_progress (" +
                "lessonId TEXT NOT NULL, " +
                "completedAtEpochMillis INTEGER NOT NULL, " +
                "quizCorrect INTEGER NOT NULL, " +
                "PRIMARY KEY(lessonId))"
        )
    }
}
