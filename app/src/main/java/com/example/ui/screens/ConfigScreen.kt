package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.PackageNameSanitizer
import com.example.model.BuildProgressState
import com.example.model.BuiltInIconPreset
import com.example.ui.components.AppIconThumbnail
import com.example.ui.components.BuildProgressDialog
import com.example.ui.components.SquareImageCropDialog
import com.example.ui.theme.CharcoalBackground
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceElevated
import com.example.ui.theme.CharcoalSurfaceHighest
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.OrangePrimaryBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Pantalla 3: DATOS DE TU APP
 * Nombre de la app (obligatorio), icono de la app (</> por defecto, galería de 12 iconos o foto propia),
 * interruptores de pantalla completa y sin conexión, sección «Avanzado» con paquete personalizado
 * validado en vivo, y botón CREAR APLICACIÓN.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(
    appName: String,
    customIcon: Bitmap?,
    selectedPreset: BuiltInIconPreset? = null,
    pendingCropBitmap: Bitmap?,
    fullscreen: Boolean,
    offlineOnly: Boolean,
    isLocalOnlyProject: Boolean,
    customPackageName: String = "",
    customPackageError: String? = null,
    buildState: BuildProgressState,
    isBuildMinimized: Boolean = false,
    onAppNameChange: (String) -> Unit,
    onCustomPackageChange: (String) -> Unit = {},
    onChangeIconClick: () -> Unit,
    onResetIconClick: () -> Unit,
    onConfirmCrop: (Bitmap) -> Unit,
    onCancelCrop: () -> Unit,
    onFullscreenChange: (Boolean) -> Unit,
    onOfflineOnlyChange: (Boolean) -> Unit,
    onCreateAppClick: () -> Unit,
    onMinimizeBuild: (() -> Unit)? = null,
    onCancelBuild: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    BackHandler(enabled = buildState !is BuildProgressState.Building || isBuildMinimized, onBack = onBack)

    var advancedExpanded by remember { mutableStateOf(customPackageName.isNotBlank()) }

    val previewPackage = remember(appName, customPackageName, customPackageError) {
        if (customPackageName.isNotBlank() && customPackageError == null) {
            customPackageName.trim()
        } else {
            PackageNameSanitizer.toPackageName(appName.ifBlank { "miapp" })
        }
    }

    Scaffold(
        containerColor = CharcoalBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.config_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        enabled = buildState !is BuildProgressState.Building
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface)
            )
        },
        bottomBar = {
            Surface(
                color = CharcoalBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onCreateAppClick,
                        enabled = buildState !is BuildProgressState.Building && customPackageError == null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .height(58.dp)
                            .testTag("btn_create_app"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrangePrimary,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Build,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.action_create_app),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Campo: Nombre de la app
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.field_app_name),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = appName,
                        onValueChange = onAppNameChange,
                        placeholder = { Text("Ej. Mi Primera App", color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = OrangePrimary,
                            unfocusedBorderColor = CharcoalBorder,
                            focusedContainerColor = CharcoalSurface,
                            unfocusedContainerColor = CharcoalSurface,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = OrangePrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_app_name")
                    )
                    Text(
                        text = "Paquete único: $previewPackage",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }

                // Sección: Icono de la app (abre Pantalla 12: Elige un icono + foto propia)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.field_app_icon),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CharcoalBorder, RoundedCornerShape(16.dp)),
                        color = CharcoalSurface,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            AppIconThumbnail(
                                customBitmap = customIcon,
                                presetIcon = selectedPreset,
                                size = 72.dp
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onChangeIconClick,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("btn_change_icon"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.5.dp, OrangePrimary),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = CharcoalSurfaceElevated,
                                        contentColor = OrangePrimaryBright
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.action_change_icon),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                if (customIcon != null || selectedPreset != null) {
                                    TextButton(
                                        onClick = onResetIconClick,
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text(
                                            text = "Usar símbolo </> por defecto",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Interruptores de comportamiento
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CharcoalBorder, RoundedCornerShape(16.dp)),
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.switch_fullscreen),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Abre la aplicación sin barra superior del sistema.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = fullscreen,
                                onCheckedChange = onFullscreenChange,
                                modifier = Modifier.testTag("switch_fullscreen"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = TextPrimary,
                                    checkedTrackColor = OrangePrimary,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = CharcoalSurfaceHighest
                                )
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.switch_offline),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (isLocalOnlyProject) {
                                        "Siempre activo en proyectos locales: todos los archivos van dentro del APK."
                                    } else {
                                        "Empaqueta todo dentro del APK y bloquea cargas externas."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = offlineOnly,
                                onCheckedChange = onOfflineOnlyChange,
                                enabled = !isLocalOnlyProject,
                                modifier = Modifier.testTag("switch_offline"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = TextPrimary,
                                    checkedTrackColor = OrangePrimary,
                                    disabledCheckedThumbColor = TextPrimary,
                                    disabledCheckedTrackColor = OrangePrimary.copy(alpha = 0.7f),
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = CharcoalSurfaceHighest
                                )
                            )
                        }
                    }
                }

                // Sección Avanzado: Paquete personalizado (función 8)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, CharcoalBorder, RoundedCornerShape(16.dp)),
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { advancedExpanded = !advancedExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("btn_toggle_advanced"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = OrangePrimaryBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Avanzado",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Paquete personalizado (applicationId opcional)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Icon(
                                imageVector = if (advancedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = TextSecondary
                            )
                        }

                        AnimatedVisibility(visible = advancedExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customPackageName,
                                    onValueChange = onCustomPackageChange,
                                    label = { Text("Paquete de la app (opcional)") },
                                    placeholder = { Text("Ej. com.minegocio.app", color = TextMuted) },
                                    isError = customPackageError != null,
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = OrangePrimary,
                                        unfocusedBorderColor = CharcoalBorder,
                                        errorBorderColor = ErrorRed,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        cursorColor = OrangePrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_custom_package")
                                )

                                if (customPackageError != null) {
                                    Text(
                                        text = customPackageError,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ErrorRed,
                                        modifier = Modifier.testTag("text_custom_package_error")
                                    )
                                }

                                Text(
                                    text = "Aviso: cambiarlo crea una app distinta en el teléfono. Si lo dejas vacío se genera automáticamente.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingCropBitmap?.let { bmp ->
        SquareImageCropDialog(
            sourceBitmap = bmp,
            onConfirm = onConfirmCrop,
            onDismiss = onCancelCrop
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
