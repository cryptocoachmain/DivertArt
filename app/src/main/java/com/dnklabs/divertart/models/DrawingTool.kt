package com.dnklabs.divertart.models

import androidx.compose.ui.graphics.Color

enum class BrushType(val displayName: String) {
    NORMAL("Normal"),
    SPRAY("Spray"),
    GLITTER("Brillantina"),
    SPARKLE("Destellos"),
    ERASER("Goma"),
    COLOR_PICKER("Cuentagotas")
}

enum class BrushSize(val displayName: String, val strokeWidth: Float) {
    TINY("Mínimo", 1.5f),
    EXTRA_SMALL("Muy Pequeño", 3f),
    SMALL("Pequeño", 5f),
    MEDIUM("Mediano", 10f),
    LARGE("Grande", 20f),
    EXTRA_LARGE("Muy Grande", 35f),
    HUGE("Enorme", 55f)
}

data class DrawingTool(
    val color: Color = Color.Black,
    val brushType: BrushType = BrushType.NORMAL,
    val brushSize: BrushSize = BrushSize.MEDIUM,
    val opacity: Float = 1f
)
