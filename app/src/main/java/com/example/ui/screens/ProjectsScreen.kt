package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ConversionsRepository
import com.example.model.ActiveProject
import com.example.model.AppUsageStats
import com.example.model.ProjectFileEntry
import com.example.model.SavedProject
import com.example.ui.components.HtmlAAppLogo
import com.example.ui.components.formatApkSize
import com.example.ui.components.formatDateSpanish
import com.example.ui.theme.CharcoalBackground
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceElevated
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.OrangePrimaryBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Pantalla 10 y 14: PROYECTOS (Guardados · Archivos · Papelera de 30 días).
 * Unifica Mis Proyectos, explorador de archivos del proyecto activo/seleccionado y Papelera,
 * con buscador rápido y franja de estadísticas reales.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
    activeProjects: List<SavedProject>,
    trashedProjects: List<SavedProject>,
    stats: AppUsageStats,
    activeProject: ActiveProject? = null,
    projectFiles: List<ProjectFileEntry> = emptyList(),
    savedListState: LazyListState = rememberLazyListState(),
    filesListState: LazyListState = rememberLazyListState(),
    trashListState: LazyListState = rememberLazyListState(),
    onSelectProjectForFiles: (SavedProject) -> Unit = {},
    onCreateProjectFile: (String) -> Unit = {},
    onImportExternalFile: () -> Unit = {},
    onRenameProjectFile: (ProjectFileEntry, String) -> Unit = { _, _ -> },
    onDeleteProjectFile: (ProjectFileEntry) -> Unit = {},
    onOpenProject: (SavedProject) -> Unit,
    onDuplicateProject: (SavedProject) -> Unit,
    onExportProjectZip: (SavedProject) -> Unit,
    onShareProjectZip: (SavedProject) -> Unit,
    onMoveToTrash: (SavedProject) -> Unit,
    onRestoreFromTrash: (SavedProject) -> Unit,
    onDeleteForever: (SavedProject) -> Unit,
    onEmptyTrash: () -> Unit,
    onImportProjectZip: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var pendingDeleteForever by remember { mutableStateOf<SavedProject?>(null) }
    var confirmEmptyTrash by remember { mutableStateOf(false) }

    val filteredActive = remember(activeProjects, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) activeProjects else activeProjects.filter { it.name.lowercase().contains(q) }
    }
    val filteredFiles = remember(projectFiles, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) projectFiles else projectFiles.filter { it.relativePath.lowercase().contains(q) }
    }
    val filteredTrash = remember(trashedProjects, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) trashedProjects else trashedProjects.filter { it.name.lowercase().contains(q) }
    }

    Scaffold(
        containerColor = CharcoalBackground,
        contentWindowInsets = if (onBack != null) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "MIS PROYECTOS",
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
                actions = {
                    TextButton(onClick = onImportProjectZip) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = OrangePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Importar ZIP", color = OrangePrimaryBright)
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
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .border(1.dp, OrangePrimary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .testTag("stats_banner"),
                    color = OrangeContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BarChart,
                            contentDescription = null,
                            tint = OrangePrimaryBright,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${stats.totalConversions} apps creadas · ${stats.totalSavedProjects} proyectos · ${formatApkSize(stats.totalBytesUsed)} usados",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                    }
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = CharcoalSurface,
                    contentColor = OrangePrimary,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = OrangePrimary
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("tab_projects_saved"),
                        text = { Text("Guardados (${activeProjects.size})") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("tab_projects_files"),
                        text = { Text("Archivos") }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.testTag("tab_trash"),
                        text = { Text("Papelera (${trashedProjects.size})") }
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = when (selectedTab) {
                                1 -> "Buscar en archivos..."
                                2 -> "Buscar en papelera..."
                                else -> "Buscar proyecto..."
                            },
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

                when (selectedTab) {
                    0 -> {
                        if (filteredActive.isEmpty()) {
                            EmptyProjectsNotice(
                                title = if (searchQuery.isBlank()) "Sin proyectos guardados" else "Sin resultados",
                                subtitle = if (searchQuery.isBlank()) {
                                    "Cada proyecto que editas o importas se guarda aquí automáticamente con su carpeta de archivos."
                                } else {
                                    "Prueba con otro nombre de proyecto."
                                }
                            )
                        } else {
                            LazyColumn(
                                state = savedListState,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filteredActive, key = { it.id }) { project ->
                                    ActiveProjectCard(
                                        project = project,
                                        onOpen = { onOpenProject(project) },
                                        onDuplicate = { onDuplicateProject(project) },
                                        onExportZip = { onExportProjectZip(project) },
                                        onShareZip = { onShareProjectZip(project) },
                                        onTrash = { onMoveToTrash(project) }
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        if (activeProjects.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(activeProjects, key = { "chip_${it.id}" }) { proj ->
                                    val isCurrent = activeProject?.workspaceId == proj.id
                                    FilterChip(
                                        selected = isCurrent,
                                        onClick = { onSelectProjectForFiles(proj) },
                                        label = {
                                            Text(
                                                proj.name,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = OrangePrimary,
                                            selectedLabelColor = TextPrimary
                                        )
                                    )
                                }
                            }
                        }
                        ProjectFilesListContent(
                            files = filteredFiles,
                            onCreateFile = onCreateProjectFile,
                            onImportExternalFile = onImportExternalFile,
                            onRenameFile = onRenameProjectFile,
                            onDeleteFile = onDeleteProjectFile,
                            listState = filesListState,
                            hasActiveProject = activeProject != null,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    else -> {
                        if (filteredTrash.isEmpty()) {
                            EmptyProjectsNotice(
                                title = "La papelera está vacía",
                                subtitle = "Los proyectos que envíes a la papelera se conservan 30 días antes de eliminarse automáticamente."
                            )
                        } else {
                            LazyColumn(
                                state = trashListState,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item(key = "trash_header") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Se borran definitivamente a los 30 días",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary
                                        )
                                        TextButton(
                                            onClick = { confirmEmptyTrash = true },
                                            modifier = Modifier.testTag("btn_empty_trash")
                                        ) {
                                            Text("Vaciar papelera", color = ErrorRed, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                items(filteredTrash, key = { it.id }) { project ->
                                    TrashedProjectCard(
                                        project = project,
                                        onRestore = { onRestoreFromTrash(project) },
                                        onDeleteForever = { pendingDeleteForever = project }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteForever?.let { project ->
        AlertDialog(
            onDismissRequest = { pendingDeleteForever = null },
            containerColor = CharcoalSurface,
            title = { Text("Borrar para siempre", color = TextPrimary) },
            text = {
                Text(
                    "¿Eliminar «${project.name}» de forma permanente? Esta acción no se puede deshacer.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteForever(project)
                    pendingDeleteForever = null
                }) {
                    Text("Eliminar", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteForever = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    if (confirmEmptyTrash) {
        AlertDialog(
            onDismissRequest = { confirmEmptyTrash = false },
            containerColor = CharcoalSurface,
            title = { Text("Vaciar papelera", color = TextPrimary) },
            text = {
                Text(
                    "¿Eliminar permanentemente los ${trashedProjects.size} proyectos de la papelera?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onEmptyTrash()
                    confirmEmptyTrash = false
                }) {
                    Text("Vaciar todo", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmptyTrash = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ActiveProjectCard(
    project: SavedProject,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onExportZip: () -> Unit,
    onShareZip: () -> Unit,
    onTrash: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CharcoalBorder, RoundedCornerShape(16.dp))
            .testTag("project_card_${project.id}"),
        color = CharcoalSurface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CharcoalSurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    HtmlAAppLogo(size = 30.dp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatDateSpanish(project.updatedAtMillis)} · ${formatApkSize(project.sizeBytes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Button(
                    onClick = onOpen,
                    modifier = Modifier.height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Abrir", style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDuplicate,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CharcoalBorder),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Duplicar", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onExportZip,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CharcoalBorder),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.Outlined.Archive, contentDescription = null, tint = OrangePrimaryBright, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ZIP", color = OrangePrimaryBright, style = MaterialTheme.typography.labelMedium)
                }
                IconButton(
                    onClick = onShareZip,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CharcoalSurfaceElevated)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = "Compartir proyecto ZIP", tint = TextPrimary)
                }
                IconButton(
                    onClick = onTrash,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CharcoalSurfaceElevated)
                        .testTag("btn_trash_${project.id}")
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Enviar a la papelera", tint = ErrorRed)
                }
            }
        }
    }
}

@Composable
private fun TrashedProjectCard(
    project: SavedProject,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val deletedAt = project.deletedAtMillis ?: System.currentTimeMillis()
    val remainingDays = ((deletedAt + ConversionsRepository.TRASH_RETENTION_MILLIS - System.currentTimeMillis()) / (24L * 60L * 60L * 1000L))
        .coerceIn(0L, 30L)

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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Quedan $remainingDays días · ${formatApkSize(project.sizeBytes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
            OutlinedButton(
                onClick = onRestore,
                modifier = Modifier.height(44.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.6f)),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Outlined.RestoreFromTrash, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Recuperar", color = EmeraldSuccess, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
                onClick = onDeleteForever,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CharcoalSurfaceElevated)
            ) {
                Icon(Icons.Outlined.DeleteForever, contentDescription = "Borrar para siempre", tint = ErrorRed)
            }
        }
    }
}

@Composable
private fun EmptyProjectsNotice(title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
