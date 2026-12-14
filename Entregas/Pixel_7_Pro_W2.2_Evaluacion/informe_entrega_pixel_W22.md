# Informe de entrega — APK de evaluación W2.2 para Google Pixel 7 Pro

## Identificación exacta de la versión

| Campo | Valor |
|---|---|
| Aplicación | AURORA MUSIC (`com.auroramusic.app`) |
| versionCode / versionName | 1 / 0.1.0 |
| Variante | debug (**firmada con clave de depuración — no es APK de producción**) |
| minSdk / targetSdk / compileSdk | 30 / 36 / 37 |
| APK | `Aurora-Music-W2.2-Pixel-Evaluacion.apk` (84.567.200 bytes) |
| SHA-256 (compilada y copia entregada, idénticos) | `15D5F23DF25134366F18F2C0E8572BEE5F5A1BEEF3E3A8E2CF6DF0AF7ADB06A6` |
| Firma (SHA-256 del certificado) | `2bfd2e5ff68ed8a2224c008d3cdb68cc0f2e5daf19eff92679e2092297ed9cef` (CN=Android Debug) |
| Fecha de compilación del artefacto | 2026-12-11 00:14:25 (hora local del equipo de build) |
| Estado que representa | W2.2 validada previamente en Xiaomi (misma APK instalada allí) |

Ubicación de entrega: `Entregas\Pixel_7_Pro_W2.2_Evaluacion\` en el proyecto.
La copia en la carpeta y el artefacto de build tienen el mismo SHA-256
(verificado tras copiar).

## Archivos inspeccionados y cambios detectados

Antes de compilar se compararon los archivos de generación con el estado
documentado de W2.2. Coinciden byte a byte con el cierre de W2.2:

- `AuroraWidget.kt 51F006E6…`, `WidgetActions.kt 03D3876F…`,
  `WidgetArtwork.kt 6557EBD6…`, `AndroidManifest.xml EF5DF0CC…`,
  `strings.xml 886CABFF…`, `app/build.gradle.kts E260551B…`,
  `gradle/libs.versions.toml 88F32DF5…`, XML de providers
  heredado `42D720D2…`, pequeño `0B16014A…`, mediano `62683F3A…`,
  grande `473D8240…`.
- **No se detectaron cambios posteriores a W2.2** en estos archivos.
  No se modificó código, Gradle, manifiesto ni configuración de firma
  para esta entrega (la compilación reutilizó el artefacto `UP-TO-DATE`).

Backup de protección: `.faW22_backup` no; para esta entrega,
`.faPixelW22_backup\` (11 archivos, copias verificadas byte a byte contra
`hashes_antes.txt` antes de compilar).

## Pruebas ejecutadas por OpenCode

- **JVM**: corrida 1 (build+tests): 266 tests, **1 fallo** —
  `HotlistRepositoryTest.move aplica la regla extraer e insertar…`
  (H-W1-03, carrera preexistente ya documentada en W1/W2/W2v; la APK
  quedó `UP-TO-DATE` e intacta). Reejecución limpia sin caché:
  **266/266** (failures=0 errors=0 skipped=0). Sin tocar pruebas ni código.
  Media3 aislado no reejecutado (archivos idénticos por hash).
- **Build**: `:app:assembleDebug` OK.
- **Identidad APK** (`aapt2 dump badging`): paquete, versiones y SDKs de
  la tabla superior.
- **Firma** (`apksigner verify --print-certs`): certificado debug válido.
- **Providers incluidos** (`aapt2 dump xmltree --file AndroidManifest.xml`):
  presentes los 4 receivers —
  `AuroraWidgetReceiver` (heredado), `AuroraSmallWidgetReceiver`,
  `AuroraMediumWidgetReceiver`, `AuroraLargeWidgetReceiver`.
- **ADB**: `adb devices` (solo lectura) muestra únicamente el Xiaomi
  `bab28ac9`. **El Pixel 7 Pro no está conectado** en esta sesión; no se
  instaló nada en ningún dispositivo para esta entrega.

Las pruebas físicas de la familia W2.2 ya se realizaron en el Xiaomi en la
etapa W2.2 (informe `informe_W2_2_familia_widgets.md`); sus limitaciones se
resumen abajo y **no** se dan por reproducidas en el Pixel.

## Guía de prueba para el usuario en el Pixel 7 Pro

1. **Instalar**: copiar la APK al Pixel e instalarla (fuentes desconocidas
   permitidas para esta prueba). Si ya existe AURORA MUSIC instalada con
   otra firma, Android rechazará la actualización por conflicto de firma:
   en ese caso la decisión de desinstalar la anterior es del usuario.
   Abrir la app y conceder el permiso de audio si lo pide.
2. **Selector**: mantener pulsado el fondo de inicio → Widgets → buscar
   **AURORA MUSIC**: deben aparecer las entradas del heredado y las tres
   nuevas (Pequeño 2×2, Mediano 4×2, Grande 5×2). Anotar qué tamaños
   ofrece el launcher del Pixel para cada una (pueden diferir de MIUI).
3. **Añadir** cada formato a la pantalla de inicio y reproducir una
   canción desde la app (Biblioteca). Comprobar portada, título (2 líneas
   si es largo), artista, barra/tiempos (mediano/grande) y controles.
4. **Resize horizontal**: estirar/encoger cada widget en ancho
   (tiradores laterales) y observar la adaptación (se espera: al estrechar
   el mediano/grande desaparecen controles → queda Play; al mínimo, solo
   carátula).
5. **Resize vertical**: estirar/encoger en alto (tiradores superior/
   inferior si el launcher los muestra) y la combinación X+Y. **En MIUI
   los arrastres verticales sintéticos no fueron aceptados** (quedan
   pendientes de validar con arrastre real; en el Pixel es la comprobación
   clave de esta entrega).
6. **Reducción del Grande** hacia dimensiones medianas/pequeñas dentro de
   su propio provider (no se transforma en otro provider: son tres
   widgets independientes) y **ampliación** posterior recuperando
   elementos en orden: carátula → título → artista → progreso/tiempos →
   controles.
7. **Controles**: Play/Pause, Previous, Next en mediano y grande; en el
   pequeño, tocar la superficie abre la app. En mediano/grande, tocar
   portada o textos también debe abrir la app.
8. **Sin reproducción**: con la app cerrada por completo (forzar
   detención desde Ajustes > Apps), los widgets deben mostrar el estado
   vacío honesto; al reproducir de nuevo desde la app pueden tardar en
   refrescar hasta la próxima interacción/sesión Glance (limitación L-01).
9. **Legibilidad**: nombres largos, sin portada (fallback), temas claro/
   oscuro de la app y contraste en general.

Registrar: dimensiones reales que ofrezca el launcher del Pixel para cada
tamaño (el selector o el editor suelen mostrarlas), si el resize vertical
funciona con arrastre real, y cualquier diferencia visual frente a las
láminas W2.1.3. No se espera transformación automática entre providers:
cada widget conserva su provider al redimensionarse dentro de su rango.

## Limitaciones e incidencias conocidas (heredadas, sin resolver)

- **L-01**: la frescura depende de la sesión Glance; tras morir
  sesión/proceso, el widget conserva el último render hasta la próxima
  sesión/interacción.
- **Resize vertical sin validar físicamente**: en MIUI los tiradores
  existen y `resizeMode=horizontal|vertical` está declarado en los tres
  providers nuevos, pero los arrastres verticales por ADB no surtieron
  efecto (el horizontal sí, ampliamente validado). Es el punto principal
  a comprobar con arrastre manual en el Pixel.
- **H-W1-03**: intermitencia de `HotlistRepositoryTest` (vista también en
  la corrida previa a esta entrega; reejecución limpia en verde).
- **TalkBack/MIUI**: el host no expone el subárbol del widget al volcado
  de accesibilidad en el Xiaomi; en el Pixel (launcher de Google) el
  recorrido TalkBack sí debería ser inspeccionable.
- **H-W1-04**: el tema Claro se ve oscuro en Inicio (app), fuera de alcance.
- El APK es **debug**: instalable para evaluación, no distribuible como
  producción. El Xiaomi de desarrollo quedó al 97% de almacenamiento
  (3,1GB libres) en la sesión anterior; no afecta a esta entrega.

## Cierre

Entrega preparada y verificada. **Sin W3. Sin W4.** Queda en manos del
usuario instalar en el Pixel 7 Pro y realizar la prueba independiente
descrita; cualquier decisión posterior (incluida la idea de
transformación entre formatos) requiere autorización expresa.
