package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.BuildProgressState
import com.example.model.BuildStep
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceElevated
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.OrangePrimaryBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Logo característico de HTML A APP RD: símbolo </> fusionado con silueta de teléfono en naranja-rojo.
 */
@Composable
fun HtmlAAppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = w * 0.07f
        val gradient = Brush.linearGradient(
            colors = listOf(OrangePrimaryBright, OrangePrimary),
            start = Offset.Zero,
            end = Offset(w, h)
        )
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val cx = w * 0.5f
        val cy = h * 0.5f
        val phoneW = w * 0.36f
        val phoneH = h * 0.64f

        // Contorno del teléfono
        drawRoundRect(
            brush = gradient,
            topLeft = Offset(cx - phoneW / 2f, cy - phoneH / 2f),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            style = stroke
        )

        // Barra "/" diagonal
        drawLine(
            brush = gradient,
            start = Offset(cx + w * 0.06f, cy - h * 0.14f),
            end = Offset(cx - w * 0.06f, cy + h * 0.14f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        // Corchete izquierdo "<"
        val leftPath = Path().apply {
            moveTo(cx - phoneW * 0.64f, cy - h * 0.11f)
            lineTo(cx - phoneW * 0.96f, cy)
            lineTo(cx - phoneW * 0.64f, cy + h * 0.11f)
        }
        drawPath(leftPath, brush = gradient, style = stroke)

        // Corchete derecho ">"
        val rightPath = Path().apply {
            moveTo(cx + phoneW * 0.64f, cy - h * 0.11f)
            lineTo(cx + phoneW * 0.96f, cy)
            lineTo(cx + phoneW * 0.64f, cy + h * 0.11f)
        }
        drawPath(rightPath, brush = gradient, style = stroke)
    }
}

/**
 * Miniatura del icono de la app (imagen personalizada recortada, icono predefinido o </> por defecto).
 */
@Composable
fun AppIconThumbnail(
    iconFilePath: String? = null,
    customBitmap: Bitmap? = null,
    presetIcon: com.example.model.BuiltInIconPreset? = null,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val fileBitmap = remember(iconFilePath) {
        iconFilePath?.let { path ->
            val file = File(path)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }
    }
    val presetBitmap = remember(presetIcon?.id) {
        presetIcon?.let { com.example.engine.IconRenderer.renderPresetBitmap(it, 192) }
    }
    val bmp = customBitmap ?: presetBitmap ?: fileBitmap

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(CharcoalSurfaceElevated)
            .border(1.dp, CharcoalBorder, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Icono de la aplicación",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            HtmlAAppLogo(size = size * 0.68f)
        }
    }
}

/**
 * Diálogo de recorte cuadrado para el icono elegido desde la galería.
 */
@Composable
fun SquareImageCropDialog(
    sourceBitmap: Bitmap,
    onConfirm: (Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            shape = RoundedCornerShape(22.dp),
            color = CharcoalSurface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Recortar icono cuadrado",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Arrastra la imagen y ajusta el zoom para encuadrarla.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                        .border(2.dp, OrangePrimary, RoundedCornerShape(18.dp))
                        .onSizeChanged { boxSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                offsetX += dragAmount.x
                                offsetY += dragAmount.y
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = sourceBitmap.asImageBitmap(),
                        contentDescription = "Vista previa para recortar icono",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = zoom,
                                scaleY = zoom,
                                translationX = offsetX,
                                translationY = offsetY
                            )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Zoom",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 1f..3f,
                        colors = SliderDefaults.colors(
                            thumbColor = OrangePrimary,
                            activeTrackColor = OrangePrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancelar", color = TextPrimary)
                    }
                    Button(
                        onClick = {
                            val cropped = renderCroppedSquare(
                                source = sourceBitmap,
                                viewportSize = boxSize.width.coerceAtLeast(256),
                                zoom = zoom,
                                offsetX = offsetX,
                                offsetY = offsetY
                            )
                            onConfirm(cropped)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                    ) {
                        Text("Usar icono", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun renderCroppedSquare(
    source: Bitmap,
    viewportSize: Int,
    zoom: Float,
    offsetX: Float,
    offsetY: Float
): Bitmap {
    val outputSize = 512
    val out = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(out)
    val scaleFactor = outputSize.toFloat() / viewportSize.toFloat()

    val baseScale = maxOf(
        outputSize.toFloat() / source.width.toFloat(),
        outputSize.toFloat() / source.height.toFloat()
    ) * zoom

    val matrix = Matrix().apply {
        postTranslate(-source.width / 2f, -source.height / 2f)
        postScale(baseScale, baseScale)
        postTranslate(
            outputSize / 2f + offsetX * scaleFactor,
            outputSize / 2f + offsetY * scaleFactor
        )
    }
    canvas.drawBitmap(source, matrix, AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG))
    return out
}

/**
 * Diálogo con el progreso paso a paso del motor de compilación y firma en el dispositivo.
 * Permite minimizar para seguir usando la app o cancelar en cualquier momento.
 */
@Composable
fun BuildProgressDialog(
    state: BuildProgressState,
    onContinueInBackground: (() -> Unit)? = null,
    onCancelBuild: (() -> Unit)? = null
) {
    if (state !is BuildProgressState.Building) return

    val currentStep = state.step
    Dialog(
        onDismissRequest = { onContinueInBackground?.invoke() },
        properties = DialogProperties(
            dismissOnBackPress = onContinueInBackground != null,
            dismissOnClickOutside = onContinueInBackground != null
        )
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CharcoalSurface,
            tonalElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CharcoalBorder, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = OrangePrimary,
                    trackColor = CharcoalSurfaceElevated,
                    modifier = Modifier.size(44.dp),
                    strokeWidth = 4.dp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Creando tu aplicación",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = currentStep.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { currentStep.progress },
                    color = OrangePrimary,
                    trackColor = CharcoalSurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Spacer(modifier = Modifier.height(18.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BuildStep.entries.forEach { step ->
                        val isDone = step.ordinal < currentStep.ordinal || currentStep == BuildStep.DONE
                        val isActive = step == currentStep && currentStep != BuildStep.DONE
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                isDone -> EmeraldSuccess
                                isActive -> OrangePrimary
                                else -> CharcoalBorder
                            },
                            label = "stepColor"
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isActive || isDone) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isActive || isDone) TextPrimary else TextMuted
                            )
                        }
                    }
                }

                if (onContinueInBackground != null || onCancelBuild != null) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (onCancelBuild != null) {
                            OutlinedButton(
                                onClick = onCancelBuild,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Cancelar", color = TextSecondary)
                            }
                        }
                        if (onContinueInBackground != null) {
                            Button(
                                onClick = onContinueInBackground,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CharcoalSurfaceElevated)
                            ) {
                                Text("Seguir en la app", color = OrangePrimaryBright)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Barra fina no bloqueante que permite ver o cancelar una compilación activa sin detener la navegación.
 */
@Composable
fun BackgroundBuildBanner(
    state: BuildProgressState,
    onExpand: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state !is BuildProgressState.Building) return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, OrangePrimary.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
        color = CharcoalSurfaceElevated,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = OrangePrimary,
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.5.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.step.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = state.step.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                OutlinedButton(
                    onClick = onExpand,
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Ver", style = MaterialTheme.typography.labelSmall, color = OrangePrimaryBright)
                }
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Cancelar", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { state.step.progress },
                color = OrangePrimary,
                trackColor = CharcoalSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
fun ErrorAlertDialog(
    errorMessage: String?,
    onDismiss: () -> Unit
) {
    if (errorMessage == null) return
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CharcoalSurface,
            modifier = Modifier.border(1.dp, CharcoalBorder, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "Error",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(42.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No se pudo completar",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Entendido", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

fun formatApkSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.getDefault(), "%.0f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.getDefault(), "%.2f MB", mb)
}

fun formatDateSpanish(millis: Long): String {
    val fmt = SimpleDateFormat("dd MMM yyyy", Locale("es", "DO"))
    return fmt.format(Date(millis))
}
