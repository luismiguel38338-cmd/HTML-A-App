package com.example.model

/**
 * Representa una versión compilada y firmada de una aplicación dentro de «Mis conversiones».
 */
data class ApkVersion(
    val versionCode: Int,
    val versionName: String,
    val createdAtMillis: Long,
    val apkSizeBytes: Long,
    val apkFilePath: String,
    val packageName: String
)

/**
 * Representa una aplicación Android ya convertida y firmada guardada en «Mis conversiones»,
 * con soporte para historial de versiones y reconversión.
 */
data class ConvertedApp(
    val id: String,
    val name: String,
    val packageName: String,
    val createdAtMillis: Long,
    val apkSizeBytes: Long,
    val apkFilePath: String,
    val iconFilePath: String?,
    val fullscreen: Boolean,
    val offlineOnly: Boolean,
    val projectId: String? = null,
    val versions: List<ApkVersion> = emptyList()
) {
    /** Devuelve todas las versiones ordenadas de la más reciente a la más antigua. */
    val effectiveVersions: List<ApkVersion>
        get() = if (versions.isNotEmpty()) {
            versions.sortedByDescending { it.versionCode }
        } else {
            listOf(
                ApkVersion(
                    versionCode = 1,
                    versionName = "1.0",
                    createdAtMillis = createdAtMillis,
                    apkSizeBytes = apkSizeBytes,
                    apkFilePath = apkFilePath,
                    packageName = packageName
                )
            )
        }
}

/**
 * Proyecto guardado en «Mis Proyectos» o en la «Papelera».
 */
data class SavedProject(
    val id: String,
    val name: String,
    val workspacePath: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val sizeBytes: Long = 0L,
    val deletedAtMillis: Long? = null,
    val iconPresetId: String? = null
)

/**
 * Estadísticas reales de uso almacenadas en el teléfono.
 */
data class AppUsageStats(
    val totalConversions: Int,
    val totalSavedProjects: Int,
    val totalTrashedProjects: Int,
    val totalBytesUsed: Long
)

/**
 * Pasos reales del motor de conversión en el dispositivo.
 */
enum class BuildStep(val title: String, val description: String, val progress: Float) {
    PREPARING(
        title = "Preparando archivos",
        description = "Empaquetando HTML, recursos locales e iconos...",
        progress = 0.25f
    ),
    COMPILING(
        title = "Compilando",
        description = "Generando manifiesto binario, recursos y DEX...",
        progress = 0.58f
    ),
    SIGNING(
        title = "Firmando",
        description = "Aplicando firma criptográfica v1 y v2...",
        progress = 0.85f
    ),
    DONE(
        title = "¡Lista!",
        description = "APK compilado, alineado y firmado correctamente.",
        progress = 1.0f
    )
}

/**
 * Estado del proceso de compilación del APK.
 */
sealed interface BuildProgressState {
    data object Idle : BuildProgressState
    data class Building(val step: BuildStep) : BuildProgressState
    data class Success(val app: ConvertedApp) : BuildProgressState
    data class Error(val message: String) : BuildProgressState
}

/**
 * Proyecto HTML activo en el editor y configuración.
 */
data class ActiveProject(
    val workspaceId: String,
    val workspacePath: String,
    val htmlContent: String,
    val isZipProject: Boolean,
    val localFileCount: Int,
    val hasExternalLinks: Boolean,
    val suggestedName: String
)

/**
 * Tamaños de letra del editor HTML.
 */
enum class EditorFontSize(val label: String, val fontSizeSp: Float, val lineHeightSp: Float) {
    SMALL("Pequeña", 11.5f, 18f),
    NORMAL("Normal", 13.5f, 21f),
    LARGE("Grande", 16.5f, 25f)
}

/**
 * Temas visuales del editor HTML.
 */
enum class EditorThemeMode(val label: String, val bgHex: Long, val gutterHex: Long) {
    CHARCOAL("Carbón", 0xFF111319, 0xFF151820),
    MIDNIGHT_BLUE("Azul noche", 0xFF0B1324, 0xFF101B33)
}

/**
 * Pestañas fijas de la barra de navegación inferior (pantalla 14).
 */
enum class HomeTab(val label: String) {
    INICIO("Inicio"),
    PROYECTOS("Proyectos"),
    PLANTILLAS("Plantillas"),
    AJUSTES("Ajustes")
}

/**
 * Ajustes persistentes de velocidad, general, editor y app generada.
 */
data class AppSettings(
    val fastCompile: Boolean = true,
    val smoothAnimations: Boolean = true,
    val autosaveEnabled: Boolean = true,
    val editorFontSize: EditorFontSize = EditorFontSize.NORMAL,
    val editorTheme: EditorThemeMode = EditorThemeMode.CHARCOAL,
    val showLineNumbers: Boolean = true,
    val defaultOrientation: String = "Libre",
    val statusBarColorHex: String = "#12141A",
    val splashWithLogo: Boolean = false
)

/**
 * Modos de tamaño para la Vista Previa en 3 tamaños (pantalla 11).
 */
enum class PreviewDeviceMode(val label: String, val widthDp: Int, val heightDp: Int?) {
    PHONE("Teléfono", 360, null),
    TABLET("Tableta", 800, null),
    LANDSCAPE("Horizontal", 800, 360)
}

/**
 * Símbolos vectoriales disponibles en la galería «Elige un icono» (pantalla 12).
 */
enum class IconSymbolType {
    CART,
    MUSIC,
    HEART,
    STAR,
    CAMERA,
    FOOD,
    CAR,
    HOME,
    CHAT,
    BOOK,
    GAMES,
    CODE
}

/**
 * Icono predefinido incluido en la galería (fondo de color + símbolo).
 */
data class BuiltInIconPreset(
    val id: String,
    val label: String,
    val bgColorArgb: Int,
    val symbolType: IconSymbolType,
    val symbolColorArgb: Int = 0xFFFFFFFF.toInt()
)

/**
 * Pieza lista de código HTML/CSS/JS para insertar en el Editor (pantallas 9 y 15).
 */
data class CodeSnippet(
    val id: String,
    val title: String,
    val description: String,
    val accentColorHex: Long,
    val requiresPhoneInput: Boolean = false,
    val previewAssetPath: String = "",
    val htmlCode: String
)

/**
 * Plantilla HTML lista para empezar sin escribir código (pantallas 6 y 15).
 */
data class ReadyTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColorHex: Long,
    val previewAssetPath: String = "",
    val htmlCode: String
)

/**
 * Borrador sin cerrar detectado tras un cierre inesperado para ofrecer recuperación.
 */
data class RecoveryDraft(
    val workspaceId: String,
    val workspacePath: String,
    val htmlContent: String,
    val timestampMillis: Long
)

/**
 * Elemento de archivo o carpeta dentro de un proyecto (pantalla 5).
 */
data class ProjectFileEntry(
    val name: String,
    val relativePath: String,
    val absolutePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long
)
