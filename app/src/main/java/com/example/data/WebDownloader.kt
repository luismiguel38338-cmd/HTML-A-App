package com.example.data

import com.example.engine.PackageNameSanitizer
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Descarga una página web pública junto con sus hojas de estilo CSS e imágenes referenciadas
 * dentro de una carpeta de trabajo local para poder editarla y convertirla en app offline.
 */
object WebDownloader {

    data class DownloadResult(
        val htmlContent: String,
        val downloadedFilesCount: Int,
        val suggestedTitle: String
    )

    suspend fun downloadSiteToWorkspace(
        rawUrl: String,
        workspaceDir: File
    ): DownloadResult = withContext(Dispatchers.IO) {
        val normalizedUrl = rawUrl.trim().let { url ->
            when {
                url.startsWith("http://", ignoreCase = true) ||
                    url.startsWith("https://", ignoreCase = true) -> url
                url.isNotBlank() -> "https://$url"
                else -> throw IllegalArgumentException("Escribe la dirección de una página web.")
            }
        }

        val baseUri = try {
            URI(normalizedUrl)
        } catch (_: Exception) {
            throw IllegalArgumentException("La dirección web no tiene un formato válido.")
        }

        workspaceDir.mkdirs()
        var html = fetchText(normalizedUrl)
            ?: throw IllegalStateException("No se pudo descargar la página desde $normalizedUrl.")

        var fileCount = 1
        val assetsDir = File(workspaceDir, "recursos").apply { mkdirs() }
        var assetIndex = 0

        // Descargar imágenes <img src="..."> y hojas CSS <link href="...">
        val attrRegex = Regex("""(src|href)\s*=\s*["']([^"'#]+)["']""", RegexOption.IGNORE_CASE)
        val replacements = mutableListOf<Pair<String, String>>()

        attrRegex.findAll(html).forEach { match ->
            val attrName = match.groupValues[1].lowercase()
            val ref = match.groupValues[2].trim()
            if (ref.startsWith("data:", ignoreCase = true) ||
                ref.startsWith("mailto:", ignoreCase = true) ||
                ref.startsWith("tel:", ignoreCase = true) ||
                ref.startsWith("javascript:", ignoreCase = true)
            ) {
                return@forEach
            }

            val lowerRef = ref.lowercase()
            val shouldDownload = attrName == "src" ||
                lowerRef.contains(".css") ||
                lowerRef.endsWith(".png") ||
                lowerRef.endsWith(".jpg") ||
                lowerRef.endsWith(".jpeg") ||
                lowerRef.endsWith(".webp") ||
                lowerRef.endsWith(".svg") ||
                lowerRef.endsWith(".gif")

            if (!shouldDownload || assetIndex >= 25) return@forEach

            val resolvedUrl = try {
                baseUri.resolve(ref).toString()
            } catch (_: Exception) {
                return@forEach
            }

            val bytes = fetchBytes(resolvedUrl, maxBytes = 2 * 1024 * 1024) ?: return@forEach
            val ext = inferExtension(lowerRef, attrName)
            val localFileName = "recurso_${++assetIndex}$ext"
            File(assetsDir, localFileName).writeBytes(bytes)
            fileCount++
            replacements.add(ref to "recursos/$localFileName")
        }

        for ((original, localPath) in replacements.distinctBy { it.first }) {
            html = html.replace(original, localPath)
        }

        File(workspaceDir, "index.html").writeText(html, StandardCharsets.UTF_8)
        val title = PackageNameSanitizer.extractTitleFromHtml(html)
            ?: baseUri.host?.removePrefix("www.")?.substringBefore('.')?.replaceFirstChar { it.uppercase() }
            ?: "Web Offline"

        DownloadResult(
            htmlContent = html,
            downloadedFilesCount = fileCount,
            suggestedTitle = title.take(30)
        )
    }

    private fun fetchText(urlStr: String): String? {
        val bytes = fetchBytes(urlStr, maxBytes = 2 * 1024 * 1024) ?: return null
        return bytes.toString(StandardCharsets.UTF_8)
    }

    private fun fetchBytes(urlStr: String, maxBytes: Int): ByteArray? {
        return try {
            val conn = (URI(urlStr).toURL().openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000
                readTimeout = 9000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android; HTML-A-App-RD)")
            }
            conn.connect()
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val bytes = conn.inputStream.use { input ->
                val chunk = input.readBytes()
                if (chunk.size > maxBytes) chunk.copyOf(maxBytes) else chunk
            }
            conn.disconnect()
            bytes
        } catch (_: Exception) {
            null
        }
    }

    private fun inferExtension(lowerRef: String, attrName: String): String {
        val clean = lowerRef.substringBefore('?').substringBefore('#')
        return when {
            clean.endsWith(".css") -> ".css"
            clean.endsWith(".js") -> ".js"
            clean.endsWith(".png") -> ".png"
            clean.endsWith(".jpg") || clean.endsWith(".jpeg") -> ".jpg"
            clean.endsWith(".webp") -> ".webp"
            clean.endsWith(".svg") -> ".svg"
            clean.endsWith(".gif") -> ".gif"
            attrName == "href" -> ".css"
            else -> ".bin"
        }
    }
}
