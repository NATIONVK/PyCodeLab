package com.nationvk.pythonmaster.feature.learn

data class BilingualText(val en: String, val bn: String) {
    fun text(bangla: Boolean) = if (bangla) bn else en
}
data class LessonQuiz(val question: BilingualText, val options: List<BilingualText>, val correctIndex: Int, val explanation: BilingualText)
data class LessonExercise(val prompt: BilingualText, val starterCode: String, val solution: String)
data class LessonCodeLine(val code: String, val explanation: BilingualText)
data class LessonCodeExample(
    val title: BilingualText,
    val code: String,
    val expectedOutput: String,
    val explanation: BilingualText
)
data class Lesson(
    val id: String, val title: BilingualText, val durationMinutes: Int, val topic: String,
    val definition: BilingualText, val explanation: BilingualText, val syntax: String,
    val example: String, val expectedOutput: String, val realWorld: BilingualText,
    val mistakes: List<BilingualText>, val exercise: LessonExercise, val quiz: LessonQuiz,
    val keyPoints: List<BilingualText> = emptyList(),
    val learningObjectives: List<BilingualText> = emptyList(),
    val lineByLine: List<LessonCodeLine> = emptyList(),
    val practiceChallenges: List<BilingualText> = emptyList(),
    val visualFlow: List<BilingualText> = emptyList(),
    val requiredConcepts: List<String> = emptyList(),
    val developmentSteps: List<BilingualText> = emptyList(),
    val codeExamples: List<LessonCodeExample> = emptyList()
)
data class LearningLevel(val id: String, val number: Int, val title: BilingualText, val description: BilingualText, val lessons: List<Lesson>)
