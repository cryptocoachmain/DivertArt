package com.dnklabs.divertart.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.dnklabs.divertart.models.BrushType
import com.dnklabs.divertart.viewmodel.DrawingPath
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.util.Log

/**
 * DrawingSaver - Sistema de guardado con soporte completo de capas para DIVERTART
 * 
 * Proporciona:
 * - Combinación de capas (fondo, trazos, fill) en una sola imagen
 * - Preservación de la calidad de líneas negras
 * - Manejo de diferentes BlendModes
 * - Optimización de memoria para imágenes grandes
 * - Soporte para múltiples calidades de exportación
 * 
 * @author DIVERTART Team
 * @version 3.0 - Versión optimizada
 */
object DrawingSaver {
    
    // Constantes de configuración
    const val DEFAULT_OUTPUT_SIZE = 1024
    const val MAX_OUTPUT_SIZE = 2048
    const val MIN_OUTPUT_SIZE = 512
    const val HIGH_QUALITY_SIZE = 2048
    const val MEDIUM_QUALITY_SIZE = 1024
    const val LOW_QUALITY_SIZE = 512
    
    // Configuración de calidad
    enum class ExportQuality(val size: Int, val compressQuality: Int) {
        HIGH(HIGH_QUALITY_SIZE, 100),
        MEDIUM(MEDIUM_QUALITY_SIZE, 95),
        LOW(LOW_QUALITY_SIZE, 85)
    }
    
    /**
     * Método SIMPLIFICADO para guardar el dibujo usando solo drawingPaths
     * Este es el método principal y más confiable
     * 
     * @param context Contexto de la aplicación
     * @param drawingPaths Lista de trazos del usuario
     * @param templateBitmap Bitmap del template (puede ser null)
     * @param templateName Nombre del template para el archivo
     * @return true si el guardado fue exitoso
     */
    fun saveDrawingFromPaths(
        context: Context,
        drawingPaths: List<DrawingPath>,
        templateBitmap: Bitmap?,
        templateName: String
    ): Boolean {
        try {
            val size = DEFAULT_OUTPUT_SIZE // 1024
            
            // DEBUG: Log para verificar los datos de entrada
            Log.d("DrawingSaver", "=== GUARDANDO DIBUJO ===")
            Log.d("DrawingSaver", "Número de paths: ${drawingPaths.size}")
            drawingPaths.forEachIndexed { index, path ->
                Log.d("DrawingSaver", "Path $index: ${path.points.size} puntos, color=${path.tool.color}, brushType=${path.tool.brushType}")
                if (path.points.isNotEmpty()) {
                    Log.d("DrawingSaver", "  Primer punto: (${path.points[0].x}, ${path.points[0].y})")
                }
            }
            Log.d("DrawingSaver", "Template bitmap: ${if (templateBitmap != null) "${templateBitmap.width}x${templateBitmap.height}" else "null"}")
            
            // Crear bitmap de salida
            val outputBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outputBitmap)
            
            // Paso 1: Fondo blanco
            canvas.drawColor(Color.WHITE)
            
            // Paso 2: Dibujar los trazos del usuario directamente
            // Las coordenadas en drawingPaths están en rango 0-1000
            drawingPaths.forEach { path ->
                drawPathOnCanvas(canvas, path, size, size)
            }
            
            Log.d("DrawingSaver", "Trazos dibujados en canvas")
            
            // Paso 3: Dibujar el template/PNG encima de todo
            templateBitmap?.let { template ->
                val scaledTemplate = Bitmap.createScaledBitmap(template, size, size, true)
                canvas.drawBitmap(scaledTemplate, 0f, 0f, null)
                scaledTemplate.recycle()
                Log.d("DrawingSaver", "Template dibujado")
            }
            
            // Generar nombre de archivo
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val filename = "${templateName}_$timestamp.png"
            
            // Guardar imagen en galería
            val success = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveImageAndroid10Plus(context, outputBitmap, filename, 100)
            } else {
                saveImageLegacy(context, outputBitmap, filename, 100)
            }
            
            Log.d("DrawingSaver", "Guardado ${if (success) "exitoso" else "fallido"}: $filename")
            
            outputBitmap.recycle()
            return success
            
        } catch (e: Exception) {
            Log.e("DrawingSaver", "Error al guardar: ${e.message}", e)
            e.printStackTrace()
            return false
        }
    }
    
    /**
     * Guarda el dibujo combinando todas las capas del LayerManager
     * 
     * @param context Contexto de la aplicación
     * @param layerManager Gestor de capas existente
     * @param templateBitmap Bitmap del template (puede ser null)
     * @param templateName Nombre del template para el archivo
     * @param outputSize Tamaño de salida (default 1024)
     * @param includeTemplate Si true, incluye el template en la exportación
     * @return true si el guardado fue exitoso
     */
    fun saveDrawingWithLayers(
        context: Context,
        layerManager: LayerManager?,
        templateBitmap: Bitmap?,
        templateName: String,
        outputSize: Int = DEFAULT_OUTPUT_SIZE,
        includeTemplate: Boolean = true
    ): Boolean {
        return saveDrawingWithLayers(
            context = context,
            layerManager = layerManager,
            templateBitmap = templateBitmap,
            templateName = templateName,
            outputSize = outputSize,
            includeTemplate = includeTemplate,
            quality = ExportQuality.MEDIUM
        )
    }
    
    /**
     * Versión completa del método de guardado con control de calidad
     */
    fun saveDrawingWithLayers(
        context: Context,
        layerManager: LayerManager?,
        templateBitmap: Bitmap?,
        templateName: String,
        outputSize: Int = DEFAULT_OUTPUT_SIZE,
        includeTemplate: Boolean = true,
        quality: ExportQuality = ExportQuality.MEDIUM,
        drawingPaths: List<DrawingPath> = emptyList()  // Agregar drawingPaths como respaldo
    ): Boolean {
        try {
            // Validar tamaño de salida
            val size = outputSize.coerceIn(MIN_OUTPUT_SIZE, MAX_OUTPUT_SIZE)
            
            // Crear bitmap de salida
            val outputBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outputBitmap)
            
            // Paso 1: Fondo blanco (base)
            canvas.drawColor(Color.WHITE)
            
            // Paso 2: Template base (si existe y se incluye)
            if (includeTemplate && templateBitmap != null) {
                drawTemplateWithQuality(canvas, templateBitmap, size)
            }
            
            // Paso 3: Dibujar capas del LayerManager
            var hasLayerContent = false
            if (layerManager != null) {
                val compositeLayers = layerManager.compositeDrawingLayersScaled(size, size)
                // Verificar si el composite tiene contenido (no está todo en blanco/transparente)
                if (hasContent(compositeLayers)) {
                    canvas.drawBitmap(compositeLayers, 0f, 0f, null)
                    hasLayerContent = true
                }
                compositeLayers.recycle()
            }
            
            // Paso 4: Si el LayerManager no tiene contenido, usar drawingPaths como respaldo
            if (!hasLayerContent && drawingPaths.isNotEmpty()) {
                drawingPaths.forEach { path ->
                    drawPathOnCanvas(canvas, path, size, size)
                }
            }
            
            // Si no se incluye template, dibujarlo AL FINAL para preservar líneas negras
            if (!includeTemplate && templateBitmap != null) {
                drawTemplateOnTop(canvas, templateBitmap, size)
            }
            
            // Paso 3: Dibujar capas directamente sobre el template (color + dibujo)
            // Usar compositeDrawingLayersScaled para una mejor combinación de capas
            if (layerManager != null) {
                val compositeLayers = layerManager.compositeDrawingLayersScaled(size, size)
                canvas.drawBitmap(compositeLayers, 0f, 0f, null)
                compositeLayers.recycle()
            }
            
            // Si no se incluye template, dibujarlo AL FINAL para preservar líneas negras
            // Esto es crucial para mantener las líneas del template sobre el dibujo del usuario
            if (!includeTemplate && templateBitmap != null) {
                drawTemplateOnTop(canvas, templateBitmap, size)
            }
            
            // Generar nombre de archivo
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val suffix = if (includeTemplate) "" else "_nodraw"
            val filename = "${templateName}${suffix}_$timestamp.png"
            
            // Guardar imagen
            val success = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveImageAndroid10Plus(context, outputBitmap, filename, quality.compressQuality)
            } else {
                saveImageLegacy(context, outputBitmap, filename, quality.compressQuality)
            }
            
            outputBitmap.recycle()
            return success
            
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }
    
    /**
     * Dibuja el template con calidad optimizada
     */
    private fun drawTemplateWithQuality(canvas: Canvas, template: Bitmap, size: Int) {
        val scaledTemplate = Bitmap.createScaledBitmap(template, size, size, true)
        canvas.drawBitmap(scaledTemplate, 0f, 0f, null)
        scaledTemplate.recycle()
    }
    
    /**
     * Dibuja el template encima de todo para preservar líneas negras
     * Útil cuando no queremos incluir el template base en el fill
     */
    private fun drawTemplateOnTop(canvas: Canvas, template: Bitmap, size: Int) {
        val scaledTemplate = Bitmap.createScaledBitmap(template, size, size, true)
        val paint = Paint().apply {
            isAntiAlias = true
            isFilterBitmap = true
            // DST_OVER mantiene las líneas del template visibles sobre cualquier cosa
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
        }
        canvas.drawBitmap(scaledTemplate, 0f, 0f, paint)
        scaledTemplate.recycle()
    }
    
    /**
     * Combina las capas del LayerManager en un solo Bitmap con calidad optimizada
     * 
     * Este método:
     * 1. Usa el método nativo compositeDrawingLayers() del LayerManager
     * 2. Preserva los BlendModes configurados (DST_OVER para trazos sobre fill)
     * 3. Optimiza el uso de memoria
     */
    private fun combineLayersWithQuality(layerManager: LayerManager, targetSize: Int): Bitmap? {
        return try {
            // Usar el método optimizado del LayerManager
            val composite = layerManager.compositeDrawingLayers()
            
            // Escalar al tamaño de salida si es necesario
            if (composite.width != targetSize || composite.height != targetSize) {
                val scaled = Bitmap.createScaledBitmap(composite, targetSize, targetSize, true)
                if (scaled != composite) {
                    composite.recycle()
                }
                scaled
            } else {
                composite
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Guarda el dibujo con todas las capas visibles (incluyendo fondo)
     * Útil para exportar el estado completo del canvas
     */
    fun saveFullComposite(
        context: Context,
        layerManager: LayerManager?,
        templateBitmap: Bitmap?,
        templateName: String,
        outputSize: Int = DEFAULT_OUTPUT_SIZE
    ): Boolean {
        try {
            val size = outputSize.coerceIn(MIN_OUTPUT_SIZE, MAX_OUTPUT_SIZE)
            val outputBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outputBitmap)
            
            // Fondo blanco base
            canvas.drawColor(Color.WHITE)
            
            // Combinar todas las capas
            layerManager?.let { manager ->
                val composite = manager.compositeAllLayers()
                val scaledComposite = if (composite.width != size || composite.height != size) {
                    Bitmap.createScaledBitmap(composite, size, size, true).also { 
                        if (it != composite) composite.recycle() 
                    }
                } else {
                    composite
                }
                canvas.drawBitmap(scaledComposite, 0f, 0f, null)
                scaledComposite.recycle()
            }
            
            // Template encima de todo (para preservar líneas negras del template)
            templateBitmap?.let { template ->
                drawTemplateOnTop(canvas, template, size)
            }
            
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val filename = "${templateName}_full_$timestamp.png"
            
            val success = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveImageAndroid10Plus(context, outputBitmap, filename)
            } else {
                saveImageLegacy(context, outputBitmap, filename)
            }
            
            outputBitmap.recycle()
            return success
            
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }
    
    /**
     * Guarda solo las capas de dibujo (trazos) sin el flood fill
     * Útil para obtener solo los trazos del usuario
     */
    fun saveDrawingOnly(
        context: Context,
        layerManager: LayerManager?,
        templateBitmap: Bitmap?,
        templateName: String,
        outputSize: Int = DEFAULT_OUTPUT_SIZE
    ): Boolean {
        try {
            val size = outputSize.coerceIn(MIN_OUTPUT_SIZE, MAX_OUTPUT_SIZE)
            val outputBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outputBitmap)
            
            // Fondo blanco
            canvas.drawColor(Color.WHITE)
            
            // Solo dibujar capa de dibujo (sin flood fill)
            layerManager?.let { manager ->
                manager.getDrawingLayer()?.let { drawingLayer ->
                    val scaledDrawing = if (drawingLayer.width != size || drawingLayer.height != size) {
                        Bitmap.createScaledBitmap(drawingLayer.bitmap, size, size, true)
                    } else {
                        drawingLayer.bitmap.copy(Bitmap.Config.ARGB_8888, true)
                    }
                    canvas.drawBitmap(scaledDrawing, 0f, 0f, null)
                    scaledDrawing.recycle()
                }
            }
            
            // Template encima
            templateBitmap?.let { template ->
                drawTemplateOnTop(canvas, template, size)
            }
            
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val filename = "${templateName}_drawing_$timestamp.png"
            
            val success = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveImageAndroid10Plus(context, outputBitmap, filename)
            } else {
                saveImageLegacy(context, outputBitmap, filename)
            }
            
            outputBitmap.recycle()
            return success
            
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }
    
    /**
     * Guarda solo el flood fill (colores) sin los trazos
     * Útil para obtener solo el color del usuario
     */
    fun saveColorOnly(
        context: Context,
        layerManager: LayerManager?,
        templateBitmap: Bitmap?,
        templateName: String,
        outputSize: Int = DEFAULT_OUTPUT_SIZE
    ): Boolean {
        try {
            val size = outputSize.coerceIn(MIN_OUTPUT_SIZE, MAX_OUTPUT_SIZE)
            val outputBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outputBitmap)
            
            // Fondo blanco
            canvas.drawColor(Color.WHITE)
            
            // Solo dibujar capa de color
            layerManager?.let { manager ->
                manager.getColorLayer()?.let { colorLayer ->
                    val scaledColor = if (colorLayer.width != size || colorLayer.height != size) {
                        Bitmap.createScaledBitmap(colorLayer.bitmap, size, size, true)
                    } else {
                        colorLayer.bitmap.copy(Bitmap.Config.ARGB_8888, true)
                    }
                    canvas.drawBitmap(scaledColor, 0f, 0f, null)
                    scaledColor.recycle()
                }
            }
            
            // Template encima
            templateBitmap?.let { template ->
                drawTemplateOnTop(canvas, template, size)
            }
            
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val filename = "${templateName}_color_$timestamp.png"
            
            val success = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveImageAndroid10Plus(context, outputBitmap, filename)
            } else {
                saveImageLegacy(context, outputBitmap, filename)
            }
            
            outputBitmap.recycle()
            return success
            
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }
    
    /**
     * Versión legacy que mantiene compatibilidad con el código existente
     * NO usa el sistema de capas - solo drawingPaths
     */
    fun saveDrawingToGallery(
        context: Context,
        templateBitmap: Bitmap?,
        drawingPaths: List<DrawingPath>,
        templateName: String
    ): Boolean {
        try {
            val width = 1024
            val height = 1024
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            
            canvas.drawColor(Color.WHITE)
            
            templateBitmap?.let {
                val scaledTemplate = Bitmap.createScaledBitmap(it, width, height, true)
                canvas.drawBitmap(scaledTemplate, 0f, 0f, null)
            }
            
            drawingPaths.forEach { drawingPath ->
                drawPathOnCanvas(canvas, drawingPath, width, height)
            }
            
            val filename = "${templateName}_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.png"
            
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveImageAndroid10Plus(context, bitmap, filename)
            } else {
                saveImageLegacy(context, bitmap, filename)
            }
            
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }
    
    /**
     * Guarda una captura del canvas como lo ve el usuario
     * Este método combina todos los elementos exactamente como se renderizan:
     * 1. Fondo blanco
     * 2. drawingPaths (trazos del usuario)
     * 3. Capas del LayerManager (color y dibujo)
     * 4. Template (PNG)
     * 
     * @param context Contexto de la aplicación
     * @param drawingPaths Lista de trazos del usuario
     * @param layerBitmap Bitmap compuesto de las capas (puede ser null)
     * @param templateBitmap Bitmap del template (puede ser null)
     * @param templateName Nombre del template para el archivo
     * @param outputSize Tamaño de salida
     * @return true si el guardado fue exitoso
     */
    fun saveCanvasCapture(
        context: Context,
        drawingPaths: List<com.dnklabs.divertart.viewmodel.DrawingPath>,
        layerBitmap: android.graphics.Bitmap?,
        templateBitmap: Bitmap?,
        templateName: String,
        outputSize: Int = DEFAULT_OUTPUT_SIZE
    ): Boolean {
        try {
            val size = outputSize.coerceIn(MIN_OUTPUT_SIZE, MAX_OUTPUT_SIZE)
            
            // Crear bitmap de salida
            val outputBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outputBitmap)
            
            // Paso 1: Fondo blanco
            canvas.drawColor(Color.WHITE)
            
            // Paso 2: Dibujar las capas del LayerManager si existen
            layerBitmap?.let { layer ->
                val scaledLayer = Bitmap.createScaledBitmap(layer, size, size, true)
                canvas.drawBitmap(scaledLayer, 0f, 0f, null)
                scaledLayer.recycle()
            }
            
            // Paso 3: Dibujar los trazos del usuario
            drawingPaths.forEach { path ->
                drawPathOnCanvas(canvas, path, size, size)
            }
            
            // Paso 4: Dibujar el template/PNG encima de todo
            templateBitmap?.let { template ->
                drawTemplateOnTop(canvas, template, size)
            }
            
            // Generar nombre de archivo
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val filename = "${templateName}_$timestamp.png"
            
            // Guardar imagen
            val success = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveImageAndroid10Plus(context, outputBitmap, filename, 100)
            } else {
                saveImageLegacy(context, outputBitmap, filename, 100)
            }
            
            outputBitmap.recycle()
            return success
            
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }
    
    /**
     * Versión simplificada que solo usa drawingPaths y template
     * Útil cuando no hay capas del LayerManager
     */
    fun saveCanvasCaptureSimple(
        context: Context,
        drawingPaths: List<com.dnklabs.divertart.viewmodel.DrawingPath>,
        templateBitmap: Bitmap?,
        templateName: String,
        outputSize: Int = DEFAULT_OUTPUT_SIZE
    ): Boolean {
        return saveCanvasCapture(
            context = context,
            drawingPaths = drawingPaths,
            layerBitmap = null,
            templateBitmap = templateBitmap,
            templateName = templateName,
            outputSize = outputSize
        )
    }

    /**
     * Crea un bitmap con el estado actual del canvas (sin guardarlo en galería).
     * Útil para convertir proyectos antiguos a una imagen fija.
     */
    fun createCanvasSnapshotBitmap(
        drawingPaths: List<com.dnklabs.divertart.viewmodel.DrawingPath>,
        templateBitmap: Bitmap?,
        outputSize: Int = DEFAULT_OUTPUT_SIZE,
        includeTemplate: Boolean = true
    ): Bitmap {
        val size = outputSize.coerceIn(MIN_OUTPUT_SIZE, MAX_OUTPUT_SIZE)
        val outputBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outputBitmap)

        // Fondo blanco
        canvas.drawColor(Color.WHITE)

        // Dibujar trazos
        drawingPaths.forEach { path ->
            drawPathOnCanvas(canvas, path, size, size)
        }

        // Template encima (opcional)
        if (includeTemplate) {
            templateBitmap?.let { template ->
                drawTemplateOnTop(canvas, template, size)
            }
        }

        return outputBitmap
    }
    
    // =========================================================================
    // MÉTODOS PRIVADOS DE DIBUJO (para compatibilidad legacy)
    // =========================================================================
    
    private fun drawPathOnCanvas(
        canvas: Canvas,
        drawingPath: DrawingPath,
        canvasWidth: Int,
        canvasHeight: Int
    ) {
        if (drawingPath.points.isEmpty()) {
            Log.d("DrawingSaver", "drawPathOnCanvas: path vacío, saltando")
            return
        }
        
        Log.d("DrawingSaver", "drawPathOnCanvas: ${drawingPath.points.size} puntos, brushType=${drawingPath.tool.brushType}")
        
        val paint = Paint().apply {
            color = android.graphics.Color.argb(
                (drawingPath.tool.opacity * 255).toInt(),
                (drawingPath.tool.color.red * 255).toInt(),
                (drawingPath.tool.color.green * 255).toInt(),
                (drawingPath.tool.color.blue * 255).toInt()
            )
            strokeWidth = drawingPath.tool.brushSize.strokeWidth
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }
        
        Log.d("DrawingSaver", "drawPathOnCanvas: color ARGB(${(drawingPath.tool.opacity * 255).toInt()}, ${(drawingPath.tool.color.red * 255).toInt()}, ${(drawingPath.tool.color.green * 255).toInt()}, ${(drawingPath.tool.color.blue * 255).toInt()}), strokeWidth=${drawingPath.tool.brushSize.strokeWidth}")
        
        when (drawingPath.tool.brushType) {
            BrushType.SPRAY -> {
                drawingPath.points.forEach { point ->
                    for (i in 0 until 8) {
                        val offsetX = (Math.random() - 0.5) * drawingPath.tool.brushSize.strokeWidth
                        val offsetY = (Math.random() - 0.5) * drawingPath.tool.brushSize.strokeWidth
                        val randomRadius = (Math.random() * 2 + 1).toFloat()
                        
                        canvas.drawCircle(
                            point.x / 1000f * canvasWidth + offsetX.toFloat(),
                            point.y / 1000f * canvasHeight + offsetY.toFloat(),
                            randomRadius,
                            paint.apply { style = Paint.Style.FILL }
                        )
                    }
                }
                Log.d("DrawingSaver", "drawPathOnCanvas: SPRAY dibujado")
            }
            BrushType.ERASER -> {
                Log.d("DrawingSaver", "drawPathOnCanvas: ERASER saltando")
            }
            else -> {
                if (drawingPath.points.size < 2) {
                    Log.d("DrawingSaver", "drawPathOnCanvas: menos de 2 puntos (${drawingPath.points.size}), saltando")
                    return
                }
                
                val path = android.graphics.Path().apply {
                    val firstPoint = drawingPath.points[0]
                    moveTo(
                        firstPoint.x / 1000f * canvasWidth,
                        firstPoint.y / 1000f * canvasHeight
                    )
                    for (i in 1 until drawingPath.points.size) {
                        val point = drawingPath.points[i]
                        lineTo(
                            point.x / 1000f * canvasWidth,
                            point.y / 1000f * canvasHeight
                        )
                    }
                }
                
                canvas.drawPath(path, paint)
                Log.d("DrawingSaver", "drawPathOnCanvas: path normal dibujado")
                
                if (drawingPath.tool.brushType == BrushType.GLITTER || 
                    drawingPath.tool.brushType == BrushType.SPARKLE) {
                    val glitterPaint = Paint().apply {
                        color = Color.WHITE
                        style = Paint.Style.FILL
                        isAntiAlias = true
                    }
                    
                    drawingPath.points.forEach { point ->
                        if (Math.random() > if (drawingPath.tool.brushType == BrushType.GLITTER) 0.7 else 0.8) {
                            val radius = if (drawingPath.tool.brushType == BrushType.GLITTER) 
                                drawingPath.tool.brushSize.strokeWidth * 0.3f 
                            else 
                                drawingPath.tool.brushSize.strokeWidth * 0.2f
                            
                            glitterPaint.alpha = if (drawingPath.tool.brushType == BrushType.GLITTER) 
                                (0.6f * 255).toInt() 
                            else 
                                (0.8f * 255).toInt()
                            
                            canvas.drawCircle(
                                point.x / 1000f * canvasWidth,
                                point.y / 1000f * canvasHeight,
                                radius,
                                glitterPaint
                            )
                        }
                    }
                }
            }
        }
    }
    
    // =========================================================================
    // MÉTODOS DE GUARDADO (Android 10+ y Legacy)
    // =========================================================================
    
    private fun saveImageAndroid10Plus(
        context: Context, 
        bitmap: Bitmap, 
        filename: String,
        compressQuality: Int = 100
    ): Boolean {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/DivertArt")
        }
        
        val uri: Uri? = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        )
        
        uri?.let {
            try {
                val outputStream: OutputStream? = context.contentResolver.openOutputStream(uri)
                outputStream?.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, compressQuality, stream)
                }
                return true
            } catch (e: Exception) {
                e.printStackTrace()
                return false
            }
        }
        return false
    }
    
    private fun saveImageLegacy(
        context: Context, 
        bitmap: Bitmap, 
        filename: String,
        compressQuality: Int = 100
    ): Boolean {
        val directory = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            "DivertArt"
        )
        
        if (!directory.exists()) {
            directory.mkdirs()
        }
        
        val file = File(directory, filename)
        
        try {
            FileOutputStream(file).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, compressQuality, stream)
            }
            
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.DATA, file.absolutePath)
            }
            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }
    
    fun showSaveResult(context: Context, success: Boolean, templateName: String) {
        val message = if (success) {
            "Dibujo '$templateName' guardado en Galeria!"
        } else {
            "Error al guardar el dibujo. Intenta de nuevo."
        }
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
    
    // =========================================================================
    // MÉTODOS DE UTILIDAD PARA INTEGRACIÓN
    // =========================================================================
    
    /**
     * Crea un bitmap combinado de todas las capas para previsualización
     * Este método es útil para generar thumbnails o previsualizaciones
     */
    fun createLayerPreview(
        layerManager: LayerManager?,
        templateBitmap: Bitmap?,
        previewSize: Int = 256
    ): Bitmap? {
        if (layerManager == null && templateBitmap == null) return null
        
        return try {
            val preview = Bitmap.createBitmap(previewSize, previewSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(preview)
            
            // Fondo blanco
            canvas.drawColor(Color.WHITE)
            
            // Template
            templateBitmap?.let { template ->
                val scaled = Bitmap.createScaledBitmap(template, previewSize, previewSize, true)
                canvas.drawBitmap(scaled, 0f, 0f, null)
                scaled.recycle()
            }
            
            // Capas
            layerManager?.let { manager ->
                val composite = manager.compositeDrawingLayers()
                val scaled = if (composite.width != previewSize || composite.height != previewSize) {
                    Bitmap.createScaledBitmap(composite, previewSize, previewSize, true).also {
                        if (it != composite) composite.recycle()
                    }
                } else {
                    composite
                }
                
                val paint = Paint().apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
                }
                canvas.drawBitmap(scaled, 0f, 0f, paint)
                scaled.recycle()
            }
            
            preview
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Estima el uso de memoria para una exportación dada
     */
    fun estimateMemoryUsage(outputSize: Int): Long {
        // ARGB_8888 = 4 bytes per pixel
        // Bitmap original + Bitmap de salida + overhead
        val pixels = outputSize.toLong() * outputSize.toLong()
        return pixels * 4 * 3 // 3 bitmaps temporales típicos
    }
    
    /**
     * Verifica si hay suficiente memoria para el tamaño de exportación
     */
    fun canExportWithSize(outputSize: Int, availableMemoryMB: Long = 128): Boolean {
        val requiredMB = (estimateMemoryUsage(outputSize) / (1024 * 1024)).toLong()
        return requiredMB < availableMemoryMB
    }
    
    /**
     * Verifica si un bitmap tiene contenido real (no todo en blanco/transparente)
     */
    private fun hasContent(bitmap: Bitmap): Boolean {
        val width = bitmap.width
        val height = bitmap.height
        
        // Revisar una muestra de píxeles (esquina y centro)
        val samplePoints = listOf(
            0 to 0,
            width / 2 to height / 2,
            width - 1 to height - 1,
            0 to height - 1,
            width - 1 to 0
        )
        
        for ((x, y) in samplePoints) {
            val pixel = bitmap.getPixel(x, y)
            // Si el píxel no es blanco ni transparente, hay contenido
            if (pixel != android.graphics.Color.WHITE && 
                pixel != android.graphics.Color.TRANSPARENT &&
                pixel != 0) {
                return true
            }
        }
        
        // También verificar el centro con más puntos
        val centerPixels = IntArray(100)
        bitmap.getPixels(centerPixels, 0, 10, width/2 - 5, height/2 - 5, 10, 10)
        
        for (pixel in centerPixels) {
            if (pixel != android.graphics.Color.WHITE && 
                pixel != android.graphics.Color.TRANSPARENT &&
                pixel != 0) {
                return true
            }
        }
        
        return false
    }
}
