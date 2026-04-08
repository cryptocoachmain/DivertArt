# INSTRUCCIONES PARA GENERAR TEMPLATES DE ALTA CALIDAD

## Requisitos

1. **Token de Hugging Face** con acceso a ZeroGPU (ya lo tienes con tu suscripción)
2. **Python 3.8+** instalado
3. **Bibliotecas de Python**: requests

## Configuración

### 1. Obtener tu Token de Hugging Face

1. Ve a: https://huggingface.co/settings/tokens
2. Crea un nuevo token (o usa uno existente)
3. Copia el token (empieza con `hf_`)

### 2. Configurar el Token

En Windows (PowerShell):
```powershell
$env:HF_TOKEN = "hf_tu_token_aqui"
```

En Windows (CMD):
```cmd
set HF_TOKEN=hf_tu_token_aqui
```

En Linux/Mac:
```bash
export HF_TOKEN="hf_tu_token_aqui"
```

### 3. Instalar Dependencias

```bash
pip install requests
```

## Generar las Imágenes

### Opción A: Usar el script de Python

```bash
cd C:\desarrollo\ANDROID\DIVERTART
python generate_templates_hf.py
```

El script generará:
- 80 imágenes PNG de alta calidad
- Resolución: 512x512 píxeles
- Estilo: páginas para colorear con líneas limpias
- Ubicación: carpeta `generated_templates/`

**Tiempo estimado**: 15-20 minutos (dependiendo de la velocidad de la API)

### Opción B: Generar manualmente con el modelo Z-Image-Turbo

1. Ve al space: https://huggingface.co/spaces/mrfakename/Z-Image-Turbo
2. Usa este prompt base:
   ```
   coloring page for children ages 9-10, [SUJETO], clean thick black outline drawing, continuous line art, simple cartoon style, white background, no colors, no shading, no gray, only black lines on white, vector style illustration
   ```
3. Descarga cada imagen
4. Renombra según el formato: `template_XXX_nombre.png`

## Integrar las Imágenes en la App

### Paso 1: Copiar las Imágenes

Copia todas las imágenes generadas a:
```
app/src/main/res/drawable/
```

### Paso 2: Actualizar TemplateRepository

El archivo `TemplateRepository.kt` ya está configurado para usar los nombres correctos. Solo necesitas asegurarte de que los archivos PNG tengan estos nombres exactos:

**Animales:**
- template_001_perro.png
- template_002_gato.png
- template_003_elefante.png
- ... (hasta el 010)

**Paisajes:**
- template_011_montanas.png
- template_012_playa.png
- ... (hasta el 020)

**Y así sucesivamente hasta el 080...**

### Paso 3: Actualizar las Referencias en el Código

Cambia las referencias en `TemplateRepository.kt` de:
```kotlin
R.drawable.ic_template_dog  // SVG viejo
```

A:
```kotlin
R.drawable.template_001_perro  // PNG nuevo
```

## Características del Sistema

### Líneas Siempre Visibles

El código ahora está configurado para que:
1. El template se dibuja una vez al fondo (15% opacidad) como guía
2. La pintura del usuario se dibuja encima
3. El template se dibuja NUEVAMENTE al final (95% opacidad)

¡Esto garantiza que las líneas del dibujo SIEMPRE se vean por encima!

### Sin Zoom ni Pan

Se ha eliminado completamente:
- Zoom (acercar/alejar)
- Modo Pan (mover el dibujo)

El dedo pinta EXACTAMENTE donde toca, sin transformaciones.

## Prompts Optimizados

El script usa este prompt optimizado para cada imagen:

```
coloring page for children ages 9-10, [SUJETO], clean thick black outline 
drawing, continuous line art, simple cartoon style, white background, 
no colors, no shading, no gray, only black lines on white, 
vector style illustration, medium-high detail
```

Y este prompt negativo:
```
colors, shading, gradient, fill, background details, gray, blurry, 
low quality, photorealistic, 3d render, shadows, textures, noise, 
dots, patterns
```

## Solución de Problemas

### Error 503: Modelo cargando

Es normal, el modelo tarda en cargar. El script reintenta automáticamente.

### Rate Limit

Si ves errores de rate limit, aumenta el tiempo de espera en el script:
```python
time.sleep(5)  # Cambia a 10 segundos o más
```

### Imágenes de baja calidad

Ajusta los parámetros en el script:
```python
"guidance_scale": 12.0,  # Aumenta para más adherencia al prompt
"num_inference_steps": 50,  # Aumenta para mejor calidad
```

## Lista Completa de Templates (80 total)

### Animales (1-10)
1. Perro
2. Gato
3. Elefante
4. León
5. Jirafa
6. Mariposa
7. Pez
8. Pájaro
9. Conejo
10. Tortuga

### Paisajes (11-20)
11. Montañas
12. Playa
13. Bosque
14. Río
15. Puesta de Sol
16. Arcoíris
17. Jardín
18. Cascada
19. Desierto
20. Isla

### Casas (21-30)
21. Casa de Campo
22. Castillo
23. Cabaña
24. Casa del Árbol
25. Iglú
26. Casa de Playa
27. Mansión
28. Casa de Jengibre
29. Faro
30. Granja

### Vehículos (31-40)
31. Coche
32. Avión
33. Barco
34. Tren
35. Cohete
36. Bicicleta
37. Helicóptero
38. Camión
39. Submarino
40. Globo Aerostático

### Personajes (41-50)
41. Princesa
42. Príncipe
43. Pirata
44. Astronauta
45. Superhéroe
46. Bailarina
47. Payaso
48. Robot
49. Hada
50. Mago

### Naturaleza (51-60)
51. Árbol
52. Flor
53. Sol
54. Luna
55. Estrella
56. Nube
57. Hoja
58. Seta
59. Cactus
60. Palmera

### Fantasía (61-70)
61. Unicornio
62. Dragón
63. Sirena
64. Pegaso
65. Duende
66. Fénix
67. Centauro
68. Troll
69. Hada Madrina
70. Gnomo

### Comida (71-80)
71. Pizza
72. Helado
73. Pastel
74. Hamburguesa
75. Donut
76. Cupcake
77. Frutas
78. Galleta
79. Caramelo
80. Paleta

## Resultado Esperado

Después de seguir estos pasos, tendrás:
- ✅ 80 imágenes PNG de alta calidad
- ✅ Líneas siempre visibles por encima de la pintura
- ✅ Dibujo preciso (el dedo pica exactamente donde pinta)
- ✅ Toolbar separada del área de dibujo
- ✅ Mezcla de colores funcional

¡Listo para usar!
