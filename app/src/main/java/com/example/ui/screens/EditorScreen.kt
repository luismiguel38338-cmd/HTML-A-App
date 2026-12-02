package com.example.ui.screens

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.TabletAndroid
import androidx.compose.material.icons.outlined.Visibility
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.AppSettings
import com.example.model.PreviewDeviceMode
import com.example.ui.MainViewModel
import com.example.ui.theme.CharcoalBackground
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceElevated
import com.example.ui.theme.CharcoalSurfaceHighest
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.OrangePrimaryBright
import com.example.ui.theme.SyntaxAttribute
import com.example.ui.theme.SyntaxBracket
import com.example.ui.theme.SyntaxComment
import com.example.ui.theme.SyntaxString
import com.example.ui.theme.SyntaxTag
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Pantalla 2: EDITOR HTML optimizado para archivos grandes.
 *  - Números de línea renderizados en un único nodo Text sincronizado.
 *  - Resaltador de sintaxis de una sola pasada O(n) con caché y límite por bloques para 0 tirones.
 *  - Autoguardado respetando preferencias, acceso rápido a Fragmentos y Archivos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    editorValue: TextFieldValue,
    localFileCount: Int,
    autosaveLabel: String?,
    settings: AppSettings,
    onValueChange: (TextFieldValue) -> Unit,
    onReplaceHtml: (String) -> Unit,
    onOpenSnippets: () -> Unit,
    onOpenFiles: () -> Unit,
    onBack: () -> Unit,
    onPreviewClick: () -> Unit,
    onConvertClick: () -> Unit
) {
    BackHandler(onBack = onBack)

    val clipboardManager = LocalClipboardManager.current
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()
    val toolsScroll = rememberScrollState()

    val html = editorValue.text
    val lineCount = remember(html) {
        var count = 1
        for (i in html.indices) {
            if (html[i] == '\n') count++
        }
        count
    }
    val lineNumbersText = remember(lineCount) {
        buildString(lineCount * 4) {
            for (i in 1..lineCount) {
                if (i > 1) append('\n')
                append(i)
            }
        }
    }

    val editorBg = Color(settings.editorTheme.bgHex)
    val gutterBg = Color(settings.editorTheme.gutterHex)

    val syntaxTransformation = remember { HtmlSyntaxVisualTransformation() }
    val codeTextStyle = remember(settings.editorFontSize) {
        TextStyle(
            fontFamily = MonoFontFamily,
            fontSize = settings.editorFontSize.fontSizeSp.sp,
            lineHeight = settings.editorFontSize.lineHeightSp.sp,
            color = TextPrimary
        )
    }

    Scaffold(
        containerColor = CharcoalBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.editor_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        if (localFileCount > 1) {
                            Text(
                                text = "$localFileCount arch.",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrangePrimaryBright,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(CharcoalSurfaceElevated)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                },
                actions = {
                    if (!autosaveLabel.isNullOrBlank()) {
                        val isSaved = autosaveLabel.contains("✓")
                        Text(
                            text = autosaveLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSaved) EmeraldSuccess else TextSecondary,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("label_autosave")
                        )
                    }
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
            Surface(
                color = CharcoalSurface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, CharcoalBorder)
                            .horizontalScroll(toolsScroll)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TextButton(
                            onClick = onOpenSnippets,
                            modifier = Modifier.testTag("btn_open_snippets"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Extension,
                                contentDescription = null,
                                tint = OrangePrimaryBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Fragmentos",
                                color = OrangePrimaryBright,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        TextButton(
                            onClick = onOpenFiles,
                            modifier = Modifier.testTag("btn_open_files"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Folder,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Archivos", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                        }

                        TextButton(
                            onClick = {
                                val pasted = clipboardManager.getText()?.text
                                if (!pasted.isNullOrBlank()) onReplaceHtml(pasted)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentPaste,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pegar", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                        }

                        TextButton(
                            onClick = { onReplaceHtml(MainViewModel.DEFAULT_HTML_TEMPLATE) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Plantilla", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                        }

                        TextButton(
                            onClick = { onReplaceHtml("") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Limpiar", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onPreviewClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("btn_preview"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CharcoalSurfaceHighest,
                                contentColor = TextPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_preview),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Button(
                            onClick = onConvertClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("btn_convert"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OrangePrimary,
                                contentColor = TextPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoFixHigh,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_convert),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(editorBg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(vScroll)
            ) {
                if (settings.showLineNumbers) {
                    // Un único nodo Text para miles de líneas con coste mínimo de composición
                    Box(
                        modifier = Modifier
                            .background(gutterBg)
                            .padding(vertical = 14.dp, horizontal = 10.dp)
                            .testTag("editor_line_numbers"),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        Text(
                            text = lineNumbersText,
                            style = codeTextStyle.copy(color = TextMuted),
                            textAlign = TextAlign.End
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(CharcoalBorder)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll)
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    if (html.isEmpty()) {
                        Text(
                            text = "Pega o escribe aquí tu código HTML...",
                            style = codeTextStyle.copy(color = TextMuted)
                        )
                    }
                    BasicTextField(
                        value = editorValue,
                        onValueChange = onValueChange,
                        textStyle = codeTextStyle,
                        cursorBrush = SolidColor(OrangePrimary),
                        visualTransformation = syntaxTransformation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("html_code_editor")
                    )
                }
            }
        }
    }
}

/**
 * Pantalla 11: VISTA PREVIA EN 3 TAMAÑOS (sin recargas automáticas).
 * Solo carga al abrir y cuando el usuario toca RECARGAR; cambiar entre Teléfono / Tableta /
 * Horizontal reajusta el marco sin recargar la página ni perder estado del WebView.
 */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HtmlPreviewScreen(
    workspacePath: String,
    htmlContent: String,
    deviceMode: PreviewDeviceMode,
    onDeviceModeChange: (PreviewDeviceMode) -> Unit,
    onConvertClick: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var reloadNonce by remember { mutableIntStateOf(0) }
    val lastLoadedNonceRef = remember { intArrayOf(-1) }

    Scaffold(
        containerColor = CharcoalBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.action_preview),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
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
                actions = {
                    IconButton(
                        onClick = { reloadNonce++ },
                        modifier = Modifier.testTag("btn_preview_reload_top")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Recargar vista previa",
                            tint = OrangePrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CharcoalSurface)
            )
        },
        bottomBar = {
            Surface(
                color = CharcoalSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { reloadNonce++ },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("btn_preview_reload"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CharcoalBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CharcoalSurfaceElevated,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("RECARGAR", style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = onConvertClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("btn_preview_convert"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrangePrimary,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CONVERTIR", style = MaterialTheme.typography.labelLarge)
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CharcoalSurface)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                PreviewDeviceMode.entries.forEach { mode ->
                    val selected = deviceMode == mode
                    val modeIcon = when (mode) {
                        PreviewDeviceMode.PHONE -> Icons.Outlined.PhoneAndroid
                        PreviewDeviceMode.TABLET -> Icons.Outlined.TabletAndroid
                        PreviewDeviceMode.LANDSCAPE -> Icons.Outlined.ScreenRotation
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { onDeviceModeChange(mode) },
                        label = { Text(mode.label) },
                        leadingIcon = {
                            Icon(modeIcon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("chip_preview_${mode.name}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OrangePrimary,
                            selectedLabelColor = TextPrimary,
                            selectedLeadingIconColor = TextPrimary
                        )
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF0A0C10))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                val maxAvailW = maxWidth
                val maxAvailH = maxHeight
                val targetWidth = deviceMode.widthDp.dp
                val zoomPercent: Int
                val frameModifier = when (deviceMode) {
                    PreviewDeviceMode.PHONE -> {
                        val fitScale = (maxAvailW / targetWidth).coerceAtMost(1f)
                        zoomPercent = (fitScale * 100).toInt()
                        Modifier
                            .width(targetWidth * fitScale)
                            .fillMaxHeight()
                    }
                    PreviewDeviceMode.TABLET -> {
                        val fitScale = (maxAvailW / targetWidth).coerceAtMost(1f)
                        zoomPercent = (fitScale * 100).toInt()
                        Modifier
                            .width(targetWidth * fitScale)
                            .fillMaxHeight()
                    }
                    PreviewDeviceMode.LANDSCAPE -> {
                        val targetH = (deviceMode.heightDp ?: 360).dp
                        val scaleW = maxAvailW / targetWidth
                        val scaleH = maxAvailH / targetH
                        val fitScale = minOf(scaleW, scaleH).coerceAtMost(1f)
                        zoomPercent = (fitScale * 100).toInt()
                        Modifier
                            .width(targetWidth * fitScale)
                            .height(targetH * fitScale)
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = when (deviceMode) {
                            PreviewDeviceMode.PHONE -> "Teléfono · 360 dp (escala $zoomPercent%)"
                            PreviewDeviceMode.TABLET -> "Tableta · 800 dp (escala $zoomPercent%)"
                            PreviewDeviceMode.LANDSCAPE -> "Horizontal · 800 × 360 dp (escala $zoomPercent%)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Box(
                        modifier = frameModifier
                            .clip(RoundedCornerShape(18.dp))
                            .border(2.dp, CharcoalBorder, RoundedCornerShape(18.dp))
                            .background(Color.White)
                    ) {
                        AndroidView(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("webview_preview"),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    settings.apply {
                                        javaScriptEnabled = true
                                        domStorageEnabled = true
                                        allowFileAccess = true
                                        useWideViewPort = true
                                        loadWithOverviewMode = true
                                        cacheMode = WebSettings.LOAD_DEFAULT
                                    }
                                    webChromeClient = WebChromeClient()
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean = false
                                    }
                                    lastLoadedNonceRef[0] = reloadNonce
                                    loadDataWithBaseURL(
                                        "file://$workspacePath/",
                                        htmlContent,
                                        "text/html",
                                        "UTF-8",
                                        null
                                    )
                                }
                            },
                            update = { webView ->
                                webView.setInitialScale(zoomPercent)
                                // Solo recargar cuando el usuario pulsa RECARGAR explícitamente
                                if (lastLoadedNonceRef[0] != reloadNonce) {
                                    lastLoadedNonceRef[0] = reloadNonce
                                    webView.loadDataWithBaseURL(
                                        "file://$workspacePath/",
                                        htmlContent,
                                        "text/html",
                                        "UTF-8",
                                        null
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Resaltador HTML rápido en una sola pasada O(n) con caché del último texto
 * y presupuesto por bloques (máx. 24 000 caracteres coloreados) para mantener el editor
 * a 60 fps incluso al abrir o editar proyectos grandes.
 */
class HtmlSyntaxVisualTransformation : VisualTransformation {

    private var cachedRaw: String? = null
    private var cachedResult: TransformedText? = null

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (cachedRaw == raw && cachedResult != null) {
            return cachedResult!!
        }

        val scanLimit = raw.length.coerceAtMost(MAX_HIGHLIGHT_CHARS)
        val highlighted = buildAnnotatedString {
            append(raw)
            var i = 0
            while (i < scanLimit) {
                val c = raw[i]
                if (c == '<') {
                    // Comentario <!-- ... -->
                    if (i + 3 < scanLimit && raw[i + 1] == '!' && raw[i + 2] == '-' && raw[i + 3] == '-') {
                        val closeIdx = raw.indexOf("-->", i + 4)
                        val end = if (closeIdx >= 0) (closeIdx + 3).coerceAtMost(scanLimit) else scanLimit
                        addStyle(SpanStyle(color = SyntaxComment), i, end)
                        i = end
                        continue
                    }

                    // Etiqueta de apertura o cierre <tag ...> o </tag>
                    val isClosing = i + 1 < scanLimit && raw[i + 1] == '/'
                    val bracketEnd = if (isClosing) i + 2 else i + 1
                    addStyle(SpanStyle(color = SyntaxBracket), i, bracketEnd.coerceAtMost(scanLimit))

                    var j = bracketEnd
                    while (j < scanLimit && isTagNameChar(raw[j])) j++
                    if (j > bracketEnd) {
                        addStyle(
                            SpanStyle(color = SyntaxTag, fontWeight = FontWeight.Medium),
                            bracketEnd,
                            j
                        )
                    }

                    // Atributos y valores dentro de la etiqueta hasta '>'
                    while (j < scanLimit && raw[j] != '>') {
                        val ch = raw[j]
                        if (ch == '"' || ch == '\'') {
                            val quote = ch
                            var k = j + 1
                            while (k < scanLimit && raw[k] != quote) k++
                            val qEnd = if (k < scanLimit) k + 1 else scanLimit
                            addStyle(SpanStyle(color = SyntaxString), j, qEnd)
                            j = qEnd
                        } else if (isTagNameChar(ch) && (j == 0 || raw[j - 1].isWhitespace())) {
                            var k = j
                            while (k < scanLimit && isTagNameChar(raw[k])) k++
                            var peek = k
                            while (peek < scanLimit && raw[peek].isWhitespace()) peek++
                            if (peek < scanLimit && raw[peek] == '=') {
                                addStyle(SpanStyle(color = SyntaxAttribute), j, k)
                            }
                            j = k
                        } else if (ch == '/' && j + 1 < scanLimit && raw[j + 1] == '>') {
                            addStyle(SpanStyle(color = SyntaxBracket), j, j + 2)
                            j += 2
                            break
                        } else {
                            j++
                        }
                    }
                    if (j < scanLimit && raw[j] == '>') {
                        addStyle(SpanStyle(color = SyntaxBracket), j, j + 1)
                        j++
                    }
                    i = j
                } else {
                    i++
                }
            }
        }

        val result = TransformedText(highlighted, OffsetMapping.Identity)
        cachedRaw = raw
        cachedResult = result
        return result
    }

    private fun isTagNameChar(c: Char): Boolean {
        return c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c == '-' || c == ':' || c == '_'
    }

    companion object {
        const val MAX_HIGHLIGHT_CHARS = 24_000
    }
}
