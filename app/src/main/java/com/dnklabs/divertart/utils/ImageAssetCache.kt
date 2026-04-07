package com.dnklabs.divertart.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Cache de bitmaps cargados desde assets para mejorar rendimiento.
 * Incluye carga escalada para miniaturas y uso general.
 */
object ImageAssetCache {

    // Cache aproximada: 1/8 de la memoria disponible
    private val cacheSizeKb: Int = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt()

    private val bitmapCache = object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount / 1024
        }
    }

    fun loadTemplateBitmap(context: Context, filename: String, targetSize: Int = 1000): Bitmap? {
        val key = "full:$filename:$targetSize"
        val cached = bitmapCache.get(key)
        if (cached != null && !cached.isRecycled) {
            return cached
        }

        val bitmap = decodeSampledBitmapFromAsset(context, "templates/$filename", targetSize, targetSize)
        if (bitmap != null) {
            bitmapCache.put(key, bitmap)
        }
        return bitmap
    }

    fun loadTemplateImageBitmap(context: Context, filename: String, targetSize: Int = 1000): ImageBitmap? {
        return loadTemplateBitmap(context, filename, targetSize)?.asImageBitmap()
    }

    fun loadTemplateThumbnail(context: Context, filename: String, targetSize: Int = 256): ImageBitmap? {
        return loadTemplateImageBitmap(context, filename, targetSize)
    }

    private fun decodeSampledBitmapFromAsset(
        context: Context,
        assetPath: String,
        reqWidth: Int,
        reqHeight: Int
    ): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.assets.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false

            context.assets.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            var halfHeight = height / 2
            var halfWidth = width / 2

            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }

        return inSampleSize.coerceAtLeast(1)
    }
}
