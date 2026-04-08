# Sistema de Guardado con Capas - DIVERTART

## Resumen de Implementación

Se ha implementado un sistema de guardado que combina todas las capas (trazos y pintura) en el proyecto DIVERTART. Los cambios principales incluyen:

### Archivos Modificados

1. **DrawingSaver.kt** - Nuevo sistema de guardado con capas
2. **DrawingViewModel.kt** - Acceso al templateBitmap y LayerManager
3. **DrawingCanvasScreen.kt** - Integración del nuevo sistema de guardado
4. **DrawingLayerManager.kt** - Métodos adicionales para composición

---

## 1. Sistema de Guardado con Capas

### Cómo Funciona

El nuevo sistema `saveDrawingWithLayers` sigue este orden de composición:

```
1. Fondo blanco (base)
   ↓
2. Template bitmap (si existe)
   ↓
3. Capas combinadas (color + trazos con DST_OVER)
   ↓
4. Resultado final en PNG
```

### BlendMode DST_OVER

El modo `PorterDuff.Mode.DST_OVER` permite **pintar debajo** de lo que ya existe:
- Los trazos (capa de dibujo) se dibujan SOBRE la capa de color
- Esto preserva las líneas negras de los trazos sobre el relleno de color

---

## 2. Implementación con Canvas y Bitmap

### Código del DrawingSaver.kt (Funciones Principales)

```kotlin
/**
 * Guarda el dibujo combinando todas las capas del LayerManager
 */
fun saveDrawingWithLayers(
    context: Context,
    layerManager: LayerManager?,
    templateBitmap: Bitmap?,
    templateName: String,
    outputSize: Int = DEFAULT_OUTPUT_SIZE
): Boolean {
    try {
        val size = outputSize.coerceIn(MIN_OUTPUT_SIZE, MAX_OUTPUT_SIZE)
        
        // Crear bitmap de salida
        val outputBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outputBitmap)
        
        // Paso 1: Fondo blanco
        canvas.drawColor(Color.WHITE)
        
        // Paso 2: Template base
        templateBitmap?.let { template ->
            val scaledTemplate = Bitmap.createScaledBitmap(template, size, size, true)
            canvas.drawBitmap(scaledTemplate, 0f, 0f, null)
            scaledTemplate.recycle()
        }
        
        // Paso 3: Combinar capas del LayerManager
        layerManager?.let { manager ->
            val compositeBitmap = combineLayersWithQuality(manager, size)
            if (compositeBitmap != null) {
                // DST_OVER para mantener líneas negras sobre fill
                val layerPaint = Paint().apply {
                    isAntiAlias = true
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
                }
                canvas.drawBitmap(compositeBitmap, 0f, 0f, layerPaint)
                compositeBitmap.recycle()
            }
        }
        
        // Guardar imagen
        val filename = "${templateName}_${System.currentTimeMillis()}.png"
        return saveToGallery(context, outputBitmap, filename)
        
    } catch (e: Exception) {
        e.printStackTrace()
        return false
    }
}
```

### Métodos de Combinación de Capas (LayerManager)

```kotlin
/**
 * Combina las capas (color + dibujo) con escalado
 */
fun compositeDrawingLayersScaled(targetWidth: Int, targetHeight: Int): Bitmap {
    val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val paint = Paint().apply { isAntiAlias = true }
    
    // 1. Capa de color (fondo)
    layers[colorLayerId]?.let { layer ->
        if (layer.isVisible) {
            canvas.drawBitmap(layer.bitmap, 0f, 0f, paint)
        }
    }
    
    // 2. Capa de dibujo con DST_OVER
    layers[drawingLayerId]?.let { layer ->
        if (layer.isVisible) {
            val layerPaint = Paint().apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
            }
            canvas.drawBitmap(layer.bitmap, 0f, 0f, layerPaint)
        }
    }
    
    // Escalar al tamaño objetivo
    return if (targetWidth != width || targetHeight != height) {
        val scaled = Bitmap.createScaledBitmap(result, targetWidth, targetHeight, true)
        result.recycle()
        scaled
    } else {
        result
    }
}
```

---

## 3. Integración con el Sistema Existente

### DrawingViewModel - Métodos Agregados

```kotlin
// Template bitmap para guardado
private val _templateBitmap = mutableStateOf<Bitmap?>(null)
val templateBitmap: Bitmap? get() = _templateBitmap.value

/**
 * Carga el bitmap del template desde assets
 */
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

/**
 * Fuerza la recarga del template bitmap
 */
fun refreshTemplateBitmap(context: Context) {
    loadTemplateBitmap(context, _templateId.value)
}
```

### Uso en DrawingCanvasScreen

```kotlin
// En DrawingCanvasScreen.kt
onSave = {
    val success = DrawingSaver.saveDrawingWithLayers(
        context = context,
        layerManager = viewModel.getLayerManager(),
        templateBitmap = viewModel.templateBitmap,
        templateName = template?.name ?: "Dibujo"
    )
    DrawingSaver.showSaveResult(context, success, template?.name ?: "Dibujo")
}
```

---

## 4. Ejemplos de Código para Android

### Ejemplo 1: Combinación Básica de Capas

```kotlin
fun combineLayersBasic(background: Bitmap, foreground: Bitmap): Bitmap {
    val result = background.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(result)
    
    // Dibujar fondo
    canvas.drawBitmap(background, 0f, 0f, null)
    
    // Dibujar frente con DST_OVER
    val paint = Paint().apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
    }
    canvas.drawBitmap(foreground, 0f, 0f, paint)
    
    return result
}
```

### Ejemplo 2: Manejo de Diferentes BlendModes

```kotlin
enum class LayerBlendMode {
    NORMAL,      // Sin fusión especial
    DST_OVER,    // Dibuja el destino SOBRE la fuente (pintar debajo)
    DST_IN,      // Mantiene solo donde se superponen
    SRC_OVER,    // Dibuja la fuente sobre el destino
    SRC_IN,      // Mantiene solo donde fuente y destino se superponen
    MULTIPLY,    // Multiplica los colores (oscurece)
    DARKEN,      // Toma el valor más oscuro
    LIGHTEN,     // Toma el valor más claro
}

fun applyBlendMode(bitmap: Bitmap, mode: LayerBlendMode): Bitmap {
    val result = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
    
    val paint = Paint().apply {
        xfermode = when (mode) {
            LayerBlendMode.NORMAL -> null
            LayerBlendMode.DST_OVER -> PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
            LayerBlendMode.DST_IN -> PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            LayerBlendMode.SRC_OVER -> PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
            LayerBlendMode.SRC_IN -> PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            LayerBlendMode.MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
            LayerBlendMode.DARKEN -> PorterDuffXfermode(PorterDuff.Mode.DARKEN)
            LayerBlendMode.LIGHTEN -> PorterDuffXfermode(PorterDuff.Mode.LIGHTEN)
        }
    }
    canvas.drawBitmap(bitmap, 0f, 0f, paint)
    return result
}
```

### Ejemplo 3: Optimización de Memoria

```kotlin
object BitmapOptimizer {
    
    /**
     * Escala un bitmap con optimización de memoria
     */
    fun scaleBitmapEfficiently(
        source: Bitmap, 
        targetWidth: Int, 
        targetHeight: Int
    ): Bitmap {
        // Calcular el factor de escala más pequeño para ajustar
        val widthRatio = targetWidth.toFloat() / source.width
        val heightRatio = targetHeight.toFloat() / source.height
        val ratio = minOf(widthRatio, heightRatio)
        
        // Usar inSampleSize para reducir uso de memoria
        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(source, targetWidth, targetHeight)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        
        // Si el bitmap ya está en memoria, usar createScaledBitmap
        return if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * ratio).toInt(),
                (source.height * ratio).toInt(),
                true
            )
        } else {
            source
        }
    }
    
    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val (height: Int, width: Int) = options.run { outHeight to outWidth }
        var inSampleSize = 1
        
        if (height > reqHeight || width > reqWidth) {
            val halfHeight: Int = height / 2
            val halfWidth: Int = width / 2
            
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
    
    /**
     * Libera memoria de un bitmap de forma segura
     */
    fun recycleBitmap(bitmap: Bitmap?) {
        bitmap?.let {
            if (!it.isRecycled) {
                it.recycle()
            }
        }
    }
}
```

### Ejemplo 4: Guardado Asíncrono con Progress

```kotlin
suspend fun saveDrawingAsync(
    context: Context,
    layerManager: LayerManager?,
    templateBitmap: Bitmap?,
    templateName: String,
    onProgress: (Float) -> Unit = {}
): Boolean = withContext(Dispatchers.IO) {
    try {
        onProgress(0.1f) // Iniciando
        
        val size = 1024
        val outputBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        onProgress(0.2f)
        
        val canvas = Canvas(outputBitmap)
        canvas.drawColor(Color.WHITE)
        onProgress(0.3f)
        
        // Template
        templateBitmap?.let { template ->
            val scaled = Bitmap.createScaledBitmap(template, size, size, true)
            canvas.drawBitmap(scaled, 0f, 0f, null)
            scaled.recycle()
        }
        onProgress(0.5f)
        
        // Capas
        layerManager?.let { manager ->
            val composite = manager.compositeDrawingLayersScaled(size, size)
            val paint = Paint().apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
            }
            canvas.drawBitmap(composite, 0f, 0f, paint)
            composite.recycle()
        }
        onProgress(0.8f)
        
        // Guardar
        val filename = "${templateName}_${System.currentTimeMillis()}.png"
        val success = saveToGallery(context, outputBitmap, filename)
        onProgress(1.0f)
        
        outputBitmap.recycle()
        success
        
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}
```

---

## 5. Alternativas y Mejores Prácticas

### Cuándo Usar Canvas vs Bitmap Processing

| Escenario | Recomendación |
|-----------|---------------|
| Combinación simple de 2-3 capas | Canvas con drawBitmap |
| Muchas capas o efectos complejos | Bitmap pixel manipulation |
| Necesidad de preview en tiempo real | GraphicsLayer de Compose |
| Operaciones de rendimiento crítico | RenderScript o NDK |

### Estrategias de Caché y Memoria

```kotlin
/**
 * Caché simple para bitmaps escalados
 */
object BitmapCache {
    private val cache = LruCache<String, Bitmap>(10 * 1024 * 1024) // 10MB max
    
    fun get(key: String): Bitmap? = cache.get(key)
    
    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }
    
    fun clear() {
        cache.evictAll()
    }
    
    /**
     * Crea un bitmap cacheado o genera uno nuevo
     */
    fun getOrCreate(
        key: String,
        width: Int,
        height: Int,
        creator: () -> Bitmap
    ): Bitmap {
        val cached = get(key)
        if (cached != null && !cached.isRecycled) {
            return cached
        }
        
        val bitmap = creator()
        put(key, bitmap)
        return bitmap
    }
}
```

### Performance Considerations

1. **Reutilizar bitmaps**: Crear bitmaps una vez y reutilizarlos
2. **Escalar apropiadamente**: Usar inSampleSize para imágenes grandes
3. **Liberar recursos**: Siempre llamar recycle() después de usar bitmaps temporales
4. **Trabajar en background**: Operaciones de guardado deben ser asíncronas
5. **Usar ARGB_8888**: Configuración estándar para imágenes con transparencia

### Manejo de Errores

```kotlin
fun safeSaveDrawing(
    context: Context,
    layerManager: LayerManager?,
    templateBitmap: Bitmap?,
    templateName: String
): Result<Boolean> {
    return try {
        // Validar parámetros
        requireNotNull(context) { "Context no puede ser null" }
        
        val success = DrawingSaver.saveDrawingWithLayers(
            context = context,
            layerManager = layerManager,
            templateBitmap = templateBitmap,
            templateName = templateName
        )
        
        if (success) {
            Result.success(true)
        } else {
            Result.failure(Exception("Error al guardar la imagen"))
        }
    } catch (e: OutOfMemoryError) {
        // Liberar memoria y reintentar
        System.gc()
        Result.failure(e)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
```

---

## Resumen de API

### DrawingSaver (Nuevos Métodos)

```kotlin
object DrawingSaver {
    // Guardar con capas (método principal)
    fun saveDrawingWithLayers(
        context: Context,
        layerManager: LayerManager?,
        templateBitmap: Bitmap?,
        templateName: String,
        outputSize: Int = 1024
    ): Boolean
    
    // Guardar composición completa (capas + template)
    fun saveFullComposite(
        context: Context,
        layerManager: LayerManager?,
        templateBitmap: Bitmap?,
        templateName: String,
        outputSize: Int = 1024
    ): Boolean
    
    // Método legacy (para compatibilidad)
    fun saveDrawingToGallery(...)
}
```

### DrawingViewModel (Nuevos Métodos)

```kotlin
class DrawingViewModel : ViewModel() {
    // Obtener template bitmap
    val templateBitmap: Bitmap?
    
    // Obtener layer manager
    fun getLayerManager(): LayerManager?
    
    // Actualizar template
    fun setTemplate(templateId: Int, context: Context? = null)
    fun refreshTemplateBitmap(context: Context)
}
```

### LayerManager (Nuevos Métodos)

```kotlin
class LayerManager {
iciones existentes
       // Compos fun compositeAllLayers(): Bitmap
    fun compositeToImageBitmap(): ImageBitmap
    fun compositeDrawingLayers(): Bitmap
    
    // Nuevos métodos
    fun compositeDrawingLayersScaled(targetWidth: Int, targetHeight: Int): Bitmap
    fun compositeAllLayersWithBackground(targetWidth: Int, targetHeight: Int, backgroundColor: Int): Bitmap
}
```
