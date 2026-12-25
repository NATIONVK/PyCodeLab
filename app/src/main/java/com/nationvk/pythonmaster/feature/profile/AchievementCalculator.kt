package com.nationvk.pythonmaster.feature.profile

import com.nationvk.pythonmaster.data.local.LessonProgressEntity

internal object AchievementCalculator {
    fun calculate(items: List<LessonProgressEntity>): List<LearningAchievement> {
        val completed = items.map { it.lessonId }.distinct().size
        val correctQuizzes = items.count { it.quizCorrect }
        val definitions = listOf(
            Triple("first_lesson", "প্রথম পদক্ষেপ", "প্রথম Lesson সম্পন্ন করেছ।", "🌱") to 1,
            Triple("five_lessons", "শেখার অভ্যাস", "৫টি Lesson সম্পন্ন করেছ।", "📘") to 5,
            Triple("ten_lessons", "দশের মাইলফলক", "১০টি Lesson সম্পন্ন করেছ।", "🚀") to 10,
            Triple("twenty_five_lessons", "অধ্যবসায়ী শিক্ষার্থী", "২৫টি Lesson সম্পন্ন করেছ।", "🏅") to 25,
            Triple("all_lessons", "Python Explorer", "৫৩টি Lesson সম্পন্ন করেছ।", "🐍") to 53,
            Triple("quiz_master", "Quiz Champion", "৫টি Lesson-এ quiz সঠিকভাবে সম্পন্ন করেছ।", "🧠") to 5
        )
        return definitions.map { (definition, target) ->
            val (id, title, description, emoji) = definition
            val progress = if (id == "quiz_master") correctQuizzes else completed
            LearningAchievement(
                id = id,
                title = title,
                description = description,
                emoji = emoji,
                unlocked = progress >= target,
                progress = progress.coerceAtMost(target),
                target = target
            )
        }
    }
}
