package com.dnklabs.divertart.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnklabs.divertart.models.BrushSize
import com.dnklabs.divertart.models.BrushType
import com.dnklabs.divertart.models.ColorMixingBucket
import com.dnklabs.divertart.models.DrawingTool
import com.dnklabs.divertart.models.SavedProject
import com.dnklabs.divertart.repository.ProjectRepository
import com.dnklabs.divertart.utils.DrawingLayerManager
import com.dnklabs.divertart.utils.DrawingSaver
import com.dnklabs.divertart.utils.ImageAssetCache
import com.dnklabs.divertart.utils.OptimizedFloodFillUtils
import com.dnklabs.divertart.utils.LayerManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.TimeoutCancellationException

data class DrawingPath(
    val points: List<Offset>,
    val tool: DrawingTool
)

class DrawingViewModel : ViewModel() {

    private val templateBitmapCache = mutableMapOf<Int, Bitmap?>()

    private val _templateId = mutableStateOf(0)
    val templateId: Int get() = _templateId.value

    private val _templateBitmap = mutableStateOf<Bitmap?>(null)
    val templateBitmap: Bitmap? get() = _templateBitmap.value

    val currentColor = mutableStateOf(Color.Black)
    val currentBrushType = mutableStateOf(BrushType.NORMAL)
    val currentBrushSize = mutableStateOf(BrushSize.MEDIUM)
    val isPanningMode = mutableStateOf(false)
    val isColorPickerMode = mutableStateOf(false)

    private var layerManager: LayerManager? = null
    private val _layerBitmap = mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    val layerBitmap: androidx.compose.ui.graphics.ImageBitmap? get() = _layerBitmap.value

    private var canvasWidth = 1000
    private var canvasHeight = 1000

    val currentTool = mutableStateOf(
        DrawingTool(
            color = currentColor.value,
            brushType = currentBrushType.value,
            brushSize = currentBrushSize.value
        )
    )

    val drawingPaths = mutableStateOf<List<DrawingPath>>(emptyList())

    private val undoStack = mutableListOf<List<DrawingPath>>()
    private val redoStack = mutableListOf<List<DrawingPath>>()
    private val maxUndoStates = 20

    val canUndo = mutableStateOf(false)
    val canRedo = mutableStateOf(false)

    private val colorBucket = ColorMixingBucket()
    val bucketFillPercentage = mutableStateOf(0f)
    val bucketMixedColor = mutableStateOf(Color.Transparent)
    val showBucketFullWarning = mutableStateOf(false)

    private var bucketFillJob: Job? = null
    private var floodFillJob: Job? = null
    private val floodFillTimeoutMs = 30_000L

    val isFillMode = mutableStateOf(false)
    val fillTolerance = mutableStateOf(10)
    val fillProgress = mutableStateOf(0f)
    val isFillInProgress = mutableStateOf(false)

    val zoomLevel = mutableStateOf(1f)
    val panOffset = mutableStateOf(Offset.Zero)

    var lastSavedProject: SavedProject? = null
        private set

    private var currentProjectId: String? = null
    val legacyProjectMissingColor = mutableStateOf(false)

    fun setTemplate(templateId: Int, context: Context? = null) {
        if (_templateId.value == templateId) return

        _templateId.value = templateId
        currentProjectId = null
        legacyProjectMissingColor.value = false
        drawingPaths.value = emptyList()
        undoStack.clear()
        redoStack.clear()
        canUndo.value = false
        canRedo.value = false
        zoomLevel.value = 1f
        panOffset.value = Offset.Zero
        lastSavedProject = null

        context?.let { ctx ->
            loadTemplateBitmap(ctx, templateId)
        }

        initLayerManager()
    }

    private fun loadTemplateBitmap(context: Context, templateId: Int) {
        templateBitmapCache[templateId]?.let { cached ->
            _templateBitmap.value = cached
            return
        }

        try {
            val template = com.dnklabs.divertart.repository.TemplateRepository.getTemplateById(templateId)
            template?.pngFilename?.let { filename ->
                val bitmap = ImageAssetCache.loadTemplateBitmap(context, filename, targetSize = 1000)
                _templateBitmap.value = bitmap
                templateBitmapCache[templateId] = bitmap
            }
        } catch (e: Exception) {
            e.printStackTrace()
            _templateBitmap.value = null
            templateBitmapCache[templateId] = null
        }
    }

    fun refreshTemplateBitmap(context: Context) {
        loadTemplateBitmap(context, _templateId.value)
    }

    fun initLayerManager(width: Int = 1000, height: Int = 1000) {
        canvasWidth = width
        canvasHeight = height
        layerManager = DrawingLayerManager.createLayerManager(width, height)
        updateLayerBitmap()
    }

    private fun updateLayerBitmap() {
        layerManager?.let { manager ->
            _layerBitmap.value = manager.compositeToImageBitmap()
        }
    }

    fun getLayerManager(): LayerManager? = layerManager

    fun getCompositeBitmap(): android.graphics.Bitmap? {
        return layerManager?.compositeDrawingLayers()
    }

    fun loadProject(project: SavedProject, context: Context? = null) {
        _templateId.value = project.templateId
        currentProjectId = project.id
        drawingPaths.value = project.drawingPaths.map { it.toDrawingPath() }
        undoStack.clear()
        redoStack.clear()
        canUndo.value = false
        canRedo.value = false
        zoomLevel.value = 1f
        panOffset.value = Offset.Zero
        lastSavedProject = project
        legacyProjectMissingColor.value = project.colorLayerPath.isNullOrEmpty()

        initLayerManager()
        redrawAllPaths()

        project.colorLayerPath?.let { path ->
            try {
                val bitmap = BitmapFactory.decodeFile(path)
                if (bitmap != null) {
                    layerManager?.getColorLayer()?.let { colorLayer ->
                        colorLayer.bitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        updateLayerBitmap()

        context?.let { ctx ->
            loadTemplateBitmap(ctx, project.templateId)
        }
    }

    fun convertLegacyProjectToSnapshot(context: Context) {
        val projectId = currentProjectId ?: return
        val templateBmp = _templateBitmap.value
        val snapshot = DrawingSaver.createCanvasSnapshotBitmap(
            drawingPaths = drawingPaths.value,
            templateBitmap = templateBmp,
            outputSize = DrawingSaver.MEDIUM_QUALITY_SIZE,
            includeTemplate = false
        )

        val updated = ProjectRepository.updateProjectColorLayer(
            context = context,
            projectId = projectId,
            colorLayerBitmap = snapshot,
            clearDrawingPaths = true
        )
        updated?.let {
            lastSavedProject = it
            legacyProjectMissingColor.value = false
        }

        drawingPaths.value = emptyList()
        undoStack.clear()
        redoStack.clear()
        canUndo.value = false
        canRedo.value = false

        initLayerManager()
        layerManager?.getColorLayer()?.let { colorLayer ->
            colorLayer.bitmap = snapshot.copy(Bitmap.Config.ARGB_8888, true)
        }
        updateLayerBitmap()
    }

    fun saveProject(context: Context, templateName: String, thumbnailBitmap: Bitmap? = null): SavedProject {
        val project = ProjectRepository.saveProject(
            context = context,
            templateId = _templateId.value,
            templateName = templateName,
            drawingPaths = drawingPaths.value,
            thumbnailBitmap = thumbnailBitmap,
            colorLayerBitmap = layerManager?.getColorLayer()?.bitmap
        )
        lastSavedProject = project
        return project
    }

    fun saveProjectAsync(context: Context, templateName: String, thumbnailBitmap: Bitmap? = null, onComplete: (SavedProject) -> Unit = {}) {
        viewModelScope.launch {
            val project = ProjectRepository.saveProject(
                context = context,
                templateId = _templateId.value,
                templateName = templateName,
                drawingPaths = drawingPaths.value,
                thumbnailBitmap = thumbnailBitmap,
                colorLayerBitmap = layerManager?.getColorLayer()?.bitmap
            )
            lastSavedProject = project
            withContext(Dispatchers.Main) {
                onComplete(project)
            }
        }
    }

    fun setColor(color: Color) {
        currentColor.value = color
        updateCurrentTool()
    }

    fun setBrushType(brushType: BrushType) {
        currentBrushType.value = brushType
        when (brushType) {
            BrushType.COLOR_PICKER -> isColorPickerMode.value = true
            else -> isColorPickerMode.value = false
        }
        updateCurrentTool()
    }

    fun setCanvasSize(width: Int, height: Int) {
        if (width != canvasWidth || height != canvasHeight) {
            canvasWidth = width
            canvasHeight = height
            initLayerManager(width, height)
            redrawAllPaths()
        }
    }

    fun setBrushSize(brushSize: BrushSize) {
        currentBrushSize.value = brushSize
        updateCurrentTool()
    }

    fun setPanningMode(enabled: Boolean) {
        isPanningMode.value = enabled
    }

    fun setColorPickerMode(enabled: Boolean) {
        isColorPickerMode.value = enabled
        if (enabled) {
            currentBrushType.value = BrushType.COLOR_PICKER
        } else if (currentBrushType.value == BrushType.COLOR_PICKER) {
            currentBrushType.value = BrushType.NORMAL
        }
        updateCurrentTool()
    }

    private fun updateCurrentTool() {
        currentTool.value = DrawingTool(
            color = currentColor.value,
            brushType = currentBrushType.value,
            brushSize = currentBrushSize.value
        )
    }

    fun addPath(path: DrawingPath) {
        undoStack.add(drawingPaths.value.toList())
        if (undoStack.size > maxUndoStates) {
            undoStack.removeAt(0)
        }
        redoStack.clear()

        drawingPaths.value = drawingPaths.value + path

        drawSinglePath(path)
        updateLayerBitmap()
        updateUndoRedoState()
    }

    private fun drawSinglePath(path: DrawingPath) {
        layerManager?.getDrawingLayer()?.let { layer ->
            val points = path.points
            if (points.isEmpty()) return
            
            layer.invalidateCache()
            val canvas = Canvas(layer.bitmap)
            
            when (path.tool.brushType) {
                BrushType.SPRAY -> {
                    drawSprayOnCanvas(canvas, points, path.tool)
                }
                BrushType.ERASER -> {
                    drawEraserOnCanvas(canvas, points, path.tool)
                }
                BrushType.GLITTER -> {
                    drawStrokeOnCanvas(canvas, points, path.tool)
                    drawGlitterOnCanvas(canvas, points, path.tool)
                }
                BrushType.SPARKLE -> {
                    drawStrokeOnCanvas(canvas, points, path.tool)
                    drawSparkleOnCanvas(canvas, points, path.tool)
                }
                else -> {
                    drawStrokeOnCanvas(canvas, points, path.tool)
                }
            }
        }
    }
    
    private fun drawStrokeOnCanvas(canvas: Canvas, points: List<Offset>, tool: DrawingTool) {
        if (points.size < 2) return
        
        val paint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            color = tool.color.toArgb()
            strokeWidth = tool.brushSize.strokeWidth * 2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            alpha = (tool.opacity * 255).toInt()
        }
        
        val androidPath = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }
        
        canvas.drawPath(androidPath, paint)
    }
    
    private fun drawSprayOnCanvas(canvas: Canvas, points: List<Offset>, tool: DrawingTool) {
        val paint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
            color = tool.color.toArgb()
            alpha = (tool.opacity * 0.8f * 255).toInt()
        }
        
        val random = java.util.Random(42)
        
        for (point in points) {
            for (i in 0 until 12) {
                val offsetX = (random.nextDouble() - 0.5) * tool.brushSize.strokeWidth * 3
                val offsetY = (random.nextDouble() - 0.5) * tool.brushSize.strokeWidth * 3
                val radius = (random.nextDouble() * 3 + 1).toFloat()
                
                canvas.drawCircle(
                    point.x + offsetX.toFloat(),
                    point.y + offsetY.toFloat(),
                    radius,
                    paint
                )
            }
        }
    }
    
    private fun drawEraserOnCanvas(canvas: Canvas, points: List<Offset>, tool: DrawingTool) {
        val paint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
            strokeWidth = tool.brushSize.strokeWidth * 2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        
        if (points.size < 2) {
            canvas.drawCircle(points[0].x, points[0].y, tool.brushSize.strokeWidth, paint)
            return
        }
        
        val androidPath = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }
        
        canvas.drawPath(androidPath, paint)
    }
    
    private fun drawGlitterOnCanvas(canvas: Canvas, points: List<Offset>, tool: DrawingTool) {
        val paint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
            color = android.graphics.Color.WHITE
            alpha = (0.7f * 255).toInt()
        }
        val random = java.util.Random(123)
        
        for (point in points) {
            if (random.nextDouble() > 0.6) {
                canvas.drawCircle(
                    point.x,
                    point.y,
                    tool.brushSize.strokeWidth * 0.4f,
                    paint
                )
            }
        }
    }
    
    private fun drawSparkleOnCanvas(canvas: Canvas, points: List<Offset>, tool: DrawingTool) {
        val paint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
            color = android.graphics.Color.WHITE
            alpha = (0.9f * 255).toInt()
        }
        val random = java.util.Random(456)
        
        for (point in points) {
            if (random.nextDouble() > 0.75) {
                canvas.drawCircle(
                    point.x,
                    point.y,
                    tool.brushSize.strokeWidth * 0.3f,
                    paint
                )
            }
        }
    }

    private fun redrawAllPaths() {
        layerManager?.getDrawingLayer()?.let { layer ->
            layer.clear()
            val paths = drawingPaths.value
            if (paths.isEmpty()) return
            
            for (drawingPath in paths) {
                drawSinglePath(drawingPath)
            }
            layer.invalidateCache()
        }
    }

    fun cancelFloodFill() {
        floodFillJob?.cancel()
        floodFillJob = null
        isFillInProgress.value = false
        fillProgress.value = 0f
    }

    fun applyFloodFill(x: Float, y: Float, fillColor: Color, tolerance: Int = 10) {
        cancelFloodFill()

        floodFillJob = viewModelScope.launch {
            isFillInProgress.value = true
            fillProgress.value = 0f

            try {
                layerManager?.let { manager ->
                    manager.pushUndoState()
                    val colorLayer = manager.getColorLayer()
                    if (colorLayer != null) {
                        val startX = x.toInt().coerceIn(0, canvasWidth - 1)
                        val startY = y.toInt().coerceIn(0, canvasHeight - 1)
                        val androidColor = fillColor.toArgb()

                        val filledBitmap = withContext(Dispatchers.Default) {
                            try {
                                OptimizedFloodFillUtils.fillWithTimeout(
                                    bitmap = colorLayer.bitmap,
                                    startX = startX,
                                    startY = startY,
                                    fillColor = androidColor,
                                    tolerance = tolerance,
                                    protectBlackLines = true,
                                    timeoutMs = floodFillTimeoutMs,
                                    onProgress = { progress ->
                                        fillProgress.value = progress
                                    }
                                )
                            } catch (e: TimeoutCancellationException) {
                                null
                            }
                        }

                        if (filledBitmap != null) {
                            colorLayer.invalidateCache()
                            updateLayerBitmap()
                        }
                    } else {
                        val drawingLayer = manager.getDrawingLayer()
                        if (drawingLayer != null) {
                            val startX = x.toInt().coerceIn(0, canvasWidth - 1)
                            val startY = y.toInt().coerceIn(0, canvasHeight - 1)
                            val androidColor = fillColor.toArgb()

                            val filledBitmap = withContext(Dispatchers.Default) {
                                try {
                                    OptimizedFloodFillUtils.fillWithTimeout(
                                        bitmap = drawingLayer.bitmap,
                                        startX = startX,
                                        startY = startY,
                                        fillColor = androidColor,
                                        tolerance = tolerance,
                                        protectBlackLines = true,
                                        timeoutMs = floodFillTimeoutMs,
                                        onProgress = { progress ->
                                            fillProgress.value = progress
                                        }
                                    )
                                } catch (e: TimeoutCancellationException) {
                                    null
                                }
                            }

                            if (filledBitmap != null) {
                                drawingLayer.invalidateCache()
                                updateLayerBitmap()
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                fillProgress.value = 1f
                isFillInProgress.value = false
            }
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return

        val previousPaths = undoStack.removeAt(undoStack.size - 1)
        redoStack.add(drawingPaths.value.toList())

        drawingPaths.value = previousPaths
        redrawAllPaths()
        updateLayerBitmap()
        updateUndoRedoState()
    }

    fun redo() {
        if (redoStack.isEmpty()) return

        val nextPaths = redoStack.removeAt(redoStack.size - 1)
        undoStack.add(drawingPaths.value.toList())

        drawingPaths.value = nextPaths
        redrawAllPaths()
        updateLayerBitmap()
        updateUndoRedoState()
    }

    fun removePathsWithPoints(points: List<Offset>, eraserSize: Float) {
        if (points.isEmpty()) return

        val eraserSizeSquared = eraserSize * 2 * (eraserSize * 2)
        val currentEraserPoints = points.toList()

        undoStack.add(drawingPaths.value.toList())
        if (undoStack.size > maxUndoStates) {
            undoStack.removeAt(0)
        }
        redoStack.clear()

        layerManager?.let { manager ->
            val drawingLayer = manager.getDrawingLayer()
            val colorLayer = manager.getColorLayer()

            drawingLayer?.let { layer ->
                val previousBlend = layer.blendMode
                layer.blendMode = com.dnklabs.divertart.utils.LayerBlendMode.CLEAR
                currentEraserPoints.forEach { point ->
                    layer.drawCircle(point.x, point.y, eraserSize * 2f, Color.Transparent, fill = true)
                }
                layer.blendMode = previousBlend
            }

            colorLayer?.let { layer ->
                currentEraserPoints.forEach { point ->
                    layer.clearCircleProtected(point.x, point.y, eraserSize * 2f)
                }
            }

            updateLayerBitmap()
        }

        viewModelScope.launch {
            val currentPaths = drawingPaths.value
            if (currentPaths.isEmpty()) return@launch

            val pathsToRemove = withContext(Dispatchers.Default) {
                val toRemove = mutableSetOf<DrawingPath>()

                var eMinX = Float.MAX_VALUE
                var eMinY = Float.MAX_VALUE
                var eMaxX = Float.MIN_VALUE
                var eMaxY = Float.MIN_VALUE

                for (p in currentEraserPoints) {
                    if (p.x < eMinX) eMinX = p.x
                    if (p.x > eMaxX) eMaxX = p.x
                    if (p.y < eMinY) eMinY = p.y
                    if (p.y > eMaxY) eMaxY = p.y
                }

                val radius = eraserSize * 2
                eMinX -= radius
                eMinY -= radius
                eMaxX += radius
                eMaxY += radius

                for (path in currentPaths) {
                    var pMinX = Float.MAX_VALUE
                    var pMinY = Float.MAX_VALUE
                    var pMaxX = Float.MIN_VALUE
                    var pMaxY = Float.MIN_VALUE

                    for (p in path.points) {
                        if (p.x < pMinX) pMinX = p.x
                        if (p.x > pMaxX) pMaxX = p.x
                        if (p.y < pMinY) pMinY = p.y
                        if (p.y > pMaxY) pMaxY = p.y
                    }

                    if (pMaxX < eMinX || pMinX > eMaxX || pMaxY < eMinY || pMinY > eMaxY) {
                        continue
                    }

                    var hit = false
                    for (pathPoint in path.points) {
                        for (eraserPoint in currentEraserPoints) {
                            val dx = pathPoint.x - eraserPoint.x
                            val dy = pathPoint.y - eraserPoint.y
                            if (dx * dx + dy * dy < eraserSizeSquared) {
                                hit = true
                                break
                            }
                        }
                        if (hit) break
                    }
                    if (hit) toRemove.add(path)
                }
                toRemove
            }

            if (pathsToRemove.isNotEmpty()) {
                drawingPaths.value = drawingPaths.value.filter { it !in pathsToRemove }
            }

            updateUndoRedoState()
        }
    }

    private fun updateUndoRedoState() {
        canUndo.value = undoStack.isNotEmpty()
        canRedo.value = redoStack.isNotEmpty()
    }

    fun addPaintToBucket(baseColor: Color) {
        if (colorBucket.fillPercentage >= 100f) {
            showBucketFullWarning.value = true
            viewModelScope.launch {
                delay(2000)
                showBucketFullWarning.value = false
            }
            return
        }

        colorBucket.addColor(baseColor, 5f)
        bucketFillPercentage.value = colorBucket.fillPercentage
        bucketMixedColor.value = colorBucket.mixedColor
    }

    fun startBucketFill(baseColor: Color) {
        addPaintToBucket(baseColor)
    }

    fun stopBucketFill() {
    }

    fun cleanBucket() {
        colorBucket.clear()
        bucketFillPercentage.value = 0f
        bucketMixedColor.value = Color.Transparent
    }

    fun selectBucketColor() {
        if (bucketMixedColor.value != Color.Transparent) {
            currentColor.value = bucketMixedColor.value
            updateCurrentTool()
        }
    }

    fun setZoom(zoom: Float) {
        zoomLevel.value = zoom
    }

    fun setPan(pan: Offset) {
        panOffset.value = pan
    }

    fun zoomIn() {
        var newZoom = zoomLevel.value + 0.5f
        if (newZoom > 5f) newZoom = 5f
        setZoom(newZoom)
    }

    fun zoomOut() {
        var newZoom = zoomLevel.value - 0.5f
        if (newZoom < 0.5f) newZoom = 0.5f
        setZoom(newZoom)
        if (newZoom <= 1f) setPan(Offset.Zero)
    }

    fun resetZoom() {
        setZoom(1f)
        setPan(Offset.Zero)
    }

    fun fitToScreen() {
        setZoom(1f)
        setPan(Offset.Zero)
    }
}
