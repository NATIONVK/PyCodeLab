package com.nationvk.pythonmaster.feature.profile

import com.nationvk.pythonmaster.data.local.LessonProgressEntity

private data class AchievementDefinition(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val target: Int,
    val usesQuizCount: Boolean = false
)

internal object AchievementCalculator {
    private val definitions = listOf(
        AchievementDefinition("first_lesson", "প্রথম পদক্ষেপ", "প্রথম Lesson সম্পন্ন করেছ।", "🌱", 1),
        AchievementDefinition("five_lessons", "শেখার অভ্যাস", "৫টি Lesson সম্পন্ন করেছ।", "📘", 5),
        AchievementDefinition("ten_lessons", "দশের মাইলফলক", "১০টি Lesson সম্পন্ন করেছ।", "🚀", 10),
        AchievementDefinition("twenty_five_lessons", "অধ্যবসায়ী শিক্ষার্থী", "২৫টি Lesson সম্পন্ন করেছ।", "🏅", 25),
        AchievementDefinition("all_lessons", "Python Explorer", "৫৩টি Lesson সম্পন্ন করেছ।", "🐍", 53),
        AchievementDefinition("quiz_master", "Quiz Champion", "৫টি Lesson-এ quiz সঠিকভাবে সম্পন্ন করেছ।", "🧠", 5, true)
    )

    fun calculate(items: List<LessonProgressEntity>): List<LearningAchievement> {
        val completed = items.map { it.lessonId }.distinct().size
        val correctQuizzes = items.count { it.quizCorrect }
        return definitions.map { definition ->
            val progress = if (definition.usesQuizCount) correctQuizzes else completed
            LearningAchievement(
                id = definition.id,
                title = definition.title,
                description = definition.description,
                emoji = definition.emoji,
                unlocked = progress >= definition.target,
                progress = progress.coerceAtMost(definition.target),
                target = definition.target
            )
        }
    }
}
