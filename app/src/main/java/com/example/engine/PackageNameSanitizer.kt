package com.example.engine

import java.text.Normalizer
import java.util.Locale

/**
 * Utilidades para derivar un applicationId único y válido a partir del nombre de la app,
 * además de extraer metadatos básicos del código HTML.
 */
object PackageNameSanitizer {

    private val RESERVED_SEGMENTS = setOf(
        "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char",
        "class", "const", "continue", "default", "do", "double", "else", "enum",
        "extends", "final", "finally", "float", "for", "goto", "if", "implements",
        "import", "instanceof", "int", "interface", "long", "native", "new", "package",
        "private", "protected", "public", "return", "short", "static", "strictfp",
        "super", "switch", "synchronized", "this", "throw", "throws", "transient",
        "try", "void", "volatile", "while", "true", "false", "null"
    )

    /**
     * Genera un applicationId único con formato com.htmlapp.<slug> en minúsculas,
     * sin espacios, tildes ni caracteres especiales.
     */
    fun toPackageName(appName: String): String {
        val normalized = Normalizer.normalize(appName.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.ROOT)
        var slug = normalized.replace(Regex("[^a-z0-9]"), "")
        if (slug.isEmpty()) {
            slug = "miapp"
        }
        if (slug.first().isDigit()) {
            slug = "app$slug"
        }
        if (slug in RESERVED_SEGMENTS) {
            slug = "${slug}app"
        }
        if (slug.length > 32) {
            slug = slug.substring(0, 32)
        }
        return "com.htmlapp.$slug"
    }

    /**
     * Extrae el texto de la etiqueta <title> del HTML si está disponible.
     */
    fun extractTitleFromHtml(html: String): String? {
        val match = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)
        val raw = match?.groupValues?.getOrNull(1)?.trim()?.replace(Regex("\\s+"), " ")
        return raw?.takeIf { it.isNotBlank() }?.take(30)
    }

    /**
     * Detecta si el HTML referencia recursos remotos (http:// o https://)
     * para sugerir correctamente el modo sin conexión.
     */
    fun hasExternalResources(html: String): Boolean {
        return Regex("(src|href|action)\\s*=\\s*[\"']https?://", RegexOption.IGNORE_CASE)
            .containsMatchIn(html) ||
            Regex("url\\(\\s*[\"']?https?://", RegexOption.IGNORE_CASE)
                .containsMatchIn(html)
    }

    /**
     * Valida en vivo un applicationId personalizado (ej. com.minegocio.app).
     * Debe estar en minúsculas, separado por puntos, con al menos 2 segmentos válidos
     * y sin espacios ni caracteres especiales.
     */
    fun validateCustomPackageName(raw: String): String? {
        val pkg = raw.trim()
        if (pkg.isEmpty()) return null // Vacío significa automático
        if (pkg.contains(' ')) {
            return "El paquete no puede contener espacios."
        }
        if (pkg.any { it.isUpperCase() }) {
            return "Usa solo letras minúsculas."
        }
        val segments = pkg.split('.')
        if (segments.size < 2) {
            return "Incluye al menos dos partes separadas por punto (ej.: com.minegocio.app)."
        }
        val segmentRegex = Regex("^[a-z][a-z0-9_]*$")
        for (seg in segments) {
            if (seg.isEmpty() || !segmentRegex.matches(seg)) {
                return "Cada segmento debe iniciar con letra minúscula y solo usar a-z, 0-9 o _."
            }
            if (seg in RESERVED_SEGMENTS) {
                return "«$seg» es una palabra reservada; usa otro nombre."
            }
        }
        if (pkg.length > 80) {
            return "El identificador es demasiado largo (máximo 80 caracteres)."
        }
        return null
    }
}
