package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Caché ligera en memoria para miniaturas y fotos reales de assets/previews/.
 * Decodifica en Dispatchers.IO con inSampleSize ajustado al tamaño de tarjeta
 * para evitar cargar imágenes grandes en memoria y mantener el scroll fluido.
 */
object AssetImageCache {
    private val cache = object : LruCache<String, ImageBitmap>(24) {}

    fun getCached(key: String): ImageBitmap? = cache.get(key)

    suspend fun getOrLoad(
        context: Context,
        assetPath: String,
        targetWidthPx: Int = 480,
        targetHeightPx: Int = 360
    ): ImageBitmap? {
        if (assetPath.isBlank()) return null
        val key = "$assetPath@${targetWidthPx}x$targetHeightPx"
        cache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            cache.get(key)?.let { return@withContext it }
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.assets.open(assetPath).use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val sampleSize = calculateInSampleSize(
                    rawWidth = bounds.outWidth,
                    rawHeight = bounds.outHeight,
                    reqWidth = targetWidthPx,
                    reqHeight = targetHeightPx
                )
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val decoded = context.assets.open(assetPath).use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
                decoded?.asImageBitmap()?.also { img ->
                    cache.put(key, img)
                }
            }.getOrNull()
        }
    }

    suspend fun preloadBatch(context: Context, assetPaths: List<String>) {
        withContext(Dispatchers.IO) {
            for (path in assetPaths) {
                if (path.isNotBlank()) {
                    getOrLoad(context, path, 480, 360)
                }
            }
        }
    }

    private fun calculateInSampleSize(
        rawWidth: Int,
        rawHeight: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        if (rawWidth <= 0 || rawHeight <= 0) return 1
        var inSampleSize = 1
        if (rawHeight > reqHeight || rawWidth > reqWidth) {
            val halfH = rawHeight / 2
            val halfW = rawWidth / 2
            while ((halfH / inSampleSize) >= reqHeight && (halfW / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}

/**
 * Muestra una foto/miniatura empaquetada en assets/ sin bloquear el hilo principal.
 */
@Composable
fun AssetPreviewImage(
    assetPath: String,
    contentDescription: String?,
    accentTint: Color,
    modifier: Modifier = Modifier,
    targetWidthPx: Int = 480,
    targetHeightPx: Int = 360,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val cacheKey = remember(assetPath, targetWidthPx, targetHeightPx) {
        "$assetPath@${targetWidthPx}x$targetHeightPx"
    }
    val initialBitmap = remember(cacheKey) { AssetImageCache.getCached(cacheKey) }
    val bitmap by produceState(initialValue = initialBitmap, key1 = cacheKey) {
        if (value == null && assetPath.isNotBlank()) {
            value = AssetImageCache.getOrLoad(
                context = context,
                assetPath = assetPath,
                targetWidthPx = targetWidthPx,
                targetHeightPx = targetHeightPx
            )
        }
    }

    Box(
        modifier = modifier.background(accentTint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = null,
                tint = accentTint.copy(alpha = 0.55f),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
