package com.dnklabs.divertart.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dnklabs.divertart.models.ColorMixingBucket
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorMixingScreen(
    onBackPressed: () -> Unit,
    onColorSelectedForPainting: (Color) -> Unit
) {
    val bucket = remember { ColorMixingBucket() }
    
    var bucketFillLevel by remember { mutableStateOf(0f) }
    var bucketColor by remember { mutableStateOf(Color.Transparent) }
    
    var selectedColorName by remember { mutableStateOf<String?>(null) }
    var selectedColor by remember { mutableStateOf(Color.Transparent) }
    
    val colorPalette = listOf(
        Triple("Rojo", Color(0xFFFF0000), 0f),
        Triple("Azul", Color(0xFF0000FF), 90f),
        Triple("Amarillo", Color(0xFFFFFF00), 180f),
        Triple("Verde", Color(0xFF00AA00), 270f),
        Triple("Blanco", Color(0xFFFFFFFF), 45f),
        Triple("Negro", Color(0xFF000000), 135f),
        Triple("Rosa", Color(0xFFFF69B4), 225f),
        Triple("Naranja", Color(0xFFFF8800), 315f),
    )
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Mezclar Colores",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (bucketFillLevel > 0f) {
                            onColorSelectedForPainting(bucketColor)
                        } else {
                            onBackPressed()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFF6B35),
                    titleContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF5F5F5))
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Pincha en un color y luego pincha en el cubo para añadirlo.",
                fontSize = 16.sp,
                color = Color.DarkGray,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 20.dp),
                textAlign = TextAlign.Center
            )
            
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(bucketColor)
                    .border(4.dp, Color(0xFFCCCCCC), RoundedCornerShape(20.dp))
                    .clickable {
                        if (selectedColorName != null) {
                            bucket.addColor(selectedColor, 5f)
                            bucketFillLevel = bucket.fillPercentage
                            bucketColor = bucket.mixedColor
                        }
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                if (bucketFillLevel > 0f) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                         Text(
                            text = "${bucketFillLevel.toInt()}%",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (bucketColor.red + bucketColor.green + bucketColor.blue > 1.5f) 
                                Color.Black else Color.White
                        )
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                         Text(
                            text = "Vacío",
                            fontSize = 20.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "Paleta de Colores",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    colorPalette.take(4).forEach { (name, color, _) ->
                        ColorSelectionButton(
                            color = color,
                            isSelected = selectedColorName == name,
                            onClick = {
                                selectedColorName = name
                                selectedColor = color
                            }
                        )
                    }
                }
                 Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    colorPalette.drop(4).take(4).forEach { (name, color, _) ->
                        ColorSelectionButton(
                            color = color,
                            isSelected = selectedColorName == name,
                            onClick = {
                                selectedColorName = name
                                selectedColor = color
                            }
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Button(
                onClick = {
                    bucket.clear()
                    bucketFillLevel = 0f
                    bucketColor = Color.Transparent
                    selectedColorName = null
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF5350)),
                modifier = Modifier.fillMaxWidth(0.6f)
            ) {
                Text("Limpiar Cubo", fontSize = 16.sp)
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9C4)),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Aprende a mezclar!", fontSize = 28.sp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Combinaciones",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Rojo + Amarillo = Naranja\nAzul + Amarillo = Verde\nRojo + Blanco = Rosa",
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ColorSelectionButton(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(60.dp)
            .clickable(onClick = onClick)
    ) {
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .border(3.dp, Color.Black, CircleShape)
            )
        }
        
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(color, CircleShape)
                .border(1.dp, Color.LightGray, CircleShape)
        )
    }
}
