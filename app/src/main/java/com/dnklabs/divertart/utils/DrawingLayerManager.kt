package com.dnklabs.divertart.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import java.util.concurrent.ConcurrentHashMap

/**
 * DrawingLayerManager - Sistema de gestión de capas con BlendMode para DIVERTART
 * 
 * Proporciona:
 * - DrawingLayer: Capa individual con soporte completo de BlendMode
 * - LayerManager: Administración de múltiples capas con composición
 * - Implementación de DST_OVER para "pintar debajo" de trazos existentes
 * - Sistema deUndo/Redo para operaciones de capas
 * 
 * @author DIVERTART Team
 * @version 1.0
 */
object DrawingLayerManager {

    /**
     * Crea una nueva instancia de LayerManager con el tamaño especificado
     */
    fun createLayerManager(width: Int, height: Int): LayerManager {
        return LayerManager(width, height)
    }
}

/**
 * Clase que representa una capa individual en el lienzo de dibujo
 * 
 * Cada capa contiene su propio Bitmap y puede tener su propio
 * BlendMode, opacidad y visibilidad
 */
class DrawingLayer(
    val id: Int,
    val name: String,
    val width: Int,
    val height: Int,
    var bitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888),
    var isVisible: Boolean = true,
    var opacity: Float = 1f,
    var blendMode: LayerBlendMode = LayerBlendMode.NORMAL
) {
    private val canvas: Canvas = Canvas(bitmap)
    private val paint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    
    // Cache de pixels para optimizaciones de flood fill
    private var pixelsCache: IntArray? = null
    private var cacheValid = false

    /**
     * Dibuja un trazo en esta capa con el modo de fusión especificado
     */
    fun drawPath(points: List<Pair<Float, Float>>, color: Color, strokeWidth: Float) {
        if (points.isEmpty()) return
        
        invalidateCache()
        
        paint.color = color.toArgb()
        paint.strokeWidth = strokeWidth
        paint.alpha = (opacity * 255).toInt()
        
        applyBlendMode()
        
        val path = Path()
        path.moveTo(points[0].first, points[0].second)
        for (i in 1 until points.size) {
            path.lineTo(points[i].first, points[i].second)
        }
        
        canvas.drawPath(path, paint)
    }
    
    /**
     * Dibuja múltiples trazos en batch para mejor rendimiento
     */
    fun drawPaths(
        paths: List<Triple<List<Pair<Float, Float>>, Color, Float>>
    ) {
        invalidateCache()
        
        paths.forEach { (points, color, strokeWidth) ->
            if (points.isEmpty()) return@forEach
            
            paint.color = color.toArgb()
            paint.strokeWidth = strokeWidth
            paint.alpha = (opacity * 255).toInt()
            applyBlendMode()
            
            val path = Path()
            path.moveTo(points[0].first, points[0].second)
            for (i in 1 until points.size) {
                path.lineTo(points[i].first, points[i].second)
            }
            
            canvas.drawPath(path, paint)
        }
    }
    
    /**
     * Dibuja un círculo en esta capa
     */
    fun drawCircle(centerX: Float, centerY: Float, radius: Float, color: Color, fill: Boolean = true) {
        invalidateCache()
        
        paint.color = color.toArgb()
        paint.style = if (fill) Paint.Style.FILL else Paint.Style.STROKE
        paint.strokeWidth = radius
        paint.alpha = (opacity * 255).toInt()
        
        applyBlendMode()
        
        canvas.drawCircle(centerX, centerY, radius, paint)
    }

    /**
     * Borra un círculo protegiendo píxeles negros (útil para no borrar líneas de plantilla
     * si están embebidas en la capa de color).
     */
    fun clearCircleProtected(centerX: Float, centerY: Float, radius: Float, blackThreshold: Int = 50) {
        invalidateCache()
        
        val left = (centerX - radius).toInt().coerceAtLeast(0)
        val top = (centerY - radius).toInt().coerceAtLeast(0)
        val right = (centerX + radius).toInt().coerceAtMost(width - 1)
        val bottom = (centerY + radius).toInt().coerceAtMost(height - 1)
        
        val r2 = radius * radius
        val pixels = getPixels()
        
        for (y in top..bottom) {
            val dy = y - centerY
            for (x in left..right) {
                val dx = x - centerX
                if (dx * dx + dy * dy <= r2) {
                    val index = y * width + x
                    val color = pixels[index]
                    val r = android.graphics.Color.red(color)
                    val g = android.graphics.Color.green(color)
                    val b = android.graphics.Color.blue(color)
                    val a = android.graphics.Color.alpha(color)
                    
                    // No borrar líneas negras/opacas
                    if (!(r < blackThreshold && g < blackThreshold && b < blackThreshold && a > 128)) {
                        pixels[index] = android.graphics.Color.TRANSPARENT
                    }
                }
            }
        }
        
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    }
    
    /**
     * Dibuja un rectángulo en esta capa
     */
    fun drawRect(left: Float, top: Float, right: Float, bottom: Float, color: Color, fill: Boolean = true) {
        invalidateCache()
        
        paint.color = color.toArgb()
        paint.style = if (fill) Paint.Style.FILL else Paint.Style.STROKE
        paint.alpha = (opacity * 255).toInt()
        
        applyBlendMode()
        
        canvas.drawRect(left, top, right, bottom, paint)
    }
    
    /**
     * Rellena un área con color (flood fill básico)
     */
    fun floodFill(startX: Int, startY: Int, fillColor: Int) {
        invalidateCache()
        
        val targetColor = bitmap.getPixel(startX, startY)
        if (targetColor == fillColor) return
        
        val pixels = getPixels()
        val queue = ArrayDeque<Pair<Int, Int>>()
        val visited = BooleanArray(width * height)
        
        queue.add(Pair(startX, startY))
        
        while (queue.isNotEmpty()) {
            val (x, y) = queue.removeFirst()
            
            if (x < 0 || x >= width || y < 0 || y >= height) continue
            
            val index = y * width + x
            if (visited[index]) continue
            visited[index] = true
            
            val currentColor = pixels[index]
            if (colorsMatch(currentColor, targetColor)) {
                pixels[index] = fillColor
                
                queue.add(Pair(x + 1, y))
                queue.add(Pair(x - 1, y))
                queue.add(Pair(x, y + 1))
                queue.add(Pair(x, y - 1))
            }
        }
        
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    }
    
    /**
     * Obtiene los pixels del bitmap con cache
     */
    fun getPixels(): IntArray {
        if (!cacheValid) {
            pixelsCache = IntArray(width * height)
            bitmap.getPixels(pixelsCache!!, 0, width, 0, 0, width, height)
            cacheValid = true
        }
        return pixelsCache!!
    }
    
    /**
     * Invalida la cache de pixels
     */
    fun invalidateCache() {
        cacheValid = false
        pixelsCache = null
    }
    
    /**
     * Limpia la capa completamente
     */
    fun clear() {
        invalidateCache()
        bitmap.eraseColor(android.graphics.Color.TRANSPARENT)
    }
    
    /**
     * Limpia solo los píxeles de un color específico
     */
    fun clearColor(targetColor: Int) {
        invalidateCache()
        
        val pixels = getPixels()
        
        for (i in pixels.indices) {
            if (pixels[i] == targetColor) {
                pixels[i] = android.graphics.Color.TRANSPARENT
            }
        }
        
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    }
    
    private fun applyBlendMode() {
        paint.xfermode = when (blendMode) {
            LayerBlendMode.NORMAL -> null
            LayerBlendMode.DST_OVER -> PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
            LayerBlendMode.DST_IN -> PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            LayerBlendMode.SRC_OVER -> PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
            LayerBlendMode.SRC_IN -> PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            LayerBlendMode.MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
            LayerBlendMode.DARKEN -> PorterDuffXfermode(PorterDuff.Mode.DARKEN)
            LayerBlendMode.LIGHTEN -> PorterDuffXfermode(PorterDuff.Mode.LIGHTEN)
            LayerBlendMode.CLEAR -> PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            LayerBlendMode.XOR -> PorterDuffXfermode(PorterDuff.Mode.XOR)
        }
    }
    
    private fun colorsMatch(color1: Int, color2: Int): Boolean {
        return color1 == color2
    }
    
    /**
     * Convierte la capa a ImageBitmap para usar en Compose
     */
    fun toImageBitmap(): ImageBitmap = bitmap.asImageBitmap()
    
    /**
     * Crea una copia de la capa
     */
    fun copy(): DrawingLayer {
        return DrawingLayer(
            id = this.id,
            name = this.name,
            width = this.width,
            height = this.height,
            bitmap = this.bitmap.copy(Bitmap.Config.ARGB_8888, true),
            isVisible = this.isVisible,
            opacity = this.opacity,
            blendMode = this.blendMode
        )
    }
    
    /**
     * Libera recursos de la capa
     */
    fun recycle() {
        invalidateCache()
        if (!bitmap.isRecycled) {
            bitmap.recycle()
        }
    }
}

/**
 * Modos de fusión disponibles para las capas
 * 
 * DST_OVER es el modo clave para "pintar debajo" de trazos existentes
 */
enum class LayerBlendMode {
    NORMAL,      // Sin fusión especial
    DST_OVER,    // Dibuja el destino SOBRE la fuente (para pintar debajo)
    DST_IN,      // Mantiene solo donde se superponen fuente y destino
    SRC_OVER,    // Dibuja la fuente sobre el destino
    SRC_IN,      // Mantiene solo donde fuente y destino se superponen
    MULTIPLY,    // Multiplica los colores (oscurece)
    DARKEN,      // Toma el valor más oscuro de cada canal
    LIGHTEN,     // Toma el valor más claro de cada canal
    CLEAR,       // Limpia el destino
    XOR          // XOR de los colores
}

/**
 * Administrador de capas para el lienzo de dibujo
 * 
 * Proporciona un sistema completo de gestión de capas con:
 * - Capas especializadas (fondo, dibujo, color)
 * - Composición de capas
 * - Sistema de undo/redo
 * - Operaciones en batch
 */
class LayerManager(
    private val width: Int,
    private val height: Int
) {
    private val layers = ConcurrentHashMap<Int, DrawingLayer>()
    private var layerCounter = 0
    private var activeLayerId: Int = -1
    
    // Capas especializadas
    private var backgroundLayerId: Int = -1  // Para el template/fondo
    private var drawingLayerId: Int = -1     // Para los trazos del usuario
    private var colorLayerId: Int = -1       // Para el flood fill
    
    // Sistema de undo/redo
    private val undoStack = ArrayDeque<LayerState>()
    private val redoStack = ArrayDeque<LayerState>()
    private val maxUndoStates = 20

    init {
        // Crear capas especializadas por defecto
        createBackgroundLayer()
        createDrawingLayer()
        createColorLayer()
    }
    
    /**
     * Crea la capa de fondo (template)
     */
    private fun createBackgroundLayer(): DrawingLayer {
        val layer = DrawingLayer(
            id = ++layerCounter,
            name = "Fondo",
            width = width,
            height = height
        ).apply {
            blendMode = LayerBlendMode.NORMAL
        }
        backgroundLayerId = layer.id
        layers[layer.id] = layer
        activeLayerId = layer.id
        return layer
    }
    
    /**
     * Crea la capa de dibujo (trazos)
     */
    private fun createDrawingLayer(): DrawingLayer {
        val layer = DrawingLayer(
            id = ++layerCounter,
            name = "Dibujo",
            width = width,
            height = height
        ).apply {
            // Pintar encima de lo existente (trazos recientes arriba)
            blendMode = LayerBlendMode.SRC_OVER
        }
        drawingLayerId = layer.id
        layers[layer.id] = layer
        return layer
    }
    
    /**
     * Crea la capa de color (flood fill)
     */
    private fun createColorLayer(): DrawingLayer {
        val layer = DrawingLayer(
            id = ++layerCounter,
            name = "Color",
            width = width,
            height = height
        ).apply {
            // Pintar encima de lo existente (rellenos recientes arriba)
            blendMode = LayerBlendMode.SRC_OVER
        }
        colorLayerId = layer.id
        layers[layer.id] = layer
        return layer
    }
    
    /**
     * Obtiene la capa de fondo (template)
     */
    fun getBackgroundLayer(): DrawingLayer? = layers[backgroundLayerId]
    
    /**
     * Obtiene la capa de dibujo (trazos)
     */
    fun getDrawingLayer(): DrawingLayer? = layers[drawingLayerId]
    
    /**
     * Obtiene la capa de color (flood fill)
     */
    fun getColorLayer(): DrawingLayer? = layers[colorLayerId]
    
    /**
     * Obtiene una capa por su ID
     */
    fun getLayer(id: Int): DrawingLayer? = layers[id]
    
    /**
     * Obtiene la capa activa actual
     */
    fun getActiveLayer(): DrawingLayer? = layers[activeLayerId]
    
    /**
     * Establece la capa activa
     */
    fun setActiveLayer(id: Int): Boolean {
        return if (layers.containsKey(id)) {
            activeLayerId = id
            true
        } else {
            false
        }
    }
    
    /**
     * Crea una nueva capa
     */
    fun createLayer(name: String, visible: Boolean = true): DrawingLayer {
        saveStateForUndo()
        
        val layer = DrawingLayer(
            id = ++layerCounter,
            name = name,
            width = width,
            height = height
        ).apply {
            isVisible = visible
        }
        layers[layer.id] = layer
        activeLayerId = layer.id
        return layer
    }
    
    /**
     * Elimina una capa por su ID
     */
    fun removeLayer(id: Int): Boolean {
        // No permitir eliminar capas especializadas
        if (id == backgroundLayerId || id == drawingLayerId || id == colorLayerId) {
            return false
        }
        
        saveStateForUndo()
        
        val removed = layers.remove(id)
        if (removed != null && activeLayerId == id) {
            activeLayerId = drawingLayerId // Cambiar a capa de dibujo
        }
        return removed != null
    }
    
    /**
     * Reordena las capas (cambia el orden de dibujado)
     */
    fun reorderLayers(orderedIds: List<Int>) {
        saveStateForUndo()
        
        val newLayers = ConcurrentHashMap<Int, DrawingLayer>()
        orderedIds.forEach { id ->
            layers[id]?.let { newLayers.put(id, it) }
        }
        layers.clear()
        layers.putAll(newLayers)
    }
    
    /**
     * Obtiene todas las capas
     */
    fun getAllLayers(): List<DrawingLayer> = layers.values.toList()
    
    /**
     * Obtiene las capas visibles
     */
    fun getVisibleLayers(): List<DrawingLayer> = layers.values.filter { it.isVisible }
    
    /**
     * Combina todas las capas en un solo Bitmap
     */
    fun compositeAllLayers(): Bitmap {
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint().apply {
            isAntiAlias = true
        }
        
        // Dibujar capas en orden
        layers.values.sortedBy { it.id }.forEach { layer ->
            if (layer.isVisible) {
                canvas.drawBitmap(layer.bitmap, 0f, 0f, paint)
            }
        }
        
        return result
    }
    
    /**
     * Combina las capas (color + dibujo) en un Bitmap escalable
     * Este método es óptimo para guardar porque:
     * 1. Combina las capas de color y dibujo
     * 2. Trazos aparecen ARRIBA del color (SRC_OVER)
     * 3. Permite escalar al tamaño de salida deseado
     */
    fun compositeDrawingLayersScaled(targetWidth: Int, targetHeight: Int): Bitmap {
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint().apply {
            isAntiAlias = true
        }
        
        // Primero dibujar capa de color (fondo)
        layers[colorLayerId]?.let { layer ->
            if (layer.isVisible) {
                canvas.drawBitmap(layer.bitmap, 0f, 0f, paint)
            }
        }
        
        // Luego dibujar capa de dibujo con SRC_OVER (arriba del color)
        layers[drawingLayerId]?.let { layer ->
            if (layer.isVisible) {
                val layerPaint = Paint().apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
                }
                canvas.drawBitmap(layer.bitmap, 0f, 0f, layerPaint)
            }
        }
        
        // Escalar al tamaño objetivo si es necesario
        return if (targetWidth != width || targetHeight != height) {
            val scaled = Bitmap.createScaledBitmap(result, targetWidth, targetHeight, true)
            result.recycle()
            scaled
        } else {
            result
        }
    }
    
    /**
     * Combina todas las capas + fondo en un Bitmap
     * Útil para guardar con el fondo/template
     */
    fun compositeAllLayersWithBackground(targetWidth: Int, targetHeight: Int, backgroundColor: Int = android.graphics.Color.WHITE): Bitmap {
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        
        // Fondo blanco
        canvas.drawColor(backgroundColor)
        
        val paint = Paint().apply {
            isAntiAlias = true
        }
        
        // Dibujar capas en orden (fondo, color, dibujo)
        layers.values.sortedBy { it.id }.forEach { layer ->
            if (layer.isVisible) {
                // Aplicar el blendMode de la capa
                val layerPaint = Paint(paint).apply {
                    layer.blendMode.let { mode ->
                        xfermode = when (mode) {
                            LayerBlendMode.NORMAL -> null
                            LayerBlendMode.DST_OVER -> PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
                            LayerBlendMode.DST_IN -> PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                            LayerBlendMode.SRC_OVER -> PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
                            LayerBlendMode.SRC_IN -> PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                            LayerBlendMode.MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                            LayerBlendMode.DARKEN -> PorterDuffXfermode(PorterDuff.Mode.DARKEN)
                            LayerBlendMode.LIGHTEN -> PorterDuffXfermode(PorterDuff.Mode.LIGHTEN)
                            LayerBlendMode.CLEAR -> PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                            LayerBlendMode.XOR -> PorterDuffXfermode(PorterDuff.Mode.XOR)
                        }
                    }
                }
                canvas.drawBitmap(layer.bitmap, 0f, 0f, layerPaint)
            }
        }
        
        // Escalar al tamaño objetivo si es necesario
        return if (targetWidth != width || targetHeight != height) {
            val scaled = Bitmap.createScaledBitmap(result, targetWidth, targetHeight, true)
            result.recycle()
            scaled
        } else {
            result
        }
    }
    
    /**
     * Combina todas las capas en un ImageBitmap de Compose
     */
    fun compositeToImageBitmap(): ImageBitmap = compositeAllLayers().asImageBitmap()
    
    /**
     * Combina solo las capas de dibujo y color (sin fondo)
     * Orden: color (abajo) + trazos (arriba)
     */
    fun compositeDrawingLayers(): Bitmap {
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint().apply {
            isAntiAlias = true
        }
        
        // Primero dibujar capa de color (fondo)
        layers[colorLayerId]?.let { layer ->
            if (layer.isVisible) {
                canvas.drawBitmap(layer.bitmap, 0f, 0f, paint)
            }
        }
        
        // Luego dibujar capa de dibujo con SRC_OVER (arriba del color)
        layers[drawingLayerId]?.let { layer ->
            if (layer.isVisible) {
                val layerPaint = Paint().apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
                }
                canvas.drawBitmap(layer.bitmap, 0f, 0f, layerPaint)
            }
        }
        
        return result
    }
    
    /**
     * Guarda el estado actual para undo
     */
    private fun saveStateForUndo() {
        val state = LayerState(
            layers = layers.values.map { it.copy() }.toList(),
            activeLayerId = activeLayerId
        )
        
        undoStack.addLast(state)
        if (undoStack.size > maxUndoStates) {
            undoStack.removeFirst()
        }
        redoStack.clear()
    }

    /**
     * Guarda el estado actual para undo (API pública).
     */
    fun pushUndoState() {
        saveStateForUndo()
    }
    
    /**
     * Deshace la última operación
     */
    fun undo(): Boolean {
        if (undoStack.isEmpty()) return false
        
        // Guardar estado actual para redo
        val currentState = LayerState(
            layers = layers.values.map { it.copy() }.toList(),
            activeLayerId = activeLayerId
        )
        redoStack.addLast(currentState)
        
        // Restaurar estado anterior
        val previousState = undoStack.removeLast()
        restoreState(previousState)
        
        return true
    }
    
    /**
     * Rehace la última operación deshecha
     */
    fun redo(): Boolean {
        if (redoStack.isEmpty()) return false
        
        // Guardar estado actual para undo
        val currentState = LayerState(
            layers = layers.values.map { it.copy() }.toList(),
            activeLayerId = activeLayerId
        )
        undoStack.addLast(currentState)
        
        // Restaurar estado de redo
        val nextState = redoStack.removeLast()
        restoreState(nextState)
        
        return true
    }
    
    private fun restoreState(state: LayerState) {
        // Limpiar capas actuales
        layers.values.forEach { it.recycle() }
        layers.clear()
        
        // Restaurar capas del estado
        state.layers.forEach { layer ->
            layers[layer.id] = layer
        }
        
        activeLayerId = state.activeLayerId
    }
    
    /**
     * Verifica si hay operaciones para deshacer
     */
    fun canUndo(): Boolean = undoStack.isNotEmpty()
    
    /**
     * Verifica si hay operaciones para rehacer
     */
    fun canRedo(): Boolean = redoStack.isNotEmpty()
    
    /**
     * Limpia el historial de undo/redo
     */
    fun clearHistory() {
        undoStack.clear()
        redoStack.clear()
    }
    
    /**
     * Libera todos los recursos
     */
    fun recycleAll() {
        layers.values.forEach { it.recycle() }
        layers.clear()
        clearHistory()
    }
    
    /**
     * Obtiene información de memoria de las capas
     */
    fun getMemoryInfo(): LayerMemoryInfo {
        var totalBytes = 0L
        layers.values.forEach { layer ->
            totalBytes += layer.width.toLong() * layer.height.toLong() * 4
        }
        
        return LayerMemoryInfo(
            layerCount = layers.size,
            totalBytes = totalBytes,
            width = width,
            height = height
        )
    }
}

/**
 * Estado de las capas para undo/redo
 */
private data class LayerState(
    val layers: List<DrawingLayer>,
    val activeLayerId: Int
)

/**
 * Información de memoria de las capas
 */
data class LayerMemoryInfo(
    val layerCount: Int,
    val totalBytes: Long,
    val width: Int,
    val height: Int
) {
    val totalMB: Double get() = totalBytes / (1024.0 * 1024.0)
}
