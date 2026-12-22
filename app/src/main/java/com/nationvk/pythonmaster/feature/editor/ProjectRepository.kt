package com.nationvk.pythonmaster.feature.editor

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LocalProject(val name: String)

@Singleton
class ProjectRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val root = File(context.filesDir, "python_projects").apply { mkdirs() }

    suspend fun listProjects(): List<LocalProject> = withContext(Dispatchers.IO) {
        root.listFiles()
            ?.filter { it.isDirectory && File(it, "main.py").isFile }
            ?.map { LocalProject(it.name) }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()
    }

    suspend fun createProject(rawName: String): LocalProject = withContext(Dispatchers.IO) {
        val name = normalize(rawName)
        require(name.isNotBlank()) { "Enter a valid project name." }
        val directory = File(root, name)
        check(directory.mkdirs()) { "A project with this name already exists or cannot be created." }
        File(directory, "main.py").writeText("# $name\n\n")
        LocalProject(name)
    }

    suspend fun readMainFile(project: LocalProject): String = withContext(Dispatchers.IO) {
        val file = mainFile(project)
        check(file.isFile) { "Project main.py was not found." }
        file.readText()
    }

    suspend fun saveMainFile(project: LocalProject, source: String) = withContext(Dispatchers.IO) {
        mainFile(project).writeText(source)
    }

    private fun mainFile(project: LocalProject): File {
        val name = normalize(project.name)
        require(name == project.name) { "Invalid project name." }
        val directory = File(root, name).canonicalFile
        require(directory.parentFile == root.canonicalFile) { "Invalid project path." }
        return File(directory, "main.py")
    }

    private fun normalize(value: String): String =
        value.trim().replace(Regex("[^A-Za-z0-9 _-]"), "").replace(Regex("\\s+"), "_").take(48)
}
