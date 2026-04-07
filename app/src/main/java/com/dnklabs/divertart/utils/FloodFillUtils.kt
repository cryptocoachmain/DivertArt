package com.dnklabs.divertart.utils

import android.graphics.Bitmap
import android.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * FloodFillUtils - Implementación optimizada de flood fill con protección de líneas negras
 * 
 * Proporciona:
 * - QueueLinearFloodFiller: Algoritmo optimizado con cola lineal
 * - Protección de líneas negras (barrera)
 * - Tolerancia de color para anti-aliasing
 * - Versión asíncrona con Kotlin Coroutines
 * 
 * @author DIVERTART Team
 * @version 1.0
 */
object FloodFillUtils {

    /**
     * Crea un nuevo FloodFiller con los parámetros especificados
     */
    fun createFloodFiller(
        bitmap: Bitmap,
        tolerance: Int = 0,
        protectBlackLines: Boolean = true
    ): FloodFiller {
        return FloodFiller(bitmap, tolerance, protectBlackLines)
    }

    /**
     * Ejecuta flood fill de forma asíncrona
     */
    suspend fun fillAsync(
        bitmap: Bitmap,
        startX: Int,
        startY: Int,
        fillColor: Int,
        tolerance: Int = 0,
        protectBlackLines: Boolean = true
    ): Bitmap = withContext(Dispatchers.Default) {
        val filler = FloodFiller(bitmap, tolerance, protectBlackLines)
        if (protectBlackLines) {
            filler.fillWithBlackBarrier(startX, startY, fillColor)
        } else {
            filler.fill(startX, startY, fillColor)
        }
    }

    /**
     * Ejecuta flood fill con progreso reportado
     */
    suspend fun fillWithProgress(
        bitmap: Bitmap,
        startX: Int,
        startY: Int,
        fillColor: Int,
        tolerance: Int = 0,
        protectBlackLines: Boolean = true,
        onProgress: (Float) -> Unit = {}
    ): Bitmap = withContext(Dispatchers.Default) {
        val filler = FloodFiller(bitmap, tolerance, protectBlackLines)
        if (protectBlackLines) {
            filler.fillWithBlackBarrierAndProgress(startX, startY, fillColor, onProgress)
        } else {
            filler.fillWithProgress(startX, startY, fillColor, onProgress)
        }
    }
}

/**
 * Implementación optimizada de Flood Fill
 * 
 * Características:
 * - Algoritmo iterativo con cola (evita StackOverflow)
 * - Protección de líneas negras
 * - Tolerancia de color configurable
 * - Optimizado para imágenes grandes
 */
class FloodFiller(
    private val bitmap: Bitmap,
    private val tolerance: Int = 0,
    private val protectBlackLines: Boolean = true
) {
    private val width: Int = bitmap.width
    private val height: Int = bitmap.height
    
    // Umbral para considerar un color como "negro" (línea)
    private val blackThreshold = 50
    
    // Progress reporting interval
    private val progressInterval = 1000

    /**
     * Ejecuta flood fill básico
     */
    fun fill(startX: Int, startY: Int, fillColor: Int): Bitmap {
        val targetColor = bitmap.getPixel(startX, startY)
        if (targetColor == fillColor) return bitmap
        
        val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(width * height)
        mutableBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        
        val queue = ArrayDeque<Pair<Int, Int>>()
        val visited = BooleanArray(width * height)
        
        queue.add(Pair(startX, startY))
        
        while (queue.isNotEmpty()) {
            val (x, y) = queue.removeFirst()
            
            if (x < 0 || x >= width || y < 0 || y >= height) continue
            
            val index = y * width + x
            if (visited[index]) continue
            
            val currentColor = pixels[index]
            
            if (colorsMatch(currentColor, targetColor)) {
                pixels[index] = fillColor
                visited[index] = true
                
                // 4-conectividad
                queue.add(Pair(x + 1, y))
                queue.add(Pair(x - 1, y))
                queue.add(Pair(x, y + 1))
                queue.add(Pair(x, y - 1))
            }
        }
        
        mutableBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return mutableBitmap
    }
    
    /**
     * Versión con progreso reportado
     */
    fun fillWithProgress(
        startX: Int,
        startY: Int,
        fillColor: Int,
        onProgress: (Float) -> Unit
    ): Bitmap {
        val targetColor = bitmap.getPixel(startX, startY)
        if (targetColor == fillColor) return bitmap
        
        val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(width * height)
        mutableBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        
        val queue = ArrayDeque<Pair<Int, Int>>()
        val visited = BooleanArray(width * height)
        
        queue.add(Pair(startX, startY))
        
        var filledCount = 0
        val totalPixels = width * height
        var lastProgressReport = 0
        
        while (queue.isNotEmpty()) {
            val (x, y) = queue.removeFirst()
            
            if (x < 0 || x >= width || y < 0 || y >= height) continue
            
            val index = y * width + x
            if (visited[index]) continue
            
            val currentColor = pixels[index]
            
            if (colorsMatch(currentColor, targetColor)) {
                pixels[index] = fillColor
                visited[index] = true
                filledCount++
                
                // Reportar progreso cada cierto número de píxeles
                if (filledCount - lastProgressReport >= progressInterval) {
                    val progress = filledCount.toFloat() / totalPixels
                    onProgress(progress)
                    lastProgressReport = filledCount
                }
                
                queue.add(Pair(x + 1, y))
                queue.add(Pair(x - 1, y))
                queue.add(Pair(x, y + 1))
                queue.add(Pair(x, y - 1))
            }
        }
        
        onProgress(1f)
        mutableBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return mutableBitmap
    }

    /**
     * Flood fill con protección de líneas negras
     * Las líneas negras actúan como barreras que el relleno no puede atravesar
     */
    fun fillWithBlackBarrier(startX: Int, startY: Int, fillColor: Int): Bitmap {
        val targetColor = bitmap.getPixel(startX, startY)
        if (targetColor == fillColor) return bitmap
        
        val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(width * height)
        mutableBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        
        val queue = ArrayDeque<Pair<Int, Int>>()
        val visited = BooleanArray(width * height)
        
        queue.add(Pair(startX, startY))
        
        while (queue.isNotEmpty()) {
            val (x, y) = queue.removeFirst()
            
            if (x < 0 || x >= width || y < 0 || y >= height) continue
            
            val index = y * width + x
            if (visited[index]) continue
            
            val currentColor = pixels[index]
            
            // No atravesar líneas negras
            if (isBlackBarrier(currentColor)) {
                continue
            }
            
            if (colorsMatch(currentColor, targetColor)) {
                pixels[index] = fillColor
                visited[index] = true
                
                queue.add(Pair(x + 1, y))
                queue.add(Pair(x - 1, y))
                queue.add(Pair(x, y + 1))
                queue.add(Pair(x, y - 1))
            }
        }
        
        mutableBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return mutableBitmap
    }
    
    /**
     * Versión con barrera negra y progreso reportado
     */
    fun fillWithBlackBarrierAndProgress(
        startX: Int,
        startY: Int,
        fillColor: Int,
        onProgress: (Float) -> Unit
    ): Bitmap {
        val targetColor = bitmap.getPixel(startX, startY)
        if (targetColor == fillColor) return bitmap
        
        val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(width * height)
        mutableBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        
        val queue = ArrayDeque<Pair<Int, Int>>()
        val visited = BooleanArray(width * height)
        
        queue.add(Pair(startX, startY))
        
        var filledCount = 0
        val totalPixels = width * height
        var lastProgressReport = 0
        
        while (queue.isNotEmpty()) {
            val (x, y) = queue.removeFirst()
            
            if (x < 0 || x >= width || y < 0 || y >= height) continue
            
            val index = y * width + x
            if (visited[index]) continue
            
            val currentColor = pixels[index]
            
            // No atravesar líneas negras
            if (isBlackBarrier(currentColor)) {
                continue
            }
            
            if (colorsMatch(currentColor, targetColor)) {
                pixels[index] = fillColor
                visited[index] = true
                filledCount++
                
                // Reportar progreso
                if (filledCount - lastProgressReport >= progressInterval) {
                    val progress = filledCount.toFloat() / totalPixels
                    onProgress(progress)
                    lastProgressReport = filledCount
                }
                
                queue.add(Pair(x + 1, y))
                queue.add(Pair(x - 1, y))
                queue.add(Pair(x, y + 1))
                queue.add(Pair(x, y - 1))
            }
        }
        
        onProgress(1f)
        mutableBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return mutableBitmap
    }

    /**
     * Flood fill con detección automática de barreras
     * Permite especificar umbrales personalizados
     */
    fun fillWithCustomBarrier(
        startX: Int,
        startY: Int,
        fillColor: Int,
        barrierPredicate: (Int) -> Boolean
    ): Bitmap {
        val targetColor = bitmap.getPixel(startX, startY)
        if (targetColor == fillColor) return bitmap
        
        val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(width * height)
        mutableBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        
        val queue = ArrayDeque<Pair<Int, Int>>()
        val visited = BooleanArray(width * height)
        
        queue.add(Pair(startX, startY))
        
        while (queue.isNotEmpty()) {
            val (x, y) = queue.removeFirst()
            
            if (x < 0 || x >= width || y < 0 || y >= height) continue
            
            val index = y * width + x
            if (visited[index]) continue
            
            val currentColor = pixels[index]
            
            // No atravesar barreras personalizadas
            if (barrierPredicate(currentColor)) {
                continue
            }
            
            if (colorsMatch(currentColor, targetColor)) {
                pixels[index] = fillColor
                visited[index] = true
                
                queue.add(Pair(x + 1, y))
                queue.add(Pair(x - 1, y))
                queue.add(Pair(x, y + 1))
                queue.add(Pair(x, y - 1))
            }
        }
        
        mutableBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return mutableBitmap
    }

    /**
     * Determina si un color es una "barrera negra"
     * Considera negro si R, G, B están por debajo del umbral
     * y tiene suficiente alpha
     */
    private fun isBlackBarrier(color: Int): Boolean {
        if (!protectBlackLines) return false
        
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        val a = Color.alpha(color)
        
        // Es negro si todos los canales están por debajo del umbral
        // y tiene suficiente alpha para ser visible
        return r < blackThreshold && 
               g < blackThreshold && 
               b < blackThreshold && 
               a > 128
    }

    /**
     * Compara dos colores con tolerancia
     */
    private fun colorsMatch(color1: Int, color2: Int): Boolean {
        if (tolerance == 0) return color1 == color2
        
        val r1 = Color.red(color1)
        val g1 = Color.green(color1)
        val b1 = Color.blue(color1)
        val a1 = Color.alpha(color1)
        
        val r2 = Color.red(color2)
        val g2 = Color.green(color2)
        val b2 = Color.blue(color2)
        val a2 = Color.alpha(color2)
        
        return abs(r1 - r2) <= tolerance &&
               abs(g1 - g2) <= tolerance &&
               abs(b1 - b2) <= tolerance &&
               abs(a1 - a2) <= tolerance
    }
}

/**
 * QueueLinearFloodFiller - Implementación optimizada de flood fill
 * 
 * Utiliza un algoritmo de cola lineal para mejor rendimiento
 * en imágenes grandes con áreas de relleno extensas
 */
class QueueLinearFloodFiller(
    private val bitmap: Bitmap,
    private val tolerance: Int = 0,
    private val protectBlackLines: Boolean = true,
    private val connectivity: Connectivity = Connectivity.FOUR_WAY
) {
    private val width: Int = bitmap.width
    private val height: Int = bitmap.height
    
    private val blackThreshold = 50

    /**
     * Ejecuta flood fill optimizado
     */
    fun fill(startX: Int, startY: Int, fillColor: Int): Bitmap {
        val targetColor = bitmap.getPixel(startX, startY)
        if (targetColor == fillColor) return bitmap
        
        val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(width * height)
        mutableBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        
        val queue = IntArray(width * height * 2) // Pre-allocated for performance
        var queueStart = 0
        var queueEnd = 0
        
        // Inicializar cola
        queue[queueEnd++] = startX
        queue[queueEnd++] = startY
        
        val visited = BooleanArray(width * height)
        
        while (queueStart < queueEnd) {
            val x = queue[queueStart++]
            val y = queue[queueStart++]
            
            if (x < 0 || x >= width || y < 0 || y >= height) continue
            
            val index = y * width + x
            if (visited[index]) continue
            
            val currentColor = pixels[index]
            
            // Verificar barrera negra si está habilitada
            if (protectBlackLines && isBlackBarrier(currentColor)) {
                continue
            }
            
            if (colorsMatch(currentColor, targetColor)) {
                pixels[index] = fillColor
                visited[index] = true
                
                // Agregar vecinos según conectividad
                when (connectivity) {
                    Connectivity.FOUR_WAY -> {
                        queue[queueEnd++] = x + 1
                        queue[queueEnd++] = y
                        queue[queueEnd++] = x - 1
                        queue[queueEnd++] = y
                        queue[queueEnd++] = x
                        queue[queueEnd++] = y + 1
                        queue[queueEnd++] = x
                        queue[queueEnd++] = y - 1
                    }
                    Connectivity.EIGHT_WAY -> {
                        for (dy in -1..1) {
                            for (dx in -1..1) {
                                if (dx == 0 && dy == 0) continue
                                queue[queueEnd++] = x + dx
                                queue[queueEnd++] = y + dy
                            }
                        }
                    }
                }
            }
        }
        
        mutableBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return mutableBitmap
    }
    
    private fun isBlackBarrier(color: Int): Boolean {
        if (!protectBlackLines) return false
        
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        val a = Color.alpha(color)
        
        return r < blackThreshold && 
               g < blackThreshold && 
               b < blackThreshold && 
               a > 128
    }
    
    private fun colorsMatch(color1: Int, color2: Int): Boolean {
        if (tolerance == 0) return color1 == color2
        
        return abs(Color.red(color1) - Color.red(color2)) <= tolerance &&
               abs(Color.green(color1) - Color.green(color2)) <= tolerance &&
               abs(Color.blue(color1) - Color.blue(color2)) <= tolerance &&
               abs(Color.alpha(color1) - Color.alpha(color2)) <= tolerance
    }
}

/**
 * Tipo de conectividad para flood fill
 */
enum class Connectivity {
    FOUR_WAY,  // 4-conectividad (arriba, abajo, izquierda, derecha)
    EIGHT_WAY  // 8-conectividad (incluye diagonales)
}

/**
 * Opciones de configuración para Flood Fill
 */
data class FloodFillOptions(
    val tolerance: Int = 0,
    val protectBlackLines: Boolean = true,
    val connectivity: Connectivity = Connectivity.FOUR_WAY,
    val fillColor: Int = Color.RED,
    val useLinearQueue: Boolean = true
) {
    companion object {
        /**
         * Opciones por defecto para DIVERTART
         */
        val DEFAULT = FloodFillOptions(
            tolerance = 10,
            protectBlackLines = true,
            connectivity = Connectivity.FOUR_WAY
        )
        
        /**
         * Opciones sin protección de líneas negras
         */
        val NO_PROTECTION = FloodFillOptions(
            tolerance = 10,
            protectBlackLines = false,
            connectivity = Connectivity.FOUR_WAY
        )
    }
}

/**
 * Utilidades adicionales para flood fill
 */
object FloodFillExtensions {
    
    /**
     * Convierte Color de Compose a Int de Android
     */
    fun androidx.compose.ui.graphics.Color.toAndroidInt(): Int {
        return android.graphics.Color.argb(
            (alpha * 255).toInt(),
            (red * 255).toInt(),
            (green * 255).toInt(),
            (blue * 255).toInt()
        )
    }
    
    /**
     * Crea un color con luminosidad ajustada
     */
    fun adjustBrightness(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(Color.alpha(color), r, g, b)
    }
    
    /**
     * Detecta si un área es completamente negra
     */
    fun isBlackArea(bitmap: Bitmap, startX: Int, startY: Int, radius: Int): Boolean {
        val startX = (startX - radius).coerceAtLeast(0)
        val startY = (startY - radius).coerceAtLeast(0)
        val endX = (startX + radius * 2).coerceAtMost(bitmap.width)
        val endY = (startY + radius * 2).coerceAtMost(bitmap.height)
        
        for (y in startY until endY) {
            for (x in startX until endX) {
                val color = bitmap.getPixel(x, y)
                val r = Color.red(color)
                val g = Color.green(color)
                val b = Color.blue(color)
                
                if (r > 50 || g > 50 || b > 50) {
                    return false
                }
            }
        }
        return true
    }
}
