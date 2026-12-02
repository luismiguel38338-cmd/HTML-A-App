package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ActiveProject
import com.example.model.ApkVersion
import com.example.model.AppSettings
import com.example.model.AppUsageStats
import com.example.model.BuildProgressState
import com.example.model.CodeSnippet
import com.example.model.ConvertedApp
import com.example.model.EditorFontSize
import com.example.model.EditorThemeMode
import com.example.model.HomeTab
import com.example.model.ProjectFileEntry
import com.example.model.ReadyTemplate
import com.example.model.RecoveryDraft
import com.example.model.SavedProject
import com.example.ui.components.BackgroundBuildBanner
import com.example.ui.theme.CharcoalBackground
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceElevated
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.OrangePrimaryBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Pantalla 14: CONTENEDOR PRINCIPAL CON BARRA DE PESTAÑAS INFERIOR FIJA
 * Inicio · Proyectos · Plantillas · Ajustes.
 * Cambiar de pestaña es instantáneo, conserva el estado de cada una y muestra procesos
 * activos en segundo plano sin congelar la interfaz.
 */
@Composable
fun MainTabsShell(
    currentTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit,
    conversions: List<ConvertedApp>,
    activeProjects: List<SavedProject>,
    trashedProjects: List<SavedProject>,
    usageStats: AppUsageStats,
    activeProject: ActiveProject?,
    projectFiles: List<ProjectFileEntry>,
    appSettings: AppSettings,
    pendingRecoveryDraft: RecoveryDraft?,
    buildState: BuildProgressState,
    isBuildMinimized: Boolean,
    isWebDownloading: Boolean,
    backgroundTaskLabel: String?,
    onPasteHtmlClick: () -> Unit,
    onImportFileClick: () -> Unit,
    onRecoverDraftClick: () -> Unit,
    onDismissDraftClick: () -> Unit,
    onExportApk: (ConvertedApp, ApkVersion?) -> Unit,
    onShareApk: (ConvertedApp, ApkVersion?) -> Unit,
    onReconvertApp: (ConvertedApp) -> Unit,
    onDeleteVersion: (ConvertedApp, ApkVersion) -> Unit,
    onDeleteApp: (ConvertedApp) -> Unit,
    onMinimizeBuild: () -> Unit,
    onExpandBuild: () -> Unit,
    onCancelBuild: () -> Unit,
    onSelectProjectForFiles: (SavedProject) -> Unit,
    onCreateProjectFile: (String) -> Unit,
    onImportExternalFile: () -> Unit,
    onRenameProjectFile: (ProjectFileEntry, String) -> Unit,
    onDeleteProjectFile: (ProjectFileEntry) -> Unit,
    onOpenProject: (SavedProject) -> Unit,
    onDuplicateProject: (SavedProject) -> Unit,
    onExportProjectZip: (SavedProject) -> Unit,
    onShareProjectZip: (SavedProject) -> Unit,
    onMoveToTrash: (SavedProject) -> Unit,
    onRestoreFromTrash: (SavedProject) -> Unit,
    onDeleteForever: (SavedProject) -> Unit,
    onEmptyTrash: () -> Unit,
    onSelectTemplate: (ReadyTemplate) -> Unit,
    onCreateFromSnippet: (CodeSnippet, String?) -> Unit,
    onWebDownloadClick: (String) -> Unit,
    onCancelWebDownload: () -> Unit,
    onFastCompileChange: (Boolean) -> Unit,
    onSmoothAnimationsChange: (Boolean) -> Unit,
    onAutosaveEnabledChange: (Boolean) -> Unit,
    onFontSizeChange: (EditorFontSize) -> Unit,
    onEditorThemeChange: (EditorThemeMode) -> Unit,
    onShowLineNumbersChange: (Boolean) -> Unit,
    onOrientationChange: (String) -> Unit,
    onStatusBarColorChange: (String) -> Unit,
    onSplashWithLogoChange: (Boolean) -> Unit,
    onBackupAllClick: () -> Unit,
    onRestoreBackupClick: () -> Unit,
    onOpenHelpClick: () -> Unit
) {
    // Si el usuario está en otra pestaña y pulsa Atrás, regresa a Inicio primero
    BackHandler(enabled = currentTab != HomeTab.INICIO) {
        onSelectTab(HomeTab.INICIO)
    }

    // Estados de scroll preservados por pestaña al cambiar entre Inicio · Proyectos · Plantillas · Ajustes
    val homeListState = rememberLazyListState()
    val savedProjectsListState = rememberLazyListState()
    val filesListState = rememberLazyListState()
    val trashListState = rememberLazyListState()
    val templatesGridState = rememberLazyGridState()
    val snippetsGridState = rememberLazyGridState()

    Scaffold(
        containerColor = CharcoalBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Surface(
                color = CharcoalSurface,
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = CharcoalBorder, thickness = 1.dp)
                    NavigationBar(
                        containerColor = CharcoalSurface,
                        contentColor = TextPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .testTag("main_bottom_bar")
                    ) {
                        HomeTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val icon = when (tab) {
                                HomeTab.INICIO -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                                HomeTab.PROYECTOS -> if (selected) Icons.Rounded.FolderCopy else Icons.Outlined.FolderCopy
                                HomeTab.PLANTILLAS -> if (selected) Icons.Rounded.AutoAwesomeMosaic else Icons.Outlined.AutoAwesomeMosaic
                                HomeTab.AJUSTES -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = OrangePrimaryBright,
                                    selectedTextColor = OrangePrimaryBright,
                                    indicatorColor = OrangeContainer.copy(alpha = 0.6f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("bottom_tab_${tab.name}")
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!backgroundTaskLabel.isNullOrBlank()) {
                Surface(
                    color = CharcoalSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(
                            text = backgroundTaskLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        LinearProgressIndicator(
                            color = OrangePrimary,
                            trackColor = CharcoalSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .height(3.dp)
                        )
                    }
                }
            }

            if (isBuildMinimized && buildState is BuildProgressState.Building) {
                BackgroundBuildBanner(
                    state = buildState,
                    onExpand = onExpandBuild,
                    onCancel = onCancelBuild,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                Crossfade(
                    targetState = currentTab,
                    animationSpec = tween(durationMillis = if (appSettings.smoothAnimations) 160 else 0),
                    label = "main_tabs_crossfade"
                ) { tab ->
                    when (tab) {
                        HomeTab.INICIO -> {
                            HomeScreen(
                                conversions = conversions,
                                pendingRecoveryDraft = pendingRecoveryDraft,
                                buildState = buildState,
                                isBuildMinimized = isBuildMinimized,
                                listState = homeListState,
                                useScaffold = false,
                                onPasteHtmlClick = onPasteHtmlClick,
                                onImportFileClick = onImportFileClick,
                                onRecoverDraftClick = onRecoverDraftClick,
                                onDismissDraftClick = onDismissDraftClick,
                                onExportApk = onExportApk,
                                onShareApk = onShareApk,
                                onReconvertApp = onReconvertApp,
                                onDeleteVersion = onDeleteVersion,
                                onDeleteApp = onDeleteApp,
                                onMinimizeBuild = onMinimizeBuild,
                                onCancelBuild = onCancelBuild
                            )
                        }

                        HomeTab.PROYECTOS -> {
                            ProjectsScreen(
                                activeProjects = activeProjects,
                                trashedProjects = trashedProjects,
                                stats = usageStats,
                                activeProject = activeProject,
                                projectFiles = projectFiles,
                                savedListState = savedProjectsListState,
                                filesListState = filesListState,
                                trashListState = trashListState,
                                onSelectProjectForFiles = onSelectProjectForFiles,
                                onCreateProjectFile = onCreateProjectFile,
                                onImportExternalFile = onImportExternalFile,
                                onRenameProjectFile = onRenameProjectFile,
                                onDeleteProjectFile = onDeleteProjectFile,
                                onOpenProject = onOpenProject,
                                onDuplicateProject = onDuplicateProject,
                                onExportProjectZip = onExportProjectZip,
                                onShareProjectZip = onShareProjectZip,
                                onMoveToTrash = onMoveToTrash,
                                onRestoreFromTrash = onRestoreFromTrash,
                                onDeleteForever = onDeleteForever,
                                onEmptyTrash = onEmptyTrash,
                                onImportProjectZip = onImportFileClick,
                                onBack = null
                            )
                        }

                        HomeTab.PLANTILLAS -> {
                            TemplatesScreen(
                                onSelectTemplate = onSelectTemplate,
                                onCreateFromSnippet = onCreateFromSnippet,
                                isWebDownloading = isWebDownloading,
                                onWebDownloadClick = onWebDownloadClick,
                                onCancelWebDownload = onCancelWebDownload,
                                templatesGridState = templatesGridState,
                                snippetsGridState = snippetsGridState,
                                showSubSections = true,
                                onBack = null
                            )
                        }

                        HomeTab.AJUSTES -> {
                            SettingsScreen(
                                settings = appSettings,
                                onFastCompileChange = onFastCompileChange,
                                onSmoothAnimationsChange = onSmoothAnimationsChange,
                                onAutosaveEnabledChange = onAutosaveEnabledChange,
                                onFontSizeChange = onFontSizeChange,
                                onEditorThemeChange = onEditorThemeChange,
                                onShowLineNumbersChange = onShowLineNumbersChange,
                                onOrientationChange = onOrientationChange,
                                onStatusBarColorChange = onStatusBarColorChange,
                                onSplashWithLogoChange = onSplashWithLogoChange,
                                onBackupAllClick = onBackupAllClick,
                                onRestoreBackupClick = onRestoreBackupClick,
                                onOpenHelpClick = onOpenHelpClick,
                                onBack = null
                            )
                        }
                    }
                }
            }
        }
    }
}
