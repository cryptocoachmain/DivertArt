# Sistema de Guardado con Capas en DIVERTART - Guía Completa

## Resumen del Sistema Actual

El proyecto DIVERTART ya cuenta con un sistema completo de guardado con capas que incluye:

1. **DrawingSaver.kt** - Sistema de guardado con soporte completo de capas
2. **DrawingLayerManager.kt** - Gestión de capas con BlendMode (DST_OVER)
3. **LayerManager** - Tres capas especializadas: fondo, dibujo, color

---

## 1. Sistema de Guardado con Capas

### Cómo Funciona la Combinación de Capas

El sistema utiliza **DST_OVER (PorterDuff.Mode.DST_OVER)** para combinar las capas de trazos y flood fill:

```
Orden de composición (de abajo hacia arriba):
1. Fondo blanco (base)
2. Template (líneas negras)
3. Capa de color (flood fill)
4. Capa de dibujo (trazos del usuario)
5. Template encima de todo (para preservar líneas negras)
```

### Preservación de la Calidad de Líneas Negras

El código actual preserva las líneas negras del template usando:

```kotlin
// En DrawingSaver.kt - drawTemplateOnTop()
val paint = Paint().apply {
    isAntiAlias = true
    isFilterBitmap = true
    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
}
```

Esto asegura que las líneas negras del template aparezcan **sobre** el flood fill y los trazos del usuario.

### Modos de Fusión Disponibles

El sistema soporta los siguientes BlendModes en `LayerBlendMode`:

- **NORMAL**: Sin fusión especial
- **DST_OVER**: Dibuja la fuente DETRÁS del destino (usado para trazos sobre fill)
- **DST_IN**: Mantiene solo donde se superponen fuente y destino
- **SRC_OVER**: Dibuja la fuente sobre el destino
- **SRC_IN**: Mantiene solo donde fuente y destino se superponen
- **MULTIPLY**: Multiplica los colores (oscurece)
- **DARKEN**: Toma el valor más oscuro de cada canal
- **LIGHTEN**: Toma el valor más claro de cada canal
- **CLEAR**: Limpia el destino
- **XOR**: XOR de los colores

---

## 2. Implementación con Canvas y Bitmap

### Uso de Canvas para Combinar Múltiples Capas

El método principal en `LayerManager.compositeDrawingLayers()`:

```kotlin
fun compositeDrawingLayers(): Bitmap {
    val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val paint = Paint().apply {
        isAntiAlias = true
    }
    
    // Primero dibujar capa de color
    layers[colorLayerId]?.let { layer ->
        if (layer.isVisible) {
            canvas.drawBitmap(layer.bitmap, 0f, 0f, paint)
        }
    }
    
    // Luego dibujar capa de dibujo con DST_OVER
    layers[drawingLayerId]?.let { layer ->
        if (layer.isVisible) {
            val layerPaint = Paint().apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
            }
            canvas.drawBitmap(layer.bitmap, 0f, 0f, layerPaint)
        }
    }
    
    return result
}
```

### Manejo de Diferentes Tamaños de Capas

El sistema escala automáticamente las capas al tamaño de salida:

```kotlin
fun compositeDrawingLayersScaled(targetWidth: Int, targetHeight: Int): Bitmap {
    // ... crear bitmap compuesto ...
    
    // Escalar al tamaño objetivo si es necesario
    return if (targetWidth != width || targetHeight != height) {
        val scaled = Bitmap.createScaledBitmap(result, targetWidth, targetHeight, true)
        result.recycle()
        scaled
    } else {
        result
    }
}
```

### Estrategias de Escalado y Composición

Para preservar la calidad de las líneas:

1. **Usar `isFilterBitmap = true`** en el Paint para suavizado
2. **Escalar solo una vez** para evitar pérdida de calidad
3. **Usar `Bitmap.createScaledBitmap()` con filter=true** para interpolación bilineal

---

## 3. Integración con el Sistema Existente

### Cómo Obtener las Capas del LayerManager

```kotlin
// En DrawingViewModel.kt
fun getLayerManager(): LayerManager? = layerManager

// Uso en DrawingCanvasScreen.kt
val layerManager = viewModel.getLayerManager()
val success = DrawingSaver.saveDrawingWithLayers(
    context = context,
    layerManager = layerManager,
    templateBitmap = viewModel.templateBitmap,
    templateName = template?.name ?: "Dibujo"
)
```

### Manejo del TemplateBitmap

El templateBitmap se carga en el ViewModel:

```kotlin
// En DrawingViewModel.kt
private fun loadTemplateBitmap(context: Context, templateId: Int) {
    try {
        val template = TemplateRepository.getTemplateById(templateId)
        template?.pngFilename?.let { filename ->
            val inputStream: InputStream = context.assets.open("templates/$filename")
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            _templateBitmap.value = bitmap
        }
    } catch (e: Exception) {
        e.printStackTrace()
        _templateBitmap.value = null
    }
}
```

---

## 4. Ejemplos de Código para Android

### Implementación de Combinación de Capas con Canvas

```kotlin
/**
 * Combina múltiples capas en un solo bitmap
 * con preservación de líneas negras
 */
fun combineLayersWithTemplate(
    layerManager: LayerManager?,
    templateBitmap: Bitmap?,
    outputSize: Int
): Bitmap? {
    if (layerManager == null && templateBitmap == null) return null
    
    val output = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    
    // 1. Fondo blanco
    canvas.drawColor(Color.WHITE)
    
    // 2. Template base (opcional)
    templateBitmap?.let { template ->
        val scaled = Bitmap.createScaledBitmap(template, outputSize, outputSize, true)
        canvas.drawBitmap(scaled, 0f, 0f, null)
        scaled.recycle()
    }
    
    // 3. Capas del LayerManager
    layerManager?.let { manager ->
        val composite = manager.compositeDrawingLayers()
        val scaled = if (composite.width != outputSize) {
            Bitmap.createScaledBitmap(composite, outputSize, outputSize, true).also {
                if (it != composite) composite.recycle()
            }
        } else {
            composite
        }
        
        val paint = Paint().apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
        }
        canvas.drawBitmap(scaled, 0f, 0f, paint)
        scaled.recycle()
    }
    
    return output
}
```

### Manejo de BlendMode en el Guardado

```kotlin
/**
 * Guarda el dibujo con un BlendMode específico
 */
fun saveWithBlendMode(
    context: Context,
    layerManager: LayerManager?,
    templateBitmap: Bitmap?,
    templateName: String,
    blendMode: LayerBlendMode = LayerBlendMode.DST_OVER,
    outputSize: Int = 1024
): Boolean {
    try {
        val output = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        
        canvas.drawColor(Color.WHITE)
        
        // Aplicar el BlendMode especificado
        layerManager?.let { manager ->
            val composite = manager.compositeDrawingLayers()
            val scaled = Bitmap.createScaledBitmap(composite, outputSize, outputSize, true)
            
            val paint = Paint().apply {
                isAntiAlias = true
                isFilterBitmap = true
                xfermode = when (blendMode) {
                    LayerBlendMode.NORMAL -> null
                    LayerBlendMode.DST_OVER -> PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
                    LayerBlendMode.MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                    LayerBlendMode.DARKEN -> PorterDuffXfermode(PorterDuff.Mode.DARKEN)
                    else -> null
                }
            }
            
            canvas.drawBitmap(scaled, 0f, 0f, paint)
            scaled.recycle()
            composite.recycle()
        }
        
        // Guardar...
        // ...
        
        output.recycle()
        return true
    } catch (e: Exception) {
        e.printStackTrace()
        return false
    }
}
```

### Optimización de Memoria para Imágenes Grandes

```kotlin
/**
 * Estima el uso de memoria para una exportación
 */
fun estimateMemoryUsage(outputSize: Int): Long {
    // ARGB_8888 = 4 bytes per pixel
    // Bitmap original + Bitmap de salida + overhead
    val pixels = outputSize.toLong() * outputSize.toLong()
    return pixels * 4 * 3 // 3 bitmaps temporales típicos
}

/**
 * Verifica si hay suficiente memoria para el tamaño de exportación
 */
fun canExportWithSize(outputSize: Int, availableMemoryMB: Long = 128): Boolean {
    val requiredMB = (estimateMemoryUsage(outputSize) / (1024 * 1024)).toLong()
    return requiredMB < availableMemoryMB
}

/**
 * Selecciona el tamaño de salida óptimo basado en la memoria disponible
 */
fun getOptimalOutputSize(availableMemoryMB: Long): Int {
    return when {
        availableMemoryMB >= 256 -> 2048  // Alta calidad
        availableMemoryMB >= 128 -> 1024 // Calidad media
        availableMemoryMB >= 64 -> 512   // Calidad baja
        else -> 256                        // Mínima calidad
    }
}
```

---

## 5. Alternativas y Mejores Prácticas

### Cuándo Usar Canvas vs Bitmap Processing

| Escenario | Recomendación |
|-----------|---------------|
| Composición de capas | **Canvas** - Más flexible y rápido |
| Operaciones de píxeles | **Bitmap.getPixels()/setPixels()** - Para flood fill |
| Escalado | **Bitmap.createScaledBitmap()** - Con filter=true |
| Filtros complejos | **RenderScript** o **GPU** - Para procesamiento pesado |

### Estrategias de Caché y Memoria

1. **Reutilizar bitmaps** cuando sea posible
2. **Liberar recursos** después de usarlos con `bitmap.recycle()`
3. **Usar weak references** para caches de bitmaps grandes
4. **Procesar en segundo plano** con corrutinas para operaciones pesadas

```kotlin
// Ejemplo de procesamiento en segundo plano
suspend fun saveDrawingAsync(
    context: Context,
    layerManager: LayerManager?,
    templateBitmap: Bitmap?,
    templateName: String
): Boolean = withContext(Dispatchers.IO) {
    // Todo el procesamiento pesado aquí
    DrawingSaver.saveDrawingWithLayers(
        context = context,
        layerManager = layerManager,
        templateBitmap = templateBitmap,
        templateName = templateName
    )
}
```

### Performance Considerations

1. **Evitar crear demasiados bitmaps temporales**
2. **Usar el tamaño de salida mínimo necesario**
3. **Procesar en Dispatchers.Default** para operaciones CPU-intensivas
4. **Cancelar operaciones largas** si el usuario navega away

### Manejo de Errores y Excepciones

```kotlin
fun safeSaveDrawing(
    context: Context,
    layerManager: LayerManager?,
    templateBitmap: Bitmap?,
    templateName: String
): SaveResult {
    return try {
        // Verificar memoria antes de empezar
        if (!canExportWithSize(1024)) {
            return SaveResult.Error("Memoria insuficiente")
        }
        
        val success = DrawingSaver.saveDrawingWithLayers(
            context = context,
            layerManager = layerManager,
            templateBitmap = templateBitmap,
            templateName = templateName
        )
        
        if (success) {
            SaveResult.Success
        } else {
            SaveResult.Error("Error al guardar la imagen")
        }
    } catch (e: OutOfMemoryError) {
        // Limpiar memoria y reintentar con menor tamaño
        System.gc()
        SaveResult.Error("Memoria insuficiente. Intenta con una imagen más pequeña.")
    } catch (e: Exception) {
        e.printStackTrace()
        SaveResult.Error("Error: ${e.message}")
    }
}

sealed class SaveResult {
    object Success : SaveResult()
    data class Error(val message: String) : SaveResult()
}
```

---

## 6. Configuración de Calidad de Exportación

El sistema incluye tres niveles de calidad:

```kotlin
enum class ExportQuality(val size: Int, val compressQuality: Int) {
    HIGH(2048, 100),    // Máxima calidad
    MEDIUM(1024, 95),   // Calidad media
    LOW(512, 85)        // Calidad reducida
}

// Uso
DrawingSaver.saveDrawingWithLayers(
    context = context,
    layerManager = layerManager,
    templateBitmap = templateBitmap,
    templateName = "MiDibujo",
    quality = ExportQuality.HIGH
)
```

---

## 7. Métodos de Exportación Disponibles

El sistema proporciona múltiples métodos de exportación:

1. **saveDrawingWithLayers()** - Guardado completo con todas las capas
2. **saveFullComposite()** - Guarda todas las capas + fondo
3. **saveDrawingOnly()** - Guarda solo los trazos (sin flood fill)
4. **saveColorOnly()** - Guarda solo el flood fill (sin trazos)
5. **createLayerPreview()** - Crea una miniatura para previsualización

---

## Resumen

El sistema de guardado con capas de DIVERTART está bien implementado y proporciona:

- ✅ Combinación de capas de trazos y fill
- ✅ Preservación de líneas negras del template
- ✅ Soporte para múltiples BlendModes
- ✅ Optimización de memoria
- ✅ Control de calidad de exportación
- ✅ Métodos de exportación flexibles

Las mejores prácticas clave son:

1. **Usar DST_OVER** para mantener trazos sobre flood fill
2. **Dibujar el template al final** para preservar líneas negras
3. **Escalar solo una vez** para evitar pérdida de calidad
4. **Procesar en segundo plano** para mantener la UI responsiva
5. **Manejar errores de memoria** con reintentos de menor calidad
