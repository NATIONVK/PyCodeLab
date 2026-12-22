package com.nationvk.pythonmaster.feature.editor

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LocalProject(val name: String)
data class LocalProjectFile(val relativePath: String)

@Singleton
class ProjectRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val root = File(context.filesDir, "python_projects").apply { mkdirs() }

    suspend fun listProjects(): List<LocalProject> = withContext(Dispatchers.IO) {
        root.listFiles()?.filter { it.isDirectory && File(it, "main.py").isFile }
            ?.map { LocalProject(it.name) }?.sortedBy { it.name.lowercase() } ?: emptyList()
    }

    suspend fun createProject(rawName: String): LocalProject = withContext(Dispatchers.IO) {
        val name = normalizeName(rawName)
        require(name.isNotBlank()) { "Enter a valid project name." }
        val directory = File(root, name)
        check(directory.mkdirs()) { "A project with this name already exists or cannot be created." }
        File(directory, "main.py").writeText("# $name\n\n")
        LocalProject(name)
    }

    suspend fun listFiles(project: LocalProject): List<LocalProjectFile> = withContext(Dispatchers.IO) {
        val directory = projectDirectory(project)
        directory.walkTopDown().filter { it.isFile && it.extension == "py" }
            .map { LocalProjectFile(it.relativeTo(directory).invariantSeparatorsPath) }
            .sortedBy { it.relativePath }.toList()
    }

    suspend fun createFile(project: LocalProject, rawPath: String): LocalProjectFile = withContext(Dispatchers.IO) {
        val file = resolveFile(project, rawPath)
        require(file.extension == "py") { "Only Python .py files are supported." }
        check(!file.exists()) { "A file with this name already exists." }
        check(file.parentFile?.let { it.isDirectory || it.mkdirs() } == true) { "Could not create the folder." }
        file.writeText("")
        LocalProjectFile(file.relativeTo(projectDirectory(project)).invariantSeparatorsPath)
    }

    suspend fun readFile(project: LocalProject, relativePath: String): String = withContext(Dispatchers.IO) {
        val file = resolveFile(project, relativePath)
        check(file.isFile) { "Project file was not found." }
        file.readText()
    }

    suspend fun saveFile(project: LocalProject, relativePath: String, source: String) = withContext(Dispatchers.IO) {
        val file = resolveFile(project, relativePath)
        check(file.isFile) { "Project file was not found." }
        file.writeText(source)
    }

    private fun projectDirectory(project: LocalProject): File {
        val name = normalizeName(project.name)
        require(name == project.name) { "Invalid project name." }
        val directory = File(root, name).canonicalFile
        require(directory.parentFile == root.canonicalFile && directory.isDirectory) { "Invalid project path." }
        return directory
    }

    private fun resolveFile(project: LocalProject, relativePath: String): File {
        val clean = relativePath.trim().replace('\\', '/')
        require(clean.isNotBlank() && !clean.startsWith("/") && clean.split('/').none { it.isBlank() || it == "." || it == ".." }) {
            "Invalid project file path."
        }
        val file = File(projectDirectory(project), clean).canonicalFile
        require(file.toPath().startsWith(projectDirectory(project).toPath())) { "File path is outside the project." }
        return file
    }

    private fun normalizeName(value: String): String =
        value.trim().replace(Regex("[^A-Za-z0-9 _-]"), "").replace(Regex("\\s+"), "_").take(48)
}
