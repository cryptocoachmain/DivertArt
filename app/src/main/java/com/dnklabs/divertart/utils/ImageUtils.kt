package com.dnklabs.divertart.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.io.InputStream

/**
 * Utility class for image processing and verification
 */
object ImageUtils {

    /**
     * Verifies if a PNG image from assets has alpha channel
     */
    fun hasAlphaChannel(context: Context, assetPath: String): Boolean {
        return try {
            val inputStream: InputStream = context.assets.open(assetPath)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            bitmap?.hasAlpha() ?: false
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Loads a PNG from assets and converts it to ARGB_8888 if needed
     */
    fun loadBitmapFromAssets(context: Context, assetPath: String): Bitmap? {
        return try {
            val inputStream: InputStream = context.assets.open(assetPath)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            
            if (bitmap != null && bitmap.config != Bitmap.Config.ARGB_8888) {
                // Convert to ARGB_8888 if not already
                val convertedBitmap = Bitmap.createBitmap(
                    bitmap.width, 
                    bitmap.height, 
                    Bitmap.Config.ARGB_8888
                )
                val canvas = Canvas(convertedBitmap)
                canvas.drawBitmap(bitmap, 0f, 0f, null)
                bitmap.recycle()
                convertedBitmap
            } else {
                bitmap
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Creates an edge mask for a given bitmap
     * Returns a bitmap where white pixels represent edges and black represents non-edges
     */
    fun createEdgeMask(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val edgeMask = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        
        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = bitmap.getPixel(x, y)
                val alpha = (pixel shr 24) and 0xFF
                
                // Check if pixel is transparent
                if (alpha < 128) {
                    edgeMask.setPixel(x, y, Color.BLACK)
                    continue
                }
                
                // Check neighbors for edge detection
                var isEdge = false
                val neighbors = listOf(
                    Pair(x - 1, y), Pair(x + 1, y),
                    Pair(x, y - 1), Pair(x, y + 1)
                )
                
                for ((nx, ny) in neighbors) {
                    if (nx in 0 until width && ny in 0 until height) {
                        val neighborPixel = bitmap.getPixel(nx, ny)
                        val neighborAlpha = (neighborPixel shr 24) and 0xFF
                        if (neighborAlpha < 128) {
                            isEdge = true
                            break
                        }
                    }
                }
                
                edgeMask.setPixel(
                    x, y, 
                    if (isEdge) Color.WHITE else Color.BLACK
                )
            }
        }
        
        return edgeMask
    }

    /**
     * Verifies all template images and returns a report
     */
    fun verifyTemplateImages(context: Context): Map<String, ImageVerificationResult> {
        val results = mutableMapOf<String, ImageVerificationResult>()
        val templateFiles = listOf(
            "templates/perro.png", "templates/gato.png", "templates/elefante.png",
            "templates/leon.png", "templates/tiburon.png", "templates/gallo.png",
            "templates/tortuga.png", "templates/conejo.png", "templates/caracol.png",
            "templates/rana.png", "templates/buho.png", "templates/abeja.png",
            "templates/aguila.png", "templates/stitch.png", "templates/avion.png",
            "templates/coche.png", "templates/mago.png", "templates/sirena.png",
            "templates/mashayeloso.png", "templates/ladybag.png", "templates/bailarina.png",
            "templates/zootopia.png", "templates/zootopia1.png", "templates/zootopia2.png",
            "templates/zootopia3.png", "templates/zootopia4.png", "templates/castillo.png",
            "templates/palacio.png", "templates/mansion.png", "templates/bosque.png",
            "templates/lago.png", "templates/pizza.png", "templates/desayuno.png",
            "templates/frutas.png", "templates/barcovelero.png", "templates/naveespacial.png",
            "templates/astronauta.png"
        )
        
        for (filePath in templateFiles) {
            val filename = filePath.substringAfter("/")
            try {
                val hasAlpha = hasAlphaChannel(context, filePath)
                val bitmap = loadBitmapFromAssets(context, filePath)
                
                results[filename] = ImageVerificationResult(
                    filename = filename,
                    exists = bitmap != null,
                    hasAlpha = hasAlpha,
                    width = bitmap?.width ?: 0,
                    height = bitmap?.height ?: 0
                )
                
                bitmap?.recycle()
            } catch (e: Exception) {
                results[filename] = ImageVerificationResult(
                    filename = filename,
                    exists = false,
                    hasAlpha = false,
                    width = 0,
                    height = 0,
                    error = e.message
                )
            }
        }
        
        return results
    }
}

data class ImageVerificationResult(
    val filename: String,
    val exists: Boolean,
    val hasAlpha: Boolean,
    val width: Int,
    val height: Int,
    val error: String? = null
)
