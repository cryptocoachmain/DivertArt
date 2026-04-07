package com.dnklabs.divertart.ui.components

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntSize
import com.dnklabs.divertart.models.BrushType
import com.dnklabs.divertart.models.DrawingTool
import com.dnklabs.divertart.models.Template
import com.dnklabs.divertart.viewmodel.DrawingPath
import kotlin.math.roundToInt
import com.dnklabs.divertart.utils.ImageAssetCache

private const val DEBUG_FORCE_BLACK_COLORS = false

@Composable
fun DrawingCanvas(
    template: Template?,
    drawingPaths: List<DrawingPath>,
    currentTool: DrawingTool,
    onDrawPath: (DrawingPath) -> Unit,
    onErasePaths: (List<Offset>, Float) -> Unit = { _, _ -> },
    onColorPicked: (Color) -> Unit = {},
    onFloodFill: (Float, Float, Color) -> Unit = { _, _, _ -> },
    zoomLevel: Float = 1f,
    panOffset: Offset = Offset.Zero,
    onZoomChange: (Float) -> Unit = {},
    onPanChange: (Offset) -> Unit = {},
    isPanningMode: Boolean = false,
    isColorPickerMode: Boolean = false,
    isFillMode: Boolean = false,
    onPanComplete: () -> Unit = {},
    layerBitmap: ImageBitmap? = null,
    onCanvasSizeChanged: (Int, Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var currentPath by remember { mutableStateOf(listOf<Offset>()) }
    var pngBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    
    val currentZoomLevel by rememberUpdatedState(zoomLevel)
    val currentPanOffset by rememberUpdatedState(panOffset)
    val currentToolState by rememberUpdatedState(currentTool)
    val isColorPickerModeState by rememberUpdatedState(isColorPickerMode)
    val isFillModeState by rememberUpdatedState(isFillMode)
    
    var canvasWidthPx by remember { mutableStateOf(0) }
    var canvasHeightPx by remember { mutableStateOf(0) }
    
    LaunchedEffect(template?.pngFilename) {
        if (template?.pngFilename != null) {
            pngBitmap = ImageAssetCache.loadTemplateImageBitmap(context, template.pngFilename!!, targetSize = 1000)
        } else {
            pngBitmap = null
        }
    }

    Box(modifier = Modifier.fillMaxSize().clip(RectangleShape).onSizeChanged { size ->
        canvasWidthPx = size.width
        canvasHeightPx = size.height
        onCanvasSizeChanged(1000, 1000) // Coincidir con el sistema de coordenadas 0-1000
    }) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(currentTool, isPanningMode, isColorPickerMode, isFillMode) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        
                        var mode = if (isPanningMode) GestureMode.PANNING_TOOL 
                                   else if (isColorPickerModeState) GestureMode.COLOR_PICKING
                                   else if (isFillModeState) GestureMode.FILL
                                   else if (currentToolState.brushType == BrushType.ERASER) GestureMode.ERASING
                                   else GestureMode.DRAWING
                        
                        do {
                            val event = awaitPointerEvent()
                            val pointerCount = event.changes.size
                            
                            if (mode == GestureMode.PANNING_TOOL) {
                                val panChange = event.calculatePan()
                                if (panChange != Offset.Zero) {
                                    val proposedPan = currentPanOffset + panChange
                                    onPanChange(proposedPan)
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                                
                            } else if (mode == GestureMode.COLOR_PICKING) {
                                if (pointerCount == 1) {
                                    val change = event.changes.first()
                                    if (change.pressed) {
                                        val offset = change.position
                                        val pickedColor = pickColorAtPosition(
                                            offset, 
                                            drawingPaths, 
                                            pngBitmap,
                                            size.width.toFloat(),
                                            size.height.toFloat(),
                                            currentZoomLevel,
                                            currentPanOffset
                                        )
                                        if (pickedColor != null) {
                                            onColorPicked(pickedColor)
                                        }
                                        change.consume()
                                    }
                                }
                                
                            } else if (mode == GestureMode.FILL) {
                                // Flood fill mode - single tap to fill
                                if (pointerCount == 1) {
                                    val change = event.changes.first()
                                    if (change.pressed) {
                                        val offset = change.position
                                        
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val w = size.width.toFloat()
                                        val h = size.height.toFloat()
                                        
                                        val zoom = currentZoomLevel
                                        val pan = currentPanOffset
                                        
                                        val dx = offset.x - pan.x
                                        val dy = offset.y - pan.y
                                        
                                        val lx = (dx - cx) / zoom + cx
                                        val ly = (dy - cy) / zoom + cy
                                        
                                        val nx = (lx / w) * 1000f
                                        val ny = (ly / h) * 1000f
                                        
                                        // Trigger flood fill
                                        onFloodFill(nx, ny, currentToolState.color)
                                        change.consume()
                                    }
                                }
                                
                            } else if (mode == GestureMode.ERASING) {
                                if (pointerCount == 1) {
                                    val change = event.changes.first()
                                    if (change.pressed) {
                                        val offset = change.position
                                        
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val w = size.width.toFloat()
                                        val h = size.height.toFloat()
                                        
                                        val zoom = currentZoomLevel
                                        val pan = currentPanOffset
                                        
                                        val dx = offset.x - pan.x
                                        val dy = offset.y - pan.y
                                        
                                        val lx = (dx - cx) / zoom + cx
                                        val ly = (dy - cy) / zoom + cy
                                        
                                        val nx = (lx / w) * 1000f
                                        val ny = (ly / h) * 1000f
                                        
                                        val point = Offset(nx, ny)
                                        
                                        onErasePaths(listOf(point), currentToolState.brushSize.strokeWidth)

                                        if (currentPath.isEmpty()) {
                                            currentPath = listOf(point)
                                        } else {
                                            currentPath = currentPath + point
                                        }
                                        change.consume()
                                    }
                                }
                                
                            } else if (mode == GestureMode.DRAWING) {
                                if (pointerCount >= 2) {
                                    if (currentPath.isNotEmpty()) {
                                        onDrawPath(DrawingPath(currentPath, currentToolState))
                                        currentPath = emptyList()
                                    }
                                    mode = GestureMode.TRANSFORMING
                                } else if (pointerCount == 1) {
                                    val change = event.changes.first()
                                    if (change.pressed) {
                                        val offset = change.position
                                        
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val w = size.width.toFloat()
                                        val h = size.height.toFloat()
                                        
                                        val zoom = currentZoomLevel
                                        val pan = currentPanOffset
                                        
                                        val dx = offset.x - pan.x
                                        val dy = offset.y - pan.y
                                                                        
                                        val lx = (dx - cx) / zoom + cx
                                        val ly = (dy - cy) / zoom + cy
                                        
                                        val nx = (lx / w) * 1000f
                                        val ny = (ly / h) * 1000f
                                        
                                        val point = Offset(nx, ny)
                                        if (currentPath.isEmpty()) {
                                            currentPath = listOf(point)
                                        } else {
                                            currentPath = currentPath + point
                                        }
                                        change.consume()
                                    }
                                }
                            } else {
                                if (pointerCount >= 2) {
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    
                                    if (zoomChange != 1f || panChange != Offset.Zero) {
                                        val zoom = currentZoomLevel
                                        val pan = currentPanOffset
                                        
                                        val newZoom = (zoom * zoomChange).coerceIn(1f, 5f)
                                        onZoomChange(newZoom)
                                        
                                        val proposedPan = pan + panChange
                                        onPanChange(proposedPan)
                                        
                                        event.changes.forEach { 
                                            if (it.positionChanged()) it.consume() 
                                        }
                                    }
                                }
                            }
                            
                        } while (event.changes.any { it.pressed })
                        
                        if (currentPath.isNotEmpty()) {
                            if (mode == GestureMode.ERASING) {
                                // Real-time erasing already handled, just clean up
                            } else if (mode == GestureMode.DRAWING) {
                                onDrawPath(DrawingPath(currentPath, currentToolState))
                            }
                            currentPath = emptyList()
                        }
                        
                        if (isPanningMode) {
                            onPanComplete()
                        }
                    }
                }
        ) {
            val canvasWidth = size.width
            val canvasHeight = size.height

            drawRect(Color.White)

            withTransform({
                translate(panOffset.x, panOffset.y)
                scale(zoomLevel, zoomLevel, pivot = Offset(canvasWidth / 2f, canvasHeight / 2f))
            }) {
                // Dibujar las capas primero (fondo, color, dibujo)
                layerBitmap?.let { bitmap ->
                    drawImage(
                        image = bitmap,
                        srcSize = IntSize(bitmap.width, bitmap.height),
                        dstSize = IntSize(canvasWidth.roundToInt(), canvasHeight.roundToInt()),
                        filterQuality = FilterQuality.High
                    )
                }

                // Luego dibujar los paths existentes si no hay layerBitmap
                if (layerBitmap == null) {
                    drawingPaths.forEach { drawingPath ->
                        drawDrawingPath(drawingPath, canvasWidth, canvasHeight)
                    }
                }

                // Dibujar el path actual
                if (currentPath.isNotEmpty() && currentTool.brushType != BrushType.ERASER) {
                    val tempDrawingPath = DrawingPath(currentPath, currentTool)
                    drawDrawingPath(tempDrawingPath, canvasWidth, canvasHeight)
                }
                
                if (currentPath.isNotEmpty() && currentTool.brushType == BrushType.ERASER) {
                    // Use drawDrawingPath with BlendMode.Clear for real-time erasing
                    val tempEraserPath = DrawingPath(currentPath, currentTool)
                    drawDrawingPath(tempEraserPath, canvasWidth, canvasHeight)
                }
                
                // Dibujar el template/PNG encima
                pngBitmap?.let { bitmap ->
                    drawImage(
                        image = bitmap,
                        srcSize = IntSize(bitmap.width, bitmap.height),
                        dstSize = IntSize(canvasWidth.roundToInt(), canvasHeight.roundToInt()),
                        filterQuality = FilterQuality.High
                    )
                }
            }
        }
    }
}

private enum class GestureMode {
    DRAWING, TRANSFORMING, PANNING_TOOL, ERASING, COLOR_PICKING, FILL
}

private fun pickColorAtPosition(
    position: Offset,
    drawingPaths: List<DrawingPath>,
    templateBitmap: ImageBitmap?,
    canvasWidth: Float,
    canvasHeight: Float,
    zoomLevel: Float,
    panOffset: Offset
): Color? {
    val cx = canvasWidth / 2f
    val cy = canvasHeight / 2f
    
    val dx = position.x - panOffset.x
    val dy = position.y - panOffset.y
    
    val lx = (dx - cx) / zoomLevel + cx
    val ly = (dy - cy) / zoomLevel + cy
    
    val nx = (lx / canvasWidth) * 1000f
    val ny = (ly / canvasHeight) * 1000f
    
    for (path in drawingPaths.reversed()) {
        for (point in path.points) {
            val distance = kotlin.math.sqrt(
                (point.x - nx) * (point.x - nx) + (point.y - ny) * (point.y - ny)
            )
            if (distance < path.tool.brushSize.strokeWidth) {
                return path.tool.color
            }
        }
    }
    
    return null
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawEraserPath(
    points: List<Offset>,
    canvasWidth: Float,
    canvasHeight: Float,
    eraserSize: Float
) {
    if (points.isEmpty()) return
    
    val scaleX = canvasWidth / 1000f
    val scaleY = canvasHeight / 1000f
    
    // Only draw the last 20 points to show the current erasing area and save resources
    val pointsToShow = if (points.size > 20) points.takeLast(20) else points
    
    pointsToShow.forEach { point ->
        drawCircle(
            color = Color.Gray.copy(alpha = 0.3f), // Subtle gray to see what we erase
            radius = eraserSize * 3, // Slightly larger than actual eraser to be visible
            center = Offset(point.x * scaleX, point.y * scaleY),
            style = Stroke(width = 1f)
        )
    }
    
    // Final circle for current position
    val last = points.last()
    drawCircle(
        color = Color.Red.copy(alpha = 0.4f),
        radius = eraserSize * 2,
        center = Offset(last.x * scaleX, last.y * scaleY),
        style = Stroke(width = 2f)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDrawingPath(
    drawingPath: DrawingPath,
    canvasWidth: Float,
    canvasHeight: Float
) {
    if (drawingPath.points.isEmpty()) return

    if (drawingPath.tool.brushType == BrushType.SPRAY) {
        drawingPath.points.forEach { point ->
            val scaleX = canvasWidth / 1000f
            val scaleY = canvasHeight / 1000f
            for (i in 0 until 12) {
                val offsetX = (Math.random() - 0.5) * drawingPath.tool.brushSize.strokeWidth * 3
                val offsetY = (Math.random() - 0.5) * drawingPath.tool.brushSize.strokeWidth * 3
                val randomRadius = (Math.random() * 3 + 1).toFloat()

                drawCircle(
                    color = drawingPath.tool.color,
                    radius = randomRadius,
                    center = Offset(
                        point.x * scaleX + offsetX.toFloat(),
                        point.y * scaleY + offsetY.toFloat()
                    ),
                    alpha = drawingPath.tool.opacity * 0.8f
                )
            }
        }
        return
    }

    // True eraser using BlendMode.Clear
    if (drawingPath.tool.brushType == BrushType.ERASER) {
        val scaleX = canvasWidth / 1000f
        val scaleY = canvasHeight / 1000f
        val eraserRadius = drawingPath.tool.brushSize.strokeWidth
        
        if (drawingPath.points.size < 2) {
            // Single point - draw a circle to erase
            val point = drawingPath.points[0]
            drawCircle(
                color = Color.Black,  // Color is ignored with BlendMode.Clear but ensure non-transparent for stability
                radius = eraserRadius,
                center = Offset(point.x * scaleX, point.y * scaleY),
                blendMode = BlendMode.Clear
            )
            return
        }
        
        // Multiple points - draw path with BlendMode.Clear
        val path = Path().apply {
            val firstPoint = drawingPath.points[0]
            moveTo(firstPoint.x * scaleX, firstPoint.y * scaleY)
            for (i in 1 until drawingPath.points.size) {
                val point = drawingPath.points[i]
                lineTo(point.x * scaleX, point.y * scaleY)
            }
        }
        
        drawPath(
            path = path,
            color = Color.Black,  // Color is ignored with BlendMode.Clear
            style = Stroke(
                width = eraserRadius * 2,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            ),
            blendMode = BlendMode.Clear
        )
        return
    }

    if (drawingPath.points.size < 2) return

    val scaleX = canvasWidth / 1000f
    val scaleY = canvasHeight / 1000f

    val path = Path().apply {
        val firstPoint = drawingPath.points[0]
        moveTo(firstPoint.x * scaleX, firstPoint.y * scaleY)
        for (i in 1 until drawingPath.points.size) {
            val point = drawingPath.points[i]
            lineTo(point.x * scaleX, point.y * scaleY)
        }
    }

    val (effectiveColor, effectiveAlpha) = getColorAndAlphaForBrushType(drawingPath.tool)

    drawPath(
        path = path,
        color = effectiveColor,
        style = Stroke(
            width = drawingPath.tool.brushSize.strokeWidth * 2,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        ),
        alpha = effectiveAlpha
    )

    if (drawingPath.tool.brushType == BrushType.GLITTER) {
        drawingPath.points.forEach { point ->
            if (Math.random() > 0.6) {
                drawCircle(
                    color = Color.White,
                    radius = drawingPath.tool.brushSize.strokeWidth * 0.4f,
                    center = Offset(point.x * scaleX, point.y * scaleY),
                    alpha = 0.7f
                )
            }
        }
    } else if (drawingPath.tool.brushType == BrushType.SPARKLE) {
        drawingPath.points.forEach { point ->
            if (Math.random() > 0.75) {
                drawCircle(
                    color = Color.White,
                    radius = drawingPath.tool.brushSize.strokeWidth * 0.3f,
                    center = Offset(point.x * scaleX, point.y * scaleY),
                    alpha = 0.9f
                )
            }
        }
    }
}

private fun getColorAndAlphaForBrushType(tool: DrawingTool): Pair<Color, Float> {
    // DEBUG: Force black to verify rendering issue
    if (DEBUG_FORCE_BLACK_COLORS) {
        return Pair(Color.Black, tool.opacity)
    }
    return when (tool.brushType) {
        BrushType.NORMAL -> Pair(tool.color, tool.opacity)
        BrushType.SPRAY -> Pair(tool.color, tool.opacity * 0.8f)
        BrushType.GLITTER -> Pair(tool.color.copy(alpha = 0.95f), tool.opacity)
        BrushType.SPARKLE -> Pair(tool.color, tool.opacity)
        BrushType.ERASER -> Pair(Color.White, tool.opacity)
        BrushType.COLOR_PICKER -> Pair(tool.color, tool.opacity)
    }
}
