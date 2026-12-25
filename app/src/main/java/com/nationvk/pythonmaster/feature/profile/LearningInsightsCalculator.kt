package com.nationvk.pythonmaster.feature.profile

import com.nationvk.pythonmaster.data.local.LessonProgressEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal object LearningInsightsCalculator {
    fun calculate(
        items: List<LessonProgressEntity>,
        today: LocalDate = LocalDate.now(ZoneId.systemDefault()),
        zone: ZoneId = ZoneId.systemDefault()
    ): LearningInsights {
        fun dateOf(item: LessonProgressEntity): LocalDate =
            Instant.ofEpochMilli(item.completedAtEpochMillis).atZone(zone).toLocalDate()

        val dates = items.map(::dateOf).toSet()
        var streak = 0
        var cursor = today
        if (cursor !in dates) cursor = cursor.minusDays(1)
        while (cursor in dates) {
            streak++
            cursor = cursor.minusDays(1)
        }

        val weekStart = today.minusDays(6)
        val monthStart = today.withDayOfMonth(1)
        val weekly = items.filter { !dateOf(it).isBefore(weekStart) && !dateOf(it).isAfter(today) }
        val counts = (0..6).map { offset ->
            val day = weekStart.plusDays(offset.toLong())
            weekly.count { dateOf(it) == day }
        }
        return LearningInsights(
            currentStreakDays = streak,
            activeDaysThisWeek = dates.count { !it.isBefore(weekStart) && !it.isAfter(today) },
            lessonsThisWeek = weekly.size,
            lessonsThisMonth = items.count { !dateOf(it).isBefore(monthStart) && !dateOf(it).isAfter(today) },
            lessonsToday = items.count { dateOf(it) == today },
            weeklyLessonCounts = counts
        )
    }
}
