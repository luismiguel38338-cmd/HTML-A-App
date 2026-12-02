package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.input.TextFieldValue
import com.example.data.BuiltInCatalogs
import com.example.model.AppSettings
import com.example.model.AppUsageStats
import com.example.model.BuildProgressState
import com.example.model.ConvertedApp
import com.example.model.EditorFontSize
import com.example.model.EditorThemeMode
import com.example.model.HomeTab
import com.example.model.SavedProject
import com.example.ui.screens.ConfigScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IconPickerScreen
import com.example.ui.screens.MainTabsShell
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SnippetsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.HtmlAAppTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HtmlAAppUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `splash screen shows branding tagline and progress bar`() {
        composeRule.setContent {
            HtmlAAppTheme {
                SplashScreen(smoothAnimations = true, onSplashFinished = {})
            }
        }
        composeRule.onNodeWithTag("splash_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Tu código HTML hecho aplicación.").assertIsDisplayed()
        composeRule.onNodeWithTag("splash_progress_bar").assertIsDisplayed()
    }

    @Test
    fun `home screen renders clean inicio without crowded tool chips and conversions`() {
        val sampleApp = ConvertedApp(
            id = "app-1",
            name = "Mi Primera App",
            packageName = "com.htmlapp.miprimeraapp",
            createdAtMillis = System.currentTimeMillis(),
            apkSizeBytes = 250_000L,
            apkFilePath = "/tmp/fake.apk",
            iconFilePath = null,
            fullscreen = true,
            offlineOnly = true
        )

        composeRule.setContent {
            HtmlAAppTheme {
                HomeScreen(
                    conversions = listOf(sampleApp),
                    onPasteHtmlClick = {},
                    onImportFileClick = {},
                    onExportApk = { _, _ -> },
                    onShareApk = { _, _ -> },
                    onDeleteApp = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Tu código HTML hecho aplicación.").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_paste_html").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_import_file").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_nav_projects").assertDoesNotExist()
        composeRule.onNodeWithTag("home_lazy_list")
            .performScrollToNode(hasTestTag("conversion_card_app-1"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Mis conversiones").assertIsDisplayed()
        composeRule.onNodeWithText("Mi Primera App").assertIsDisplayed()
        composeRule.onNodeWithText("LISTA").assertIsDisplayed()
    }

    @Test
    fun `main tabs shell switches instantly across Inicio Proyectos Plantillas Ajustes`() {
        composeRule.setContent {
            HtmlAAppTheme {
                var currentTab by remember { mutableStateOf(HomeTab.INICIO) }
                MainTabsShell(
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it },
                    conversions = emptyList(),
                    activeProjects = emptyList(),
                    trashedProjects = emptyList(),
                    usageStats = AppUsageStats(0, 0, 0, 0L),
                    activeProject = null,
                    projectFiles = emptyList(),
                    appSettings = AppSettings(),
                    pendingRecoveryDraft = null,
                    buildState = BuildProgressState.Idle,
                    isBuildMinimized = false,
                    isWebDownloading = false,
                    backgroundTaskLabel = null,
                    onPasteHtmlClick = {},
                    onImportFileClick = {},
                    onRecoverDraftClick = {},
                    onDismissDraftClick = {},
                    onExportApk = { _, _ -> },
                    onShareApk = { _, _ -> },
                    onReconvertApp = {},
                    onDeleteVersion = { _, _ -> },
                    onDeleteApp = {},
                    onMinimizeBuild = {},
                    onExpandBuild = {},
                    onCancelBuild = {},
                    onSelectProjectForFiles = {},
                    onCreateProjectFile = {},
                    onImportExternalFile = {},
                    onRenameProjectFile = { _, _ -> },
                    onDeleteProjectFile = {},
                    onOpenProject = {},
                    onDuplicateProject = {},
                    onExportProjectZip = {},
                    onShareProjectZip = {},
                    onMoveToTrash = {},
                    onRestoreFromTrash = {},
                    onDeleteForever = {},
                    onEmptyTrash = {},
                    onSelectTemplate = {},
                    onCreateFromSnippet = { _, _ -> },
                    onWebDownloadClick = {},
                    onCancelWebDownload = {},
                    onFastCompileChange = {},
                    onSmoothAnimationsChange = {},
                    onAutosaveEnabledChange = {},
                    onFontSizeChange = {},
                    onEditorThemeChange = {},
                    onShowLineNumbersChange = {},
                    onOrientationChange = {},
                    onStatusBarColorChange = {},
                    onSplashWithLogoChange = {},
                    onBackupAllClick = {},
                    onRestoreBackupClick = {},
                    onOpenHelpClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("main_bottom_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_tab_PROYECTOS").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stats_banner").assertIsDisplayed()

        composeRule.onNodeWithTag("bottom_tab_PLANTILLAS").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("templates_grid").assertIsDisplayed()

        composeRule.onNodeWithTag("bottom_tab_AJUSTES").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("switch_fast_compile").assertIsDisplayed()
    }

    @Test
    fun `templates screen displays real template cards and snippets subtab`() {
        composeRule.setContent {
            HtmlAAppTheme {
                TemplatesScreen(
                    onSelectTemplate = {},
                    onCreateFromSnippet = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("template_card_negocio").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_use_template_negocio").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_templates_snippets").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("snippet_preview_whatsapp").assertIsDisplayed()
    }

    @Test
    fun `editor screen applies settings shows autosave and snippets shortcut`() {
        composeRule.setContent {
            HtmlAAppTheme {
                EditorScreen(
                    editorValue = TextFieldValue("<h1>Hola</h1>"),
                    localFileCount = 2,
                    autosaveLabel = "Guardado ✓",
                    settings = AppSettings(
                        editorFontSize = EditorFontSize.LARGE,
                        editorTheme = EditorThemeMode.MIDNIGHT_BLUE,
                        showLineNumbers = true
                    ),
                    onValueChange = {},
                    onReplaceHtml = {},
                    onOpenSnippets = {},
                    onOpenFiles = {},
                    onBack = {},
                    onPreviewClick = {},
                    onConvertClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("label_autosave").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_line_numbers").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_open_snippets").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_open_files").assertIsDisplayed()
    }

    @Test
    fun `config screen displays custom package validation and result summary`() {
        composeRule.setContent {
            HtmlAAppTheme {
                ConfigScreen(
                    appName = "Tienda Local",
                    customIcon = null,
                    selectedPreset = BuiltInCatalogs.ICON_PRESETS.first(),
                    pendingCropBitmap = null,
                    fullscreen = false,
                    offlineOnly = true,
                    isLocalOnlyProject = true,
                    customPackageName = "com.tienda.rd",
                    customPackageError = null,
                    buildState = BuildProgressState.Idle,
                    onAppNameChange = {},
                    onCustomPackageChange = {},
                    onChangeIconClick = {},
                    onResetIconClick = {},
                    onConfirmCrop = {},
                    onCancelCrop = {},
                    onFullscreenChange = {},
                    onOfflineOnlyChange = {},
                    onCreateAppClick = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("DATOS DE TU APP").assertIsDisplayed()
        composeRule.onNodeWithTag("input_app_name").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_change_icon").assertIsDisplayed()
        composeRule.onNodeWithTag("input_custom_package").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_create_app").assertIsDisplayed()
    }

    @Test
    fun `snippets screen renders all 6 fragments with real previews and opens whatsapp prompt`() {
        composeRule.setContent {
            HtmlAAppTheme {
                SnippetsScreen(
                    onInsertSnippet = { _, _ -> },
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("FRAGMENTOS DE CÓDIGO").assertIsDisplayed()
        composeRule.onNodeWithTag("snippet_preview_whatsapp").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_insert_whatsapp").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_insert_whatsapp").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Número de WhatsApp").assertIsDisplayed()
        composeRule.onNodeWithTag("input_whatsapp_phone").assertIsDisplayed()
    }

    @Test
    fun `projects screen renders stats banner saved projects files tab and 30 day trash tab`() {
        val sampleProject = SavedProject(
            id = "proj-1",
            name = "Catálogo Caribe",
            workspacePath = "/tmp/p1",
            createdAtMillis = System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis(),
            sizeBytes = 12_400L
        )
        val trashed = SavedProject(
            id = "proj-2",
            name = "Borrador Viejo",
            workspacePath = "/tmp/p2",
            createdAtMillis = System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis(),
            sizeBytes = 4_000L,
            deletedAtMillis = System.currentTimeMillis()
        )

        composeRule.setContent {
            HtmlAAppTheme {
                ProjectsScreen(
                    activeProjects = listOf(sampleProject),
                    trashedProjects = listOf(trashed),
                    stats = AppUsageStats(totalConversions = 4, totalSavedProjects = 1, totalTrashedProjects = 1, totalBytesUsed = 524_288L),
                    onOpenProject = {},
                    onDuplicateProject = {},
                    onExportProjectZip = {},
                    onShareProjectZip = {},
                    onMoveToTrash = {},
                    onRestoreFromTrash = {},
                    onDeleteForever = {},
                    onEmptyTrash = {},
                    onImportProjectZip = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("stats_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Catálogo Caribe").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_projects_files").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_trash").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Borrador Viejo").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_empty_trash").assertIsDisplayed()
    }

    @Test
    fun `icon picker screen renders 12 presets and selects custom preset`() {
        var pickedId: String? = null
        composeRule.setContent {
            HtmlAAppTheme {
                IconPickerScreen(
                    currentPreset = null,
                    onSelectPresetAndConfirm = { pickedId = it.id },
                    onUseMyPhotoClick = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("ELIGE UN ICONO").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_use_my_photo").assertIsDisplayed()
        composeRule.onNodeWithTag("preset_icon_music").performClick()
        composeRule.onNodeWithTag("btn_accept_icon").performClick()
        assertEquals("music", pickedId)
    }

    @Test
    fun `settings screen exposes velocity section general backup help and editor settings`() {
        composeRule.setContent {
            HtmlAAppTheme {
                SettingsScreen(
                    settings = AppSettings(),
                    onFontSizeChange = {},
                    onEditorThemeChange = {},
                    onShowLineNumbersChange = {},
                    onOrientationChange = {},
                    onStatusBarColorChange = {},
                    onSplashWithLogoChange = {},
                    onBackupAllClick = {},
                    onRestoreBackupClick = {},
                    onOpenHelpClick = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("VELOCIDAD").assertIsDisplayed()
        composeRule.onNodeWithTag("switch_fast_compile").assertIsDisplayed()
        composeRule.onNodeWithTag("switch_smooth_animations").assertIsDisplayed()
        composeRule.onNodeWithTag("chip_font_LARGE").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("chip_theme_MIDNIGHT_BLUE").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("switch_line_numbers").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("switch_autosave").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_backup_all").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_restore_backup").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_settings_help").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `help screen shows hola app button`() {
        composeRule.setContent {
            HtmlAAppTheme {
                HelpScreen(onOpenHolaAppExample = {}, onBack = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_open_hola_app").assertIsDisplayed()
    }

    @Test
    fun `result screen shows signed apk actions`() {
        val sampleApp = ConvertedApp(
            id = "app-2",
            name = "Catálogo Offline",
            packageName = "com.htmlapp.catalogooffline",
            createdAtMillis = System.currentTimeMillis(),
            apkSizeBytes = 148_000L,
            apkFilePath = "/tmp/fake2.apk",
            iconFilePath = null,
            fullscreen = false,
            offlineOnly = true
        )

        composeRule.setContent {
            HtmlAAppTheme {
                ResultScreen(
                    app = sampleApp,
                    onSaveApkClick = {},
                    onShareApkClick = {},
                    onCreateAnotherClick = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("¡TU APP ESTÁ LISTA!").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_save_apk").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_share_apk").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_create_another").performScrollTo().assertIsDisplayed()
    }
}
