package com.example.engine

import android.content.Context
import android.net.Uri
import com.example.data.ConversionsRepository
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Gestor de respaldo completo en un único archivo `.zip` (función 12).
 * Incluye proyectos guardados, conversiones (APKs, versiones e iconos), ajustes
 * y la clave privada de firma PKCS12 para poder restaurar todo en otro teléfono.
 */
object BackupManager {

    private const val BACKUP_META_ENTRY = "backup_meta.json"
    private const val STATE_JSON_ENTRY = "state.json"

    data class RestoreSummary(
        val projectsRestored: Int,
        val conversionsRestored: Int,
        val keystoreRestored: Boolean
    )

    suspend fun exportFullBackup(
        context: Context,
        destinationUri: Uri,
        repository: ConversionsRepository
    ) = withContext(Dispatchers.IO) {
        val snapshotJson = repository.exportStateSnapshotJson()
        val output = context.contentResolver.openOutputStream(destinationUri)
            ?: throw IllegalStateException("No se pudo abrir el archivo destino para guardar el respaldo.")

        ZipOutputStream(output.buffered()).use { zos ->
            // Metadatos del respaldo
            val meta = JSONObject().apply {
                put("format", "htmlaapp_backup_v1")
                put("brand", "LM Produce")
                put("createdAtMillis", System.currentTimeMillis())
            }.toString()
            writeBytesEntry(zos, BACKUP_META_ENTRY, meta.toByteArray(StandardCharsets.UTF_8))

            // Estado completo (conversiones, versiones, proyectos, papelera, ajustes)
            writeBytesEntry(zos, STATE_JSON_ENTRY, snapshotJson.toByteArray(StandardCharsets.UTF_8))

            // Clave de firma privada (lmproduce_signing.p12)
            val keystoreDir = File(context.filesDir, "keystore")
            addDirectoryToZip(zos, keystoreDir, "keystore")

            // Espacios de trabajo de proyectos
            val workspacesDir = File(context.filesDir, "workspaces")
            addDirectoryToZip(zos, workspacesDir, "workspaces")

            // APKs e iconos de conversiones
            val apksDir = File(context.filesDir, "converted_apks")
            addDirectoryToZip(zos, apksDir, "converted_apks")
        }
    }

    suspend fun restoreFullBackup(
        context: Context,
        sourceUri: Uri,
        repository: ConversionsRepository
    ): RestoreSummary = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(sourceUri)
            ?: throw IllegalStateException("No se pudo abrir el archivo de respaldo seleccionado.")

        val stagingDir = File(context.cacheDir, "restore_staging_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val canonicalRoot = stagingDir.canonicalPath + File.separator
            var hasMeta = false
            var stateJson: String? = null

            ZipInputStream(input.buffered()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    val destFile = File(stagingDir, name)
                    val destCanonical = destFile.canonicalPath
                    if (!destCanonical.startsWith(canonicalRoot) && destCanonical != stagingDir.canonicalPath) {
                        throw SecurityException("Ruta inválida en el respaldo: $name")
                    }
                    when {
                        entry.isDirectory -> destFile.mkdirs()
                        name == BACKUP_META_ENTRY -> {
                            val metaText = zis.readBytes().toString(StandardCharsets.UTF_8)
                            val obj = JSONObject(metaText)
                            if (obj.optString("format") != "htmlaapp_backup_v1") {
                                throw IllegalArgumentException("El archivo no es un respaldo válido de HTML A APP RD.")
                            }
                            hasMeta = true
                        }
                        name == STATE_JSON_ENTRY -> {
                            stateJson = zis.readBytes().toString(StandardCharsets.UTF_8)
                        }
                        else -> {
                            destFile.parentFile?.mkdirs()
                            FileOutputStream(destFile).use { fos ->
                                zis.copyTo(fos)
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            if (!hasMeta || stateJson == null) {
                throw IllegalArgumentException("El archivo ZIP no contiene un respaldo completo de HTML A APP RD.")
            }

            // Restaurar archivos en el almacenamiento privado de la app
            val stagedKeystore = File(stagingDir, "keystore")
            var keystoreRestored = false
            if (stagedKeystore.exists() && stagedKeystore.walkTopDown().any { it.isFile }) {
                val targetKeystore = File(context.filesDir, "keystore").apply { mkdirs() }
                stagedKeystore.copyRecursively(targetKeystore, overwrite = true)
                keystoreRestored = true
            }

            val stagedWorkspaces = File(stagingDir, "workspaces")
            if (stagedWorkspaces.exists()) {
                val targetWorkspaces = File(context.filesDir, "workspaces").apply { mkdirs() }
                stagedWorkspaces.copyRecursively(targetWorkspaces, overwrite = true)
            }

            val stagedApks = File(stagingDir, "converted_apks")
            if (stagedApks.exists()) {
                val targetApks = File(context.filesDir, "converted_apks").apply { mkdirs() }
                stagedApks.copyRecursively(targetApks, overwrite = true)
            }

            // Restaurar estado en DataStore reescribiendo rutas absolutas al filesDir actual (portable entre teléfonos)
            val counts = repository.restoreStateSnapshotJson(stateJson!!, context.filesDir)
            RestoreSummary(
                projectsRestored = counts.first,
                conversionsRestored = counts.second,
                keystoreRestored = keystoreRestored
            )
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    private fun writeBytesEntry(zos: ZipOutputStream, entryName: String, bytes: ByteArray) {
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(bytes)
        zos.closeEntry()
    }

    private fun addDirectoryToZip(zos: ZipOutputStream, dir: File, zipPrefix: String) {
        if (!dir.exists()) return
        dir.walkTopDown().filter { it.isFile }.forEach { file ->
            val rel = file.relativeTo(dir).invariantSeparatorsPath
            zos.putNextEntry(ZipEntry("$zipPrefix/$rel"))
            file.inputStream().use { it.copyTo(zos) }
            zos.closeEntry()
        }
    }
}
