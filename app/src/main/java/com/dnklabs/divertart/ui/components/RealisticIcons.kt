package com.dnklabs.divertart.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun RealisticBrushIcon(
    modifier: Modifier = Modifier,
    tipColor: Color = Color.Red,
    size: Dp = 48.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val width = this.size.width
        val height = this.size.height

        rotate(degrees = 45f, pivot = center) {
            // Handle (Wood)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF8D6E63), Color(0xFF5D4037))
                ),
                topLeft = Offset(width * 0.4f, height * 0.4f),
                size = Size(width * 0.2f, height * 0.5f),
                cornerRadius = CornerRadius(width * 0.05f)
            )

            // Ferrule (Metal)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFE0E0E0), Color(0xFF9E9E9E), Color(0xFFE0E0E0))
                ),
                topLeft = Offset(width * 0.4f, height * 0.3f),
                size = Size(width * 0.2f, height * 0.15f)
            )

            // Bristles (Tip)
            val path = Path().apply {
                moveTo(width * 0.4f, height * 0.3f)
                lineTo(width * 0.6f, height * 0.3f)
                quadraticBezierTo(width * 0.6f, height * 0.1f, width * 0.5f, height * 0.05f)
                quadraticBezierTo(width * 0.4f, height * 0.1f, width * 0.4f, height * 0.3f)
                close()
            }
            drawPath(
                path = path,
                color = tipColor
            )
            
            // Paint dip effect
            drawPath(
                path = Path().apply {
                    moveTo(width * 0.4f, height * 0.2f)
                    lineTo(width * 0.6f, height * 0.2f)
                    lineTo(width * 0.5f, height * 0.05f)
                    close()
                },
                color = tipColor.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun RealisticPaletteIcon(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconColor: Color = Color.Unspecified
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val paletteColor = if (iconColor != Color.Unspecified) iconColor else Color(0xFFA1887F)
        val borderColor = if (iconColor != Color.Unspecified) iconColor.copy(alpha = 0.7f) else Color(0xFF5D4037)
        val baseColor = if (iconColor != Color.Unspecified) iconColor.copy(alpha = 0.3f) else Color(0xFFD7CCC8)

        val path = Path().apply {
            moveTo(w * 0.2f, h * 0.5f)
            cubicTo(w * 0.2f, h * 0.1f, w * 0.8f, h * 0.1f, w * 0.8f, h * 0.5f)
            cubicTo(w * 0.8f, h * 0.9f, w * 0.2f, h * 0.9f, w * 0.2f, h * 0.5f)
            close()
        }
        
        drawPath(
            path = path,
            color = baseColor
        )
        
        drawPath(
            path = path,
            color = borderColor,
            style = Stroke(width = w * 0.02f)
        )

        val colors = if (iconColor != Color.Unspecified) {
            listOf(iconColor, iconColor, iconColor, iconColor)
        } else {
            listOf(Color.Red, Color.Blue, Color.Yellow, Color.Green)
        }
        val positions = listOf(
            Offset(w * 0.35f, h * 0.35f),
            Offset(w * 0.65f, h * 0.35f),
            Offset(w * 0.35f, h * 0.65f),
            Offset(w * 0.65f, h * 0.65f)
        )

        colors.zip(positions).forEach { (color, pos) ->
            drawCircle(
                color = color,
                radius = w * 0.1f,
                center = pos
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.6f),
                radius = w * 0.03f,
                center = Offset(pos.x - w * 0.03f, pos.y - w * 0.03f)
            )
        }
    }
}

@Composable
fun RealisticBucketIcon(
    modifier: Modifier = Modifier,
    fillColor: Color = Color.Magenta,
    size: Dp = 48.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Bucket Body
        val bucketPath = Path().apply {
            moveTo(w * 0.25f, h * 0.3f)
            lineTo(w * 0.75f, h * 0.3f)
            lineTo(w * 0.7f, h * 0.8f)
            lineTo(w * 0.3f, h * 0.8f)
            close()
        }
        drawPath(
            path = bucketPath,
            brush = Brush.linearGradient(
                colors = listOf(Color.LightGray, Color.Gray)
            )
        )

        // Paint inside
        val paintPath = Path().apply {
            moveTo(w * 0.26f, h * 0.32f)
            lineTo(w * 0.74f, h * 0.32f)
            lineTo(w * 0.71f, h * 0.78f)
            lineTo(w * 0.29f, h * 0.78f)
            close()
        }
        drawPath(
            path = paintPath,
            color = fillColor
        )

        // Handle
        drawPath(
            path = Path().apply {
                moveTo(w * 0.25f, h * 0.3f)
                cubicTo(w * 0.25f, h * 0.1f, w * 0.75f, h * 0.1f, w * 0.75f, h * 0.3f)
            },
            color = Color.DarkGray,
            style = Stroke(width = w * 0.05f)
        )
        
        // Spilling paint
        drawCircle(
             color = fillColor,
             radius = w * 0.08f,
             center = Offset(w * 0.8f, h * 0.85f)
        )
    }
}
