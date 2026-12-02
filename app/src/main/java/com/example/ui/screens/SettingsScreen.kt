package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppSettings
import com.example.model.EditorFontSize
import com.example.model.EditorThemeMode
import com.example.ui.theme.CharcoalBackground
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceElevated
import com.example.ui.theme.CharcoalSurfaceHighest
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.OrangePrimaryBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Pantalla 8 y 16: CONFIGURACIÓN Y VELOCIDAD (pestaña Ajustes).
 * Secciones:
 *  - VELOCIDAD: Compilación rápida (activada por defecto), Animaciones suaves y Tamaño de letra del editor.
 *  - GENERAL: Guardado automático, Hacer respaldo de todo / Restaurar y Ayuda y preguntas frecuentes.
 *  - AJUSTES DEL EDITOR Y APP CREADA: Tema, números de línea, orientación, barra y pantalla de carga.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onFastCompileChange: (Boolean) -> Unit = {},
    onSmoothAnimationsChange: (Boolean) -> Unit = {},
    onAutosaveEnabledChange: (Boolean) -> Unit = {},
    onFontSizeChange: (EditorFontSize) -> Unit,
    onEditorThemeChange: (EditorThemeMode) -> Unit,
    onShowLineNumbersChange: (Boolean) -> Unit,
    onOrientationChange: (String) -> Unit,
    onStatusBarColorChange: (String) -> Unit,
    onSplashWithLogoChange: (Boolean) -> Unit,
    onBackupAllClick: () -> Unit,
    onRestoreBackupClick: () -> Unit,
    onOpenHelpClick: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val statusColors = listOf("#12141A", "#FF5A1F", "#2563EB", "#16A34A", "#7C3AED")
    val orientations = listOf("Libre", "Vertical", "Horizontal")

    Scaffold(
        containerColor = CharcoalBackground,
        contentWindowInsets = if (onBack != null) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "CONFIGURACIÓN",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Volver",
                                tint = TextPrimary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface)
            )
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
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Sección 1: VELOCIDAD (Pantalla 16)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Speed,
                        contentDescription = null,
                        tint = OrangePrimaryBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "VELOCIDAD",
                        style = MaterialTheme.typography.labelLarge,
                        color = OrangePrimaryBright
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CharcoalBorder, RoundedCornerShape(16.dp)),
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsToggleRow(
                            title = "Compilación rápida",
                            subtitle = "Usa compresión ágil y ejecuta el empaquetado sin bloquear la pantalla.",
                            checked = settings.fastCompile,
                            onCheckedChange = onFastCompileChange,
                            testTag = "switch_fast_compile"
                        )

                        SettingsToggleRow(
                            title = "Animaciones suaves",
                            subtitle = "Transiciones fluidas entre pantallas y pestañas.",
                            checked = settings.smoothAnimations,
                            onCheckedChange = onSmoothAnimationsChange,
                            testTag = "switch_smooth_animations"
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Tamaño de letra del editor", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EditorFontSize.entries.forEach { sizeOption ->
                                    val selected = settings.editorFontSize == sizeOption
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onFontSizeChange(sizeOption) },
                                        label = { Text(sizeOption.label) },
                                        modifier = Modifier.testTag("chip_font_${sizeOption.name}"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = OrangePrimary,
                                            selectedLabelColor = TextPrimary
                                        )
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Tema del editor", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EditorThemeMode.entries.forEach { mode ->
                                    val selected = settings.editorTheme == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onEditorThemeChange(mode) },
                                        label = { Text(mode.label) },
                                        modifier = Modifier.testTag("chip_theme_${mode.name}"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = OrangePrimary,
                                            selectedLabelColor = TextPrimary
                                        )
                                    )
                                }
                            }
                        }

                        SettingsToggleRow(
                            title = "Mostrar números de línea",
                            subtitle = "Se aplica al instante en el editor HTML.",
                            checked = settings.showLineNumbers,
                            onCheckedChange = onShowLineNumbersChange,
                            testTag = "switch_line_numbers"
                        )
                    }
                }

                // Sección 2: GENERAL (Pantalla 16 + Respaldo + Ayuda)
                Text(
                    text = "GENERAL",
                    style = MaterialTheme.typography.labelLarge,
                    color = OrangePrimaryBright
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CharcoalBorder, RoundedCornerShape(16.dp)),
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsToggleRow(
                            title = "Guardado automático",
                            subtitle = "Guarda cada 2 segundos en segundo plano mientras editas.",
                            checked = settings.autosaveEnabled,
                            onCheckedChange = onAutosaveEnabledChange,
                            testTag = "switch_autosave"
                        )

                        Text(
                            text = "Guarda todos tus proyectos, conversiones y clave privada de firma en un único archivo .zip para restaurarlos en este u otro teléfono.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, OrangePrimary.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                            color = OrangeContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Security,
                                    contentDescription = null,
                                    tint = OrangePrimaryBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Aviso: el respaldo contiene tu clave privada de firma. Guárdalo en un lugar seguro y no lo compartas públicamente.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary
                                )
                            }
                        }

                        Button(
                            onClick = onBackupAllClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("btn_backup_all"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                        ) {
                            Icon(Icons.Outlined.Backup, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("HACER RESPALDO DE TODO", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = onRestoreBackupClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("btn_restore_backup"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, OrangePrimary),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CharcoalSurfaceElevated,
                                contentColor = TextPrimary
                            )
                        ) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, tint = OrangePrimaryBright)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("RESTAURAR RESPALDO", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = onOpenHelpClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("btn_settings_help"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CharcoalBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CharcoalSurfaceElevated,
                                contentColor = TextPrimary
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null, tint = OrangePrimaryBright)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AYUDA Y PREGUNTAS FRECUENTES", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Sección 3: AJUSTES DE LA APP CREADA (pantalla 8)
                Text(
                    text = "AJUSTES DE LA APP CREADA",
                    style = MaterialTheme.typography.labelLarge,
                    color = OrangePrimaryBright
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CharcoalBorder, RoundedCornerShape(16.dp)),
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Orientación", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                orientations.forEach { ori ->
                                    FilterChip(
                                        selected = settings.defaultOrientation == ori,
                                        onClick = { onOrientationChange(ori) },
                                        label = { Text(ori) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = OrangePrimary,
                                            selectedLabelColor = TextPrimary
                                        )
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Color de la barra superior", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                statusColors.forEach { hex ->
                                    val c = Color(android.graphics.Color.parseColor(hex))
                                    val active = settings.statusBarColorHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(
                                                width = if (active) 3.dp else 1.dp,
                                                color = if (active) TextPrimary else CharcoalBorder,
                                                shape = CircleShape
                                            )
                                            .clickable { onStatusBarColorChange(hex) }
                                    )
                                }
                            }
                        }

                        SettingsToggleRow(
                            title = "Pantalla de carga con tu logo",
                            subtitle = "Muestra el icono brevemente al abrir la app creada.",
                            checked = settings.splashWithLogo,
                            onCheckedChange = onSplashWithLogoChange,
                            testTag = "switch_splash_logo"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextPrimary,
                checkedTrackColor = OrangePrimary,
                uncheckedTrackColor = CharcoalSurfaceHighest
            )
        )
    }
}
