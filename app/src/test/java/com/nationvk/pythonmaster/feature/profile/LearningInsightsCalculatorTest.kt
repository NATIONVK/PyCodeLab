package com.nationvk.pythonmaster.feature.profile

import com.nationvk.pythonmaster.data.local.LessonProgressEntity
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class LearningInsightsCalculatorTest {
    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 25)

    private fun entry(day: LocalDate, lesson: String) = LessonProgressEntity(
        lessonId = lesson,
        completedAtEpochMillis = day.atStartOfDay(zone).toInstant().toEpochMilli()
    )

    @Test
    fun calculatesStreakIncludingToday() {
        val items = listOf(entry(today, "a"), entry(today.minusDays(1), "b"), entry(today.minusDays(2), "c"))
        val result = LearningInsightsCalculator.calculate(items, today, zone)
        assertEquals(3, result.currentStreakDays)
        assertEquals(1, result.lessonsToday)
    }

    @Test
    fun streakContinuesFromYesterdayWhenNothingCompletedToday() {
        val items = listOf(entry(today.minusDays(1), "a"), entry(today.minusDays(2), "b"))
        assertEquals(2, LearningInsightsCalculator.calculate(items, today, zone).currentStreakDays)
    }

    @Test
    fun breaksStreakWhenThereIsAGap() {
        val items = listOf(entry(today, "a"), entry(today.minusDays(2), "b"))
        assertEquals(1, LearningInsightsCalculator.calculate(items, today, zone).currentStreakDays)
    }

    @Test
    fun countsWeeklyAndMonthlyCompletions() {
        val items = listOf(
            entry(today, "a"),
            entry(today.minusDays(1), "b"),
            entry(today.minusDays(8), "c"),
            entry(today.withDayOfMonth(1), "d")
        )
        val result = LearningInsightsCalculator.calculate(items, today, zone)
        assertEquals(2, result.lessonsThisWeek)
        assertEquals(3, result.lessonsThisMonth)
        assertEquals(2, result.activeDaysThisWeek)
        assertEquals(7, result.weeklyLessonCounts.size)
    }
}
