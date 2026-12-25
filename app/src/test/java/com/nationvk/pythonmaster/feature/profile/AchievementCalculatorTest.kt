package com.nationvk.pythonmaster.feature.profile

import com.nationvk.pythonmaster.data.local.LessonProgressEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementCalculatorTest {
    @Test
    fun unlocksMilestonesFromSavedLessonProgress() {
        val items = (1..10).map { LessonProgressEntity(lessonId = "lesson_$it", quizCorrect = it <= 5) }
        val achievements = AchievementCalculator.calculate(items).associateBy { it.id }
        assertTrue(achievements.getValue("first_lesson").unlocked)
        assertTrue(achievements.getValue("five_lessons").unlocked)
        assertTrue(achievements.getValue("ten_lessons").unlocked)
        assertTrue(achievements.getValue("quiz_master").unlocked)
        assertEquals(10, achievements.getValue("ten_lessons").progress)
        assertEquals(false, achievements.getValue("twenty_five_lessons").unlocked)
    }

    @Test
    fun doesNotDoubleCountDuplicateLessonIds() {
        val items = listOf(
            LessonProgressEntity(lessonId = "same"),
            LessonProgressEntity(lessonId = "same"),
            LessonProgressEntity(lessonId = "same")
        )
        val achievements = AchievementCalculator.calculate(items).associateBy { it.id }
        assertEquals(1, achievements.getValue("first_lesson").progress)
        assertEquals(false, achievements.getValue("five_lessons").unlocked)
    }

    @Test
    fun quizAchievementUsesCorrectLessonCount() {
        val items = listOf(
            LessonProgressEntity(lessonId = "a", quizCorrect = true),
            LessonProgressEntity(lessonId = "b", quizCorrect = false),
            LessonProgressEntity(lessonId = "c", quizCorrect = true)
        )
        val quiz = AchievementCalculator.calculate(items).first { it.id == "quiz_master" }
        assertEquals(2, quiz.progress)
        assertEquals(false, quiz.unlocked)
    }
}
