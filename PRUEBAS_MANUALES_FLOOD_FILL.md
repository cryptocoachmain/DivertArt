# Manual de Pruebas - Funcionalidad de Pintado sobre Imágenes

## Objetivo
Verificar que la herramienta de Flood Fill funcione correctamente, respetando las líneas negras de los bordes.

## Imágenes de Prueba Recomendadas

### Pruebas Básicas (TemplateRepository ID 901-906)
1. **ID 901 - Circulo Simple**: Círculo con borde negro simple
2. **ID 902 - Flor**: Imagen con múltiples áreas cerradas
3. **ID 904 - Cuadro Solido**: Cuadrado con bordes sólidos
4. **ID 906 - Corazón AA**: Corazón con anti-aliasing

### Pruebas con Imágenes Reales (newimg)
1. **ID 113 - Águila**: Imagen con plumas y detalles
2. **ID 114 - Stitch**: Personaje con contourlines
3. **ID 107 - Tortuga**: Imagen con caparazón
4. **ID 108 - Conejo**: Imagen con orejas
5. **ID 111 - Búho**: Imagen con plumas

## Procedimiento de Prueba

### 1. Prueba de Selección de Herramienta
1. Abrir cualquier imagen de prueba
2. Localizar el botón "Fill" en la barra de herramientas
3. Verificar que al pulsarlo se active el modo de relleno
4. Observar el indicador de modo activo

### 2. Prueba de Flood Fill Básico
1. Seleccionar la herramienta Fill
2. Elegir un color de relleno de la paleta
3. Tocar en un área blanca/dentrode la imagen
4. Verificar que el área se llene con el color seleccionado
5. Verificar que NO se desborde hacia otras áreas

### 3. Prueba de Protección de Líneas Negras
1. Seleccionar la herramienta Fill
2. Tocar en un área junto a una línea negra
3. **PASO CRÍTICO**: Verificar que el relleno se detenga en la línea negra
4. El relleno NO debe atravesar líneas negras
5. Probar en diferentes áreas de la imagen

### 4. Prueba de Tolerancia
1. Abrir FloodFillOptionsMenu (menú Fill)
2. Ajustar el slider de tolerancia
   - Tolerancia baja (0-10): Relleno muy preciso
   - Tolerancia alta (40-50): Relleno más expansivo
3. Probar con diferentes valores
4. Verificar que el comportamiento cambie apropiadamente

### 5. Prueba de Anti-Aliasing
1. Usar imagen "Corazón AA" (ID 906)
2. Seleccionar Fill con tolerancia baja
3. Tocar cerca del borde del corazón
4. Verificar que el relleno se ajuste al anti-aliasing

### 6. Prueba de Capas
1. Hacer un dibujo con el pincel normal
2. Usar la herramienta Fill en un área
3. Verificar que el dibujo y el relleno coexistan
4. Usar deshacer (undo) y verificar que funcione

### 7. Prueba de Rendimiento
1. Seleccionar una imagen grande (zootopia, bailarina)
2. Usar Fill en un área grande
3. Observar el indicador de progreso
4. Verificar que no haya lag severo

## Casos de Prueba Esperados

| Caso | Imagen | Acción | Resultado Esperado |
|------|--------|--------|-------------------|
| 1 | Circulo Simple | Fill en el centro | Área filleda, borde intacto |
| 2 | Flor | Fill en pétalo | Solo pétalo filledo |
| 3 | Águila | Fill en ala | No cruza líneas negras |
| 4 | Búho | Fill con tolerancia alta | Relleno más expansivo |
| 5 | Stitch | Fill con tolerancia 0 | Relleno muy preciso |

## Problemas Comunes y Soluciones

### El Fill no funciona
- Verificar que se seleccionó BrushType.FILL
- Verificar que se tocódentro del área de la imagen

### El Fill se desborda
- Reducir la tolerancia en el menú Fill
- Verificar que la imagen tenga líneas negras de borde

### La app se congela
- Usar imágenes más pequeñas para pruebas
- La versión actual procesa en hilo secundario

### El Fill no aparece
- Verificar que layerBitmap esté inicializado
- Revisar que el color de fill no sea transparente

## Información Técnica

### Parámetros de FloodFillUtils
- **tolerance**: 0-50 (default 10)
- **protectBlackLines**: true (default)
- **blackThreshold**: 50 (colores con R,G,B < 50 son barreras)

### Capas del Sistema
1. **Fondo**: Template/imagen base
2. **Dibujo**: Trazos del usuario (DST_OVER)
3. **Color**: Resultados del Flood Fill (DST_OVER)

### BlendMode DST_OVER
El modo DST_OVER permite que el nuevo contenido se dibuje "debajo" del contenido existente, preservando las líneas de borde visibles.
