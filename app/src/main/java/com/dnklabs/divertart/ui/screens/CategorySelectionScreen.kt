package com.dnklabs.divertart.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dnklabs.divertart.models.Category

data class CategoryItem(
    val category: Category,
    val icon: ImageVector,
    val gradient: Brush
)

@Composable
fun CategorySelectionScreen(
    onCategorySelected: (String) -> Unit,
    onOpenProjects: () -> Unit = {}
) {
    val categories = listOf(
        CategoryItem(
            Category.ANIMALES,
            Icons.Default.Pets,
            Brush.linearGradient(listOf(Color(0xFFFF9A9E), Color(0xFFFECFEF)))
        ),
        CategoryItem(
            Category.PERSONAJES,
            Icons.Default.Face,
            Brush.linearGradient(listOf(Color(0xFFa18cd1), Color(0xFFfbc2eb)))
        ),
        CategoryItem(
            Category.EDIFICIOS,
            Icons.Default.Home,
            Brush.linearGradient(listOf(Color(0xFF84fab0), Color(0xFF8fd3f4)))
        ),
        CategoryItem(
            Category.NATURALEZA,
            Icons.Default.AutoAwesome,
            Brush.linearGradient(listOf(Color(0xFFcfd9df), Color(0xFFe2ebf0)))
        ),
        CategoryItem(
            Category.COMIDA,
            Icons.Default.Restaurant,
            Brush.linearGradient(listOf(Color(0xFFf6d365), Color(0xFFfda085)))
        ),
        CategoryItem(
            Category.VEHICULOS,
            Icons.Default.DirectionsCar,
            Brush.linearGradient(listOf(Color(0xFF89f7fe), Color(0xFF66a6ff)))
        ),
        CategoryItem(
            Category.ESPACIO,
            Icons.Default.Rocket,
            Brush.linearGradient(listOf(Color(0xFF00c6fb), Color(0xFF005bea)))
        )
    )
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFFFF5E1),
                        Color(0xFFFFE4E1)
                    )
                )
            )
            .padding(16.dp)
    ) {
        Text(
            text = "DIVERTART",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFF6B6B),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            textAlign = TextAlign.Center
        )
        
        var showInfoDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onOpenProjects,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF6C5CE7)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Abrir Proyecto",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = { showInfoDialog = true },
                modifier = Modifier.size(56.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFB142)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Información",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        
        if (showInfoDialog) {
            AlertDialog(
                onDismissRequest = { showInfoDialog = false },
                title = { Text("DivertArt", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Versión 1.3.1", fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("App de dibujo y creatividad para niños.")
                        Text("Desarrollado por DNK Labs.")
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showInfoDialog = false }) {
                        Text("Cerrar")
                    }
                }
            )
        }
        
        Text(
            text = "Elige qué quieres pintar hoy",
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF4A4A4A),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            textAlign = TextAlign.Center
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(categories) { item ->
                CategoryCard(item, onCategorySelected)
            }
        }

        Text(
            text = androidx.compose.ui.res.stringResource(id = com.dnklabs.divertart.R.string.version_text),
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun CategoryCard(
    item: CategoryItem,
    onCategorySelected: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .clickable { onCategorySelected(item.category.name) },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(item.gradient)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.category.displayName,
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.category.displayName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
