# DIVERTART - Aplicación de Dibujo para Niños

## Descripción
DIVERTART es una aplicación Android diseñada para niños que permite colorear cientos de plantillas divertidas organizadas por categorías. La aplicación incluye herramientas avanzadas de dibujo, mezcla de colores, y controles de zoom/pan.

## 🚀 Descarga
Puedes descargar la última versión de la aplicación lista para instalar en tu dispositivo Android aquí:

👉 **[Descargar DivertArt APK (v1.3.1)](https://raw.githubusercontent.com/cryptocoachmain/DivertArt/main/DivertArt_latest.apk)**

## Características Principales

### 🎨 Categorías de Plantillas
- **Animales**: Perro, gato, elefante, león, etc.
- **Personajes**: Mago, sirena, Stitch, etc.
- **Edificios**: Castillo, palacio, mansión
- **Naturaleza**: Bosque, lago
- **Vehículos**: Avión, coche, barco velero
- **Espacio**: Nave espacial, astronauta
- **Comida**: Pizza, desayuno, frutas
- **Otros**: Plantillas de prueba técnica

### 🖌️ Herramientas de Dibujo
- **Paleta de Colores**: 14 colores principales
- **Selector de Tonos**: Mantén pulsado 2 segundos cualquier color para acceder a 25 tonos diferentes
- **Tipos de Pincel**:
  - Normal
  - Brillo (Glossy)
  - Mate (Matte)
  - Brillantina (Glitter)
  - Destellos (Sparkle)
- **Tamaños de Pincel**: Pequeño, Mediano, Grande, Muy Grande

### 🎨 Cubo de Mezcla de Colores
- Mantén pulsado el cubo para llenarlo con el color seleccionado
- Se llena 10% por segundo
- Mezcla colores realistas usando RGB (ej: amarillo + rojo = naranja)
- Arrastra el cubo al grifo para limpiarlo
- Toca el cubo para usar el color mezclado

### 🔍 Controles de Vista
- **Zoom In/Out**: Lupas con + y - para acercar/alejar (100% - 300%)
- **Herramienta de Mano**: Activa el modo panorámico para mover el lienzo
- **Deshacer/Rehacer**: Controla tu historial de trazos
- **Guardar**: Guarda tus creaciones
  - Los proyectos se almacenan como JSON en `filesDir/projects/`

### 🎬 Video de Bienvenida
Al abrir la aplicación, se reproduce automáticamente el video profesional de DNK Labs.

## Estructura del Proyecto

```
DIVERTART/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/dnklabs/divertart/
│   │       │   ├── MainActivity.kt
│   │       │   ├── models/
│   │       │   │   ├── Template.kt
│   │       │   │   ├── DrawingTool.kt
│   │       │   │   └── ColorMixingBucket.kt
│   │       │   ├── repository/
│   │       │   │   └── TemplateRepository.kt
│   │       │   ├── viewmodel/
│   │       │   │   └── DrawingViewModel.kt
│   │       │   ├── ui/
│   │       │   │   ├── theme/
│   │       │   │   ├── navigation/
│   │       │   │   ├── screens/
│   │       │   │   │   ├── WelcomeScreen.kt
│   │       │   │   │   ├── CategorySelectionScreen.kt
│   │       │   │   │   ├── TemplateGalleryScreen.kt
│   │       │   │   │   └── DrawingCanvasScreen.kt
│   │       │   │   └── components/
│   │       │   │       ├── DrawingCanvas.kt
│   │       │   │       ├── DrawingToolbar.kt
│   │       │   │       ├── ColorPalette.kt
│   │       │   │       ├── ColorShadeDialog.kt
│   │       │   │       └── ColorMixingBucket.kt
│   │       ├── assets/
│   │       │   └── templates/                # PNGs reales de las plantillas
│   │       ├── res/
│   │       │   ├── raw/
│   │       │   │   └── dnkwelcome.mp4
│   │       │   ├── values/
│   │       │   │   ├── strings.xml
│   │       │   │   ├── colors.xml
│   │       │   │   └── themes.xml
│   │       │   └── drawable/
│   │       └── AndroidManifest.xml
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## Tecnologías Utilizadas
- **Kotlin**: Lenguaje de programación principal
- **Jetpack Compose**: Framework moderno de UI
- **Material3**: Sistema de diseño
- **Navigation Compose**: Navegación entre pantallas
- **ExoPlayer**: Reproducción del video de bienvenida
- **ViewModel**: Gestión de estado
- **Coil**: Carga de imágenes

## Requisitos
- Android Studio Hedgehog o superior
- Android SDK 26+ (Android 8.0+)
- Gradle 8.2+
- Kotlin 1.9.20+

## Instalación

1. Abre el proyecto en Android Studio
2. Espera a que Gradle sincronice las dependencias
3. Conecta un dispositivo Android o inicia un emulador
4. Ejecuta la aplicación

## Próximos Pasos

### Agregar nuevas plantillas
El proyecto ya usa plantillas reales desde **assets**. Para añadir más:

1. Crea imágenes de línea (line art) en PNG.
2. Coloca los archivos en `app/src/main/assets/templates/`.
3. Agrega la referencia en `TemplateRepository.kt` usando `pngFilename`.

### Ejemplo:
```
Template(999, "Perro 2", Category.ANIMALES, 0, pngFilename = "perro2.png")
```

## Desarrollado por
**DNK Labs**

## Versión
1.3.1

## Licencia
Propietario - DNK Labs
