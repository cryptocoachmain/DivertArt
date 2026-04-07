package com.dnklabs.divertart.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dnklabs.divertart.models.BrushSize
import com.dnklabs.divertart.models.BrushType

@Suppress("UNUSED_PARAMETER")
@Composable
fun DrawingToolbar(
    activeMenu: ToolbarMenu?,
    onMenuChange: (ToolbarMenu?) -> Unit,
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
    onColorLongPress: (Color) -> Unit,
    selectedBrushType: BrushType,
    onBrushTypeSelected: (BrushType) -> Unit,
    selectedBrushSize: BrushSize,
    onBrushSizeSelected: (BrushSize) -> Unit,
    bucketFillPercentage: Float,
    bucketColor: Color,
    onBucketFillStart: (Color) -> Unit,
    onBucketFillStop: () -> Unit,
    onBucketClean: () -> Unit,
    onBucketColorSelect: () -> Unit,
    zoomLevel: Float = 1f,
    onZoomIn: () -> Unit = {},
    onZoomOut: () -> Unit = {},
    onZoomReset: () -> Unit = {},
    onZoomFit: () -> Unit = {},
    isPanningMode: Boolean, 
    onTogglePanningMode: () -> Unit,
    isColorPickerMode: Boolean = false,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    canUndo: Boolean,
    canRedo: Boolean,
    // Guardado en galería deshabilitado - onSave: () -> Unit,
    onSaveDrawingOnly: () -> Unit = {},
    onSaveColorOnly: () -> Unit = {},
    onSaveFullComposite: () -> Unit = {},
    onColorMixing: () -> Unit = {},
    // Nuevos parámetros para Flood Fill
    isFillMode: Boolean = false,
    fillColor: Color = Color.White,
    onFillColorSelected: (Color) -> Unit = {},
    fillTolerance: Int = 10,
    onFillToleranceChanged: (Int) -> Unit = {},
    fillProgress: Float = 0f,
    isFillInProgress: Boolean = false,
    onCancelFill: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp)
    ) {
        // Barra de herramientas principal
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(selectedColor)
                .padding(horizontal = 2.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Botón de Pincel
            ToolbarIconButton(
                onClick = { onMenuChange(if (activeMenu == ToolbarMenu.BRUSH) null else ToolbarMenu.BRUSH) },
                isActive = activeMenu == ToolbarMenu.BRUSH || selectedBrushType == BrushType.ERASER,
                label = "Pincel",
                iconSize = 28.dp,
                backgroundColor = Color.White.copy(alpha = 0.2f)
            ) {
                when (selectedBrushType) {
                    BrushType.ERASER -> Icon(Icons.Default.Delete, null, tint = Color.White, modifier = Modifier.size(28.dp))
                    BrushType.COLOR_PICKER -> Icon(Icons.Default.Colorize, null, tint = Color.White, modifier = Modifier.size(28.dp))
                    else -> RealisticBrushIcon(tipColor = Color.White, size = 28.dp)
                }
            }

            // Botón de Color
            ToolbarIconButton(
                onClick = { onMenuChange(if (activeMenu == ToolbarMenu.COLOR) null else ToolbarMenu.COLOR) },
                isActive = activeMenu == ToolbarMenu.COLOR,
                label = "Color",
                iconSize = 28.dp,
                backgroundColor = Color.White.copy(alpha = 0.2f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    RealisticPaletteIcon(size = 28.dp, iconColor = Color.White)
                }
            }

            Row(
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                    .padding(1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Undo, null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Redo, null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }

            Row(
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                    .padding(1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onZoomOut, enabled = zoomLevel > 0.5f, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.Remove, null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
                IconButton(onClick = onZoomFit, modifier = Modifier.size(26.dp)) {
                     Icon(Icons.Default.AspectRatio, null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
                IconButton(
                    onClick = onTogglePanningMode,
                    modifier = Modifier
                        .background(if (isPanningMode) Color.White.copy(alpha = 0.5f) else Color.Transparent, CircleShape)
                        .size(26.dp)
                ) {
                    Icon(Icons.Default.PanTool, null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
                IconButton(onClick = onZoomIn, enabled = zoomLevel < 5f, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }

            // IconButton(
            //     onClick = onSave,
            //     modifier = Modifier
            //         .background(Color.White, CircleShape)
            //         .size(32.dp)
            // ) {
            //     Icon(Icons.Default.PhotoLibrary, "Galería", tint = selectedColor, modifier = Modifier.size(18.dp))
            // }
        }
    }
}

@Composable
fun DrawingToolbarExpandedMenu(
    activeMenu: ToolbarMenu?,
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
    onColorLongPress: (Color) -> Unit,
    selectedBrushType: BrushType,
    onBrushTypeSelected: (BrushType) -> Unit,
    selectedBrushSize: BrushSize,
    onBrushSizeSelected: (BrushSize) -> Unit,
    bucketFillPercentage: Float,
    bucketColor: Color,
    onBucketFillStart: (Color) -> Unit,
    onBucketFillStop: () -> Unit,
    onBucketClean: () -> Unit,
    onBucketColorSelect: () -> Unit,
    onColorMixing: () -> Unit,
    // Parámetros para Flood Fill
    fillColor: Color = Color.White,
    onFillColorSelected: (Color) -> Unit = {},
    fillTolerance: Int = 10,
    onFillToleranceChanged: (Int) -> Unit = {},
    fillProgress: Float = 0f,
    isFillInProgress: Boolean = false,
    onCancelFill: () -> Unit = {}
) {
    AnimatedVisibility(
        visible = activeMenu != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(12.dp)
                .shadow(4.dp)
        ) {
            when (activeMenu) {
                ToolbarMenu.BRUSH -> BrushOptionsMenu(
                    selectedType = selectedBrushType,
                    onTypeSelected = onBrushTypeSelected,
                    selectedSize = selectedBrushSize,
                    onSizeSelected = onBrushSizeSelected
                )
                ToolbarMenu.COLOR -> ColorOptionsMenu(
                    selectedColor = selectedColor,
                    onColorSelected = onColorSelected,
                    onColorLongPress = onColorLongPress,
                    bucketFillPercentage = bucketFillPercentage,
                    bucketColor = bucketColor,
                    onBucketFillStart = onBucketFillStart,
                    onBucketFillStop = onBucketFillStop,
                    onBucketClean = onBucketClean,
                    onBucketColorSelect = onBucketColorSelect,
                    onColorMixing = onColorMixing
                )
                ToolbarMenu.FILL -> FloodFillOptionsMenu(
                    fillColor = fillColor,
                    onFillColorSelected = onFillColorSelected,
                    tolerance = fillTolerance,
                    onToleranceChanged = onFillToleranceChanged,
                    progress = fillProgress,
                    isInProgress = isFillInProgress,
                    onColorSelected = onColorSelected,
                    onCancel = onCancelFill
                )
                else -> {}
            }
        }
    }
}

@Composable
fun ColorOptionsMenu(
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
    onColorLongPress: (Color) -> Unit,
    bucketFillPercentage: Float,
    bucketColor: Color,
    onBucketFillStart: (Color) -> Unit,
    onBucketFillStop: () -> Unit,
    onBucketClean: () -> Unit,
    onBucketColorSelect: () -> Unit,
    onColorMixing: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Paleta de Colores", style = MaterialTheme.typography.titleSmall)
        
        ColorPalette(
            selectedColor = selectedColor,
            onColorSelected = onColorSelected,
            onColorLongPress = onColorLongPress
        )

        Divider()

        Text("Mezclador Mágico", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ColorMixingBucketButton(
                fillPercentage = bucketFillPercentage,
                mixedColor = bucketColor,
                selectedColor = selectedColor,
                onFillStart = { onBucketFillStart(selectedColor) },
                onFillStop = onBucketFillStop,
                onClean = onBucketClean,
                onSelectColor = onBucketColorSelect
            )
            
             Button(
                onClick = onColorMixing,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800))
            ) {
                Icon(Icons.Default.Palette, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Mezclar", fontSize = 12.sp)
            }
        }
    }
}

enum class ToolbarMenu {
    BRUSH, COLOR, FILL
}

@Composable
fun ToolbarIconButton(
    onClick: () -> Unit,
    isActive: Boolean,
    label: String,
    iconSize: androidx.compose.ui.unit.Dp = 48.dp,
    backgroundColor: Color = Color.Transparent,
    icon: @Composable () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isActive) backgroundColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(2.dp)
    ) {
        icon()
        Text(text = label, fontSize = 8.sp, color = Color.White.copy(alpha = 0.8f))
    }
}

@Composable
fun VerticalDivider() {
    Divider(
        modifier = Modifier
            .height(24.dp)
            .width(1.dp)
            .padding(horizontal = 1.dp),
        color = Color.LightGray
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrushOptionsMenu(
    selectedType: BrushType,
    onTypeSelected: (BrushType) -> Unit,
    selectedSize: BrushSize,
    onSizeSelected: (BrushSize) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Tipo de Pincel", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BrushType.values().forEach { type ->
                FilterChip(
                    selected = type == selectedType,
                    onClick = { onTypeSelected(type) },
                    label = { Text(type.displayName, fontSize = 11.sp) },
                    leadingIcon = {
                        if (type == selectedType) Icon(Icons.Default.Check, null, modifier = Modifier.size(14.dp))
                    },
                    modifier = Modifier.height(28.dp)
                )
            }
        }

        Divider()

        Text("Tamaño", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrushSize.values().forEach { size ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSizeSelected(size) }
                        .background(if (size == selectedSize) Color.LightGray else Color.Transparent)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size((size.strokeWidth * 0.7f).dp.coerceIn(3.dp, 30.dp))
                            .background(Color.Black, CircleShape)
                    )
                    Text(size.displayName, fontSize = 8.sp, maxLines = 1)
                }
            }
        }
    }
}

/**
 * ToolbarIconButton con soporte para indicador de insignia (badge)
 */
@Composable
fun ToolbarIconButton(
    onClick: () -> Unit,
    isActive: Boolean,
    label: String,
    iconSize: androidx.compose.ui.unit.Dp = 48.dp,
    backgroundColor: Color = Color.Transparent,
    showBadge: Boolean = false,
    icon: @Composable () -> Unit
) {
    // Animación de escala cuando está activo
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.1f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isActive) backgroundColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(2.dp)
            .scale(scale)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            icon()
            // Indicador de insignia para herramientas especiales
            if (showBadge) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .offset(x = (-4).dp, y = 4.dp)
                        .background(Color(0xFF4CAF50), CircleShape)
                )
            }
         }
         Text(text = label, fontSize = 8.sp, color = Color.White.copy(alpha = 0.8f))
     }
 }

 /**
  * Menú de opciones para Flood Fill
  */
 @Composable
 fun FloodFillOptionsMenu(
     fillColor: Color,
     onFillColorSelected: (Color) -> Unit,
     tolerance: Int,
     onToleranceChanged: (Int) -> Unit,
     progress: Float,
     isInProgress: Boolean,
     onColorSelected: (Color) -> Unit,
     onCancel: () -> Unit = {}
 ) {
     Column(
         verticalArrangement = Arrangement.spacedBy(16.dp),
         modifier = Modifier.fillMaxWidth()
     ) {
         Text(
             "Herramienta de Relleno (Flood Fill)",
             style = MaterialTheme.typography.titleSmall
         )

         Divider()

         Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
             Text(
                 "Color de Relleno",
                 style = MaterialTheme.typography.bodyMedium
             )
             
             Row(
                 horizontalArrangement = Arrangement.spacedBy(8.dp),
                 verticalAlignment = Alignment.CenterVertically
             ) {
                 Box(
                     modifier = Modifier
                         .size(48.dp)
                         .background(fillColor, RoundedCornerShape(8.dp))
                         .border(2.dp, Color(0xFFFF6B35), RoundedCornerShape(8.dp))
                 )
                 
                 Row(
                     horizontalArrangement = Arrangement.spacedBy(6.dp)
                 ) {
                     val fillColors = listOf(
                         Color.White,
                         Color(0xFFFF0000),
                         Color(0xFFFF8800),
                         Color(0xFFFFFF00),
                         Color(0xFF00FF00),
                         Color(0xFF0000FF),
                         Color(0xFF8800FF),
                         Color(0xFF000000)
                     )
                     
                     fillColors.forEach { color ->
                         Box(
                             modifier = Modifier
                                 .size(32.dp)
                                 .clip(CircleShape)
                                 .background(color)
                                 .border(
                                     width = if (color == fillColor) 3.dp else 1.dp,
                                     color = if (color == fillColor) Color(0xFFFF6B35) else Color.Gray,
                                     shape = CircleShape
                                 )
                                 .clickable { onFillColorSelected(color) }
                         )
                     }
                 }
             }
         }

         Divider()

         Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
             Row(
                 modifier = Modifier.fillMaxWidth(),
                 horizontalArrangement = Arrangement.SpaceBetween,
                 verticalAlignment = Alignment.CenterVertically
             ) {
                 Text(
                     "Tolerancia de Color",
                     style = MaterialTheme.typography.bodyMedium
                 )
                 Text(
                     "$tolerance",
                     style = MaterialTheme.typography.bodyMedium,
                     color = Color(0xFFFF6B35)
                 )
             }
             
             Slider(
                 value = tolerance.toFloat(),
                 onValueChange = { onToleranceChanged(it.toInt()) },
                 valueRange = 0f..50f,
                 steps = 49,
                 colors = SliderDefaults.colors(
                     thumbColor = Color(0xFFFF6B35),
                     activeTrackColor = Color(0xFFFF6B35),
                     inactiveTrackColor = Color.LightGray
                 )
             )
             
             Text(
                 text = "Menor tolerancia = relleno más preciso",
                 style = MaterialTheme.typography.bodySmall,
                 color = Color.Gray
             )
         }

         if (isInProgress) {
             Column(
                 verticalArrangement = Arrangement.spacedBy(4.dp),
                 modifier = Modifier.fillMaxWidth()
             ) {
                 Row(
                     modifier = Modifier.fillMaxWidth(),
                     horizontalArrangement = Arrangement.SpaceBetween
                 ) {
                     Text(
                         "Aplicando relleno...",
                         style = MaterialTheme.typography.bodySmall
                     )
                     Text(
                         "${(progress * 100).toInt()}%",
                         style = MaterialTheme.typography.bodySmall,
                         color = Color(0xFFFF6B35)
                     )
                 }
                 LinearProgressIndicator(
                     progress = progress,
                     modifier = Modifier
                         .fillMaxWidth()
                         .height(6.dp)
                         .clip(RoundedCornerShape(3.dp)),
                     color = Color(0xFFFF6B35),
                     trackColor = Color.LightGray
                 )
             }
         }
     }
 }
