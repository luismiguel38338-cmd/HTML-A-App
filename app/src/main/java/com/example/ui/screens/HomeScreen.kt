package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestorePage
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ApkVersion
import com.example.model.BuildProgressState
import com.example.model.ConvertedApp
import com.example.model.RecoveryDraft
import com.example.ui.components.AppIconThumbnail
import com.example.ui.components.BuildProgressDialog
import com.example.ui.components.HtmlAAppLogo
import com.example.ui.components.formatApkSize
import com.example.ui.components.formatDateSpanish
import com.example.ui.theme.CharcoalBackground
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceElevated
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.OrangePrimaryBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Pantalla 1 / Pestaña INICIO (pantalla 14):
 * Mantiene limpio el flujo principal con logo </>, título HTML A APP RD,
 * aviso de recuperación ante cierres inesperados, los dos botones grandes
 * (PEGAR CÓDIGO HTML e IMPORTAR ARCHIVO O ZIP) y la lista persistente «Mis conversiones»
 * con historial de versiones y reconversión en un toque. Sin icono ni texto de versión al pie.
 */
@Composable
fun HomeScreen(
    conversions: List<ConvertedApp>,
    pendingRecoveryDraft: RecoveryDraft? = null,
    buildState: BuildProgressState = BuildProgressState.Idle,
    isBuildMinimized: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    useScaffold: Boolean = true,
    onPasteHtmlClick: () -> Unit,
    onImportFileClick: () -> Unit,
    onRecoverDraftClick: () -> Unit = {},
    onDismissDraftClick: () -> Unit = {},
    onExportApk: (ConvertedApp, ApkVersion?) -> Unit,
    onShareApk: (ConvertedApp, ApkVersion?) -> Unit,
    onReconvertApp: (ConvertedApp) -> Unit = {},
    onDeleteVersion: (ConvertedApp, ApkVersion) -> Unit = { _, _ -> },
    onDeleteApp: (ConvertedApp) -> Unit,
    onMinimizeBuild: (() -> Unit)? = null,
    onCancelBuild: (() -> Unit)? = null
) {
    var pendingDelete by remember { mutableStateOf<ConvertedApp?>(null) }
    var historyTargetAppId by remember { mutableStateOf<String?>(null) }
    val historyTargetApp = remember(conversions, historyTargetAppId) {
        conversions.firstOrNull { it.id == historyTargetAppId }
    }

    val content: @Composable (PaddingValues) -> Unit = { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .testTag("home_lazy_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "home_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HtmlAAppLogo(size = 78.dp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = buildAnnotatedString {
                                append("HTML A APP ")
                                withStyle(SpanStyle(color = OrangePrimary)) {
                                    append("RD")
                                }
                            },
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.home_tagline),
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.brand_name),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                    }
                }

                if (pendingRecoveryDraft != null) {
                    item(key = "home_recovery") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, OrangePrimary.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                                .testTag("banner_recovery_draft"),
                            color = OrangeContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.RestorePage,
                                        contentDescription = null,
                                        tint = OrangePrimaryBright,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Tienes trabajo sin cerrar en el Editor",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = "¿Quieres recuperar el último borrador guardado automáticamente?",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onDismissDraftClick,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Descartar", color = TextSecondary)
                                    }
                                    Button(
                                        onClick = onRecoverDraftClick,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("btn_recover_draft"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                                    ) {
                                        Text("Recuperar", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "home_btn_paste") {
                    Button(
                        onClick = onPasteHtmlClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .testTag("btn_paste_html"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrangePrimary,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.action_paste_html),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                item(key = "home_btn_import") {
                    OutlinedButton(
                        onClick = onImportFileClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("btn_import_file"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, OrangePrimary.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CharcoalSurface,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = OrangePrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.action_import_file),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                item(key = "home_conversions_title") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.section_my_conversions),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        if (conversions.isNotEmpty()) {
                            Text(
                                text = "${conversions.size} ${if (conversions.size == 1) "app" else "apps"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted
                            )
                        }
                    }
                }

                if (conversions.isEmpty()) {
                    item(key = "home_empty_state") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, CharcoalBorder, RoundedCornerShape(18.dp)),
                            color = CharcoalSurface,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = null,
                                    tint = OrangePrimary.copy(alpha = 0.75f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Aún no tienes conversiones",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Pega tu código HTML, elige una plantilla en la pestaña Plantillas o importa un .html / .zip para crear tu primer APK firmado.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(conversions, key = { it.id }) { app ->
                        ConversionCard(
                            app = app,
                            onCardClick = { historyTargetAppId = app.id },
                            onExportClick = { onExportApk(app, null) },
                            onShareClick = { onShareApk(app, null) },
                            onDeleteClick = { pendingDelete = app }
                        )
                    }
                }
            }
        }
    }

    if (useScaffold) {
        Scaffold(
            containerColor = CharcoalBackground,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            content(innerPadding)
        }
    } else {
        content(PaddingValues(0.dp))
    }

    pendingDelete?.let { app ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CharcoalSurface,
            title = {
                Text(
                    text = "Borrar aplicación",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "¿Quieres eliminar «${app.name}» y todas sus versiones APK guardadas en el teléfono?",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteApp(app)
                        pendingDelete = null
                    }
                ) {
                    Text("Borrar", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    historyTargetApp?.let { app ->
        VersionHistoryDialog(
            app = app,
            onReconvert = { onReconvertApp(app) },
            onExportVersion = { ver -> onExportApk(app, ver) },
            onShareVersion = { ver -> onShareApk(app, ver) },
            onDeleteVersion = { ver -> onDeleteVersion(app, ver) },
            onDismiss = { historyTargetAppId = null }
        )
    }

    if (!isBuildMinimized) {
        BuildProgressDialog(
            state = buildState,
            onContinueInBackground = onMinimizeBuild,
            onCancelBuild = onCancelBuild
        )
    }
}

@Composable
private fun ConversionCard(
    app: ConvertedApp,
    onCardClick: () -> Unit,
    onExportClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val versionCount = app.effectiveVersions.size
    val latestVersionCode = app.effectiveVersions.firstOrNull()?.versionCode ?: 1

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, CharcoalBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onCardClick)
            .testTag("conversion_card_${app.id}"),
        color = CharcoalSurface,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconThumbnail(
                    iconFilePath = app.iconFilePath,
                    size = 48.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (versionCount > 1) "v$latestVersionCode · $versionCount vers." else "v$latestVersionCode",
                            style = MaterialTheme.typography.labelSmall,
                            color = OrangePrimaryBright,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(CharcoalSurfaceElevated)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${formatDateSpanish(app.createdAtMillis)} · ${formatApkSize(app.apkSizeBytes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(EmeraldContainer)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.badge_ready),
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldSuccess
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onExportClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CharcoalSurfaceElevated,
                        contentColor = EmeraldSuccess
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Guardar", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onShareClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OrangePrimary.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CharcoalSurfaceElevated,
                        contentColor = OrangePrimaryBright
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Compartir", style = MaterialTheme.typography.labelMedium)
                }

                IconButton(
                    onClick = onCardClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CharcoalSurfaceElevated)
                        .testTag("btn_versions_${app.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "Historial de versiones de ${app.name}",
                        tint = TextPrimary
                    )
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CharcoalSurfaceElevated)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Borrar ${app.name}",
                        tint = ErrorRed
                    )
                }
            }
        }
    }
}

@Composable
private fun VersionHistoryDialog(
    app: ConvertedApp,
    onReconvert: () -> Unit,
    onExportVersion: (ApkVersion) -> Unit,
    onShareVersion: (ApkVersion) -> Unit,
    onDeleteVersion: (ApkVersion) -> Unit,
    onDismiss: () -> Unit
) {
    val versions = app.effectiveVersions
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Column {
                Text(
                    text = "Versiones de «${app.name}»",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onReconvert,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_reconvert"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("RECONVERTIR (NUEVA VERSIÓN)", style = MaterialTheme.typography.labelLarge)
                }

                HorizontalDivider(color = CharcoalBorder)

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    versions.forEach { ver ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, CharcoalBorder, RoundedCornerShape(12.dp)),
                            color = CharcoalSurfaceElevated,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Versión ${ver.versionName} (cód. ${ver.versionCode})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${formatDateSpanish(ver.createdAtMillis)} · ${formatApkSize(ver.apkSizeBytes)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { onExportVersion(ver) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Download,
                                        contentDescription = "Guardar APK v${ver.versionCode}",
                                        tint = EmeraldSuccess
                                    )
                                }
                                IconButton(
                                    onClick = { onShareVersion(ver) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = "Compartir APK v${ver.versionCode}",
                                        tint = OrangePrimaryBright
                                    )
                                }
                                if (versions.size > 1) {
                                    IconButton(
                                        onClick = { onDeleteVersion(ver) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Borrar versión v${ver.versionCode}",
                                            tint = ErrorRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = TextPrimary)
            }
        }
    )
}
