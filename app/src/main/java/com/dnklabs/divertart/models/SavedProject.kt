package com.dnklabs.divertart.models

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.dnklabs.divertart.viewmodel.DrawingPath
import java.util.Date

data class SavedProject(
    val id: String,
    val templateId: Int,
    val templateName: String,
    val lastSaved: Date,
    val drawingPaths: List<SerializableDrawingPath>,
    val thumbnailPath: String? = null,
    val colorLayerPath: String? = null
)

data class SerializableDrawingPath(
    val points: List<SerializableOffset>,
    val colorRed: Float,
    val colorGreen: Float,
    val colorBlue: Float,
    val colorAlpha: Float,
    val brushTypeName: String,
    val brushSizeName: String,
    val opacity: Float
) {
    fun toDrawingPath(): DrawingPath {
        val brushType = BrushType.values().find { it.name == brushTypeName } ?: BrushType.NORMAL
        val brushSize = BrushSize.values().find { it.name == brushSizeName } ?: BrushSize.MEDIUM
        return DrawingPath(
            points = points.map { Offset(it.x, it.y) },
            tool = DrawingTool(
                color = Color(colorRed, colorGreen, colorBlue, colorAlpha),
                brushType = brushType,
                brushSize = brushSize,
                opacity = opacity
            )
        )
    }
    
    companion object {
        fun fromDrawingPath(path: DrawingPath): SerializableDrawingPath {
            return SerializableDrawingPath(
                points = path.points.map { SerializableOffset(it.x, it.y) },
                colorRed = path.tool.color.red,
                colorGreen = path.tool.color.green,
                colorBlue = path.tool.color.blue,
                colorAlpha = path.tool.color.alpha,
                brushTypeName = path.tool.brushType.name,
                brushSizeName = path.tool.brushSize.name,
                opacity = path.tool.opacity
            )
        }
    }
}

data class SerializableOffset(val x: Float, val y: Float)
