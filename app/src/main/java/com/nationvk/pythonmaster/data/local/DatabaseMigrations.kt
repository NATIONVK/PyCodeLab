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

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS quiz_attempts (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "lessonId TEXT NOT NULL, " +
                "selectedIndex INTEGER NOT NULL, " +
                "correctIndex INTEGER NOT NULL, " +
                "isCorrect INTEGER NOT NULL, " +
                "attemptedAtEpochMillis INTEGER NOT NULL)"
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS index_quiz_attempts_attemptedAtEpochMillis " +
                "ON quiz_attempts (attemptedAtEpochMillis)"
        )
    }
}
