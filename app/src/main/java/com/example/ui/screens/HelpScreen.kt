package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BuiltInCatalogs
import com.example.ui.theme.CharcoalBackground
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceElevated
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.OrangePrimaryBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Sección de AYUDA DENTRO DE LA APP (función 11):
 *  - «Crea tu primera app»: guía paso a paso ilustrada con miniaturas de las propias pantallas.
 *  - «Preguntas frecuentes»: permiso de instalación, clave de firma y descargas web.
 *  - Proyecto de ejemplo completo y comentado «Hola App» listo para abrir, editar y convertir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(
    onOpenHolaAppExample: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = CharcoalBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "AYUDA Y GUÍA",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = TextPrimary
                        )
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
                // Tarjeta destacada: Proyecto de ejemplo «Hola App»
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OrangePrimary.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Proyecto de ejemplo: «Hola App»",
                            style = MaterialTheme.typography.titleLarge,
                            color = OrangePrimaryBright
                        )
                        Text(
                            text = "Abre un proyecto HTML, CSS y JavaScript completo y comentado en español para probar el editor, la vista previa en 3 tamaños y convertirlo en un APK real.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Button(
                            onClick = onOpenHolaAppExample,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("btn_open_hola_app"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ABRIR PROYECTO «HOLA APP»", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Guía paso a paso ilustrada con miniaturas de las pantallas
                Text(
                    text = "CREA TU PRIMERA APP",
                    style = MaterialTheme.typography.labelLarge,
                    color = OrangePrimaryBright
                )

                GuideStepWithScreenMock(
                    stepNumber = 1,
                    screenLabel = "1 · INICIO",
                    title = "Pega tu HTML, importa un ZIP o usa una plantilla",
                    description = "Toca PEGAR CÓDIGO HTML, IMPORTAR ARCHIVO O ZIP, o elige una plantilla lista para empezar sin escribir código.",
                    icon = Icons.Outlined.ContentPaste
                )
                GuideStepWithScreenMock(
                    stepNumber = 2,
                    screenLabel = "2 · EDITOR Y PREVIA",
                    title = "Edita, inserta fragmentos y prueba en 3 tamaños",
                    description = "Usa el Editor con autoguardado cada 2 segundos, agrega botones de WhatsApp o formularios desde Fragmentos y verifica el diseño en Teléfono, Tableta y Horizontal.",
                    icon = Icons.Outlined.Code
                )
                GuideStepWithScreenMock(
                    stepNumber = 3,
                    screenLabel = "3 · DATOS DE TU APP",
                    title = "Pon nombre, elige un icono y configura",
                    description = "Escribe el nombre de tu app, elige uno de los 12 iconos vectoriales o recorta una foto propia, y pulsa CREAR APLICACIÓN.",
                    icon = Icons.Outlined.Build
                )
                GuideStepWithScreenMock(
                    stepNumber = 4,
                    screenLabel = "4 · ¡TU APP ESTÁ LISTA!",
                    title = "Guarda o comparte tu APK firmado",
                    description = "Tu APK queda compilado y firmado con tu clave privada. Guárdalo en Descargas o compártelo para abrirlo en cualquier Android 7.0+.",
                    icon = Icons.Rounded.CheckCircle,
                    accentGreen = true
                )

                // Preguntas frecuentes
                Text(
                    text = "PREGUNTAS FRECUENTES",
                    style = MaterialTheme.typography.labelLarge,
                    color = OrangePrimaryBright
                )

                BuiltInCatalogs.FAQ_ITEMS.forEach { item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CharcoalBorder, RoundedCornerShape(16.dp)),
                        color = CharcoalSurface,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.question,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = item.answer,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideStepWithScreenMock(
    stepNumber: Int,
    screenLabel: String,
    title: String,
    description: String,
    icon: ImageVector,
    accentGreen: Boolean = false
) {
    val accent = if (accentGreen) EmeraldSuccess else OrangePrimary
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
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Miniatura visual estilizada de la pantalla correspondiente
            Column(
                modifier = Modifier
                    .width(74.dp)
                    .height(112.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CharcoalBackground)
                    .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$stepNumber",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(CharcoalSurfaceElevated)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = screenLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}
