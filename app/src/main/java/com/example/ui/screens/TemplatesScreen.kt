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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BuiltInCatalogs
import com.example.model.CodeSnippet
import com.example.model.ReadyTemplate
import com.example.ui.components.AssetPreviewImage
import com.example.ui.theme.CharcoalBackground
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.OrangePrimaryBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Pantalla 6, 14 y 15: PLANTILLAS (Plantillas Listas + Fragmentos + Desde una Web).
 * Cada tarjeta de plantilla muestra una FOTO REAL recortada al contenedor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen(
    onSelectTemplate: (ReadyTemplate) -> Unit,
    onCreateFromSnippet: (CodeSnippet, String?) -> Unit = { _, _ -> },
    isWebDownloading: Boolean = false,
    onWebDownloadClick: (String) -> Unit = {},
    onCancelWebDownload: () -> Unit = {},
    templatesGridState: LazyGridState = rememberLazyGridState(),
    snippetsGridState: LazyGridState = rememberLazyGridState(),
    showSubSections: Boolean = true,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    var selectedSection by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var whatsappTargetSnippet by remember { mutableStateOf<CodeSnippet?>(null) }
    var phoneInput by remember { mutableStateOf("1809") }

    val filteredTemplates = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) BuiltInCatalogs.READY_TEMPLATES
        else BuiltInCatalogs.READY_TEMPLATES.filter {
            it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
        }
    }

    val filteredSnippets = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) BuiltInCatalogs.CODE_SNIPPETS
        else BuiltInCatalogs.CODE_SNIPPETS.filter {
            it.title.lowercase().contains(q) || it.description.lowercase().contains(q)
        }
    }

    val bodyContent: @Composable (PaddingValues) -> Unit = { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CharcoalBackground)
        ) {
            if (showSubSections) {
                TabRow(
                    selectedTabIndex = selectedSection,
                    containerColor = CharcoalSurface,
                    contentColor = OrangePrimary,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedSection]),
                            color = OrangePrimary
                        )
                    }
                ) {
                    Tab(
                        selected = selectedSection == 0,
                        onClick = { selectedSection = 0 },
                        modifier = Modifier.testTag("tab_templates_list"),
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.AutoAwesomeMosaic, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Plantillas")
                            }
                        }
                    )
                    Tab(
                        selected = selectedSection == 1,
                        onClick = { selectedSection = 1 },
                        modifier = Modifier.testTag("tab_templates_snippets"),
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Extension, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Fragmentos")
                            }
                        }
                    )
                    Tab(
                        selected = selectedSection == 2,
                        onClick = { selectedSection = 2 },
                        modifier = Modifier.testTag("tab_templates_web"),
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Desde Web")
                            }
                        }
                    )
                }
            }

            if (selectedSection != 2) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = if (selectedSection == 0) "Buscar plantilla..." else "Buscar fragmento...",
                            color = TextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = TextSecondary)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Limpiar búsqueda", tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OrangePrimary,
                        unfocusedBorderColor = CharcoalBorder,
                        focusedContainerColor = CharcoalSurface,
                        unfocusedContainerColor = CharcoalSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            when (selectedSection) {
                0 -> {
                    LazyVerticalGrid(
                        state = templatesGridState,
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("templates_grid"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredTemplates, key = { it.id }) { tpl ->
                            TemplatePhotoCard(
                                template = tpl,
                                onSelect = { onSelectTemplate(tpl) }
                            )
                        }
                    }
                }
                1 -> {
                    SnippetsGridContent(
                        snippets = filteredSnippets,
                        actionLabel = "USAR EN APP",
                        gridState = snippetsGridState,
                        modifier = Modifier.fillMaxSize(),
                        onSnippetAction = { snippet ->
                            if (snippet.requiresPhoneInput) {
                                whatsappTargetSnippet = snippet
                            } else {
                                onCreateFromSnippet(snippet, null)
                            }
                        }
                    )
                }
                else -> {
                    WebImportContent(
                        isDownloading = isWebDownloading,
                        onDownloadClick = onWebDownloadClick,
                        onCancelDownload = onCancelWebDownload,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    Scaffold(
        containerColor = CharcoalBackground,
        contentWindowInsets = if (onBack != null) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = when (selectedSection) {
                                1 -> "FRAGMENTOS LISTOS"
                                2 -> "DESDE UNA WEB"
                                else -> "PLANTILLAS LISTAS"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = when (selectedSection) {
                                1 -> "Piezas listas con vista real del resultado"
                                2 -> "Descarga cualquier sitio para editar sin conexión"
                                else -> "Empieza con un diseño completo sin escribir código"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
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
        bodyContent(innerPadding)
    }

    whatsappTargetSnippet?.let { snippet ->
        WhatsAppPhonePromptDialog(
            phoneInput = phoneInput,
            onPhoneChange = { phoneInput = it },
            onConfirm = {
                onCreateFromSnippet(snippet, phoneInput)
                whatsappTargetSnippet = null
            },
            onDismiss = { whatsappTargetSnippet = null }
        )
    }
}

@Composable
private fun TemplatePhotoCard(
    template: ReadyTemplate,
    onSelect: () -> Unit
) {
    val accent = Color(template.accentColorHex)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CharcoalBorder, RoundedCornerShape(18.dp))
            .testTag("template_card_${template.id}"),
        color = CharcoalSurface,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Foto real recortada a la tarjeta (pantalla 15)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            ) {
                AssetPreviewImage(
                    assetPath = template.previewAssetPath,
                    contentDescription = "Foto de plantilla ${template.title}",
                    accentTint = accent,
                    targetWidthPx = 600,
                    targetHeightPx = 450,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, CharcoalSurface.copy(alpha = 0.72f))
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(CharcoalBackground.copy(alpha = 0.78f))
                        .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Lista",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrangePrimaryBright
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Text(
                    text = template.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = template.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onSelect,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("btn_use_template_${template.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                ) {
                    Text("USAR", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
