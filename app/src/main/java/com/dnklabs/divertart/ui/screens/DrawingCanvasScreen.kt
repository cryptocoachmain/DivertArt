package com.dnklabs.divertart.ui.screens

import android.graphics.Bitmap
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dnklabs.divertart.repository.ProjectRepository
import com.dnklabs.divertart.repository.TemplateRepository
import com.dnklabs.divertart.ui.components.*
import com.dnklabs.divertart.utils.DrawingSaver
import com.dnklabs.divertart.viewmodel.DrawingViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawingCanvasScreen(
    templateId: Int,
    projectId: String? = null,
    onBackPressed: () -> Unit,
    onColorMixingPressed: () -> Unit = {},
    viewModel: DrawingViewModel = viewModel()
) {
    val template = remember { TemplateRepository.getTemplateById(templateId) }
    val context = LocalContext.current
    @Suppress("UNUSED_VARIABLE")
    val scope = rememberCoroutineScope()

    LaunchedEffect(templateId, projectId) {
        if (projectId == null || projectId == "null") {
            viewModel.setTemplate(templateId, context)
        }
    }

    var activeMenu by remember { mutableStateOf<ToolbarMenu?>(null) }
    var showColorShadeDialog by remember { mutableStateOf(false) }
    var colorForShades by remember { mutableStateOf(Color.Red) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showProjectSavedMessage by remember { mutableStateOf(false) }

    if (showColorShadeDialog) {
        ColorShadeDialog(
            baseColor = colorForShades,
            onColorSelected = { color ->
                viewModel.setColor(color)
                showColorShadeDialog = false
            },
            onDismiss = { showColorShadeDialog = false }
        )
    }
    
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Guardar proyecto") },
            text = { Text("¿Quieres guardar el progreso de \"${template?.name ?: "Dibujo"}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveProject(context, template?.name ?: "Dibujo")
                        showSaveDialog = false
                        onBackPressed()
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showSaveDialog = false }) {
                        Text("Cancelar")
                    }
                    TextButton(
                        onClick = {
                            showSaveDialog = false
                            onBackPressed()
                        }
                    ) {
                        Text("No guardar", color = Color.Red)
                    }
                }
            }
        )
    }
    
    val snackbarHostState = remember { SnackbarHostState() }
    val showWarning = viewModel.showBucketFullWarning.value
    val legacyMissingColor = viewModel.legacyProjectMissingColor.value
    
    LaunchedEffect(showWarning) {
        if (showWarning) {
            snackbarHostState.showSnackbar("¡El cubo está lleno! Vacíalo para seguir mezclando.", duration = SnackbarDuration.Short)
        }
    }
    
    LaunchedEffect(showProjectSavedMessage) {
        if (showProjectSavedMessage) {
            snackbarHostState.showSnackbar("¡Proyecto guardado!", duration = SnackbarDuration.Short)
            showProjectSavedMessage = false
        }
    }
    
    LaunchedEffect(legacyMissingColor) {
        if (legacyMissingColor) {
            val result = snackbarHostState.showSnackbar(
                message = "Proyecto antiguo sin color guardado. ¿Convertir a imagen fija?",
                actionLabel = "Convertir",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.convertLegacyProjectToSnapshot(context)
                snackbarHostState.showSnackbar("Proyecto convertido a imagen fija", duration = SnackbarDuration.Short)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = template?.name ?: "Dibujo",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (viewModel.drawingPaths.value.isNotEmpty()) {
                            showSaveDialog = true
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
                actions = {
                    IconButton(onClick = {
                        viewModel.saveProject(context, template?.name ?: "Dibujo")
                        onBackPressed()
                    }) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "Guardar proyecto",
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(paddingValues)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                DrawingToolbar(
                    activeMenu = activeMenu,
                    onMenuChange = { activeMenu = it },
                    selectedColor = viewModel.currentColor.value,
                    onColorSelected = { viewModel.setColor(it) },
                    onColorLongPress = { color ->
                        colorForShades = color
                        showColorShadeDialog = true
                    },
                    selectedBrushType = viewModel.currentBrushType.value,
                    onBrushTypeSelected = { viewModel.setBrushType(it) },
                    selectedBrushSize = viewModel.currentBrushSize.value,
                    onBrushSizeSelected = { viewModel.setBrushSize(it) },
                    bucketFillPercentage = viewModel.bucketFillPercentage.value,
                    bucketColor = viewModel.bucketMixedColor.value,
                    onBucketFillStart = { color -> viewModel.addPaintToBucket(color) },
                    onBucketFillStop = { viewModel.stopBucketFill() },
                    onBucketClean = { viewModel.cleanBucket() },
                    onBucketColorSelect = { viewModel.selectBucketColor() },
                    zoomLevel = viewModel.zoomLevel.value,
                    onZoomIn = { viewModel.zoomIn() },
                    onZoomOut = { viewModel.zoomOut() },
                    onZoomReset = { viewModel.resetZoom() },
                    onZoomFit = { viewModel.fitToScreen() },
                    isPanningMode = viewModel.isPanningMode.value,
                    onTogglePanningMode = { viewModel.setPanningMode(!viewModel.isPanningMode.value) },
                    onUndo = { viewModel.undo() },
                    onRedo = { viewModel.redo() },
                    canUndo = viewModel.canUndo.value,
                    canRedo = viewModel.canRedo.value,
                    // Guardado en galería deshabilitado por no funcionar correctamente
                    onSaveDrawingOnly = {
                        // Guardado en galería deshabilitado
                    },
                    onSaveColorOnly = {
                        // Guardado en galería deshabilitado
                    },
                    onSaveFullComposite = {
                        // Guardado en galería deshabilitado
                    },
                    onColorMixing = onColorMixingPressed,
                    isColorPickerMode = viewModel.isColorPickerMode.value,
                    // Parámetros de Flood Fill
                    isFillMode = viewModel.isFillMode.value,
                    fillColor = viewModel.currentColor.value,
                    onFillColorSelected = { viewModel.setColor(it) },
                    fillTolerance = viewModel.fillTolerance.value,
                    onFillToleranceChanged = { viewModel.fillTolerance.value = it },
                    fillProgress = viewModel.fillProgress.value,
                    isFillInProgress = viewModel.isFillInProgress.value,
                    onCancelFill = { viewModel.cancelFloodFill() }
                )

                Box(
                     modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    DrawingCanvas(
                        template = template,
                        drawingPaths = viewModel.drawingPaths.value,
                        currentTool = viewModel.currentTool.value,
                        onDrawPath = { path -> viewModel.addPath(path) },
                        onErasePaths = { points, size -> viewModel.removePathsWithPoints(points, size) },
                        onColorPicked = { color ->
                            viewModel.setColor(color)
                            viewModel.setColorPickerMode(false)
                            activeMenu = null
                        },
                        onFloodFill = { x, y, color ->
                            viewModel.applyFloodFill(x, y, color)
                        },
                        zoomLevel = viewModel.zoomLevel.value,
                        panOffset = viewModel.panOffset.value,
                        onZoomChange = { viewModel.setZoom(it) },
                        onPanChange = { viewModel.setPan(it) },
                         isPanningMode = viewModel.isPanningMode.value,
                         isColorPickerMode = viewModel.isColorPickerMode.value,
                         isFillMode = viewModel.isFillMode.value,
                         onPanComplete = { viewModel.setPanningMode(false) },
                         layerBitmap = viewModel.layerBitmap,
                         onCanvasSizeChanged = { width, height ->
                             viewModel.setCanvasSize(width, height)
                         }
                     )
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(90.dp))
                DrawingToolbarExpandedMenu(
                    activeMenu = activeMenu,
                    selectedColor = viewModel.currentColor.value,
                    onColorSelected = { viewModel.setColor(it) },
                    onColorLongPress = { color ->
                        colorForShades = color
                        showColorShadeDialog = true
                    },
                    selectedBrushType = viewModel.currentBrushType.value,
                    onBrushTypeSelected = { viewModel.setBrushType(it) },
                    selectedBrushSize = viewModel.currentBrushSize.value,
                    onBrushSizeSelected = { viewModel.setBrushSize(it) },
                    bucketFillPercentage = viewModel.bucketFillPercentage.value,
                    bucketColor = viewModel.bucketMixedColor.value,
                    onBucketFillStart = { color -> viewModel.addPaintToBucket(color) },
                    onBucketFillStop = { viewModel.stopBucketFill() },
                    onBucketClean = { viewModel.cleanBucket() },
                    onBucketColorSelect = { viewModel.selectBucketColor() },
                    onColorMixing = onColorMixingPressed,
                    // Parámetros de Flood Fill
                    fillColor = viewModel.currentColor.value,
                    onFillColorSelected = { viewModel.setColor(it) },
                    fillTolerance = viewModel.fillTolerance.value,
                    onFillToleranceChanged = { viewModel.fillTolerance.value = it },
                    fillProgress = viewModel.fillProgress.value,
                    isFillInProgress = viewModel.isFillInProgress.value,
                    onCancelFill = { viewModel.cancelFloodFill() }
                )
            }
        }
    }
}
