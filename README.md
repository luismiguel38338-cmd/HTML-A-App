# HTML A APP RD — LM Produce

**HTML A APP RD** es una herramienta Android escrita en Kotlin y Jetpack Compose que convierte código HTML (o proyectos web completos en `.html` / `.zip` con CSS, JavaScript e imágenes) en **aplicaciones Android reales (`.apk`) firmadas dentro del propio teléfono**, sin servidores externos ni conexión obligatoria a internet.

---

## Pantallas completas (16 pantallas + icono)

### Organización principal con barra de pestañas inferior (Pantalla 14)

- **Bienvenida (Pantalla 13)**: al abrir muestra el icono grande `</>` con teléfono, título **HTML A APP RD**, lema y barra fina de carga (~1,2 s máx., no bloqueante) mientras prepara proyectos, clave de firma y caché de imágenes en segundo plano.
- **Inicio**: logo `</>`, recuperación automática de borradores sin cerrar, dos botones grandes (**PEGAR CÓDIGO HTML** e **IMPORTAR ARCHIVO O ZIP**) y la lista persistente **Mis conversiones** con historial de versiones y reconversión.
- **Proyectos**: agrupa **Guardados** (Abrir, Duplicar, Exportar `.zip`, Compartir y Papelera), **Archivos** (explorador de archivos locales del proyecto) y **Papelera (30 días)** con buscador y franja de estadísticas reales.
- **Plantillas**: agrupa **Plantillas Listas** (con fotos reales empaquetadas de cada tema), **Fragmentos** (con miniaturas reales del resultado e icono) y **Desde una Web** (con cancelación en segundo plano).
- **Ajustes (Pantalla 16)**: agrupa **Velocidad**, **General** (guardado automático, respaldo completo, ayuda y preguntas frecuentes) y **Ajustes de la app creada**.

### Flujo de edición, vista previa y compilación (Pantallas 2 a 12 y 15–16)

1. **INICIO** y **PESTAÑAS INFERIORES (Pantalla 14)**: navegación instantánea conservando el estado de cada pestaña.
2. **EDITOR HTML**: números de línea en un único nodo de composición y resaltado de sintaxis de una sola pasada `O(n)` con caché para archivos grandes sin tirones, más autoguardado cada 2 s («Guardado ✓»).
3. **DATOS DE TU APP**: nombre obligatorio, icono (galería de 12 iconos o foto propia recortada), pantalla completa, sin conexión, paquete personalizado validado en vivo y progreso no bloqueante (con botones **Cancelar** y **Seguir en la app**).
4. **¡TU APP ESTÁ LISTA!**: resumen real con tamaño en disco del `.apk`, **GUARDAR APK** (SAF) y **COMPARTIR APK** (`FileProvider`).
5. **ARCHIVOS DEL PROYECTO**: crea, añade, renombra o elimina archivos locales (`index.html`, CSS, JS, imágenes).
6. **PLANTILLAS LISTAS (Pantalla 15)**: seis plantillas en español con fotos reales recortadas dentro de `assets/previews/`.
7. **DESDE UNA WEB**: descarga sitios estáticos con sus estilos e imágenes en `Dispatchers.IO`.
8. **AJUSTES DE APP CREADA**: orientación, color de barra superior y pantalla de carga.
9. **FRAGMENTOS DE CÓDIGO (Pantallas 9 y 15)**: 6 piezas comentadas con vista previa real e icono (**Botón de WhatsApp**, **Formulario de Contacto**, **Galería de Fotos**, **Reproductor de Música**, **Mapa de Ubicación** y **Menú de Navegación**).
10. **MIS PROYECTOS Y PAPELERA (30 días)**: estadísticas reales, duplicado, `.zip`, papelera recuperable y vaciado.
11. **VISTA PREVIA EN 3 TAMAÑOS**: selector **Teléfono** (`360 dp`), **Tableta** (`800 dp`) y **Horizontal** (`800×360 dp`) sin recargar al cambiar de tamaño, con **RECARGAR** manual y **CONVERTIR**.
12. **ELIGE UN ICONO**: 12 iconos vectoriales más foto propia con recorte cuadrado.
13. **BIENVENIDA**: carga inicial veloz (~1,2 s) sin bloquear el arranque.
14. **BARRA INFERIOR DE 4 PESTAÑAS**: Inicio · Proyectos · Plantillas · Ajustes.
15. **IMÁGENES REALES**: fotos y miniaturas reales empaquetadas localmente con decodificación muestreada (`inSampleSize` + `LruCache`).
16. **CONFIGURACIÓN Y VELOCIDAD**:
    - **Compilación rápida** (activada por defecto): usa compresión veloz (`Deflater.BEST_SPEED`) y corre completamente en `Dispatchers.IO`.
    - **Animaciones suaves**, **Tamaño de letra del editor** y **Guardado automático**.
    - Además incluye la pantalla de **AYUDA Y GUÍA** con «Hola App».

---

## Nota técnica honesta sobre compilación real en el dispositivo

- **Compilación y firma de `.apk` 100% real dentro del teléfono**: `ApkBuilderEngine`, `AxmlEncoder`, `ArscEncoder`, `ZipAlignWriter` (alineación a 4 bytes) y `SigningKeyManager` (`apksig` v1 + v2 con clave RSA-2048/PKCS12 propia) generan APKs reales, verificados e instalables sin servidor ni internet.
- **Sobre archivos `.aab` (Android App Bundle)**: generar paquetes `.aab` en formato protobuf de `bundletool` requiere el compilador nativo `aapt2` + herramienta protobuf no empaquetables dentro de una app móvil estándar, por lo que esta aplicación genera exclusivamente paquetes **`.apk` firmados reales** y nunca simula bundles falsos.

---

## Compilación y pruebas

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Incluye flujo de integración continua en `.github/workflows/build.yml` (JDK 17 Temurin, Gradle Wrapper, pruebas unitarias y artefacto APK).
