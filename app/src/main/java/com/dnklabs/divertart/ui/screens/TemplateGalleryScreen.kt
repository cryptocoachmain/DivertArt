package com.dnklabs.divertart.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dnklabs.divertart.models.Category
import com.dnklabs.divertart.models.Template
import com.dnklabs.divertart.repository.TemplateRepository
import com.dnklabs.divertart.utils.ImageAssetCache

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateGalleryScreen(
    category: String,
    onTemplateSelected: (Int) -> Unit,
    onBackPressed: () -> Unit
) {
    val categoryEnum = try {
        Category.valueOf(category)
    } catch (e: Exception) {
        // Fallback safely to ANIMALES if category not found (e.g. old nav args)
        Category.ANIMALES
    }
    
    val templates = TemplateRepository.getTemplatesByCategory(categoryEnum)
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = categoryEnum.displayName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFF6B6B),
                    titleContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFFFF5E1)) // Light cream background
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(templates) { template ->
                    TemplateCard(template, onTemplateSelected)
                }
            }
        }
    }
}

@Composable
fun TemplateCard(
    template: Template,
    onTemplateSelected: (Int) -> Unit
) {
    val context = LocalContext.current
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.8f) // Slightly taller
            .shadow(6.dp, RoundedCornerShape(12.dp))
            .clickable { onTemplateSelected(template.id) },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column {
            // Image Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.White)
            ) {
                // Load image from assets if filename exists
                if (template.pngFilename != null) {
                    val bitmap = remember(template.pngFilename) {
                        ImageAssetCache.loadTemplateThumbnail(context, template.pngFilename!!, targetSize = 256)
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = template.name,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                } else if (template.imageResourceId != 0) {
                     // Fallback to resource ID logic if needed (not used now)
                }
            }
            
            // Name Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFE4E1))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = template.name,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4A4A4A),
                    fontSize = 16.sp
                )
            }
        }
    }
}
