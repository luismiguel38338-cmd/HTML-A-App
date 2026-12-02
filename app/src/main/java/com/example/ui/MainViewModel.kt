package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BuiltInCatalogs
import com.example.data.ConversionsRepository
import com.example.data.WebDownloader
import com.example.engine.ApkBuilderEngine
import com.example.engine.BackupManager
import com.example.engine.PackageNameSanitizer
import com.example.engine.SigningKeyManager
import com.example.model.ActiveProject
import com.example.model.ApkVersion
import com.example.model.AppSettings
import com.example.model.AppUsageStats
import com.example.model.BuildProgressState
import com.example.model.BuildStep
import com.example.model.BuiltInIconPreset
import com.example.model.CodeSnippet
import com.example.model.ConvertedApp
import com.example.model.EditorFontSize
import com.example.model.EditorThemeMode
import com.example.model.HomeTab
import com.example.model.PreviewDeviceMode
import com.example.model.ProjectFileEntry
import com.example.model.ReadyTemplate
import com.example.model.RecoveryDraft
import com.example.model.SavedProject
import com.example.ui.components.AssetImageCache
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel principal de HTML A APP RD.
 * Coordina las 16 pantallas, 4 pestañas principales, bienvenida no bloqueante con calentamiento en IO,
 * cancelación/segundo plano en compilación y descargas, editor rápido y ajustes de velocidad.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ConversionsRepository(application)
    private val builderEngine = ApkBuilderEngine(application)

    val conversions: StateFlow<List<ConvertedApp>> = repository.convertedApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProjects: StateFlow<List<SavedProject>> = repository.allProjects
        .map { list -> list.filter { it.deletedAtMillis == null } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedProjects: StateFlow<List<SavedProject>> = repository.allProjects
        .map { list -> list.filter { it.deletedAtMillis != null } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appSettings: StateFlow<AppSettings> = repository.appSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _usageStats = MutableStateFlow(AppUsageStats(0, 0, 0, 0L))
    val usageStats: StateFlow<AppUsageStats> = _usageStats.asStateFlow()

    private val _pendingRecoveryDraft = MutableStateFlow<RecoveryDraft?>(null)
    val pendingRecoveryDraft: StateFlow<RecoveryDraft?> = _pendingRecoveryDraft.asStateFlow()

    private val _activeProject = MutableStateFlow<ActiveProject?>(null)
    val activeProject: StateFlow<ActiveProject?> = _activeProject.asStateFlow()

    private val _editorValue = MutableStateFlow(TextFieldValue(DEFAULT_HTML_TEMPLATE))
    val editorValue: StateFlow<TextFieldValue> = _editorValue.asStateFlow()

    private val _autosaveLabel = MutableStateFlow<String?>(null)
    val autosaveLabel: StateFlow<String?> = _autosaveLabel.asStateFlow()

    private val _previewDeviceMode = MutableStateFlow(PreviewDeviceMode.PHONE)
    val previewDeviceMode: StateFlow<PreviewDeviceMode> = _previewDeviceMode.asStateFlow()

    private val _projectFiles = MutableStateFlow<List<ProjectFileEntry>>(emptyList())
    val projectFiles: StateFlow<List<ProjectFileEntry>> = _projectFiles.asStateFlow()

    private val _appNameInput = MutableStateFlow("")
    val appNameInput: StateFlow<String> = _appNameInput.asStateFlow()

    private val _customPackageInput = MutableStateFlow("")
    val customPackageInput: StateFlow<String> = _customPackageInput.asStateFlow()

    private val _customPackageError = MutableStateFlow<String?>(null)
    val customPackageError: StateFlow<String?> = _customPackageError.asStateFlow()

    private val _customIconBitmap = MutableStateFlow<Bitmap?>(null)
    val customIconBitmap: StateFlow<Bitmap?> = _customIconBitmap.asStateFlow()

    private val _selectedIconPreset = MutableStateFlow<BuiltInIconPreset?>(null)
    val selectedIconPreset: StateFlow<BuiltInIconPreset?> = _selectedIconPreset.asStateFlow()

    private val _pendingCropBitmap = MutableStateFlow<Bitmap?>(null)
    val pendingCropBitmap: StateFlow<Bitmap?> = _pendingCropBitmap.asStateFlow()

    private val _fullscreen = MutableStateFlow(false)
    val fullscreen: StateFlow<Boolean> = _fullscreen.asStateFlow()

    private val _offlineOnly = MutableStateFlow(true)
    val offlineOnly: StateFlow<Boolean> = _offlineOnly.asStateFlow()

    private val _isWebDownloading = MutableStateFlow(false)
    val isWebDownloading: StateFlow<Boolean> = _isWebDownloading.asStateFlow()

    private val _currentTab = MutableStateFlow(HomeTab.INICIO)
    val currentTab: StateFlow<HomeTab> = _currentTab.asStateFlow()

    private val _isBuildMinimized = MutableStateFlow(false)
    val isBuildMinimized: StateFlow<Boolean> = _isBuildMinimized.asStateFlow()

    private val _backgroundTaskLabel = MutableStateFlow<String?>(null)
    val backgroundTaskLabel: StateFlow<String?> = _backgroundTaskLabel.asStateFlow()

    private val _buildState = MutableStateFlow<BuildProgressState>(BuildProgressState.Idle)
    val buildState: StateFlow<BuildProgressState> = _buildState.asStateFlow()

    private val _uiError = MutableStateFlow<String?>(null)
    val uiError: StateFlow<String?> = _uiError.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    private val _lastCreatedApp = MutableStateFlow<ConvertedApp?>(null)
    val lastCreatedApp: StateFlow<ConvertedApp?> = _lastCreatedApp.asStateFlow()

    private var autosaveJob: Job? = null
    private var buildJob: Job? = null
    private var webDownloadJob: Job? = null

    init {
        warmupInBackground()
    }

    private fun warmupInBackground() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.warmup()
                repository.purgeExpiredTrash()
                SigningKeyManager.getOrCreateSigningMaterial(getApplication())
                val previewPaths = BuiltInCatalogs.READY_TEMPLATES.map { it.previewAssetPath } +
                    BuiltInCatalogs.CODE_SNIPPETS.map { it.previewAssetPath }
                AssetImageCache.preloadBatch(getApplication(), previewPaths)
                _usageStats.value = repository.calculateUsageStats()
                val draft = repository.recoveryDraft.first()
                if (draft != null && draft.htmlContent.isNotBlank() && File(draft.workspacePath).exists()) {
                    _pendingRecoveryDraft.value = draft
                }
            }
        }
    }

    fun selectTab(tab: HomeTab) {
        _currentTab.value = tab
        if (tab == HomeTab.PROYECTOS) {
            refreshStats()
            refreshProjectFiles()
        }
    }

    fun refreshStats() {
        viewModelScope.launch(Dispatchers.IO) {
            _usageStats.value = repository.calculateUsageStats()
        }
    }

    fun startFromClipboardOrTemplate(clipboardText: String?, onReady: () -> Unit) {
        viewModelScope.launch {
            val cleaned = clipboardText?.trim().orEmpty()
            val html = if (cleaned.isNotEmpty()) cleaned else DEFAULT_HTML_TEMPLATE
            val project = repository.createWorkspaceFromHtml(html)
            applyLoadedProject(project)
            if (cleaned.isNotEmpty()) {
                _uiMessage.value = "Código HTML pegado desde el portapapeles."
            }
            refreshStats()
            onReady()
        }
    }

    fun startFromTemplate(template: ReadyTemplate, onReady: () -> Unit) {
        viewModelScope.launch {
            val project = repository.createWorkspaceFromHtml(template.htmlCode, template.title)
            applyLoadedProject(project)
            _uiMessage.value = "Plantilla «${template.title}» cargada."
            refreshStats()
            onReady()
        }
    }

    fun startFromHolaAppExample(onReady: () -> Unit) {
        viewModelScope.launch {
            val project = repository.createWorkspaceFromHtml(BuiltInCatalogs.HOLA_APP_EXAMPLE_HTML, "Hola App")
            applyLoadedProject(project)
            _uiMessage.value = "Proyecto de ejemplo «Hola App» abierto."
            refreshStats()
            onReady()
        }
    }

    fun startFromSnippet(snippet: CodeSnippet, whatsappPhone: String?, onReady: () -> Unit) {
        viewModelScope.launch {
            val cleanDigits = whatsappPhone.orEmpty().replace(Regex("[^0-9]"), "").ifBlank { "18095550100" }
            val piece = if (snippet.requiresPhoneInput) {
                snippet.htmlCode.replace("{{PHONE}}", cleanDigits)
            } else {
                snippet.htmlCode
            }
            val fullHtml = """
                <!DOCTYPE html>
                <html lang="es">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>${snippet.title}</title>
                  <style>body{margin:0;font-family:system-ui,sans-serif;background:#0e1015;color:#f8fafc;padding:20px;}</style>
                </head>
                <body>
                $piece
                </body>
                </html>
            """.trimIndent()
            val project = repository.createWorkspaceFromHtml(fullHtml, snippet.title)
            applyLoadedProject(project)
            _uiMessage.value = "Proyecto creado con «${snippet.title}»."
            refreshStats()
            onReady()
        }
    }

    fun downloadFromWeb(url: String, onReady: () -> Unit) {
        webDownloadJob?.cancel()
        webDownloadJob = viewModelScope.launch {
            _isWebDownloading.value = true
            _backgroundTaskLabel.value = "Descargando página web..."
            try {
                val id = UUID.randomUUID().toString()
                val dir = File(getApplication<Application>().filesDir, "workspaces/$id")
                val res = WebDownloader.downloadSiteToWorkspace(url, dir)
                repository.registerProjectWorkspace(id, res.suggestedTitle, dir)
                val project = ActiveProject(
                    workspaceId = id,
                    workspacePath = dir.absolutePath,
                    htmlContent = res.htmlContent,
                    isZipProject = res.downloadedFilesCount > 1,
                    localFileCount = res.downloadedFilesCount,
                    hasExternalLinks = PackageNameSanitizer.hasExternalResources(res.htmlContent),
                    suggestedName = res.suggestedTitle
                )
                applyLoadedProject(project)
                _uiMessage.value = "Página descargada (${res.downloadedFilesCount} archivos locales)."
                refreshStats()
                onReady()
            } catch (_: CancellationException) {
                _uiMessage.value = "Descarga web cancelada."
            } catch (t: Throwable) {
                _uiError.value = t.message ?: "No se pudo descargar la página web."
            } finally {
                _isWebDownloading.value = false
                _backgroundTaskLabel.value = null
            }
        }
    }

    fun cancelWebDownload() {
        webDownloadJob?.cancel()
        webDownloadJob = null
        _isWebDownloading.value = false
        _backgroundTaskLabel.value = null
    }

    fun importFileOrZip(uri: Uri, onReady: () -> Unit) {
        viewModelScope.launch {
            _backgroundTaskLabel.value = "Importando archivo o ZIP..."
            try {
                val project = repository.importFromUri(uri)
                applyLoadedProject(project)
                _uiMessage.value = if (project.isZipProject) {
                    "Proyecto importado (${project.localFileCount} archivos)."
                } else {
                    "Archivo HTML cargado correctamente."
                }
                refreshStats()
                onReady()
            } catch (t: Throwable) {
                _uiError.value = t.message ?: "No se pudo importar el archivo seleccionado."
            } finally {
                _backgroundTaskLabel.value = null
            }
        }
    }

    fun openSavedProject(project: SavedProject, onReady: () -> Unit) {
        viewModelScope.launch {
            try {
                val active = repository.openSavedProject(project)
                applyLoadedProject(active)
                onReady()
            } catch (t: Throwable) {
                _uiError.value = t.message ?: "No se pudo abrir el proyecto."
            }
        }
    }

    fun recoverLastDraft(onReady: () -> Unit) {
        val draft = _pendingRecoveryDraft.value ?: return
        viewModelScope.launch {
            repository.updateWorkspaceHtml(draft.workspacePath, draft.htmlContent, draft.workspaceId)
            val dir = File(draft.workspacePath)
            val count = dir.walkTopDown().count { it.isFile }.coerceAtLeast(1)
            val active = ActiveProject(
                workspaceId = draft.workspaceId,
                workspacePath = draft.workspacePath,
                htmlContent = draft.htmlContent,
                isZipProject = count > 1,
                localFileCount = count,
                hasExternalLinks = PackageNameSanitizer.hasExternalResources(draft.htmlContent),
                suggestedName = PackageNameSanitizer.extractTitleFromHtml(draft.htmlContent) ?: "Borrador recuperado"
            )
            applyLoadedProject(active)
            _pendingRecoveryDraft.value = null
            _uiMessage.value = "Borrador recuperado correctamente."
            onReady()
        }
    }

    fun dismissRecoveryDraft() {
        _pendingRecoveryDraft.value = null
        viewModelScope.launch {
            repository.clearRecoveryDraft()
        }
    }

    private fun applyLoadedProject(project: ActiveProject) {
        _activeProject.value = project
        _editorValue.value = TextFieldValue(project.htmlContent)
        _autosaveLabel.value = "Guardado ✓"
        _appNameInput.value = project.suggestedName
        _customPackageInput.value = ""
        _customPackageError.value = null
        _customIconBitmap.value = null
        _selectedIconPreset.value = null
        _fullscreen.value = false
        _offlineOnly.value = true
        _buildState.value = BuildProgressState.Idle
        refreshProjectFiles()
    }

    // --- Editor HTML y Autoguardado (función 9) ---

    fun updateEditorValue(newValue: TextFieldValue) {
        val previousText = _editorValue.value.text
        _editorValue.value = newValue
        if (newValue.text != previousText) {
            scheduleAutosave(newValue.text)
        }
    }

    fun replaceEditorHtmlText(newText: String) {
        val clamped = newText.length
        val updated = TextFieldValue(text = newText, selection = TextRange(clamped))
        _editorValue.value = updated
        scheduleAutosave(newText)
    }

    private fun scheduleAutosave(html: String) {
        val project = _activeProject.value ?: return
        if (!appSettings.value.autosaveEnabled) {
            _autosaveLabel.value = "Sin guardar"
            return
        }
        _autosaveLabel.value = "Guardando..."
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(2000L)
            repository.updateWorkspaceHtml(project.workspacePath, html, project.workspaceId)
            repository.saveRecoveryDraft(project.workspaceId, project.workspacePath, html)
            _autosaveLabel.value = "Guardado ✓"
            refreshStats()
        }
    }

    fun flushAutosaveAndMarkCleanExit() {
        autosaveJob?.cancel()
        val project = _activeProject.value
        val currentHtml = _editorValue.value.text
        viewModelScope.launch {
            if (project != null) {
                repository.updateWorkspaceHtml(project.workspacePath, currentHtml, project.workspaceId)
            }
            repository.clearRecoveryDraft()
            _autosaveLabel.value = "Guardado ✓"
            refreshStats()
        }
    }

    // --- Fragmentos de código (función 1, pantalla 9) ---

    fun insertSnippetAtCursor(snippet: CodeSnippet, whatsappPhone: String? = null) {
        val current = _editorValue.value
        val codeToInsert = if (snippet.requiresPhoneInput) {
            val cleanDigits = whatsappPhone.orEmpty().replace(Regex("[^0-9]"), "")
                .ifBlank { "18095550100" }
            snippet.htmlCode.replace("{{PHONE}}", cleanDigits)
        } else {
            snippet.htmlCode
        }

        val text = current.text
        val start = current.selection.start.coerceIn(0, text.length)
        val end = current.selection.end.coerceIn(start, text.length)
        val prefix = if (start > 0 && text[start - 1] != '\n') "\n" else ""
        val suffix = if (end < text.length && text[end] != '\n') "\n" else ""
        val inserted = "$prefix$codeToInsert$suffix"
        val updatedText = text.substring(0, start) + inserted + text.substring(end)
        val newCursor = start + inserted.length

        _editorValue.value = TextFieldValue(
            text = updatedText,
            selection = TextRange(newCursor)
        )
        scheduleAutosave(updatedText)
        _uiMessage.value = "Fragmento «${snippet.title}» insertado en el editor."
    }

    // --- Vista previa en 3 tamaños (función 6, pantalla 11) ---

    fun setPreviewDeviceMode(mode: PreviewDeviceMode) {
        _previewDeviceMode.value = mode
    }

    fun preparePreview(onReady: () -> Unit) {
        val current = _activeProject.value ?: return
        viewModelScope.launch {
            repository.updateWorkspaceHtml(current.workspacePath, _editorValue.value.text, current.workspaceId)
            onReady()
        }
    }

    fun proceedToConfig(onReady: () -> Unit) {
        val html = _editorValue.value.text
        if (html.isBlank()) {
            _uiError.value = "El código HTML está vacío. Escribe o pega tu código antes de convertir."
            return
        }
        val current = _activeProject.value ?: return
        viewModelScope.launch {
            repository.updateWorkspaceHtml(current.workspacePath, html, current.workspaceId)
            val hasExternal = PackageNameSanitizer.hasExternalResources(html)
            val extractedTitle = PackageNameSanitizer.extractTitleFromHtml(html)
            _activeProject.value = current.copy(
                htmlContent = html,
                hasExternalLinks = hasExternal
            )
            if (_appNameInput.value.isBlank() && !extractedTitle.isNullOrBlank()) {
                _appNameInput.value = extractedTitle
            }
            if (!hasExternal) {
                _offlineOnly.value = true
            }
            onReady()
        }
    }

    // --- Configuración de la app, paquete personalizado e iconos (funciones 7 y 8) ---

    fun updateAppName(name: String) {
        _appNameInput.value = name.take(40)
    }

    fun updateCustomPackageName(raw: String) {
        _customPackageInput.value = raw.take(80)
        _customPackageError.value = PackageNameSanitizer.validateCustomPackageName(raw)
    }

    fun updateFullscreen(enabled: Boolean) {
        _fullscreen.value = enabled
    }

    fun updateOfflineOnly(enabled: Boolean) {
        val project = _activeProject.value
        if (project != null && !project.hasExternalLinks) {
            _offlineOnly.value = true
        } else {
            _offlineOnly.value = enabled
        }
    }

    fun selectIconPreset(preset: BuiltInIconPreset) {
        _selectedIconPreset.value = preset
        _customIconBitmap.value = null
    }

    fun loadImageForCrop(uri: Uri) {
        viewModelScope.launch {
            try {
                val bmp = withContext(Dispatchers.IO) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val source = ImageDecoder.createSource(getApplication<Application>().contentResolver, uri)
                        ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            decoder.isMutableRequired = true
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        MediaStore.Images.Media.getBitmap(getApplication<Application>().contentResolver, uri)
                    }
                }
                _pendingCropBitmap.value = bmp
            } catch (_: Throwable) {
                _uiError.value = "No se pudo cargar la imagen seleccionada."
            }
        }
    }

    fun confirmCroppedIcon(croppedSquareBitmap: Bitmap) {
        _customIconBitmap.value = croppedSquareBitmap
        _selectedIconPreset.value = null
        _pendingCropBitmap.value = null
    }

    fun cancelCrop() {
        _pendingCropBitmap.value = null
    }

    fun resetToDefaultIcon() {
        _customIconBitmap.value = null
        _selectedIconPreset.value = null
    }

    fun minimizeBuildDialog() {
        _isBuildMinimized.value = true
    }

    fun expandBuildDialog() {
        _isBuildMinimized.value = false
    }

    fun cancelBuild() {
        buildJob?.cancel()
        buildJob = null
        _isBuildMinimized.value = false
        _buildState.value = BuildProgressState.Idle
        _uiMessage.value = "Compilación cancelada."
    }

    fun buildApplication(onSuccess: () -> Unit) {
        val name = _appNameInput.value.trim()
        if (name.isEmpty()) {
            _uiError.value = "Escribe un nombre para tu aplicación antes de crearla."
            return
        }
        val customPkg = _customPackageInput.value.trim()
        val pkgError = PackageNameSanitizer.validateCustomPackageName(customPkg)
        if (pkgError != null) {
            _customPackageError.value = pkgError
            _uiError.value = pkgError
            return
        }
        val html = _editorValue.value.text
        if (html.isBlank()) {
            _uiError.value = "El código HTML está vacío."
            return
        }
        val project = _activeProject.value ?: return

        buildJob?.cancel()
        _isBuildMinimized.value = false
        buildJob = viewModelScope.launch {
            try {
                _buildState.value = BuildProgressState.Building(BuildStep.PREPARING)
                val settings = appSettings.value
                val builtApp = builderEngine.buildSignedApk(
                    request = ApkBuilderEngine.BuildRequest(
                        appName = name,
                        workspaceDir = File(project.workspacePath),
                        htmlContent = html,
                        customIconBitmap = _customIconBitmap.value,
                        fullscreen = _fullscreen.value,
                        offlineOnly = _offlineOnly.value,
                        presetIcon = _selectedIconPreset.value,
                        customPackageName = customPkg.ifBlank { null },
                        versionCode = 1,
                        versionName = "1.0",
                        projectId = project.workspaceId,
                        statusBarColorHex = settings.statusBarColorHex,
                        fastCompile = settings.fastCompile
                    ),
                    onStepChanged = { step ->
                        _buildState.value = BuildProgressState.Building(step)
                        if (step == BuildStep.DONE && settings.smoothAnimations) delay(180)
                    }
                )
                repository.saveConversion(builtApp)
                repository.updateWorkspaceHtml(project.workspacePath, html, project.workspaceId, updatedName = name)
                repository.clearRecoveryDraft()
                _lastCreatedApp.value = builtApp
                _isBuildMinimized.value = false
                _buildState.value = BuildProgressState.Success(builtApp)
                refreshStats()
                onSuccess()
            } catch (_: CancellationException) {
                _isBuildMinimized.value = false
                _buildState.value = BuildProgressState.Idle
            } catch (t: Throwable) {
                _isBuildMinimized.value = false
                val msg = t.message ?: "Error al compilar y firmar el APK."
                _buildState.value = BuildProgressState.Error(msg)
                _uiError.value = msg
            }
        }
    }

    // --- Historial de versiones y Reconvertir (función 5) ---

    fun reconvertApp(app: ConvertedApp, onSuccess: (ConvertedApp) -> Unit) {
        buildJob?.cancel()
        _isBuildMinimized.value = false
        buildJob = viewModelScope.launch {
            try {
                val linkedProject = app.projectId?.let { repository.findProjectById(it) }
                val workspaceDir = if (linkedProject != null) {
                    File(linkedProject.workspacePath)
                } else {
                    File(getApplication<Application>().filesDir, "workspaces/reconvert_${app.id}").apply {
                        mkdirs()
                        if (!File(this, "index.html").exists()) {
                            File(this, "index.html").writeText(DEFAULT_HTML_TEMPLATE)
                        }
                    }
                }
                val indexFile = File(workspaceDir, "index.html")
                val html = if (indexFile.exists()) indexFile.readText() else DEFAULT_HTML_TEMPLATE
                val nextVersionCode = (app.effectiveVersions.maxOfOrNull { it.versionCode } ?: 1) + 1
                val nextVersionName = "$nextVersionCode.0"
                val settings = appSettings.value

                _buildState.value = BuildProgressState.Building(BuildStep.PREPARING)
                val rebuilt = builderEngine.buildSignedApk(
                    request = ApkBuilderEngine.BuildRequest(
                        appName = app.name,
                        workspaceDir = workspaceDir,
                        htmlContent = html,
                        customIconBitmap = null,
                        fullscreen = app.fullscreen,
                        offlineOnly = app.offlineOnly,
                        customPackageName = app.packageName,
                        versionCode = nextVersionCode,
                        versionName = nextVersionName,
                        projectId = app.projectId,
                        statusBarColorHex = settings.statusBarColorHex,
                        fastCompile = settings.fastCompile
                    ),
                    onStepChanged = { step ->
                        _buildState.value = BuildProgressState.Building(step)
                        if (step == BuildStep.DONE && settings.smoothAnimations) delay(150)
                    }
                )
                val newVer = rebuilt.effectiveVersions.first()
                repository.appendVersionToConversion(app.id, newVer)
                _isBuildMinimized.value = false
                _buildState.value = BuildProgressState.Idle
                _uiMessage.value = "Versión v$nextVersionCode generada para «${app.name}»."
                refreshStats()
                onSuccess(rebuilt)
            } catch (_: CancellationException) {
                _isBuildMinimized.value = false
                _buildState.value = BuildProgressState.Idle
            } catch (t: Throwable) {
                _isBuildMinimized.value = false
                val msg = t.message ?: "No se pudo reconvertir la aplicación."
                _buildState.value = BuildProgressState.Error(msg)
                _uiError.value = msg
            }
        }
    }

    fun deleteAppVersion(app: ConvertedApp, version: ApkVersion) {
        viewModelScope.launch {
            repository.deleteVersionFromConversion(app.id, version)
            refreshStats()
            _uiMessage.value = "Versión v${version.versionCode} eliminada."
        }
    }

    // --- Mis Proyectos y Papelera 30 días (funciones 2, 3 y 4) ---

    fun duplicateProject(project: SavedProject) {
        viewModelScope.launch {
            try {
                val copy = repository.duplicateProject(project)
                refreshStats()
                _uiMessage.value = "Proyecto duplicado: «${copy.name}»."
            } catch (t: Throwable) {
                _uiError.value = t.message ?: "No se pudo duplicar el proyecto."
            }
        }
    }

    fun exportProjectZipToUri(project: SavedProject, destinationUri: Uri) {
        viewModelScope.launch {
            try {
                repository.exportProjectToZipUri(project, destinationUri)
                _uiMessage.value = "Proyecto «${project.name}» exportado en .zip."
            } catch (t: Throwable) {
                _uiError.value = t.message ?: "No se pudo exportar el proyecto."
            }
        }
    }

    suspend fun createShareableProjectZip(project: SavedProject): File =
        repository.createShareableProjectZip(project)

    fun moveProjectToTrash(project: SavedProject) {
        viewModelScope.launch {
            repository.moveProjectToTrash(project)
            refreshStats()
            _uiMessage.value = "«${project.name}» enviado a la papelera (30 días)."
        }
    }

    fun restoreProjectFromTrash(project: SavedProject) {
        viewModelScope.launch {
            repository.restoreProjectFromTrash(project)
            refreshStats()
            _uiMessage.value = "«${project.name}» recuperado."
        }
    }

    fun deleteProjectForever(project: SavedProject) {
        viewModelScope.launch {
            repository.deleteProjectForever(project)
            refreshStats()
            _uiMessage.value = "Proyecto eliminado definitivamente."
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
            refreshStats()
            _uiMessage.value = "Papelera vaciada."
        }
    }

    // --- Archivos del proyecto (pantalla 5 y pestaña Proyectos -> Archivos) ---

    fun selectProjectForFiles(project: SavedProject) {
        viewModelScope.launch {
            try {
                val active = repository.openSavedProject(project)
                applyLoadedProject(active)
            } catch (t: Throwable) {
                _uiError.value = t.message ?: "No se pudieron cargar los archivos del proyecto."
            }
        }
    }

    fun refreshProjectFiles() {
        val path = _activeProject.value?.workspacePath ?: return
        viewModelScope.launch {
            _projectFiles.value = repository.listProjectFiles(path)
        }
    }

    fun createProjectFile(fileName: String) {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            try {
                val initial = when {
                    fileName.endsWith(".css", ignoreCase = true) -> "/* Estilos de tu app */\nbody {\n  margin: 0;\n}\n"
                    fileName.endsWith(".js", ignoreCase = true) -> "// Lógica JavaScript local\nconsole.log('Listo');\n"
                    fileName.endsWith(".html", ignoreCase = true) -> "<!DOCTYPE html>\n<html lang=\"es\">\n<body>\n  <h1>Nueva página</h1>\n</body>\n</html>\n"
                    else -> ""
                }
                repository.createProjectFile(project.workspacePath, fileName, initial)
                refreshProjectFiles()
                refreshStats()
                _uiMessage.value = "Archivo «$fileName» creado."
            } catch (t: Throwable) {
                _uiError.value = t.message ?: "No se pudo crear el archivo."
            }
        }
    }

    fun addPickedFileToProject(uri: Uri) {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            try {
                val name = repository.addPickedFileToProject(project.workspacePath, uri)
                refreshProjectFiles()
                refreshStats()
                _uiMessage.value = "Archivo «$name» añadido al proyecto."
            } catch (t: Throwable) {
                _uiError.value = t.message ?: "No se pudo añadir el archivo."
            }
        }
    }

    fun renameProjectFile(entry: ProjectFileEntry, newName: String) {
        viewModelScope.launch {
            try {
                repository.renameProjectFile(entry.absolutePath, newName)
                refreshProjectFiles()
            } catch (t: Throwable) {
                _uiError.value = t.message ?: "No se pudo renombrar el archivo."
            }
        }
    }

    fun deleteProjectFile(entry: ProjectFileEntry) {
        viewModelScope.launch {
            try {
                repository.deleteProjectFile(entry.absolutePath)
                refreshProjectFiles()
                refreshStats()
            } catch (t: Throwable) {
                _uiError.value = t.message ?: "No se pudo eliminar el archivo."
            }
        }
    }

    // --- Ajustes de Velocidad, General, Editor y App creada (pantalla 16) ---

    fun updateFastCompile(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateAppSettings(appSettings.value.copy(fastCompile = enabled))
        }
    }

    fun updateSmoothAnimations(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateAppSettings(appSettings.value.copy(smoothAnimations = enabled))
        }
    }

    fun updateAutosaveEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateAppSettings(appSettings.value.copy(autosaveEnabled = enabled))
        }
    }

    fun updateEditorFontSize(fontSize: EditorFontSize) {
        viewModelScope.launch {
            repository.updateAppSettings(appSettings.value.copy(editorFontSize = fontSize))
        }
    }

    fun updateEditorTheme(theme: EditorThemeMode) {
        viewModelScope.launch {
            repository.updateAppSettings(appSettings.value.copy(editorTheme = theme))
        }
    }

    fun updateShowLineNumbers(show: Boolean) {
        viewModelScope.launch {
            repository.updateAppSettings(appSettings.value.copy(showLineNumbers = show))
        }
    }

    fun updateDefaultOrientation(orientation: String) {
        viewModelScope.launch {
            repository.updateAppSettings(appSettings.value.copy(defaultOrientation = orientation))
        }
    }

    fun updateStatusBarColor(hex: String) {
        viewModelScope.launch {
            repository.updateAppSettings(appSettings.value.copy(statusBarColorHex = hex))
        }
    }

    fun updateSplashWithLogo(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateAppSettings(appSettings.value.copy(splashWithLogo = enabled))
        }
    }

    // --- Respaldo Completo (función 12) ---

    fun exportFullBackup(destinationUri: Uri) {
        viewModelScope.launch {
            _backgroundTaskLabel.value = "Exportando respaldo completo..."
            try {
                BackupManager.exportFullBackup(getApplication(), destinationUri, repository)
                _uiMessage.value = "Respaldo completo guardado con tus proyectos, apps y clave de firma."
            } catch (t: Throwable) {
                _uiError.value = t.message ?: "No se pudo crear el archivo de respaldo."
            } finally {
                _backgroundTaskLabel.value = null
            }
        }
    }

    fun restoreFullBackup(sourceUri: Uri) {
        viewModelScope.launch {
            _backgroundTaskLabel.value = "Restaurando respaldo completo..."
            try {
                val summary = BackupManager.restoreFullBackup(getApplication(), sourceUri, repository)
                refreshStats()
                _uiMessage.value = "Respaldo restaurado: ${summary.projectsRestored} proyectos, ${summary.conversionsRestored} apps."
            } catch (t: Throwable) {
                _uiError.value = t.message ?: "No se pudo restaurar el respaldo seleccionado."
            } finally {
                _backgroundTaskLabel.value = null
            }
        }
    }

    fun exportApkToUri(app: ConvertedApp, destinationUri: Uri, specificApkPath: String? = null) {
        viewModelScope.launch {
            try {
                repository.copyApkToUri(specificApkPath ?: app.apkFilePath, destinationUri)
                _uiMessage.value = "APK guardado correctamente. Ábrelo desde Descargas o Archivos para instalarlo."
            } catch (t: Throwable) {
                _uiError.value = t.message ?: "No se pudo exportar el archivo APK."
            }
        }
    }

    fun deleteConversion(app: ConvertedApp) {
        viewModelScope.launch {
            repository.deleteConversion(app)
            if (_lastCreatedApp.value?.id == app.id) {
                _lastCreatedApp.value = null
            }
            refreshStats()
            _uiMessage.value = "Aplicación eliminada de Mis conversiones."
        }
    }

    fun resetBuildFlow() {
        _buildState.value = BuildProgressState.Idle
        _customIconBitmap.value = null
        _selectedIconPreset.value = null
        _customPackageInput.value = ""
        _customPackageError.value = null
        _pendingCropBitmap.value = null
    }

    fun clearError() {
        _uiError.value = null
        if (_buildState.value is BuildProgressState.Error) {
            _buildState.value = BuildProgressState.Idle
        }
    }

    fun clearMessage() {
        _uiMessage.value = null
    }

    companion object {
        val DEFAULT_HTML_TEMPLATE = """
            <!DOCTYPE html>
            <html lang="es">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>Mi Primera App</title>
              <style>
                body {
                  margin: 0;
                  font-family: system-ui, sans-serif;
                  background: #0e1015;
                  color: #f8fafc;
                  display: flex;
                  flex-direction: column;
                  align-items: center;
                  justify-content: center;
                  min-height: 100vh;
                  padding: 24px;
                  text-align: center;
                }
                h1 { color: #ff5a1f; margin-bottom: 8px; }
                button {
                  margin-top: 16px;
                  padding: 14px 24px;
                  border: none;
                  border-radius: 12px;
                  background: #ff5a1f;
                  color: #fff;
                  font-weight: 700;
                  font-size: 16px;
                }
              </style>
            </head>
            <body>
              <h1>Hola Mundo</h1>
              <p>Bienvenido a tu primera aplicación HTML.</p>
              <button onclick="alert('¡Funciona sin conexión!')">Empezar</button>
            </body>
            </html>
        """.trimIndent()
    }
}
