package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import com.example.model.BuiltInIconPreset
import com.example.model.IconSymbolType
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renderiza el icono de la app generada en todas las densidades requeridas por Android
 * (mdpi, hdpi, xhdpi, xxhdpi, xxxhdpi) y las capas del icono adaptativo (anydpi-v26).
 * Soporta imagen personalizada recortada, cualquiera de los 12 iconos vectoriales incluidos,
 * o el símbolo </> por defecto.
 */
object IconRenderer {

    private val DENSITY_SIZES = listOf(
        "mipmap-mdpi" to 48,
        "mipmap-hdpi" to 72,
        "mipmap-xhdpi" to 96,
        "mipmap-xxhdpi" to 144,
        "mipmap-xxxhdpi" to 192
    )

    data class GeneratedIconAssets(
        val zipEntries: Map<String, ByteArray>,
        val previewPng: ByteArray
    )

    fun renderAll(
        customSquareBitmap: Bitmap?,
        presetIcon: BuiltInIconPreset? = null
    ): GeneratedIconAssets {
        val baseSquare = when {
            customSquareBitmap != null -> scaleSquareBitmap(customSquareBitmap, 512)
            presetIcon != null -> renderPresetBitmap(presetIcon, 512)
            else -> drawDefaultOrangeCodeIcon(512)
        }

        val bgHex = presetIcon?.bgColorArgb ?: Color.parseColor("#1E222B")

        val entries = linkedMapOf<String, ByteArray>()
        for ((folder, sizePx) in DENSITY_SIZES) {
            val sq = Bitmap.createScaledBitmap(baseSquare, sizePx, sizePx, true)
            entries["res/$folder/ic_launcher.png"] = sq.toPngBytes()

            val round = maskToCircle(sq)
            entries["res/$folder/ic_launcher_round.png"] = round.toPngBytes()
            if (sq !== baseSquare) sq.recycle()
            round.recycle()
        }

        // Capas adaptativas (432x432 px = 108dp @ xxxhdpi)
        val bgBitmap = Bitmap.createBitmap(432, 432, Bitmap.Config.ARGB_8888)
        Canvas(bgBitmap).drawColor(bgHex)
        entries["res/drawable/ic_launcher_bg.png"] = bgBitmap.toPngBytes()
        bgBitmap.recycle()

        val fgBitmap = Bitmap.createBitmap(432, 432, Bitmap.Config.ARGB_8888)
        val fgCanvas = Canvas(fgBitmap)
        when {
            customSquareBitmap != null -> {
                val safeSize = 264
                val margin = (432 - safeSize) / 2
                val scaled = Bitmap.createScaledBitmap(baseSquare, safeSize, safeSize, true)
                val rounded = maskToRoundedSquare(scaled, safeSize * 0.22f)
                fgCanvas.drawBitmap(rounded, margin.toFloat(), margin.toFloat(), null)
                scaled.recycle()
                rounded.recycle()
            }
            presetIcon != null -> {
                drawPresetSymbol(fgCanvas, 432f, presetIcon.symbolType, presetIcon.symbolColorArgb, 0.56f)
            }
            else -> {
                drawDefaultSymbolOnly(fgCanvas, 432f)
            }
        }
        entries["res/drawable/ic_launcher_fg.png"] = fgBitmap.toPngBytes()
        fgBitmap.recycle()

        val preview = Bitmap.createScaledBitmap(baseSquare, 192, 192, true)
        val previewBytes = preview.toPngBytes()
        if (preview !== baseSquare) preview.recycle()
        baseSquare.recycle()

        return GeneratedIconAssets(
            zipEntries = entries,
            previewPng = previewBytes
        )
    }

    /**
     * Renderiza uno de los 12 iconos vectoriales incluidos (pantalla 12) sobre un Bitmap cuadrado.
     */
    fun renderPresetBitmap(preset: BuiltInIconPreset, size: Int = 512): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(preset.bgColorArgb)
        drawPresetSymbol(canvas, size.toFloat(), preset.symbolType, preset.symbolColorArgb, 0.72f)
        return bmp
    }

    /**
     * Dibuja el icono por defecto: símbolo </> naranja sobre fondo oscuro carbón #1E222B.
     */
    fun drawDefaultOrangeCodeIcon(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#1E222B"))
        drawDefaultSymbolOnly(canvas, size.toFloat())
        return bmp
    }

    private fun drawPresetSymbol(
        canvas: Canvas,
        size: Float,
        type: IconSymbolType,
        colorArgb: Int,
        scale: Float
    ) {
        val cx = size / 2f
        val cy = size / 2f
        val r = size * scale * 0.42f

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            style = Paint.Style.STROKE
            strokeWidth = size * 0.062f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            style = Paint.Style.FILL
        }

        when (type) {
            IconSymbolType.CODE -> {
                val left = Path().apply {
                    moveTo(cx - r * 0.38f, cy - r * 0.45f)
                    lineTo(cx - r * 0.85f, cy)
                    lineTo(cx - r * 0.38f, cy + r * 0.45f)
                }
                val right = Path().apply {
                    moveTo(cx + r * 0.38f, cy - r * 0.45f)
                    lineTo(cx + r * 0.85f, cy)
                    lineTo(cx + r * 0.38f, cy + r * 0.45f)
                }
                canvas.drawPath(left, strokePaint)
                canvas.drawPath(right, strokePaint)
                canvas.drawLine(cx + r * 0.16f, cy - r * 0.55f, cx - r * 0.16f, cy + r * 0.55f, strokePaint)
            }
            IconSymbolType.CART -> {
                val cart = Path().apply {
                    moveTo(cx - r * 0.9f, cy - r * 0.55f)
                    lineTo(cx - r * 0.55f, cy - r * 0.55f)
                    lineTo(cx - r * 0.35f, cy + r * 0.25f)
                    lineTo(cx + r * 0.65f, cy + r * 0.25f)
                    lineTo(cx + r * 0.82f, cy - r * 0.28f)
                    lineTo(cx - r * 0.45f, cy - r * 0.28f)
                }
                canvas.drawPath(cart, strokePaint)
                canvas.drawCircle(cx - r * 0.22f, cy + r * 0.62f, r * 0.14f, fillPaint)
                canvas.drawCircle(cx + r * 0.48f, cy + r * 0.62f, r * 0.14f, fillPaint)
            }
            IconSymbolType.MUSIC -> {
                val stem = Path().apply {
                    moveTo(cx - r * 0.25f, cy + r * 0.4f)
                    lineTo(cx - r * 0.25f, cy - r * 0.55f)
                    lineTo(cx + r * 0.62f, cy - r * 0.72f)
                    lineTo(cx + r * 0.62f, cy + r * 0.25f)
                }
                canvas.drawPath(stem, strokePaint)
                canvas.drawCircle(cx - r * 0.42f, cy + r * 0.46f, r * 0.24f, fillPaint)
                canvas.drawCircle(cx + r * 0.44f, cy + r * 0.30f, r * 0.24f, fillPaint)
            }
            IconSymbolType.HEART -> {
                val heart = Path().apply {
                    moveTo(cx, cy + r * 0.72f)
                    cubicTo(cx - r * 1.1f, cy + r * 0.08f, cx - r * 0.95f, cy - r * 0.85f, cx, cy - r * 0.30f)
                    cubicTo(cx + r * 0.95f, cy - r * 0.85f, cx + r * 1.1f, cy + r * 0.08f, cx, cy + r * 0.72f)
                    close()
                }
                canvas.drawPath(heart, fillPaint)
            }
            IconSymbolType.STAR -> {
                val star = Path()
                val outer = r * 0.92f
                val inner = r * 0.40f
                for (i in 0 until 10) {
                    val rad = if (i % 2 == 0) outer else inner
                    val angle = (-90.0 + i * 36.0) * PI / 180.0
                    val x = cx + (rad * cos(angle)).toFloat()
                    val y = cy + (rad * sin(angle)).toFloat()
                    if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                }
                star.close()
                canvas.drawPath(star, fillPaint)
            }
            IconSymbolType.CAMERA -> {
                val body = RectF(cx - r * 0.85f, cy - r * 0.45f, cx + r * 0.85f, cy + r * 0.65f)
                canvas.drawRoundRect(body, r * 0.22f, r * 0.22f, strokePaint)
                val bump = RectF(cx - r * 0.35f, cy - r * 0.68f, cx + r * 0.35f, cy - r * 0.45f)
                canvas.drawRoundRect(bump, r * 0.1f, r * 0.1f, fillPaint)
                canvas.drawCircle(cx, cy + r * 0.1f, r * 0.30f, strokePaint)
            }
            IconSymbolType.FOOD -> {
                val topBun = RectF(cx - r * 0.78f, cy - r * 0.65f, cx + r * 0.78f, cy - r * 0.05f)
                canvas.drawArc(topBun, 180f, 180f, true, fillPaint)
                canvas.drawRoundRect(
                    RectF(cx - r * 0.85f, cy + r * 0.02f, cx + r * 0.85f, cy + r * 0.22f),
                    r * 0.1f, r * 0.1f, fillPaint
                )
                canvas.drawRoundRect(
                    RectF(cx - r * 0.76f, cy + r * 0.34f, cx + r * 0.76f, cy + r * 0.62f),
                    r * 0.14f, r * 0.14f, fillPaint
                )
            }
            IconSymbolType.CAR -> {
                val top = Path().apply {
                    moveTo(cx - r * 0.62f, cy - r * 0.08f)
                    lineTo(cx - r * 0.40f, cy - r * 0.55f)
                    lineTo(cx + r * 0.40f, cy - r * 0.55f)
                    lineTo(cx + r * 0.62f, cy - r * 0.08f)
                    close()
                }
                canvas.drawPath(top, fillPaint)
                canvas.drawRoundRect(
                    RectF(cx - r * 0.88f, cy - r * 0.10f, cx + r * 0.88f, cy + r * 0.38f),
                    r * 0.18f, r * 0.18f, fillPaint
                )
                canvas.drawCircle(cx - r * 0.48f, cy + r * 0.50f, r * 0.18f, fillPaint)
                canvas.drawCircle(cx + r * 0.48f, cy + r * 0.50f, r * 0.18f, fillPaint)
            }
            IconSymbolType.HOME -> {
                val roof = Path().apply {
                    moveTo(cx, cy - r * 0.80f)
                    lineTo(cx + r * 0.88f, cy - r * 0.05f)
                    lineTo(cx + r * 0.62f, cy - r * 0.05f)
                    lineTo(cx + r * 0.62f, cy + r * 0.72f)
                    lineTo(cx - r * 0.62f, cy + r * 0.72f)
                    lineTo(cx - r * 0.62f, cy - r * 0.05f)
                    lineTo(cx - r * 0.88f, cy - r * 0.05f)
                    close()
                }
                canvas.drawPath(roof, fillPaint)
            }
            IconSymbolType.CHAT -> {
                val bubble = RectF(cx - r * 0.82f, cy - r * 0.58f, cx + r * 0.82f, cy + r * 0.38f)
                canvas.drawRoundRect(bubble, r * 0.32f, r * 0.32f, strokePaint)
                val tail = Path().apply {
                    moveTo(cx - r * 0.40f, cy + r * 0.38f)
                    lineTo(cx - r * 0.65f, cy + r * 0.72f)
                    lineTo(cx - r * 0.08f, cy + r * 0.38f)
                }
                canvas.drawPath(tail, strokePaint)
                canvas.drawCircle(cx - r * 0.32f, cy - r * 0.10f, r * 0.09f, fillPaint)
                canvas.drawCircle(cx, cy - r * 0.10f, r * 0.09f, fillPaint)
                canvas.drawCircle(cx + r * 0.32f, cy - r * 0.10f, r * 0.09f, fillPaint)
            }
            IconSymbolType.BOOK -> {
                val cover = RectF(cx - r * 0.65f, cy - r * 0.74f, cx + r * 0.68f, cy + r * 0.74f)
                canvas.drawRoundRect(cover, r * 0.14f, r * 0.14f, strokePaint)
                canvas.drawLine(cx - r * 0.32f, cy - r * 0.72f, cx - r * 0.32f, cy + r * 0.72f, strokePaint)
                canvas.drawLine(cx - r * 0.08f, cy - r * 0.20f, cx + r * 0.42f, cy - r * 0.20f, strokePaint)
            }
            IconSymbolType.GAMES -> {
                val pad = RectF(cx - r * 0.88f, cy - r * 0.42f, cx + r * 0.88f, cy + r * 0.48f)
                canvas.drawRoundRect(pad, r * 0.40f, r * 0.40f, strokePaint)
                canvas.drawLine(cx - r * 0.48f, cy - r * 0.10f, cx - r * 0.48f, cy + r * 0.18f, strokePaint)
                canvas.drawLine(cx - r * 0.62f, cy + r * 0.04f, cx - r * 0.34f, cy + r * 0.04f, strokePaint)
                canvas.drawCircle(cx + r * 0.46f, cy - r * 0.08f, r * 0.10f, fillPaint)
                canvas.drawCircle(cx + r * 0.28f, cy + r * 0.14f, r * 0.10f, fillPaint)
            }
        }
    }

    private fun drawDefaultSymbolOnly(canvas: Canvas, size: Float) {
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = size * 0.068f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            shader = LinearGradient(
                0f, 0f, size, size,
                Color.parseColor("#FF7A1A"),
                Color.parseColor("#FF4D1A"),
                Shader.TileMode.CLAMP
            )
        }

        val cx = size * 0.5f
        val cy = size * 0.5f
        val phoneW = size * 0.34f
        val phoneH = size * 0.54f
        val phoneRect = RectF(
            cx - phoneW / 2f,
            cy - phoneH / 2f,
            cx + phoneW / 2f,
            cy + phoneH / 2f
        )
        canvas.drawRoundRect(phoneRect, size * 0.06f, size * 0.06f, strokePaint)

        canvas.drawLine(
            cx + size * 0.055f,
            cy - size * 0.14f,
            cx - size * 0.055f,
            cy + size * 0.14f,
            strokePaint
        )

        val leftPath = Path().apply {
            moveTo(cx - phoneW * 0.62f, cy - size * 0.09f)
            lineTo(cx - phoneW * 0.92f, cy)
            lineTo(cx - phoneW * 0.62f, cy + size * 0.09f)
        }
        canvas.drawPath(leftPath, strokePaint)

        val rightPath = Path().apply {
            moveTo(cx + phoneW * 0.62f, cy - size * 0.09f)
            lineTo(cx + phoneW * 0.92f, cy)
            lineTo(cx + phoneW * 0.62f, cy + size * 0.09f)
        }
        canvas.drawPath(rightPath, strokePaint)
    }

    private fun scaleSquareBitmap(source: Bitmap, targetSize: Int): Bitmap {
        val side = minOf(source.width, source.height)
        val x = (source.width - side) / 2
        val y = (source.height - side) / 2
        val cropped = Bitmap.createBitmap(source, x, y, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        if (cropped !== source && cropped !== scaled) cropped.recycle()
        return scaled
    }

    private fun maskToCircle(source: Bitmap): Bitmap {
        val size = source.width
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = size / 2f
        canvas.drawCircle(r, r, r, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(source, Rect(0, 0, size, size), Rect(0, 0, size, size), paint)
        return output
    }

    private fun maskToRoundedSquare(source: Bitmap, radius: Float): Bitmap {
        val size = source.width
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(source, Rect(0, 0, size, size), Rect(0, 0, size, size), paint)
        return output
    }

    private fun Bitmap.toPngBytes(): ByteArray {
        val out = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }
}
