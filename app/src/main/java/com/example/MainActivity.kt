package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.model.ConvertedApp
import com.example.model.SavedProject
import com.example.ui.MainViewModel
import com.example.ui.components.ErrorAlertDialog
import com.example.ui.components.SquareImageCropDialog
import com.example.ui.screens.ConfigScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.HtmlPreviewScreen
import com.example.ui.screens.IconPickerScreen
import com.example.ui.screens.MainTabsShell
import com.example.ui.screens.ProjectFilesScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SnippetsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WebImportScreen
import com.example.ui.theme.HtmlAAppTheme
import java.io.File
import kotlinx.coroutines.launch

const val ROUTE_SPLASH = "splash"
const val ROUTE_HOME = "home"
const val ROUTE_EDITOR = "editor"
const val ROUTE_PREVIEW = "preview"
const val ROUTE_CONFIG = "config"
const val ROUTE_RESULT = "result"
const val ROUTE_FILES = "files"
const val ROUTE_WEB_IMPORT = "web_import"
const val ROUTE_SNIPPETS = "snippets"
const val ROUTE_ICON_PICKER = "icon_picker"
const val ROUTE_HELP = "help"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            HtmlAAppTheme {
                HtmlAAppRoot()
            }
        }
    }
}

@Composable
fun HtmlAAppRoot(
    viewModel: MainViewModel = viewModel(),
    showSplash: Boolean = true
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val conversions by viewModel.conversions.collectAsStateWithLifecycle()
    val activeProjects by viewModel.activeProjects.collectAsStateWithLifecycle()
    val trashedProjects by viewModel.trashedProjects.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val usageStats by viewModel.usageStats.collectAsStateWithLifecycle()
    val pendingRecoveryDraft by viewModel.pendingRecoveryDraft.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val editorValue by viewModel.editorValue.collectAsStateWithLifecycle()
    val autosaveLabel by viewModel.autosaveLabel.collectAsStateWithLifecycle()
    val previewDeviceMode by viewModel.previewDeviceMode.collectAsStateWithLifecycle()
    val projectFiles by viewModel.projectFiles.collectAsStateWithLifecycle()
    val appNameInput by viewModel.appNameInput.collectAsStateWithLifecycle()
    val customPackageInput by viewModel.customPackageInput.collectAsStateWithLifecycle()
    val customPackageError by viewModel.customPackageError.collectAsStateWithLifecycle()
    val customIconBitmap by viewModel.customIconBitmap.collectAsStateWithLifecycle()
    val selectedIconPreset by viewModel.selectedIconPreset.collectAsStateWithLifecycle()
    val pendingCropBitmap by viewModel.pendingCropBitmap.collectAsStateWithLifecycle()
    val fullscreen by viewModel.fullscreen.collectAsStateWithLifecycle()
    val offlineOnly by viewModel.offlineOnly.collectAsStateWithLifecycle()
    val isWebDownloading by viewModel.isWebDownloading.collectAsStateWithLifecycle()
    val isBuildMinimized by viewModel.isBuildMinimized.collectAsStateWithLifecycle()
    val backgroundTaskLabel by viewModel.backgroundTaskLabel.collectAsStateWithLifecycle()
    val buildState by viewModel.buildState.collectAsStateWithLifecycle()
    val uiError by viewModel.uiError.collectAsStateWithLifecycle()
    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()
    val lastCreatedApp by viewModel.lastCreatedApp.collectAsStateWithLifecycle()

    var pendingExportApkRequest by remember { mutableStateOf<Pair<ConvertedApp, String?>?>(null) }
    var pendingExportProject by remember { mutableStateOf<SavedProject?>(null) }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFileOrZip(uri) {
                navController.navigate(ROUTE_EDITOR) {
                    launchSingleTop = true
                }
            }
        }
    }

    val iconPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.loadImageForCrop(uri)
        }
    }

    val saveApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        val req = pendingExportApkRequest
        pendingExportApkRequest = null
        if (uri != null && req != null) {
            viewModel.exportApkToUri(req.first, uri, req.second)
        }
    }

    val exportProjectZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val project = pendingExportProject
        pendingExportProject = null
        if (uri != null && project != null) {
            viewModel.exportProjectZipToUri(project, uri)
        }
    }

    val addProjectFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.addPickedFileToProject(uri)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportFullBackup(uri)
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreFullBackup(uri)
        }
    }

    LaunchedEffect(uiMessage) {
        val msg = uiMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val enterAnim = if (appSettings.smoothAnimations) fadeIn(tween(180)) else EnterTransition.None
    val exitAnim = if (appSettings.smoothAnimations) fadeOut(tween(140)) else ExitTransition.None

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = if (showSplash) ROUTE_SPLASH else ROUTE_HOME,
            enterTransition = { enterAnim },
            exitTransition = { exitAnim },
            popEnterTransition = { enterAnim },
            popExitTransition = { exitAnim }
        ) {
            composable(ROUTE_SPLASH) {
                SplashScreen(
                    smoothAnimations = appSettings.smoothAnimations,
                    onSplashFinished = {
                        navController.navigate(ROUTE_HOME) {
                            popUpTo(ROUTE_SPLASH) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(ROUTE_HOME) {
                MainTabsShell(
                    currentTab = currentTab,
                    onSelectTab = viewModel::selectTab,
                    conversions = conversions,
                    activeProjects = activeProjects,
                    trashedProjects = trashedProjects,
                    usageStats = usageStats,
                    activeProject = activeProject,
                    projectFiles = projectFiles,
                    appSettings = appSettings,
                    pendingRecoveryDraft = pendingRecoveryDraft,
                    buildState = buildState,
                    isBuildMinimized = isBuildMinimized,
                    isWebDownloading = isWebDownloading,
                    backgroundTaskLabel = backgroundTaskLabel,
                    onPasteHtmlClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clipText = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                        viewModel.startFromClipboardOrTemplate(clipText) {
                            navController.navigate(ROUTE_EDITOR) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onImportFileClick = {
                        importFileLauncher.launch(
                            arrayOf(
                                "text/html",
                                "application/zip",
                                "application/x-zip-compressed",
                                "application/octet-stream"
                            )
                        )
                    },
                    onRecoverDraftClick = {
                        viewModel.recoverLastDraft {
                            navController.navigate(ROUTE_EDITOR) { launchSingleTop = true }
                        }
                    },
                    onDismissDraftClick = viewModel::dismissRecoveryDraft,
                    onExportApk = { app, version ->
                        val path = version?.apkFilePath ?: app.apkFilePath
                        val verSuffix = version?.let { "_v${it.versionCode}" }.orEmpty()
                        pendingExportApkRequest = app to path
                        val suggestedFile = "${app.packageName.substringAfterLast('.')}$verSuffix.apk"
                        saveApkLauncher.launch(suggestedFile)
                    },
                    onShareApk = { app, version ->
                        shareSignedApk(context, app, version?.apkFilePath)
                    },
                    onReconvertApp = { app ->
                        viewModel.reconvertApp(app) { _ -> }
                    },
                    onDeleteVersion = viewModel::deleteAppVersion,
                    onDeleteApp = viewModel::deleteConversion,
                    onMinimizeBuild = viewModel::minimizeBuildDialog,
                    onExpandBuild = viewModel::expandBuildDialog,
                    onCancelBuild = viewModel::cancelBuild,
                    onSelectProjectForFiles = viewModel::selectProjectForFiles,
                    onCreateProjectFile = viewModel::createProjectFile,
                    onImportExternalFile = {
                        addProjectFileLauncher.launch(arrayOf("*/*"))
                    },
                    onRenameProjectFile = viewModel::renameProjectFile,
                    onDeleteProjectFile = viewModel::deleteProjectFile,
                    onOpenProject = { project ->
                        viewModel.openSavedProject(project) {
                            navController.navigate(ROUTE_EDITOR) { launchSingleTop = true }
                        }
                    },
                    onDuplicateProject = viewModel::duplicateProject,
                    onExportProjectZip = { project ->
                        pendingExportProject = project
                        val cleanName = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").ifBlank { "proyecto" }
                        exportProjectZipLauncher.launch("$cleanName.zip")
                    },
                    onShareProjectZip = { project ->
                        coroutineScope.launch {
                            val zipFile = viewModel.createShareableProjectZip(project)
                            shareProjectZip(context, project, zipFile)
                        }
                    },
                    onMoveToTrash = viewModel::moveProjectToTrash,
                    onRestoreFromTrash = viewModel::restoreProjectFromTrash,
                    onDeleteForever = viewModel::deleteProjectForever,
                    onEmptyTrash = viewModel::emptyTrash,
                    onSelectTemplate = { tpl ->
                        viewModel.startFromTemplate(tpl) {
                            navController.navigate(ROUTE_EDITOR) { launchSingleTop = true }
                        }
                    },
                    onCreateFromSnippet = { snippet, phone ->
                        viewModel.startFromSnippet(snippet, phone) {
                            navController.navigate(ROUTE_EDITOR) { launchSingleTop = true }
                        }
                    },
                    onWebDownloadClick = { url ->
                        viewModel.downloadFromWeb(url) {
                            navController.navigate(ROUTE_EDITOR) { launchSingleTop = true }
                        }
                    },
                    onCancelWebDownload = viewModel::cancelWebDownload,
                    onFastCompileChange = viewModel::updateFastCompile,
                    onSmoothAnimationsChange = viewModel::updateSmoothAnimations,
                    onAutosaveEnabledChange = viewModel::updateAutosaveEnabled,
                    onFontSizeChange = viewModel::updateEditorFontSize,
                    onEditorThemeChange = viewModel::updateEditorTheme,
                    onShowLineNumbersChange = viewModel::updateShowLineNumbers,
                    onOrientationChange = viewModel::updateDefaultOrientation,
                    onStatusBarColorChange = viewModel::updateStatusBarColor,
                    onSplashWithLogoChange = viewModel::updateSplashWithLogo,
                    onBackupAllClick = {
                        exportBackupLauncher.launch("htmlaapp_respaldo_completo.zip")
                    },
                    onRestoreBackupClick = {
                        restoreBackupLauncher.launch(
                            arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
                        )
                    },
                    onOpenHelpClick = {
                        navController.navigate(ROUTE_HELP) { launchSingleTop = true }
                    }
                )
            }

            composable(ROUTE_EDITOR) {
                EditorScreen(
                    editorValue = editorValue,
                    localFileCount = activeProject?.localFileCount ?: 1,
                    autosaveLabel = autosaveLabel,
                    settings = appSettings,
                    onValueChange = viewModel::updateEditorValue,
                    onReplaceHtml = viewModel::replaceEditorHtmlText,
                    onOpenSnippets = {
                        navController.navigate(ROUTE_SNIPPETS) { launchSingleTop = true }
                    },
                    onOpenFiles = {
                        viewModel.refreshProjectFiles()
                        navController.navigate(ROUTE_FILES) { launchSingleTop = true }
                    },
                    onBack = {
                        viewModel.flushAutosaveAndMarkCleanExit()
                        navController.popBackStack()
                    },
                    onPreviewClick = {
                        viewModel.preparePreview {
                            navController.navigate(ROUTE_PREVIEW) { launchSingleTop = true }
                        }
                    },
                    onConvertClick = {
                        viewModel.proceedToConfig {
                            navController.navigate(ROUTE_CONFIG) { launchSingleTop = true }
                        }
                    }
                )
            }

            composable(ROUTE_SNIPPETS) {
                SnippetsScreen(
                    onInsertSnippet = { snippet, phone ->
                        viewModel.insertSnippetAtCursor(snippet, phone)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_FILES) {
                ProjectFilesScreen(
                    files = projectFiles,
                    onCreateFile = viewModel::createProjectFile,
                    onImportExternalFile = {
                        addProjectFileLauncher.launch(arrayOf("*/*"))
                    },
                    onRenameFile = viewModel::renameProjectFile,
                    onDeleteFile = viewModel::deleteProjectFile,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_PREVIEW) {
                HtmlPreviewScreen(
                    workspacePath = activeProject?.workspacePath.orEmpty(),
                    htmlContent = editorValue.text,
                    deviceMode = previewDeviceMode,
                    onDeviceModeChange = viewModel::setPreviewDeviceMode,
                    onConvertClick = {
                        viewModel.proceedToConfig {
                            navController.navigate(ROUTE_CONFIG) { launchSingleTop = true }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_CONFIG) {
                ConfigScreen(
                    appName = appNameInput,
                    customIcon = customIconBitmap,
                    selectedPreset = selectedIconPreset,
                    pendingCropBitmap = null,
                    fullscreen = fullscreen,
                    offlineOnly = offlineOnly,
                    isLocalOnlyProject = activeProject?.hasExternalLinks == false,
                    customPackageName = customPackageInput,
                    customPackageError = customPackageError,
                    buildState = buildState,
                    isBuildMinimized = isBuildMinimized,
                    onAppNameChange = viewModel::updateAppName,
                    onCustomPackageChange = viewModel::updateCustomPackageName,
                    onChangeIconClick = {
                        navController.navigate(ROUTE_ICON_PICKER) { launchSingleTop = true }
                    },
                    onResetIconClick = viewModel::resetToDefaultIcon,
                    onConfirmCrop = viewModel::confirmCroppedIcon,
                    onCancelCrop = viewModel::cancelCrop,
                    onFullscreenChange = viewModel::updateFullscreen,
                    onOfflineOnlyChange = viewModel::updateOfflineOnly,
                    onCreateAppClick = {
                        viewModel.buildApplication {
                            navController.navigate(ROUTE_RESULT) { launchSingleTop = true }
                        }
                    },
                    onMinimizeBuild = {
                        viewModel.minimizeBuildDialog()
                        navController.popBackStack(ROUTE_HOME, inclusive = false)
                    },
                    onCancelBuild = viewModel::cancelBuild,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_ICON_PICKER) {
                IconPickerScreen(
                    currentPreset = selectedIconPreset,
                    onSelectPresetAndConfirm = { preset ->
                        viewModel.selectIconPreset(preset)
                        navController.popBackStack()
                    },
                    onUseMyPhotoClick = {
                        iconPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_RESULT) {
                val created = lastCreatedApp ?: conversions.firstOrNull()
                if (created != null) {
                    ResultScreen(
                        app = created,
                        onSaveApkClick = {
                            pendingExportApkRequest = created to created.apkFilePath
                            val suggestedFile = "${created.packageName.substringAfterLast('.')}.apk"
                            saveApkLauncher.launch(suggestedFile)
                        },
                        onShareApkClick = {
                            shareSignedApk(context, created)
                        },
                        onCreateAnotherClick = {
                            viewModel.resetBuildFlow()
                            navController.popBackStack(ROUTE_HOME, inclusive = false)
                        }
                    )
                }
            }

            composable(ROUTE_WEB_IMPORT) {
                WebImportScreen(
                    isDownloading = isWebDownloading,
                    onDownloadClick = { url ->
                        viewModel.downloadFromWeb(url) {
                            navController.navigate(ROUTE_EDITOR) { launchSingleTop = true }
                        }
                    },
                    onCancelDownload = viewModel::cancelWebDownload,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(ROUTE_HELP) {
                HelpScreen(
                    onOpenHolaAppExample = {
                        viewModel.startFromHolaAppExample {
                            navController.navigate(ROUTE_EDITOR) { launchSingleTop = true }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        pendingCropBitmap?.let { bmp ->
            SquareImageCropDialog(
                sourceBitmap = bmp,
                onConfirm = { cropped ->
                    viewModel.confirmCroppedIcon(cropped)
                    if (navController.currentDestination?.route == ROUTE_ICON_PICKER) {
                        navController.popBackStack()
                    }
                },
                onDismiss = viewModel::cancelCrop
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 86.dp)
        )

        ErrorAlertDialog(
            errorMessage = uiError,
            onDismiss = viewModel::clearError
        )
    }
}

private fun shareSignedApk(
    context: Context,
    app: ConvertedApp,
    overrideApkPath: String? = null
) {
    val apkFile = File(overrideApkPath ?: app.apkFilePath)
    if (!apkFile.exists()) return
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apkFile
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/vnd.android.package-archive"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "${app.name}.apk")
        putExtra(Intent.EXTRA_TEXT, "Te comparto la aplicación Android «${app.name}» creada con HTML A APP RD.")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = ClipData.newRawUri("${app.name}.apk", uri)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Compartir APK firmado"))
}

private fun shareProjectZip(context: Context, project: SavedProject, zipFile: File) {
    if (!zipFile.exists()) return
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        zipFile
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/zip"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "${project.name}.zip")
        putExtra(Intent.EXTRA_TEXT, "Proyecto «${project.name}» exportado desde HTML A APP RD.")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = ClipData.newRawUri("${project.name}.zip", uri)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Compartir proyecto ZIP"))
}
