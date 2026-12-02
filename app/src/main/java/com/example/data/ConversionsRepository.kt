package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.engine.PackageNameSanitizer
import com.example.model.ActiveProject
import com.example.model.ApkVersion
import com.example.model.AppSettings
import com.example.model.AppUsageStats
import com.example.model.ConvertedApp
import com.example.model.ProjectFileEntry
import com.example.model.RecoveryDraft
import com.example.model.SavedProject
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val Context.conversionsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "html_a_app_conversions"
)

/**
 * Repositorio local respaldado por DataStore y almacenamiento privado de la app.
 * Gestiona espacios de trabajo, historial de conversiones con versiones,
 * proyectos guardados, papelera de 30 días, ajustes del editor y respaldo completo.
 */
class ConversionsRepository(private val context: Context) {

    private val conversionsKey = stringPreferencesKey("conversions_json")
    private val projectsKey = stringPreferencesKey("projects_json")
    private val settingsKey = stringPreferencesKey("app_settings_json")
    private val recoveryDraftKey = stringPreferencesKey("recovery_draft_json")

    val convertedApps: Flow<List<ConvertedApp>> = context.conversionsDataStore.data.map { prefs ->
        StateJsonCodec.parseConversions(prefs[conversionsKey].orEmpty())
            .mapNotNull { app ->
                val existingVersions = app.effectiveVersions.filter { File(it.apkFilePath).exists() }
                if (existingVersions.isEmpty()) {
                    null
                } else {
                    val latest = existingVersions.first()
                    app.copy(
                        apkFilePath = latest.apkFilePath,
                        apkSizeBytes = latest.apkSizeBytes,
                        createdAtMillis = latest.createdAtMillis,
                        packageName = latest.packageName,
                        versions = existingVersions
                    )
                }
            }
            .sortedByDescending { it.createdAtMillis }
    }

    val allProjects: Flow<List<SavedProject>> = context.conversionsDataStore.data.map { prefs ->
        val cutoff = System.currentTimeMillis() - TRASH_RETENTION_MILLIS
        StateJsonCodec.parseProjects(prefs[projectsKey].orEmpty())
            .filter { File(it.workspacePath).exists() }
            .filter { it.deletedAtMillis == null || it.deletedAtMillis > cutoff }
            .sortedByDescending { it.updatedAtMillis }
    }

    val appSettings: Flow<AppSettings> = context.conversionsDataStore.data.map { prefs ->
        StateJsonCodec.parseSettings(prefs[settingsKey].orEmpty())
    }

    val recoveryDraft: Flow<RecoveryDraft?> = context.conversionsDataStore.data.map { prefs ->
        StateJsonCodec.parseRecoveryDraft(prefs[recoveryDraftKey].orEmpty())
    }

    /**
     * Precarga carpetas privadas y DataStore en segundo plano durante la pantalla de Bienvenida.
     */
    suspend fun warmup() = withContext(Dispatchers.IO) {
        File(context.filesDir, "workspaces").mkdirs()
        File(context.filesDir, "converted_apks").mkdirs()
        context.conversionsDataStore.data.first()
    }

    suspend fun saveConversion(app: ConvertedApp) {
        context.conversionsDataStore.edit { prefs ->
            val current = StateJsonCodec.parseConversions(prefs[conversionsKey].orEmpty())
                .filterNot { it.id == app.id }
            val updated = listOf(app) + current
            prefs[conversionsKey] = StateJsonCodec.serializeConversions(updated)
        }
    }

    /**
     * Agrega una nueva versión compilada al historial de una conversión existente (Reconvertir).
     */
    suspend fun appendVersionToConversion(parentId: String, newVersion: ApkVersion, newName: String? = null) {
        context.conversionsDataStore.edit { prefs ->
            val current = StateJsonCodec.parseConversions(prefs[conversionsKey].orEmpty())
            val updated = current.map { item ->
                if (item.id == parentId) {
                    val mergedVersions = (listOf(newVersion) + item.effectiveVersions)
                        .distinctBy { it.versionCode }
                        .sortedByDescending { it.versionCode }
                    item.copy(
                        name = newName ?: item.name,
                        packageName = newVersion.packageName,
                        createdAtMillis = newVersion.createdAtMillis,
                        apkSizeBytes = newVersion.apkSizeBytes,
                        apkFilePath = newVersion.apkFilePath,
                        versions = mergedVersions
                    )
                } else item
            }
            prefs[conversionsKey] = StateJsonCodec.serializeConversions(updated)
        }
    }

    /**
     * Borra una versión específica del historial de una conversión; si era la última, elimina la conversión.
     */
    suspend fun deleteVersionFromConversion(conversionId: String, version: ApkVersion) = withContext(Dispatchers.IO) {
        File(version.apkFilePath).delete()
        context.conversionsDataStore.edit { prefs ->
            val current = StateJsonCodec.parseConversions(prefs[conversionsKey].orEmpty())
            val updated = current.mapNotNull { item ->
                if (item.id != conversionId) {
                    item
                } else {
                    val remaining = item.effectiveVersions.filterNot {
                        it.versionCode == version.versionCode && it.apkFilePath == version.apkFilePath
                    }
                    if (remaining.isEmpty()) {
                        File(context.filesDir, "converted_apks/${item.id}").deleteRecursively()
                        null
                    } else {
                        val newest = remaining.first()
                        item.copy(
                            createdAtMillis = newest.createdAtMillis,
                            apkSizeBytes = newest.apkSizeBytes,
                            apkFilePath = newest.apkFilePath,
                            packageName = newest.packageName,
                            versions = remaining
                        )
                    }
                }
            }
            prefs[conversionsKey] = StateJsonCodec.serializeConversions(updated)
        }
    }

    suspend fun deleteConversion(app: ConvertedApp) = withContext(Dispatchers.IO) {
        app.effectiveVersions.forEach { File(it.apkFilePath).delete() }
        File(context.filesDir, "converted_apks/${app.id}").deleteRecursively()
        context.conversionsDataStore.edit { prefs ->
            val updated = StateJsonCodec.parseConversions(prefs[conversionsKey].orEmpty())
                .filterNot { it.id == app.id }
            prefs[conversionsKey] = StateJsonCodec.serializeConversions(updated)
        }
    }

    suspend fun createWorkspaceFromHtml(
        initialHtml: String,
        projectName: String? = null
    ): ActiveProject = withContext(Dispatchers.IO) {
        val workspaceId = UUID.randomUUID().toString()
        val dir = File(context.filesDir, "workspaces/$workspaceId").apply { mkdirs() }
        val indexFile = File(dir, "index.html")
        indexFile.writeText(initialHtml, StandardCharsets.UTF_8)

        val suggested = projectName?.takeIf { it.isNotBlank() }
            ?: PackageNameSanitizer.extractTitleFromHtml(initialHtml)
            ?: "Proyecto HTML"

        registerProjectWorkspace(
            id = workspaceId,
            name = suggested,
            workspaceDir = dir
        )

        ActiveProject(
            workspaceId = workspaceId,
            workspacePath = dir.absolutePath,
            htmlContent = initialHtml,
            isZipProject = false,
            localFileCount = 1,
            hasExternalLinks = PackageNameSanitizer.hasExternalResources(initialHtml),
            suggestedName = PackageNameSanitizer.extractTitleFromHtml(initialHtml) ?: ""
        )
    }

    suspend fun updateWorkspaceHtml(
        workspacePath: String,
        html: String,
        workspaceId: String? = null,
        updatedName: String? = null
    ) = withContext(Dispatchers.IO) {
        val dir = File(workspacePath).apply { mkdirs() }
        File(dir, "index.html").writeText(html, StandardCharsets.UTF_8)
        val size = directorySizeBytes(dir)
        val now = System.currentTimeMillis()
        context.conversionsDataStore.edit { prefs ->
            val current = StateJsonCodec.parseProjects(prefs[projectsKey].orEmpty())
            val found = current.any { it.workspacePath == workspacePath || (workspaceId != null && it.id == workspaceId) }
            val updated = if (found) {
                current.map { p ->
                    if (p.workspacePath == workspacePath || (workspaceId != null && p.id == workspaceId)) {
                        p.copy(
                            name = updatedName?.takeIf { it.isNotBlank() } ?: p.name,
                            updatedAtMillis = now,
                            sizeBytes = size
                        )
                    } else p
                }
            } else if (workspaceId != null) {
                val title = updatedName?.takeIf { it.isNotBlank() }
                    ?: PackageNameSanitizer.extractTitleFromHtml(html)
                    ?: "Proyecto sin título"
                listOf(
                    SavedProject(
                        id = workspaceId,
                        name = title,
                        workspacePath = workspacePath,
                        createdAtMillis = now,
                        updatedAtMillis = now,
                        sizeBytes = size
                    )
                ) + current
            } else current
            prefs[projectsKey] = StateJsonCodec.serializeProjects(updated)
        }
    }

    suspend fun openSavedProject(project: SavedProject): ActiveProject = withContext(Dispatchers.IO) {
        val dir = File(project.workspacePath)
        val indexFile = File(dir, "index.html")
        val html = if (indexFile.exists()) indexFile.readText(StandardCharsets.UTF_8) else ""
        val count = dir.walkTopDown().count { it.isFile }
        ActiveProject(
            workspaceId = project.id,
            workspacePath = dir.absolutePath,
            htmlContent = html,
            isZipProject = count > 1,
            localFileCount = count.coerceAtLeast(1),
            hasExternalLinks = PackageNameSanitizer.hasExternalResources(html),
            suggestedName = project.name
        )
    }

    suspend fun findProjectById(projectId: String): SavedProject? {
        val prefs = context.conversionsDataStore.data.first()
        return StateJsonCodec.parseProjects(prefs[projectsKey].orEmpty())
            .firstOrNull { it.id == projectId && File(it.workspacePath).exists() }
    }

    suspend fun duplicateProject(project: SavedProject): SavedProject = withContext(Dispatchers.IO) {
        val sourceDir = File(project.workspacePath)
        if (!sourceDir.exists()) {
            throw IllegalStateException("La carpeta del proyecto original no existe.")
        }
        val newId = UUID.randomUUID().toString()
        val destDir = File(context.filesDir, "workspaces/$newId").apply { mkdirs() }
        sourceDir.copyRecursively(destDir, overwrite = true)
        val now = System.currentTimeMillis()
        val duplicated = SavedProject(
            id = newId,
            name = "${project.name} (copia)",
            workspacePath = destDir.absolutePath,
            createdAtMillis = now,
            updatedAtMillis = now,
            sizeBytes = directorySizeBytes(destDir),
            deletedAtMillis = null,
            iconPresetId = project.iconPresetId
        )
        context.conversionsDataStore.edit { prefs ->
            val current = StateJsonCodec.parseProjects(prefs[projectsKey].orEmpty())
            prefs[projectsKey] = StateJsonCodec.serializeProjects(listOf(duplicated) + current)
        }
        duplicated
    }

    suspend fun moveProjectToTrash(project: SavedProject) {
        val now = System.currentTimeMillis()
        context.conversionsDataStore.edit { prefs ->
            val current = StateJsonCodec.parseProjects(prefs[projectsKey].orEmpty())
            val updated = current.map {
                if (it.id == project.id) it.copy(deletedAtMillis = now) else it
            }
            prefs[projectsKey] = StateJsonCodec.serializeProjects(updated)
        }
    }

    suspend fun restoreProjectFromTrash(project: SavedProject) {
        context.conversionsDataStore.edit { prefs ->
            val current = StateJsonCodec.parseProjects(prefs[projectsKey].orEmpty())
            val updated = current.map {
                if (it.id == project.id) it.copy(deletedAtMillis = null, updatedAtMillis = System.currentTimeMillis()) else it
            }
            prefs[projectsKey] = StateJsonCodec.serializeProjects(updated)
        }
    }

    suspend fun deleteProjectForever(project: SavedProject) = withContext(Dispatchers.IO) {
        File(project.workspacePath).deleteRecursively()
        File(context.filesDir, "workspaces/${project.id}").deleteRecursively()
        context.conversionsDataStore.edit { prefs ->
            val current = StateJsonCodec.parseProjects(prefs[projectsKey].orEmpty())
                .filterNot { it.id == project.id }
            prefs[projectsKey] = StateJsonCodec.serializeProjects(current)
        }
    }

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        val prefs = context.conversionsDataStore.data.first()
        val all = StateJsonCodec.parseProjects(prefs[projectsKey].orEmpty())
        val trashed = all.filter { it.deletedAtMillis != null }
        for (p in trashed) {
            File(p.workspacePath).deleteRecursively()
            File(context.filesDir, "workspaces/${p.id}").deleteRecursively()
        }
        context.conversionsDataStore.edit { editPrefs ->
            val active = all.filter { it.deletedAtMillis == null }
            editPrefs[projectsKey] = StateJsonCodec.serializeProjects(active)
        }
    }

    suspend fun purgeExpiredTrash() = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - TRASH_RETENTION_MILLIS
        val prefs = context.conversionsDataStore.data.first()
        val all = StateJsonCodec.parseProjects(prefs[projectsKey].orEmpty())
        val expired = all.filter { it.deletedAtMillis != null && it.deletedAtMillis <= cutoff }
        if (expired.isEmpty()) return@withContext
        expired.forEach { p ->
            File(p.workspacePath).deleteRecursively()
            File(context.filesDir, "workspaces/${p.id}").deleteRecursively()
        }
        context.conversionsDataStore.edit { editPrefs ->
            val kept = all.filterNot { it.deletedAtMillis != null && it.deletedAtMillis <= cutoff }
            editPrefs[projectsKey] = StateJsonCodec.serializeProjects(kept)
        }
    }

    suspend fun exportProjectToZipUri(project: SavedProject, destinationUri: Uri) = withContext(Dispatchers.IO) {
        val sourceDir = File(project.workspacePath)
        if (!sourceDir.exists()) throw IllegalStateException("La carpeta del proyecto no existe.")
        val output = context.contentResolver.openOutputStream(destinationUri)
            ?: throw IllegalStateException("No se pudo crear el archivo ZIP de exportación.")
        ZipOutputStream(output.buffered()).use { zos ->
            val meta = JSONObject().apply {
                put("projectName", project.name)
                put("createdAtMillis", project.createdAtMillis)
                put("brand", "LM Produce")
            }.toString()
            zos.putNextEntry(ZipEntry(".htmlaapp_project.json"))
            zos.write(meta.toByteArray(StandardCharsets.UTF_8))
            zos.closeEntry()

            sourceDir.walkTopDown().filter { it.isFile }.forEach { file ->
                val rel = file.relativeTo(sourceDir).invariantSeparatorsPath
                zos.putNextEntry(ZipEntry(rel))
                file.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
    }

    suspend fun createShareableProjectZip(project: SavedProject): File = withContext(Dispatchers.IO) {
        val sourceDir = File(project.workspacePath)
        val shareDir = File(context.cacheDir, "shared_apks").apply { mkdirs() }
        val slug = PackageNameSanitizer.toPackageName(project.name).substringAfterLast('.')
        val outFile = File(shareDir, "${slug}_proyecto.zip")
        ZipOutputStream(FileOutputStream(outFile).buffered()).use { zos ->
            sourceDir.walkTopDown().filter { it.isFile }.forEach { file ->
                val rel = file.relativeTo(sourceDir).invariantSeparatorsPath
                zos.putNextEntry(ZipEntry(rel))
                file.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
        outFile
    }

    suspend fun calculateUsageStats(): AppUsageStats = withContext(Dispatchers.IO) {
        val prefs = context.conversionsDataStore.data.first()
        val conversions = StateJsonCodec.parseConversions(prefs[conversionsKey].orEmpty())
        val projects = StateJsonCodec.parseProjects(prefs[projectsKey].orEmpty())
            .filter { File(it.workspacePath).exists() }
        val totalVersions = conversions.sumOf { app ->
            app.effectiveVersions.count { File(it.apkFilePath).exists() }
        }
        val workspacesBytes = directorySizeBytes(File(context.filesDir, "workspaces"))
        val apksBytes = directorySizeBytes(File(context.filesDir, "converted_apks"))
        AppUsageStats(
            totalConversions = totalVersions,
            totalSavedProjects = projects.count { it.deletedAtMillis == null },
            totalTrashedProjects = projects.count { it.deletedAtMillis != null },
            totalBytesUsed = workspacesBytes + apksBytes
        )
    }

    suspend fun updateAppSettings(settings: AppSettings) {
        context.conversionsDataStore.edit { prefs ->
            prefs[settingsKey] = StateJsonCodec.serializeSettings(settings)
        }
    }

    suspend fun saveRecoveryDraft(workspaceId: String, workspacePath: String, htmlContent: String) {
        val draft = RecoveryDraft(
            workspaceId = workspaceId,
            workspacePath = workspacePath,
            htmlContent = htmlContent,
            timestampMillis = System.currentTimeMillis()
        )
        context.conversionsDataStore.edit { prefs ->
            prefs[recoveryDraftKey] = StateJsonCodec.serializeRecoveryDraft(draft)
        }
    }

    suspend fun clearRecoveryDraft() {
        context.conversionsDataStore.edit { prefs ->
            prefs.remove(recoveryDraftKey)
        }
    }

    // --- Gestión de archivos del proyecto (pantalla 5) ---

    suspend fun listProjectFiles(workspacePath: String): List<ProjectFileEntry> = withContext(Dispatchers.IO) {
        val root = File(workspacePath)
        if (!root.exists()) return@withContext emptyList()
        root.walkTopDown()
            .filter { it != root && !it.name.startsWith(".htmlaapp_") }
            .map { file ->
                ProjectFileEntry(
                    name = file.name,
                    relativePath = file.relativeTo(root).invariantSeparatorsPath,
                    absolutePath = file.absolutePath,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) 0L else file.length()
                )
            }
            .sortedWith(compareBy<ProjectFileEntry> { !it.isDirectory }.thenBy { it.relativePath.lowercase() })
            .toList()
    }

    suspend fun createProjectFile(workspacePath: String, fileName: String, content: String = ""): File =
        withContext(Dispatchers.IO) {
            val cleanName = fileName.trim().replace("..", "").trimStart('/')
            require(cleanName.isNotEmpty()) { "Escribe un nombre de archivo válido." }
            val root = File(workspacePath)
            val target = File(root, cleanName)
            if (!target.canonicalPath.startsWith(root.canonicalPath + File.separator)) {
                throw SecurityException("Ruta de archivo no permitida.")
            }
            target.parentFile?.mkdirs()
            target.writeText(content, StandardCharsets.UTF_8)
            target
        }

    suspend fun renameProjectFile(filePath: String, newName: String) = withContext(Dispatchers.IO) {
        val file = File(filePath)
        val clean = newName.trim().replace("/", "").replace("..", "")
        require(clean.isNotEmpty()) { "Nombre inválido." }
        val dest = File(file.parentFile, clean)
        if (!file.renameTo(dest)) {
            throw IllegalStateException("No se pudo renombrar a $clean.")
        }
    }

    suspend fun deleteProjectFile(filePath: String) = withContext(Dispatchers.IO) {
        val target = File(filePath)
        if (target.name.equals("index.html", ignoreCase = true)) {
            throw IllegalArgumentException("No puedes borrar el archivo principal index.html.")
        }
        target.deleteRecursively()
    }

    suspend fun addPickedFileToProject(workspacePath: String, uri: Uri): String = withContext(Dispatchers.IO) {
        val name = resolveDisplayName(uri)?.replace("/", "_") ?: "archivo_${System.currentTimeMillis()}"
        val dest = File(workspacePath, name)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { out -> input.copyTo(out) }
        } ?: throw IllegalStateException("No se pudo copiar el archivo seleccionado.")
        name
    }

    suspend fun importFromUri(uri: Uri): ActiveProject = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(uri) ?: "proyecto"
        val mimeType = context.contentResolver.getType(uri).orEmpty()
        val lowerName = displayName.lowercase()

        val isZip = lowerName.endsWith(".zip") ||
            mimeType == "application/zip" ||
            mimeType == "application/x-zip-compressed"
        val isHtml = lowerName.endsWith(".html") ||
            lowerName.endsWith(".htm") ||
            mimeType == "text/html"

        if (!isZip && !isHtml) {
            throw IllegalArgumentException(
                "Formato no compatible ($displayName). Selecciona un archivo .html, .htm o .zip."
            )
        }

        val workspaceId = UUID.randomUUID().toString()
        val workspaceDir = File(context.filesDir, "workspaces/$workspaceId").apply { mkdirs() }

        try {
            if (isHtml) {
                val content = context.contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(StandardCharsets.UTF_8)
                } ?: throw IllegalStateException("No se pudo leer el archivo HTML seleccionado.")

                if (content.isBlank()) {
                    throw IllegalArgumentException("El archivo HTML seleccionado está vacío.")
                }

                File(workspaceDir, "index.html").writeText(content, StandardCharsets.UTF_8)
                val baseTitle = PackageNameSanitizer.extractTitleFromHtml(content)
                    ?: displayName.substringBeforeLast('.').take(30)

                registerProjectWorkspace(workspaceId, baseTitle, workspaceDir)

                ActiveProject(
                    workspaceId = workspaceId,
                    workspacePath = workspaceDir.absolutePath,
                    htmlContent = content,
                    isZipProject = false,
                    localFileCount = 1,
                    hasExternalLinks = PackageNameSanitizer.hasExternalResources(content),
                    suggestedName = baseTitle
                )
            } else {
                unzipSafely(uri, workspaceDir)
                val resolvedRoot = normalizeZipRoot(workspaceDir)
                val indexFile = File(resolvedRoot, "index.html")
                if (!indexFile.exists() || !indexFile.isFile) {
                    throw IllegalArgumentException(
                        "El archivo ZIP no contiene un archivo index.html en la raíz del proyecto."
                    )
                }

                val html = indexFile.readText(StandardCharsets.UTF_8)
                if (html.isBlank()) {
                    throw IllegalArgumentException("El archivo index.html dentro del ZIP está vacío.")
                }

                val projectMetaFile = File(resolvedRoot, ".htmlaapp_project.json")
                val metaName = if (projectMetaFile.exists()) {
                    runCatching { JSONObject(projectMetaFile.readText()).optString("projectName") }.getOrNull()
                } else null

                val fileCount = resolvedRoot.walkTopDown().count { it.isFile }
                val baseTitle = metaName?.takeIf { it.isNotBlank() }
                    ?: PackageNameSanitizer.extractTitleFromHtml(html)
                    ?: displayName.substringBeforeLast('.').take(30)

                registerProjectWorkspace(workspaceId, baseTitle, resolvedRoot)

                ActiveProject(
                    workspaceId = workspaceId,
                    workspacePath = resolvedRoot.absolutePath,
                    htmlContent = html,
                    isZipProject = true,
                    localFileCount = fileCount,
                    hasExternalLinks = PackageNameSanitizer.hasExternalResources(html),
                    suggestedName = baseTitle
                )
            }
        } catch (t: Throwable) {
            workspaceDir.deleteRecursively()
            throw t
        }
    }

    suspend fun copyApkToUri(apkFilePath: String, destinationUri: Uri) = withContext(Dispatchers.IO) {
        val source = File(apkFilePath)
        if (!source.exists()) {
            throw IllegalStateException("El archivo APK ya no existe en el dispositivo.")
        }
        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
            source.inputStream().use { input ->
                input.copyTo(out)
            }
        } ?: throw IllegalStateException("No se pudo guardar el APK en la ubicación seleccionada.")
    }

    // --- Exportación / Restauración de estado para Respaldo completo (función 12) ---

    suspend fun exportStateSnapshotJson(): String {
        val prefs = context.conversionsDataStore.data.first()
        return JSONObject().apply {
            put("conversions", prefs[conversionsKey].orEmpty())
            put("projects", prefs[projectsKey].orEmpty())
            put("settings", prefs[settingsKey].orEmpty())
        }.toString()
    }

    suspend fun restoreStateSnapshotJson(snapshotJson: String, currentFilesDir: File): Pair<Int, Int> {
        val root = JSONObject(snapshotJson)
        val rawProjects = StateJsonCodec.parseProjects(root.optString("projects", ""))
            .map { p ->
                p.copy(workspacePath = StateJsonCodec.rebasePathToFilesDir(p.workspacePath, currentFilesDir, "workspaces"))
            }
            .filter { File(it.workspacePath).exists() }

        val rawConversions = StateJsonCodec.parseConversions(root.optString("conversions", ""))
            .map { c ->
                val rebasedVersions = c.effectiveVersions.map { v ->
                    v.copy(apkFilePath = StateJsonCodec.rebasePathToFilesDir(v.apkFilePath, currentFilesDir, "converted_apks"))
                }.filter { File(it.apkFilePath).exists() }
                c.copy(
                    apkFilePath = StateJsonCodec.rebasePathToFilesDir(c.apkFilePath, currentFilesDir, "converted_apks"),
                    iconFilePath = c.iconFilePath?.let {
                        StateJsonCodec.rebasePathToFilesDir(it, currentFilesDir, "converted_apks")
                    },
                    versions = rebasedVersions
                )
            }
            .filter { it.versions.isNotEmpty() }

        val restoredSettings = StateJsonCodec.parseSettings(root.optString("settings", ""))

        context.conversionsDataStore.edit { prefs ->
            prefs[projectsKey] = StateJsonCodec.serializeProjects(rawProjects)
            prefs[conversionsKey] = StateJsonCodec.serializeConversions(rawConversions)
            prefs[settingsKey] = StateJsonCodec.serializeSettings(restoredSettings)
        }
        return rawProjects.size to rawConversions.size
    }

    suspend fun registerProjectWorkspace(
        id: String,
        name: String,
        workspaceDir: File
    ): SavedProject {
        val now = System.currentTimeMillis()
        val project = SavedProject(
            id = id,
            name = name.take(40),
            workspacePath = workspaceDir.absolutePath,
            createdAtMillis = now,
            updatedAtMillis = now,
            sizeBytes = directorySizeBytes(workspaceDir)
        )
        context.conversionsDataStore.edit { prefs ->
            val current = StateJsonCodec.parseProjects(prefs[projectsKey].orEmpty())
                .filterNot { it.id == id }
            prefs[projectsKey] = StateJsonCodec.serializeProjects(listOf(project) + current)
        }
        return project
    }

    private fun directorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun unzipSafely(uri: Uri, targetDir: File) {
        val canonicalRoot = targetDir.canonicalPath + File.separator
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("No se pudo abrir el archivo ZIP seleccionado.")

        var extractedCount = 0
        ZipInputStream(input.buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val entryName = entry.name
                if (!entryName.startsWith("__MACOSX/")) {
                    val destFile = File(targetDir, entryName)
                    val destCanonical = destFile.canonicalPath
                    if (!destCanonical.startsWith(canonicalRoot) && destCanonical != targetDir.canonicalPath) {
                        throw SecurityException("Ruta no permitida dentro del archivo ZIP: $entryName")
                    }
                    if (entry.isDirectory) {
                        destFile.mkdirs()
                    } else {
                        destFile.parentFile?.mkdirs()
                        FileOutputStream(destFile).use { fos ->
                            zis.copyTo(fos)
                        }
                        extractedCount++
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        if (extractedCount == 0) {
            throw IllegalArgumentException("El archivo ZIP está vacío.")
        }
    }

    private fun normalizeZipRoot(workspaceDir: File): File {
        val directIndex = File(workspaceDir, "index.html")
        if (directIndex.exists()) return workspaceDir

        val children = workspaceDir.listFiles()?.filter { !it.name.startsWith(".") }.orEmpty()
        if (children.size == 1 && children[0].isDirectory) {
            val nestedIndex = File(children[0], "index.html")
            if (nestedIndex.exists()) return children[0]
        }
        return workspaceDir
    }

    private fun resolveDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        return uri.lastPathSegment
    }

    companion object {
        const val TRASH_RETENTION_MILLIS: Long = 30L * 24L * 60L * 60L * 1000L
    }
}
