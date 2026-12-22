package com.nationvk.pythonmaster.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LessonProgressDaoTest {
    private lateinit var database: PythonMasterDatabase
    private lateinit var dao: LessonProgressDao

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, PythonMasterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.lessonProgressDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun completedLessonIsStoredAndCanBeObserved() = runBlocking {
        dao.markCompleted(LessonProgressEntity("l1-01", quizCorrect = true))

        val saved = dao.observeAll().first()
        assertEquals(1, saved.size)
        assertEquals("l1-01", saved.single().lessonId)
        assertEquals(true, saved.single().quizCorrect)
        assertEquals(1, dao.observeCompletedCount().first())
    }

    @Test
    fun markingSameLessonAgainDoesNotDuplicateIt() = runBlocking {
        dao.markCompleted(LessonProgressEntity("l1-01", quizCorrect = false))
        dao.markCompleted(LessonProgressEntity("l1-01", quizCorrect = true))

        assertEquals(1, dao.observeAll().first().size)
        assertEquals(true, dao.observeAll().first().single().quizCorrect)
    }
}
