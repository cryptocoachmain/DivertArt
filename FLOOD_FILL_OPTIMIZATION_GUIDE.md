# Guía de Optimización de Flood Fill para DIVERTART

## Resumen Ejecutivo

El proyecto DIVERTART ya cuenta con una implementación sólida de flood fill en `FloodFillUtils.kt`. Este documento proporciona recomendaciones y código adicional para optimizar el rendimiento, especialmente para imágenes grandes y áreas extensas.

---

## 1. Optimización de Rendimiento para Flood Fill

### 1.1 Chunking/Processing por Tiles

El chunking divide la imagen en bloques más pequeños para procesarlos incrementalmente, evitando bloqueos de la UI:

```kotlin
// Configuración recomendada de tile size
private const val DEFAULT_TILE_SIZE = 64  // Para mayoría de dispositivos
private const val LARGE_IMAGE_THRESHOLD = 500 // Pixels totales

// El algoritmo tile-based ya está implementado en OptimizedFloodFillUtils.kt
// Para activarlo, usa fillWithTiles() directamente o fillAuto() que selecciona automáticamente
```

**Cuándo usar tiles:**
- Imágenes mayores a 500x500 píxeles
- Áreas de填充 mayores a 100,000 píxeles
- Dispositivos con memoria limitada

### 1.2 Procesamiento Incremental

Para evitar bloqueos, el procesamiento debe ser incremental conyield regulares:

```kotlin
// En OptimizedFloodFillUtils.kt - el algoritmo scanline ya incluye esto
while (stack.isNotEmpty()) {
    // Verificar cancelación regularmente
    if (!isActive) return@withContext null
    
    // Procesar chunk
    // ...
    
    // Yield cada 1000 píxeles
    if (filledCount - lastProgressReport >= 1000) {
        onProgress(filledCount.toFloat() / totalPixels)
        lastProgressReport = filledCount
        // Yield al dispatcher
        kotlinx.coroutines.delay(1)
    }
}
```

### 1.3 Cancelación de Operaciones Largas

El proyecto ya usa coroutines, pero puedes mejorar la cancelación:

```kotlin
// En DrawingViewModel.kt - modificar applyFloodFill()

private var floodFillJob: Job? = null

fun applyFloodFill(x: Float, y: Float, fillColor: Color, tolerance: Int = 10) {
    // Cancelar cualquier flood fill anterior
    floodFillJob?.cancel()
    
    floodFillJob = viewModelScope.launch {
        isFillInProgress.value = true
        fillProgress.value = 0f
        
        try {
            withContext(Dispatchers.Default) {
                // Tu implementación de flood fill
            }
        } catch (e: CancellationException) {
            // Flood fill cancelado por el usuario
            println("Flood fill cancelado")
        } finally {
            isFillInProgress.value = false
        }
    }
}

fun cancelFloodFill() {
    floodFillJob?.cancel()
    isFillInProgress.value = false
}
```

### 1.4 Estrategias de Caché y Memoria

```kotlin
// DrawingLayer ya tiene cache de píxeles - optimizado
class DrawingLayer {
    private var pixelsCache: IntArray? = null
    private var cacheValid = false
    
    fun getPixels(): IntArray {
        if (!cacheValid) {
            pixelsCache = IntArray(width * height)
            bitmap.getPixels(pixelsCache!!, 0, width, 0, 0, width, height)
            cacheValid = true
        }
        return pixelsCache!!
    }
    
    fun invalidateCache() {
        cacheValid = false
        pixelsCache = null
    }
}
```

**Recomendaciones adicionales:**
- Limitar el caché a 5 bitmaps máximo
- Usar `Bitmap.Config.RGB_565` para imágenes sin alpha (ahorra 50% memoria)
- Liberar bitmaps explícitamente cuando ya no se necesiten

---

## 2. Alternativas al Flood Fill Tradicional

### 2.1 Scanline Flood Fill

El algoritmo scanline es 2-6x más rápido que el flood fill tradicional:

```
Flood Fill tradicional: O(n) donde n = píxeles a llenar
Scanline Flood Fill: O(n) pero con ~50% menos operaciones de queue
```

**Ventajas:**
- Menos operaciones de queue
- Mejor caché locality
- Más eficiente en imágenes grandes

**Implementación:** Ya incluida en `OptimizedFloodFillUtils.kt` como `fillScanline()`

### 2.2 Detección Automática de Área Grande vs Pequeña

```kotlin
// En OptimizedFloodFillUtils.kt - estimado automático
when {
    estimatedAreaSize < 10_000 -> fillSimple()       // < 100x100
    estimatedAreaSize < 100_000 -> fillScanline()   // < 316x316
    else -> fillWithTiles()                          // > 316x316
}
```

### 2.3 Early Termination

Para detectar填充 áreas muy grandes rápidamente:

```kotlin
private const val MAX_ESTIMATION_SAMPLES = 10_000

private fun estimateFillAreaSize(...): Int {
    // Muestrear solo 10k píxeles
    var count = 0
    while (queue.isNotEmpty() && count < MAX_ESTIMATION_SAMPLES) {
        // ...
    }
    
    // Si llegamos al límite, es un área muy grande
    return if (count >= MAX_ESTIMATION_SAMPLES) count * 10 else count
}
```

---

## 3. Implementación con Kotlin Coroutines

### 3.1 Procesamiento Asíncrono con Dispatchers.Default

```kotlin
// Ya implementado en FloodFillUtils.kt
suspend fun fillAsync(...) = withContext(Dispatchers.Default) {
    // Procesamiento pesado aquí
}
```

**Reglas importantes:**
- ✅ Usar `Dispatchers.Default` para operaciones CPU-bound (como flood fill)
- ❌ NO usar `Dispatchers.Main` o `Dispatchers.UI` para procesamiento de imágenes
- ✅ Usar `Dispatchers.IO` si el bitmap viene del disco

### 3.2 Cancelación de Coroutines

```kotlin
suspend fun fillWithCancellation(
    bitmap: Bitmap,
    onProgress: (Float) -> Unit
): Bitmap? = withContext(Dispatchers.Default) {
    // isActive es automáticamente verificado por withContext
    // También puedes verificar manualmente:
    
    if (!isActive) return@withContext null
    
    // Durante operaciones largas:
    while (queue.isNotEmpty()) {
        if (!isActive) {
            // Limpiar recursos
            return@withContext null
        }
        // Procesar...
    }
}
```

### 3.3 Timeout y Retry

```kotlin
suspend fun fillWithTimeout(
    bitmap: Bitmap,
    timeoutMs: Long = 30_000L
): Bitmap? = withContext(Dispatchers.Default) {
    try {
        withTimeoutOrNull(timeoutMs) {
            fillImplementation(bitmap)
        }
    } catch (e: TimeoutCancellationException) {
        null
    }
}
```

### 3.4 Reporte de Progreso con Flow

```kotlin
// Observar progreso como StateFlow
class DrawingViewModel: ViewModel() {
    
    private val _fillProgress = MutableStateFlow(0f)
    val fillProgress: StateFlow<Float> = _fillProgress.asStateFlow()
    
    suspend fun fillWithProgressFlow(x: Float, y: Float, color: Color) {
        OptimizedFloodFillUtils.fillAuto(
            bitmap = layerBitmap,
            startX = x.toInt(),
            startY = y.toInt(),
            fillColor = color.toArgb(),
            onProgress = { progress ->
                _fillProgress.value = progress
            }
        )
    }
}
```

---

## 4. Integración con el Sistema Existente

### 4.1 Compatibilidad con BlendMode.DST_OVER

El sistema de capas ya usa DST_OVER correctamente:

```kotlin
// DrawingLayerManager.kt
private fun createDrawingLayer(): DrawingLayer {
    return DrawingLayer(
        id = ++layerCounter,
        name = "Dibujo",
        width = width,
        height = height
    ).apply {
        // DST_OVER permite pintar debajo de lo que ya existe
        blendMode = LayerBlendMode.DST_OVER
    }
}
```

**Para flood fill con DST_OVER:**
- El flood fill debe pintar en la capa de color (`colorLayer`)
- Luego se composita con la capa de dibujo usando DST_OVER

### 4.2 Protección de Líneas Negras

Ya implementado con `protectBlackLines = true`:

```kotlin
private fun isBlackBarrier(color: Int): Boolean {
    val r = Color.red(color)
    val g = Color.green(color)
    val b = Color.blue(color)
    val a = Color.alpha(color)
    
    // Considerar negro si R, G, B < 50 y alpha > 128
    return r < 50 && g < 50 && b < 50 && a > 128
}
```

**Personalizar el umbral:**

```kotlin
// Para líneas más oscuras (menos falsos positivos)
private val blackThreshold = 30  // Default: 50

// Para líneas más claras (más protección)
private val blackThreshold = 80
```

### 4.3 Tolerancia de Color

La tolerancia ya está implementada y configurable:

```kotlin
// Tolerance: 0 = exacta, 10 = default, 30 = muy tolerante

// En DrawingViewModel
fun applyFloodFill(x: Float, y: Float, fillColor: Color) {
    applyFloodFillOptimized(
        x = x,
        y = y,
        fillColor = fillColor,
        tolerance = fillTolerance.value  // Desde el estado de UI
    )
}
```

---

## 5. Código de Ejemplo: Integración Completa

### 5.1 Modificar DrawingViewModel.kt

```kotlin
// Agregar estas importaciones
import com.dnklabs.divertart.utils.OptimizedFloodFillUtils
import com.dnklabs.divertart.utils.applyFloodFillOptimized

class DrawingViewModel : ViewModel() {
    
    // Job para cancelar flood fill
    private var floodFillJob: Job? = null
    
    // Timeout configurable
    private var fillTimeoutMs = 30_000L
    
    /**
     * Versión optimizada de applyFloodFill con timeout y cancelación
     */
    fun applyFloodFillOptimizedVM(x: Float, y: Float, fillColor: Color, tolerance: Int = 10) {
        // Cancelar cualquier operación anterior
        floodFillJob?.cancel()
        
        floodFillJob = viewModelScope.launch {
            isFillInProgress.value = true
            fillProgress.value = 0f
            
            try {
                applyFloodFillOptimized(
                    x = x,
                    y = y,
                    fillColor = fillColor,
                    tolerance = tolerance,
                    timeoutMs = fillTimeoutMs
                )
            } catch (e: CancellationException) {
                println("Flood fill cancelado por el usuario")
            } catch (e: Exception) {
                println("Error en flood fill: ${e.message}")
            } finally {
                fillProgress.value = 1f
                isFillInProgress.value = false
            }
        }
    }
    
    /**
     * Cancela el flood fill en progreso
     */
    fun cancelFloodFill() {
        floodFillJob?.cancel()
        isFillInProgress.value = false
        fillProgress.value = 0f
    }
    
    /**
     * Configura el timeout de flood fill
     */
    fun setFillTimeout(timeoutMs: Long) {
        fillTimeoutMs = timeoutMs
    }
}
```

### 5.2 UI para Mostrar Progreso

```kotlin
// En DrawingCanvasScreen.kt

@Composable
fun DrawingCanvasScreen(
    viewModel: DrawingViewModel = remember { DrawingViewModel() }
) {
    val fillProgress by viewModel.fillProgress.collectAsState()
    val isFillInProgress by viewModel.isFillInProgress.collectAsState()
    
    // Mostrar indicador de progreso
    if (isFillInProgress) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    progress = { fillProgress }
                )
                Text(
                    text = "Rellenando... ${(fillProgress * 100).toInt()}%",
                    modifier = Modifier.padding(top = 16.dp)
                )
                
                // Botón para cancelar
                TextButton(onClick = { viewModel.cancelFloodFill() }) {
                    Text("Cancelar")
                }
            }
        }
    }
    
    // Resto del UI...
}
```

---

## 6. Recomendaciones de Rendimiento por Dispositivo

### Configuraciones predefinidas en FloodFillConfig:

| Dispositivo | Tile Size | Timeout | Memoria Máx |
|-------------|-----------|---------|-------------|
| Gamma baja  | 32        | 15s     | 32 MB       |
| Normal      | 64        | 30s     | 64 MB       |
| Gamma alta  | 128       | 60s     | 128 MB      |

```kotlin
// Usar según el dispositivo
val config = when {
    isLowEndDevice() -> FloodFillConfig.LOW_END
    isHighEndDevice() -> FloodFillConfig.HIGH_END
    else -> FloodFillConfig.DEFAULT
}
```

---

## 7. Métricas de Rendimiento Esperado

Basado en implementaciones similares y literatura científica:

| Algoritmo | 100x100 px | 500x500 px | 1000x1000 px |
|-----------|------------|------------|--------------|
| Tradicional | ~50ms    | ~500ms     | ~2s          |
| Scanline    | ~30ms    | ~200ms     | ~800ms       |
| Tile-based  | ~40ms    | ~300ms     | ~1s (UI responsiva) |

---

## 8. Próximos Pasos Recomendados

1. **Inmediato:** Reemplazar `applyFloodFill` en DrawingViewModel con la versión optimizada
2. **Corto plazo:** Agregar timeout y botón de cancelación en la UI
3. **Medio plazo:** Implementar detección automática de dispositivo para configuración
4. **Largo plazo:** Considerar procesamiento en GPU para imágenes muy grandes

---

## Referencias

- Scanline Flood Fill: https://algocademy.com/blog/implementing-flood-fill-algorithms-a-comprehensive-guide/
- Optimización de Flood Fill: https://mikeash.com/pyblog/friday-qa-2012-09-28-optimizing-flood-fill.html
- Q-FloodFill (TypeScript): https://github.com/pavelkukov/q-floodfill
- Kotlin Coroutines: https://kotlinlang.org/docs/coroutines-basics.html
