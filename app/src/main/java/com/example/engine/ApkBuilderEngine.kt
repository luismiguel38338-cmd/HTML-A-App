package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import com.android.apksig.ApkSigner
import com.example.model.ApkVersion
import com.example.model.BuildStep
import com.example.model.BuiltInIconPreset
import com.example.model.ConvertedApp
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * Motor real de conversión de HTML/CSS/JS a APK Android firmado dentro del dispositivo.
 * Soporta paquete personalizado, iconos predefinidos/recortados y versionado incremental.
 */
class ApkBuilderEngine(private val context: Context) {

    data class BuildRequest(
        val appName: String,
        val workspaceDir: File,
        val htmlContent: String,
        val customIconBitmap: Bitmap?,
        val fullscreen: Boolean,
        val offlineOnly: Boolean,
        val presetIcon: BuiltInIconPreset? = null,
        val customPackageName: String? = null,
        val versionCode: Int = 1,
        val versionName: String = "1.0",
        val projectId: String? = null,
        val statusBarColorHex: String = "#12141A",
        val fastCompile: Boolean = true
    )

    suspend fun buildSignedApk(
        request: BuildRequest,
        onStepChanged: suspend (BuildStep) -> Unit
    ): ConvertedApp = withContext(Dispatchers.IO) {
        val trimmedName = request.appName.trim()
        require(trimmedName.isNotEmpty()) { "El nombre de la aplicación es obligatorio." }
        require(request.htmlContent.isNotBlank()) { "El código HTML está vacío." }

        val customPkg = request.customPackageName?.trim().orEmpty()
        if (customPkg.isNotEmpty()) {
            val validationError = PackageNameSanitizer.validateCustomPackageName(customPkg)
            require(validationError == null) { validationError ?: "Paquete personalizado inválido." }
        }

        val id = UUID.randomUUID().toString()
        val packageName = customPkg.ifEmpty { PackageNameSanitizer.toPackageName(trimmedName) }
        val outputDir = File(context.filesDir, "converted_apks/$id")
        val tempDir = File(context.cacheDir, "apk_build_$id")

        try {
            outputDir.mkdirs()
            tempDir.mkdirs()

            // Paso 1: Preparando archivos
            coroutineContext.ensureActive()
            onStepChanged(BuildStep.PREPARING)
            val indexFile = File(request.workspaceDir, "index.html")
            request.workspaceDir.mkdirs()
            indexFile.writeText(request.htmlContent, StandardCharsets.UTF_8)

            val entries = mutableListOf<ZipAlignWriter.Entry>()

            // Copiar todos los archivos del proyecto web dentro de assets/www/
            val webFiles = request.workspaceDir.walkTopDown()
                .filter { it.isFile }
                .sortedBy { it.absolutePath }
                .toList()
            if (webFiles.none { it.name.equals("index.html", ignoreCase = true) }) {
                throw IllegalStateException("No se encontró el archivo principal index.html en el proyecto.")
            }

            for (file in webFiles) {
                coroutineContext.ensureActive()
                val relPath = file.relativeTo(request.workspaceDir).invariantSeparatorsPath
                entries.add(
                    ZipAlignWriter.Entry(
                        name = "assets/www/$relPath",
                        data = file.readBytes(),
                        storedUncompressed = false
                    )
                )
            }

            // Configuración de la app carcasa (fullscreen, offline, entry, statusBarColor)
            val configText = buildString {
                appendLine("fullscreen=${request.fullscreen}")
                appendLine("offline=${request.offlineOnly}")
                appendLine("entry=index.html")
                appendLine("statusBarColor=${request.statusBarColorHex}")
                appendLine("brand=LM Produce")
            }
            entries.add(
                ZipAlignWriter.Entry(
                    name = "assets/htmlaapp_config.properties",
                    data = configText.toByteArray(StandardCharsets.UTF_8),
                    storedUncompressed = false
                )
            )

            // Iconos launcher y adaptativos
            val iconAssets = IconRenderer.renderAll(
                customSquareBitmap = request.customIconBitmap,
                presetIcon = request.presetIcon
            )
            val iconFile = File(outputDir, "icon.png")
            iconFile.writeBytes(iconAssets.previewPng)

            for ((resPath, pngBytes) in iconAssets.zipEntries) {
                entries.add(
                    ZipAlignWriter.Entry(
                        name = resPath,
                        data = pngBytes,
                        storedUncompressed = true
                    )
                )
            }

            // Paso 2: Compilando (manifiesto binario, tabla de recursos, XML adaptativos y DEX)
            coroutineContext.ensureActive()
            onStepChanged(BuildStep.COMPILING)
            val manifestBytes = AxmlEncoder.encodeManifest(
                packageName = packageName,
                fullscreen = request.fullscreen,
                offlineOnly = request.offlineOnly,
                versionCode = request.versionCode,
                versionName = request.versionName
            )
            val arscBytes = ArscEncoder.encode(
                packageName = packageName,
                appName = trimmedName
            )
            val adaptiveIconXml = AxmlEncoder.encodeAdaptiveIconXml()
            val classesDexBytes = context.assets.open("shell_template/classes.dex").use { it.readBytes() }

            entries.add(ZipAlignWriter.Entry("AndroidManifest.xml", manifestBytes, storedUncompressed = false))
            entries.add(ZipAlignWriter.Entry("resources.arsc", arscBytes, storedUncompressed = true))
            entries.add(ZipAlignWriter.Entry("res/mipmap-anydpi-v26/ic_launcher.xml", adaptiveIconXml, storedUncompressed = false))
            entries.add(ZipAlignWriter.Entry("res/mipmap-anydpi-v26/ic_launcher_round.xml", adaptiveIconXml, storedUncompressed = false))
            entries.add(ZipAlignWriter.Entry("classes.dex", classesDexBytes, storedUncompressed = false))

            coroutineContext.ensureActive()
            val unsignedApk = File(tempDir, "unsigned_aligned.apk")
            ZipAlignWriter.writeAlignedApk(
                outputFile = unsignedApk,
                entries = entries,
                fastCompression = request.fastCompile
            )

            // Paso 3: Firmando con clave privada persistente
            coroutineContext.ensureActive()
            onStepChanged(BuildStep.SIGNING)
            val signingMaterial = SigningKeyManager.getOrCreateSigningMaterial(context)
            val signerConfig = ApkSigner.SignerConfig.Builder(
                "LMProduce",
                signingMaterial.privateKey,
                listOf(signingMaterial.certificate)
            ).build()

            val safeFileBase = packageName.substringAfterLast('.').ifBlank { "app" }
            val signedApkFile = File(outputDir, "${safeFileBase}_v${request.versionCode}.apk")

            ApkSigner.Builder(listOf(signerConfig))
                .setInputApk(unsignedApk)
                .setOutputApk(signedApkFile)
                .setV1SigningEnabled(true)
                .setV2SigningEnabled(true)
                .setV3SigningEnabled(false)
                .setMinSdkVersion(24)
                .setCreatedBy("HTML A APP RD - LM Produce")
                .build()
                .sign()

            if (!signedApkFile.exists() || signedApkFile.length() == 0L) {
                throw IllegalStateException("El archivo APK firmado resultó vacío.")
            }

            // Paso 4: ¡Lista!
            onStepChanged(BuildStep.DONE)

            val now = System.currentTimeMillis()
            val initialVersion = ApkVersion(
                versionCode = request.versionCode,
                versionName = request.versionName,
                createdAtMillis = now,
                apkSizeBytes = signedApkFile.length(),
                apkFilePath = signedApkFile.absolutePath,
                packageName = packageName
            )

            ConvertedApp(
                id = id,
                name = trimmedName,
                packageName = packageName,
                createdAtMillis = now,
                apkSizeBytes = signedApkFile.length(),
                apkFilePath = signedApkFile.absolutePath,
                iconFilePath = iconFile.absolutePath,
                fullscreen = request.fullscreen,
                offlineOnly = request.offlineOnly,
                projectId = request.projectId,
                versions = listOf(initialVersion)
            )
        } catch (t: Throwable) {
            outputDir.deleteRecursively()
            throw t
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
