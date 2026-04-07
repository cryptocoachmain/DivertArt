package com.dnklabs.divertart.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ColorPalette(
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
    onColorLongPress: (Color) -> Unit
) {
    val colors = listOf(
        Color(0xFFFF0000), // Red
        Color(0xFFFF8800), // Orange
        Color(0xFFFFFF00), // Yellow
        Color(0xFF88FF00), // Lime
        Color(0xFF00FF00), // Green
        Color(0xFF00FFFF), // Cyan
        Color(0xFF0000FF), // Blue
        Color(0xFF8800FF), // Purple
        Color(0xFFFF00FF), // Magenta
        Color(0xFFFF88FF), // Pink
        Color(0xFF8B4513), // Brown
        Color(0xFF000000), // Black
        Color(0xFF808080), // Gray
        Color(0xFFFFFFFF)  // White
    )
    
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        items(colors) { color ->
            ColorButton(
                color = color,
                isSelected = color == selectedColor,
                onClick = { onColorSelected(color) },
                onLongPress = { onColorLongPress(color) }
            )
        }
    }
}

@Composable
fun ColorButton(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isPressed by remember { mutableStateOf(false) }
    
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = if (isSelected) Color(0xFFFF6B35) else Color.Gray,
                shape = CircleShape
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        val job = coroutineScope.launch {
                            delay(1000) // 1 second for long press
                            if (isPressed) {
                                onLongPress()
                            }
                        }
                        tryAwaitRelease()
                        isPressed = false
                        job.cancel()
                    },
                    onTap = {
                        onClick()
                    }
                )
            }
    )
}
