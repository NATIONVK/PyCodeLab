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
data class ProjectBackup(val name: String, val files: Map<String, String>)

@Singleton
class ProjectRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val root = File(context.filesDir, "python_projects").apply { mkdirs() }

    suspend fun exportAllProjects(): List<ProjectBackup> = withContext(Dispatchers.IO) {
        listProjects().map { project ->
            val files = linkedMapOf<String, String>()
            listFiles(project).forEach { file -> files[file.relativePath] = readFile(project, file.relativePath) }
            ProjectBackup(project.name, files)
        }
    }

    suspend fun replaceAllProjects(backups: List<ProjectBackup>) = withContext(Dispatchers.IO) {
        require(backups.size <= 100) { "Backup contains too many projects." }
        val names = backups.map { normalizeName(it.name) }
        require(names.all { it.isNotBlank() } && names.distinct().size == names.size) {
            "Backup contains invalid or duplicate project names."
        }
        require(backups.all { it.files.size in 1..200 && "main.py" in it.files }) {
            "Every project must contain main.py and no more than 200 files."
        }
        var totalBytes = 0L
        backups.forEach { project ->
            project.files.forEach { (path, source) ->
                validateBackupPath(path)
                require(path.endsWith(".py", ignoreCase = true)) { "Only Python files are supported in project backups." }
                val size = source.toByteArray(Charsets.UTF_8).size
                require(size <= 512 * 1024) { "A project file exceeds the 512 KB limit." }
                totalBytes += size
                require(totalBytes <= 4L * 1024 * 1024) { "Project source exceeds the 4 MB backup limit." }
            }
        }

        val parent = root.parentFile ?: error("Project storage is unavailable.")
        val staging = File(parent, "python_projects_restore_${System.nanoTime()}")
        val previous = File(parent, "python_projects_previous_${System.nanoTime()}")
        check(staging.mkdirs()) { "Could not prepare project restore." }
        try {
            backups.forEach { project ->
                val directory = File(staging, normalizeName(project.name))
                check(directory.mkdirs()) { "Could not stage project." }
                project.files.forEach { (relativePath, source) ->
                    val target = File(directory, relativePath).canonicalFile
                    require(target.toPath().startsWith(directory.canonicalFile.toPath())) { "Project path escapes its folder." }
                    check(target.parentFile?.let { it.isDirectory || it.mkdirs() } == true)
                    target.writeText(source)
                }
            }
            check(root.renameTo(previous)) { "Could not preserve existing projects before restore." }
            if (!staging.renameTo(root)) {
                previous.renameTo(root)
                error("Could not activate restored projects.")
            }
            previous.deleteRecursively()
        } catch (error: Exception) {
            if (!root.exists() && previous.exists()) previous.renameTo(root)
            staging.deleteRecursively()
            throw error
        }
    }

    private fun validateBackupPath(path: String) {
        val clean = path.trim().replace('\\\\', '/')
        require(clean.isNotBlank() && clean == path && !clean.startsWith("/") &&
            clean.split('/').none { it.isBlank() || it == "." || it == ".." }) {
            "Backup contains an unsafe project file path."
        }
    }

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

    suspend fun renameFile(project: LocalProject, oldPath: String, newPath: String): LocalProjectFile = withContext(Dispatchers.IO) {
        val source = resolveFile(project, oldPath)
        val target = resolveFile(project, newPath)
        require(source.extension == "py" && target.extension == "py") { "Only Python .py files are supported." }
        check(source.isFile) { "Project file was not found." }
        check(oldPath != "main.py") { "The main.py entry file cannot be renamed." }
        check(!target.exists()) { "A file with this name already exists." }
        check(target.parentFile?.let { it.isDirectory || it.mkdirs() } == true) { "Could not create the destination folder." }
        check(source.renameTo(target)) { "Could not rename the project file." }
        LocalProjectFile(target.relativeTo(projectDirectory(project)).invariantSeparatorsPath)
    }

    suspend fun deleteFile(project: LocalProject, relativePath: String) = withContext(Dispatchers.IO) {
        require(relativePath != "main.py") { "The main.py entry file cannot be deleted." }
        val file = resolveFile(project, relativePath)
        check(file.isFile) { "Project file was not found." }
        check(file.delete()) { "Could not delete the project file." }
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
