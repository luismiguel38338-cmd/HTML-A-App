package com.example.data

import com.example.model.ApkVersion
import com.example.model.AppSettings
import com.example.model.ConvertedApp
import com.example.model.EditorFontSize
import com.example.model.EditorThemeMode
import com.example.model.RecoveryDraft
import com.example.model.SavedProject
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * Serializador JSON sin dependencias externas para persistir conversiones, versiones,
 * proyectos, papelera, ajustes y respaldos completos en DataStore.
 */
internal object StateJsonCodec {

    fun parseConversions(json: String): List<ConvertedApp> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val versionsArr = obj.optJSONArray("versions")
                    val versions = if (versionsArr != null) {
                        buildList(versionsArr.length()) {
                            for (j in 0 until versionsArr.length()) {
                                val v = versionsArr.getJSONObject(j)
                                add(
                                    ApkVersion(
                                        versionCode = v.getInt("versionCode"),
                                        versionName = v.getString("versionName"),
                                        createdAtMillis = v.getLong("createdAtMillis"),
                                        apkSizeBytes = v.getLong("apkSizeBytes"),
                                        apkFilePath = v.getString("apkFilePath"),
                                        packageName = v.getString("packageName")
                                    )
                                )
                            }
                        }
                    } else {
                        emptyList()
                    }
                    add(
                        ConvertedApp(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            packageName = obj.getString("packageName"),
                            createdAtMillis = obj.getLong("createdAtMillis"),
                            apkSizeBytes = obj.getLong("apkSizeBytes"),
                            apkFilePath = obj.getString("apkFilePath"),
                            iconFilePath = obj.optString("iconFilePath").takeIf { it.isNotBlank() },
                            fullscreen = obj.optBoolean("fullscreen", false),
                            offlineOnly = obj.optBoolean("offlineOnly", true),
                            projectId = obj.optString("projectId").takeIf { it.isNotBlank() },
                            versions = versions
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeConversions(list: List<ConvertedApp>): String {
        val arr = JSONArray()
        for (item in list) {
            val versionsArr = JSONArray()
            for (v in item.effectiveVersions) {
                versionsArr.put(
                    JSONObject().apply {
                        put("versionCode", v.versionCode)
                        put("versionName", v.versionName)
                        put("createdAtMillis", v.createdAtMillis)
                        put("apkSizeBytes", v.apkSizeBytes)
                        put("apkFilePath", v.apkFilePath)
                        put("packageName", v.packageName)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("packageName", item.packageName)
                    put("createdAtMillis", item.createdAtMillis)
                    put("apkSizeBytes", item.apkSizeBytes)
                    put("apkFilePath", item.apkFilePath)
                    put("iconFilePath", item.iconFilePath ?: "")
                    put("fullscreen", item.fullscreen)
                    put("offlineOnly", item.offlineOnly)
                    put("projectId", item.projectId ?: "")
                    put("versions", versionsArr)
                }
            )
        }
        return arr.toString()
    }

    fun parseProjects(json: String): List<SavedProject> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val deletedAt = if (obj.has("deletedAtMillis") && !obj.isNull("deletedAtMillis")) {
                        obj.optLong("deletedAtMillis", -1L).takeIf { it > 0L }
                    } else null
                    add(
                        SavedProject(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            workspacePath = obj.getString("workspacePath"),
                            createdAtMillis = obj.getLong("createdAtMillis"),
                            updatedAtMillis = obj.getLong("updatedAtMillis"),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            deletedAtMillis = deletedAt,
                            iconPresetId = obj.optString("iconPresetId").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeProjects(list: List<SavedProject>): String {
        val arr = JSONArray()
        for (p in list) {
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("workspacePath", p.workspacePath)
                    put("createdAtMillis", p.createdAtMillis)
                    put("updatedAtMillis", p.updatedAtMillis)
                    put("sizeBytes", p.sizeBytes)
                    if (p.deletedAtMillis != null) {
                        put("deletedAtMillis", p.deletedAtMillis)
                    } else {
                        put("deletedAtMillis", JSONObject.NULL)
                    }
                    put("iconPresetId", p.iconPresetId ?: "")
                }
            )
        }
        return arr.toString()
    }

    fun parseSettings(json: String): AppSettings {
        if (json.isBlank()) return AppSettings()
        return try {
            val obj = JSONObject(json)
            val font = runCatching {
                EditorFontSize.valueOf(obj.optString("editorFontSize", EditorFontSize.NORMAL.name))
            }.getOrDefault(EditorFontSize.NORMAL)
            val theme = runCatching {
                EditorThemeMode.valueOf(obj.optString("editorTheme", EditorThemeMode.CHARCOAL.name))
            }.getOrDefault(EditorThemeMode.CHARCOAL)
            AppSettings(
                fastCompile = obj.optBoolean("fastCompile", true),
                smoothAnimations = obj.optBoolean("smoothAnimations", true),
                autosaveEnabled = obj.optBoolean("autosaveEnabled", true),
                editorFontSize = font,
                editorTheme = theme,
                showLineNumbers = obj.optBoolean("showLineNumbers", true),
                defaultOrientation = obj.optString("defaultOrientation", "Libre"),
                statusBarColorHex = obj.optString("statusBarColorHex", "#12141A"),
                splashWithLogo = obj.optBoolean("splashWithLogo", false)
            )
        } catch (_: Exception) {
            AppSettings()
        }
    }

    fun serializeSettings(settings: AppSettings): String {
        return JSONObject().apply {
            put("fastCompile", settings.fastCompile)
            put("smoothAnimations", settings.smoothAnimations)
            put("autosaveEnabled", settings.autosaveEnabled)
            put("editorFontSize", settings.editorFontSize.name)
            put("editorTheme", settings.editorTheme.name)
            put("showLineNumbers", settings.showLineNumbers)
            put("defaultOrientation", settings.defaultOrientation)
            put("statusBarColorHex", settings.statusBarColorHex)
            put("splashWithLogo", settings.splashWithLogo)
        }.toString()
    }

    fun parseRecoveryDraft(json: String): RecoveryDraft? {
        if (json.isBlank()) return null
        return try {
            val obj = JSONObject(json)
            RecoveryDraft(
                workspaceId = obj.getString("workspaceId"),
                workspacePath = obj.getString("workspacePath"),
                htmlContent = obj.getString("htmlContent"),
                timestampMillis = obj.getLong("timestampMillis")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun serializeRecoveryDraft(draft: RecoveryDraft): String {
        return JSONObject().apply {
            put("workspaceId", draft.workspaceId)
            put("workspacePath", draft.workspacePath)
            put("htmlContent", draft.htmlContent)
            put("timestampMillis", draft.timestampMillis)
        }.toString()
    }

    /**
     * Convierte una ruta guardada en otro dispositivo (p. ej. .../files/workspaces/<id>)
     * al filesDir actual del dispositivo donde se restaura el respaldo.
     */
    fun rebasePathToFilesDir(originalPath: String, currentFilesDir: File, markerFolder: String): String {
        val normalized = originalPath.replace('\\', '/')
        val marker = "/$markerFolder/"
        val idx = normalized.indexOf(marker)
        return if (idx >= 0) {
            val suffix = normalized.substring(idx + 1) // "<markerFolder>/..."
            File(currentFilesDir, suffix).absolutePath
        } else {
            originalPath
        }
    }
}
