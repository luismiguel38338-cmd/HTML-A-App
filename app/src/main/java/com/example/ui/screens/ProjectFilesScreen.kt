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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Css
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Javascript
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ProjectFileEntry
import com.example.ui.components.formatApkSize
import com.example.ui.theme.CharcoalBackground
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.SyntaxAttribute
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Pantalla 5: ARCHIVOS DEL PROYECTO
 * Muestra index.html, estilos, scripts, carpetas e imágenes del espacio de trabajo actual.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectFilesScreen(
    files: List<ProjectFileEntry>,
    onCreateFile: (String) -> Unit,
    onImportExternalFile: () -> Unit,
    onRenameFile: (ProjectFileEntry, String) -> Unit,
    onDeleteFile: (ProjectFileEntry) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showNewDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = CharcoalBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "ARCHIVOS DEL PROYECTO",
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
        },
        bottomBar = {
            val totalBytes = remember(files) { files.sumOf { it.sizeBytes } }
            Surface(
                color = CharcoalSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onImportExternalFile,
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Outlined.UploadFile, contentDescription = null, tint = OrangePrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Añadir archivo", color = TextPrimary)
                        }
                        Button(
                            onClick = { showNewDialog = true },
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("NUEVO ARCHIVO")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Espacio del proyecto: ${formatApkSize(totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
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
            ProjectFilesListContent(
                files = files,
                onCreateFile = onCreateFile,
                onImportExternalFile = onImportExternalFile,
                onRenameFile = onRenameFile,
                onDeleteFile = onDeleteFile,
                showActionHeader = false,
                externalShowNewDialog = showNewDialog,
                onDismissExternalNewDialog = { showNewDialog = false },
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
            )
        }
    }
}

@Composable
fun ProjectFilesListContent(
    files: List<ProjectFileEntry>,
    onCreateFile: (String) -> Unit,
    onImportExternalFile: () -> Unit,
    onRenameFile: (ProjectFileEntry, String) -> Unit,
    onDeleteFile: (ProjectFileEntry) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    showActionHeader: Boolean = true,
    hasActiveProject: Boolean = true,
    externalShowNewDialog: Boolean = false,
    onDismissExternalNewDialog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var internalShowNewDialog by remember { mutableStateOf(false) }
    val showNewDialog = externalShowNewDialog || internalShowNewDialog
    var newFileName by remember { mutableStateOf("estilos.css") }
    var renameTarget by remember { mutableStateOf<ProjectFileEntry?>(null) }
    var renameValue by remember { mutableStateOf("") }
    val totalBytes = remember(files) { files.sumOf { it.sizeBytes } }

    Column(modifier = modifier) {
        if (showActionHeader && hasActiveProject) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onImportExternalFile,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, tint = OrangePrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Añadir", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = { internalShowNewDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("btn_new_project_file"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nuevo archivo", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (!hasActiveProject || files.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (!hasActiveProject) {
                        "Abre o selecciona un proyecto para ver y editar sus archivos locales (HTML, CSS, JS e imágenes)."
                    } else {
                        "Este proyecto aún no tiene archivos visibles."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("project_files_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(files, key = { it.absolutePath }) { entry ->
                    var menuOpen by remember { mutableStateOf(false) }
                    val lower = entry.name.lowercase()
                    val (badgeColor, icon) = when {
                        entry.isDirectory -> Color(0xFFEAB308) to Icons.Outlined.Folder
                        lower.endsWith(".html") || lower.endsWith(".htm") -> OrangePrimary to Icons.Outlined.Code
                        lower.endsWith(".css") -> SyntaxAttribute to Icons.Outlined.Css
                        lower.endsWith(".js") -> Color(0xFFFACC15) to Icons.Outlined.Javascript
                        lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp") -> Color(0xFF22C55E) to Icons.Outlined.Image
                        else -> TextSecondary to Icons.Outlined.InsertDriveFile
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CharcoalBorder, RoundedCornerShape(14.dp)),
                        color = CharcoalSurface,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(badgeColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = badgeColor)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.relativePath, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = if (entry.isDirectory) "Carpeta" else formatApkSize(entry.sizeBytes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            if (!entry.name.equals("index.html", ignoreCase = true)) {
                                Box {
                                    IconButton(onClick = { menuOpen = true }) {
                                        Icon(Icons.Outlined.MoreVert, contentDescription = "Opciones", tint = TextSecondary)
                                    }
                                    DropdownMenu(
                                        expanded = menuOpen,
                                        onDismissRequest = { menuOpen = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Renombrar") },
                                            onClick = {
                                                menuOpen = false
                                                renameTarget = entry
                                                renameValue = entry.name
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Borrar", color = ErrorRed) },
                                            onClick = {
                                                menuOpen = false
                                                onDeleteFile(entry)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "files_total_footer") {
                    Text(
                        text = "Espacio del proyecto: ${formatApkSize(totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )
                }
            }
        }
    }

    if (showNewDialog) {
        AlertDialog(
            onDismissRequest = {
                internalShowNewDialog = false
                onDismissExternalNewDialog()
            },
            containerColor = CharcoalSurface,
            title = { Text("Nuevo archivo", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newFileName,
                    onValueChange = { newFileName = it },
                    label = { Text("Nombre (ej. estilos.css o app.js)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateFile(newFileName)
                        internalShowNewDialog = false
                        onDismissExternalNewDialog()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                ) {
                    Text("Crear")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        internalShowNewDialog = false
                        onDismissExternalNewDialog()
                    }
                ) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = CharcoalSurface,
            title = { Text("Renombrar archivo", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = renameValue,
                    onValueChange = { renameValue = it },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameFile(target, renameValue)
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}
