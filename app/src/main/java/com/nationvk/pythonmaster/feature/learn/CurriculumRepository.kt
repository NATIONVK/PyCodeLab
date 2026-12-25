package com.nationvk.pythonmaster.feature.learn

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class CurriculumRepository(private val context: Context) {
    fun loadLevels(): List<LearningLevel> {
        val source = context.assets.open("curriculum/curriculum.json").bufferedReader().use { it.readText() }
        return JSONObject(source).getJSONArray("levels").objects { level ->
            LearningLevel(
                id = level.getString("id"),
                number = level.getInt("number"),
                title = level.getJSONObject("title").bilingual(),
                description = level.getJSONObject("description").bilingual(),
                lessons = level.getJSONArray("lessons").objects { lesson ->
                    Lesson(
                        id = lesson.getString("id"),
                        title = lesson.getJSONObject("title").bilingual(),
                        durationMinutes = lesson.getInt("durationMinutes"),
                        topic = lesson.getString("topic"),
                        definition = lesson.getJSONObject("definition").bilingual(),
                        explanation = lesson.getJSONObject("explanation").bilingual(),
                        syntax = lesson.getString("syntax"),
                        example = lesson.getString("example"),
                        expectedOutput = lesson.getString("expectedOutput"),
                        realWorld = lesson.getJSONObject("realWorld").bilingual(),
                        mistakes = lesson.getJSONArray("mistakes").objects { it.bilingual() },
                        exercise = lesson.getJSONObject("exercise").let {
                            LessonExercise(it.getJSONObject("prompt").bilingual(), it.getString("starterCode"), it.getString("solution"))
                        },
                        quiz = lesson.getJSONObject("quiz").let {
                            LessonQuiz(it.getJSONObject("question").bilingual(), it.getJSONArray("options").objects { option -> option.bilingual() },
                                it.getInt("correctIndex"), it.getJSONObject("explanation").bilingual())
                        },
                        keyPoints = lesson.optJSONArray("keyPoints")?.objects { it.bilingual() } ?: emptyList(),
                        learningObjectives = lesson.optJSONArray("learningObjectives")?.objects { it.bilingual() } ?: emptyList(),
                        lineByLine = lesson.optJSONArray("lineByLine")?.objects { line ->
                            LessonCodeLine(line.getString("code"), line.getJSONObject("explanation").bilingual())
                        } ?: emptyList(),
                        practiceChallenges = lesson.optJSONArray("practiceChallenges")?.objects { it.bilingual() } ?: emptyList(),
                        visualFlow = lesson.optJSONArray("visualFlow")?.objects { it.bilingual() } ?: emptyList(),
                        requiredConcepts = lesson.optJSONArray("requiredConcepts")?.let { values -> (0 until values.length()).map { values.getString(it) } } ?: emptyList(),
                        developmentSteps = lesson.optJSONArray("developmentSteps")?.objects { it.bilingual() } ?: emptyList(),
                        codeExamples = lesson.optJSONArray("codeExamples")?.objects { sample ->
                            LessonCodeExample(
                                title = sample.getJSONObject("title").bilingual(),
                                code = sample.getString("code"),
                                expectedOutput = sample.getString("expectedOutput"),
                                explanation = sample.getJSONObject("explanation").bilingual()
                            )
                        } ?: emptyList()
                    )
                }
            )
        }
    }
}
private fun JSONObject.bilingual() = BilingualText(getString("en"), getString("bn"))
private fun <T> JSONArray.objects(map: (JSONObject) -> T): List<T> =
    (0 until length()).map { map(getJSONObject(it)) }
