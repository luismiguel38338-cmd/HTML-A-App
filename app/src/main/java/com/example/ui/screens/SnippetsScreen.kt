package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.ContactMail
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BuiltInCatalogs
import com.example.model.CodeSnippet
import com.example.ui.components.AssetPreviewImage
import com.example.ui.theme.CharcoalBackground
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Pantalla 9 y 15: FRAGMENTOS DE CÓDIGO
 * Cuadrícula de 6 piezas HTML/CSS/JS listas en español con miniatura real de cómo queda
 * cada pieza además de su icono, para insertar en la posición del cursor o crear proyecto.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnippetsScreen(
    onInsertSnippet: (CodeSnippet, String?) -> Unit,
    onBack: () -> Unit,
    actionLabel: String = "INSERTAR"
) {
    BackHandler(onBack = onBack)

    var whatsappTargetSnippet by remember { mutableStateOf<CodeSnippet?>(null) }
    var phoneInput by remember { mutableStateOf("1809") }

    Scaffold(
        containerColor = CharcoalBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "FRAGMENTOS DE CÓDIGO",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Toca $actionLabel y se agrega en tu proyecto.",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver al editor",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface)
            )
        }
    ) { innerPadding ->
        SnippetsGridContent(
            snippets = BuiltInCatalogs.CODE_SNIPPETS,
            actionLabel = actionLabel,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            onSnippetAction = { snippet ->
                if (snippet.requiresPhoneInput) {
                    whatsappTargetSnippet = snippet
                } else {
                    onInsertSnippet(snippet, null)
                }
            }
        )
    }

    whatsappTargetSnippet?.let { snippet ->
        WhatsAppPhonePromptDialog(
            phoneInput = phoneInput,
            onPhoneChange = { phoneInput = it },
            onConfirm = {
                onInsertSnippet(snippet, phoneInput)
                whatsappTargetSnippet = null
            },
            onDismiss = { whatsappTargetSnippet = null }
        )
    }
}

@Composable
fun SnippetsGridContent(
    snippets: List<CodeSnippet>,
    actionLabel: String = "INSERTAR",
    gridState: LazyGridState = rememberLazyGridState(),
    modifier: Modifier = Modifier,
    onSnippetAction: (CodeSnippet) -> Unit
) {
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(2),
        modifier = modifier.testTag("snippets_grid"),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(snippets, key = { it.id }) { snippet ->
            SnippetCard(
                snippet = snippet,
                actionLabel = actionLabel,
                onInsertClick = { onSnippetAction(snippet) }
            )
        }
    }
}

@Composable
fun WhatsAppPhonePromptDialog(
    phoneInput: String,
    onPhoneChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Text(
                text = "Número de WhatsApp",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Escribe el número con código de país (sin signos + ni espacios) para generar el enlace wa.me listo:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { onPhoneChange(it.filter { ch -> ch.isDigit() || ch == '+' }) },
                    placeholder = { Text("Ej. 18095550123", color = TextMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OrangePrimary,
                        unfocusedBorderColor = CharcoalBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_whatsapp_phone")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
            ) {
                Text("Insertar enlace", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun SnippetCard(
    snippet: CodeSnippet,
    actionLabel: String,
    onInsertClick: () -> Unit
) {
    val accent = Color(snippet.accentColorHex)
    val icon: ImageVector = when (snippet.id) {
        "whatsapp" -> Icons.Outlined.Chat
        "contact_form" -> Icons.Outlined.ContactMail
        "photo_gallery" -> Icons.Outlined.Collections
        "music_player" -> Icons.Outlined.MusicNote
        "location_map" -> Icons.Outlined.LocationOn
        else -> Icons.Outlined.Menu
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CharcoalBorder, RoundedCornerShape(18.dp))
            .testTag("snippet_card_${snippet.id}"),
        color = CharcoalSurface,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Miniatura real de cómo queda la pieza + insignia del icono
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .testTag("snippet_preview_${snippet.id}")
            ) {
                AssetPreviewImage(
                    assetPath = snippet.previewAssetPath,
                    contentDescription = "Vista previa de ${snippet.title}",
                    accentTint = accent,
                    targetWidthPx = 480,
                    targetHeightPx = 280,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(CharcoalBackground.copy(alpha = 0.85f))
                        .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = snippet.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = snippet.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onInsertClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("btn_insert_${snippet.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrangePrimary,
                        contentColor = TextPrimary
                    )
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
