package com.nationvk.pythonmaster.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.nationvk.pythonmaster.data.local.PythonMasterDatabase
import com.nationvk.pythonmaster.data.local.LessonProgressEntity
import com.nationvk.pythonmaster.data.local.QuizAttemptEntity
import com.nationvk.pythonmaster.data.local.UserProfileEntity
import com.nationvk.pythonmaster.data.preferences.AppPreferences
import com.nationvk.pythonmaster.data.preferences.PreferencesStore
import com.nationvk.pythonmaster.feature.editor.ProjectBackup
import com.nationvk.pythonmaster.feature.editor.ProjectRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

data class BackupSummary(
    val lessonCount: Int,
    val quizAttemptCount: Int,
    val projectCount: Int,
    val profileIncluded: Boolean
)

@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: PythonMasterDatabase,
    private val preferencesStore: PreferencesStore,
    private val projectRepository: ProjectRepository
) {
    companion object {
        private const val FORMAT = "python-master-backup"
        private const val VERSION = 1
        private const val MAX_BACKUP_BYTES = 5 * 1024 * 1024
        private const val MAX_LESSONS = 500
        private const val MAX_QUIZ_ATTEMPTS = 20_000
    }

    suspend fun exportTo(uri: Uri): BackupSummary {
        val profile = database.userProfileDao().observeProfile().first()
            ?: UserProfileEntity().also { database.userProfileDao().upsert(it) }
        val lessons = database.lessonProgressDao().getAllForBackup()
        val quizzes = database.quizAttemptDao().getAllForBackup()
        val preferences = preferencesStore.preferences.first()
        val projects = projectRepository.exportAllProjects()

        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("createdAtEpochMillis", System.currentTimeMillis())
            .put("profile", profile?.let(::profileToJson) ?: JSONObject.NULL)
            .put("lessonProgress", JSONArray().apply { lessons.forEach { put(lessonToJson(it)) } })
            .put("quizAttempts", JSONArray().apply { quizzes.forEach { put(quizToJson(it)) } })
            .put("projects", JSONArray().apply { projects.forEach { put(projectToJson(it)) } })
            .put("preferences", preferencesToJson(preferences))

        val bytes = root.toString(2).toByteArray(StandardCharsets.UTF_8)
        require(bytes.size <= MAX_BACKUP_BYTES) { "Backup is larger than 5 MB." }
        val output = context.contentResolver.openOutputStream(uri, "wt")
            ?: error("Could not open the selected backup destination.")
        output.use { it.write(bytes); it.flush() }
        return BackupSummary(lessons.size, quizzes.size, projects.size, profile != null)
    }

    suspend fun restoreFrom(uri: Uri): BackupSummary {
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Could not open the selected backup file.")
        val bytes = input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                require(total <= MAX_BACKUP_BYTES) { "Backup file exceeds the 5 MB limit." }
                output.write(buffer, 0, read)
            }
            output.toByteArray()
        }
        val root = JSONObject(String(bytes, StandardCharsets.UTF_8))
        require(root.optString("format") == FORMAT) { "This is not a Python Master backup." }
        require(root.optInt("version", -1) == VERSION) { "Unsupported backup version." }

        val lessonArray = root.getJSONArray("lessonProgress")
        val quizArray = root.getJSONArray("quizAttempts")
        val projectArray = root.getJSONArray("projects")
        require(lessonArray.length() <= MAX_LESSONS) { "Backup contains too many lesson records." }
        require(quizArray.length() <= MAX_QUIZ_ATTEMPTS) { "Backup contains too many quiz records." }
        require(projectArray.length() <= 100) { "Backup contains too many projects." }

        val lessons = (0 until lessonArray.length()).map { index ->
            val item = lessonArray.getJSONObject(index)
            val id = item.getString("lessonId")
            val timestamp = item.getLong("completedAtEpochMillis")
            require(id.isNotBlank() && id.length <= 160 && timestamp > 0)
            LessonProgressEntity(id, timestamp, item.getBoolean("quizCorrect"))
        }
        require(lessons.map { it.lessonId }.distinct().size == lessons.size) {
            "Backup contains duplicate lesson IDs."
        }

        val quizzes = (0 until quizArray.length()).map { index ->
            val item = quizArray.getJSONObject(index)
            val id = item.getLong("id")
            val lessonId = item.getString("lessonId")
            val selected = item.getInt("selectedIndex")
            val correct = item.getInt("correctIndex")
            val timestamp = item.getLong("attemptedAtEpochMillis")
            require(id >= 0 && lessonId.isNotBlank() && lessonId.length <= 160)
            require(selected >= 0 && correct >= 0 && timestamp > 0)
            QuizAttemptEntity(id, lessonId, selected, correct, item.getBoolean("isCorrect"), timestamp)
        }

        val projects = (0 until projectArray.length()).map { index ->
            val item = projectArray.getJSONObject(index)
            val filesObject = item.getJSONObject("files")
            val files = linkedMapOf<String, String>()
            val keys = filesObject.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                files[key] = filesObject.getString(key)
            }
            ProjectBackup(item.getString("name"), files)
        }

        val profileObject = root.optJSONObject("profile")
            ?: error("Backup is missing its learner profile.")
        val profile = profileFromJson(profileObject)
        val preferences = preferencesFromJson(root.getJSONObject("preferences"))

        // All content is parsed and validated before existing user data is touched.
        database.withTransaction {
            database.lessonProgressDao().deleteAllForRestore()
            database.lessonProgressDao().insertAllForRestore(lessons)
            database.quizAttemptDao().deleteAllForRestore()
            if (quizzes.isNotEmpty()) database.quizAttemptDao().insertAllForRestore(quizzes)
            database.userProfileDao().upsert(profile)
        }
        projectRepository.replaceAllProjects(projects)
        preferencesStore.restorePreferences(preferences)
        return BackupSummary(lessons.size, quizzes.size, projects.size, true)
    }

    private fun profileToJson(value: UserProfileEntity) = JSONObject()
        .put("id", value.id).put("displayName", value.displayName)
        .put("preferredLanguage", value.preferredLanguage)
        .put("dailyGoalMinutes", value.dailyGoalMinutes)
        .put("experienceLevel", value.experienceLevel)
        .put("createdAtEpochMillis", value.createdAtEpochMillis)

    private fun profileFromJson(value: JSONObject): UserProfileEntity {
        val id = value.getInt("id")
        val name = value.getString("displayName")
        val language = value.getString("preferredLanguage")
        val goal = value.getInt("dailyGoalMinutes")
        val level = value.getString("experienceLevel")
        val created = value.getLong("createdAtEpochMillis")
        require(id == 1 && name.length <= 40 && language in setOf("en", "bn"))
        require(goal in setOf(15, 30, 45, 60))
        require(level in setOf("beginner", "intermediate", "advanced") && created > 0)
        return UserProfileEntity(id, name, language, goal, level, created)
    }

    private fun lessonToJson(value: LessonProgressEntity) = JSONObject()
        .put("lessonId", value.lessonId)
        .put("completedAtEpochMillis", value.completedAtEpochMillis)
        .put("quizCorrect", value.quizCorrect)

    private fun quizToJson(value: QuizAttemptEntity) = JSONObject()
        .put("id", value.id).put("lessonId", value.lessonId)
        .put("selectedIndex", value.selectedIndex).put("correctIndex", value.correctIndex)
        .put("isCorrect", value.isCorrect).put("attemptedAtEpochMillis", value.attemptedAtEpochMillis)

    private fun projectToJson(value: ProjectBackup) = JSONObject().put("name", value.name).put(
        "files", JSONObject().apply { value.files.forEach { (path, source) -> put(path, source) } }
    )

    private fun preferencesToJson(value: AppPreferences) = JSONObject()
        .put("language", value.language).put("theme", value.theme)
        .put("dailyGoalMinutes", value.dailyGoalMinutes)
        .put("avatarEmoji", value.avatarEmoji).put("accentColor", value.accentColor)

    private fun preferencesFromJson(value: JSONObject): AppPreferences {
        val result = AppPreferences(
            language = value.getString("language"),
            theme = value.getString("theme"),
            dailyGoalMinutes = value.getInt("dailyGoalMinutes"),
            avatarEmoji = value.getString("avatarEmoji"),
            accentColor = value.getString("accentColor")
        )
        require(result.language in setOf("en", "bn"))
        require(result.theme in setOf("system", "dark", "light"))
        require(result.dailyGoalMinutes in setOf(15, 30, 45, 60))
        require(result.avatarEmoji in setOf("🐍", "🚀", "🧠", "💻", "🦉", "⚡", "🌟", "🎯"))
        require(result.accentColor in setOf("purple", "blue", "green", "pink", "amber"))
        return result
    }
}
