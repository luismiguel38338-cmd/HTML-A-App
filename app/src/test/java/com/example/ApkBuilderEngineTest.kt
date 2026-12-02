package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.android.apksig.ApkVerifier
import com.example.data.BuiltInCatalogs
import com.example.engine.ApkBuilderEngine
import com.example.engine.PackageNameSanitizer
import com.example.model.BuildStep
import java.io.File
import java.util.zip.ZipFile
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ApkBuilderEngineTest {

    @Test
    fun `package sanitizer handles spanish accents spaces and custom validation`() {
        assertEquals("com.htmlapp.miprimeraapp", PackageNameSanitizer.toPackageName("Mi Primera App"))
        assertEquals("com.htmlapp.mipagina1nono", PackageNameSanitizer.toPackageName("Mi Página #1 Ñoño!"))
        assertEquals("com.htmlapp.app123tienda", PackageNameSanitizer.toPackageName("123 Tienda"))
        assertEquals("com.htmlapp.miapp", PackageNameSanitizer.toPackageName("   "))

        assertNull(PackageNameSanitizer.validateCustomPackageName(""))
        assertNull(PackageNameSanitizer.validateCustomPackageName("com.minegocio.app"))
        assertNotNull(PackageNameSanitizer.validateCustomPackageName("Com.MiNegocio.App"))
        assertNotNull(PackageNameSanitizer.validateCustomPackageName("com.mi negocio.app"))
        assertNotNull(PackageNameSanitizer.validateCustomPackageName("solounapalabra"))
        assertNotNull(PackageNameSanitizer.validateCustomPackageName("com.123.app"))
    }

    @Test
    fun `buildSignedApk generates valid verified v1 and v2 signed APK with custom package preset icon and version`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val workspace = File(context.filesDir, "test_workspace").apply {
            deleteRecursively()
            mkdirs()
        }
        File(workspace, "style.css").writeText("body { color: #ff5a1f; }")
        val html = "<html><head><title>Mi Prueba</title></head><body><h1>Hola</h1></body></html>"

        val steps = mutableListOf<BuildStep>()
        val engine = ApkBuilderEngine(context)
        val preset = BuiltInCatalogs.ICON_PRESETS.first()

        val built = engine.buildSignedApk(
            request = ApkBuilderEngine.BuildRequest(
                appName = "Mi Prueba RD",
                workspaceDir = workspace,
                htmlContent = html,
                customIconBitmap = null,
                fullscreen = true,
                offlineOnly = true,
                presetIcon = preset,
                customPackageName = "com.minegocio.pruebard",
                versionCode = 3,
                versionName = "3.0"
            ),
            onStepChanged = { steps.add(it) }
        )

        assertEquals(
            listOf(BuildStep.PREPARING, BuildStep.COMPILING, BuildStep.SIGNING, BuildStep.DONE),
            steps
        )
        assertEquals("com.minegocio.pruebard", built.packageName)
        assertEquals(3, built.effectiveVersions.first().versionCode)
        assertEquals("3.0", built.effectiveVersions.first().versionName)

        val apkFile = File(built.apkFilePath)
        assertTrue("El APK firmado debe existir", apkFile.exists())
        assertTrue("El APK debe tener tamaño positivo", apkFile.length() > 1024L)

        // Verificar estructura interna del APK
        ZipFile(apkFile).use { zip ->
            assertTrue(zip.getEntry("AndroidManifest.xml") != null)
            assertTrue(zip.getEntry("resources.arsc") != null)
            assertTrue(zip.getEntry("classes.dex") != null)
            assertTrue(zip.getEntry("assets/www/index.html") != null)
            assertTrue(zip.getEntry("assets/www/style.css") != null)
            assertTrue(zip.getEntry("assets/htmlaapp_config.properties") != null)
            assertTrue(zip.getEntry("res/mipmap-anydpi-v26/ic_launcher.xml") != null)
            assertTrue(zip.getEntry("res/mipmap-xxxhdpi/ic_launcher.png") != null)
        }

        // Verificar firma criptográfica real v1 + v2 con ApkVerifier oficial
        val verification = ApkVerifier.Builder(apkFile)
            .setMinCheckedPlatformVersion(21)
            .build()
            .verify()
        assertTrue("Errores de verificación: ${verification.errors}", verification.isVerified)
        assertTrue("Debe tener firma v2", verification.isVerifiedUsingV2Scheme)
        assertTrue("Debe tener firma v1", verification.isVerifiedUsingV1Scheme)

        // Si aapt2 está disponible en el entorno, validar package, versionCode y label binarios
        val sdkRoot = System.getenv("ANDROID_SDK_ROOT") ?: System.getenv("ANDROID_HOME")
        val aapt2 = sdkRoot?.let { File(it, "build-tools") }
            ?.listFiles()
            ?.sortedByDescending { it.name }
            ?.map { File(it, "aapt2") }
            ?.firstOrNull { it.exists() && it.canExecute() }
        if (aapt2 != null) {
            val proc = ProcessBuilder(aapt2.absolutePath, "dump", "badging", apkFile.absolutePath)
                .redirectErrorStream(true)
                .start()
            val out = proc.inputStream.bufferedReader().readText()
            val code = proc.waitFor()
            assertEquals("aapt2 falló: $out", 0, code)
            assertTrue("Falta package en badging: $out", out.contains("name='com.minegocio.pruebard'"))
            assertTrue("Falta versionCode='3' en badging: $out", out.contains("versionCode='3'"))
            assertTrue("Falta label en badging: $out", out.contains("application-label:'Mi Prueba RD'"))
            assertTrue("Falta launchable-activity: $out", out.contains("launchable-activity: name='com.lmproduce.shell.WebAppActivity'"))
        }
    }

    @Test
    fun `built-in catalogs contain 12 icons 6 snippets and 6 templates`() {
        assertEquals(12, BuiltInCatalogs.ICON_PRESETS.size)
        assertEquals(6, BuiltInCatalogs.CODE_SNIPPETS.size)
        assertEquals(6, BuiltInCatalogs.READY_TEMPLATES.size)
        assertTrue(BuiltInCatalogs.HOLA_APP_EXAMPLE_HTML.contains("Hola App"))
    }

    @Test
    fun `buildSignedApk fails cleanly without leaving partial files on empty html`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val convertedRoot = File(context.filesDir, "converted_apks").apply { deleteRecursively() }
        val workspace = File(context.filesDir, "empty_workspace").apply { mkdirs() }

        val engine = ApkBuilderEngine(context)
        var failed = false
        try {
            engine.buildSignedApk(
                request = ApkBuilderEngine.BuildRequest(
                    appName = "App Vacía",
                    workspaceDir = workspace,
                    htmlContent = "   ",
                    customIconBitmap = null,
                    fullscreen = false,
                    offlineOnly = true
                ),
                onStepChanged = {}
            )
        } catch (_: IllegalArgumentException) {
            failed = true
        }

        assertTrue(failed)
        assertFalse(convertedRoot.exists() && convertedRoot.listFiles()?.isNotEmpty() == true)
    }

    @Test
    fun `buildSignedApk fastCompile produces verified APK and non-fast uses higher compression`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val workspace = File(context.filesDir, "test_fast_mode").apply {
            deleteRecursively()
            mkdirs()
        }
        val repeatedBlock = "<div class=\"card\"><h2>Producto</h2><p>Descripción repetitiva para compresión.</p></div>\n".repeat(120)
        val html = "<html><head><title>Rápida</title></head><body>$repeatedBlock</body></html>"
        val engine = ApkBuilderEngine(context)

        val fastBuilt = engine.buildSignedApk(
            request = ApkBuilderEngine.BuildRequest(
                appName = "App Rápida",
                workspaceDir = workspace,
                htmlContent = html,
                customIconBitmap = null,
                fullscreen = false,
                offlineOnly = true,
                fastCompile = true
            ),
            onStepChanged = {}
        )
        val normalBuilt = engine.buildSignedApk(
            request = ApkBuilderEngine.BuildRequest(
                appName = "App Normal",
                workspaceDir = workspace,
                htmlContent = html,
                customIconBitmap = null,
                fullscreen = false,
                offlineOnly = true,
                fastCompile = false
            ),
            onStepChanged = {}
        )

        val fastVerification = ApkVerifier.Builder(File(fastBuilt.apkFilePath))
            .setMinCheckedPlatformVersion(21)
            .build()
            .verify()
        assertTrue(fastVerification.isVerified)
        assertTrue("Modo normal debe comprimir al menos igual o más que rápido", normalBuilt.apkSizeBytes <= fastBuilt.apkSizeBytes)
    }

    @Test
    fun `syntax highlighter handles large HTML document quickly without crashing`() {
        val largeHtml = buildString {
            append("<!DOCTYPE html><html><body>\n")
            repeat(1200) { idx ->
                append("<!-- item $idx --><div class=\"card\" id=\"n$idx\">Elemento $idx</div>\n")
            }
            append("</body></html>")
        }
        assertTrue(largeHtml.length > 30_000)
        val transformer = com.example.ui.screens.HtmlSyntaxVisualTransformation()
        val input = androidx.compose.ui.text.AnnotatedString(largeHtml)
        val startMs = System.currentTimeMillis()
        val firstPass = transformer.filter(input)
        val cachedPass = transformer.filter(input)
        val elapsedMs = System.currentTimeMillis() - startMs

        assertEquals(largeHtml.length, firstPass.text.text.length)
        assertTrue(firstPass.text === cachedPass.text)
        assertTrue("Resaltado tardó demasiado: ${elapsedMs}ms", elapsedMs < 2000L)
    }
}
