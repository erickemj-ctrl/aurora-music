# VISUAL IDENTITY — AURORA MUSIC

> Versión 1.0 · 2026-12-06 · FASE 3A
> Versión 1.1 · 2026-12-06 · FASE 3B (selector de tema, barra inferior, Biblioteca)
> Versión 1.2 · 2026-12-06 · FASE 3C (carátulas, estados de Biblioteca, distintivo LOCAL)
> Versión 1.3 · 2026-12-07 · FASE 4 (Reproductor, mini-barra, notificación, pantalla de bloqueo)
> Documenta los fundamentos de identidad visual **implementados en código** en
> `app/src/main/java/com/auroramusic/app/designsystem/`. Lo que aquí se describe
> existe y compila; lo que es planificación se marca explícitamente como tal.

---

## 1. Personalidad de marca

AURORA MUSIC transmite:

| Cualidad | Cómo se expresa en la interfaz |
|---|---|
| Futurismo | Gradientes violeta→cian→magenta, superficies oscuras profundas |
| Elegancia | Espaciado amplio, esquinas suaves (8–28 dp), tipografía con jerarquía clara |
| Exclusividad | Paleta propia y reconocible, no derivada de plantillas Material por defecto |
| Tecnología avanzada | Indicadores limpios, estados de interacción definidos, modo AMOLED real |
| Calidad de sonido | Zona hero con forma de onda, iconografía musical |
| Minimalismo | Sin bordes innecesarios, sin sombras excesivos, sin saturación |
| Personalización | Arquitectura de 3 temas **con selector funcional** (FASE 3B) |
| Premium | Contraste cuidado, acentos puntuales, nada de neón constante |

**Anti-patrones evitados** (§3.4 de la especificación): sombras excesivas,
bordes innecesarios, degradados en todos los componentes, texto < 11 sp,
botones genéricos sin personalidad, componentes inconsistentes.

**Referencias de calidad** (no se copia nada de ellas): Poweramp, Symfonium,
Musicolet, Oto Music.

---

## 2. Paleta cromática

Única fuente de valores: `designsystem/Color.kt` → `object AuroraPalette`.
**Ningún componente declara colores hexadecimales propios.**

### 2.1 Base

| Token | Hex | Uso |
|---|---|---|
| `SpaceBlack` | `#05060B` | Fondo principal (Dark) |
| `PureBlack` | `#000000` | Superficies auténticas (AMOLED) |
| `NebulaBlack` | `#0A0D1A` | Superficies elevadas (Dark) |
| `OledGrey` | `#0B0B10` | Superficies elevadas (AMOLED) |

### 2.2 Azul profundo (superficies y profundidad)

| Token | Hex | Uso |
|---|---|---|
| `DeepBlue` | `#0E1638` | Superficie de acento, capa de fondo del hero |
| `DeepBlueBright` | `#1B2A66` | Detalles de profundidad |

### 2.3 Violeta (identidad)

| Token | Hex | Uso |
|---|---|---|
| `Violet` | `#7C5CFF` | Primario Dark/AMOLED |
| `VioletSoft` | `#A996FF` | Texto/acentos sobre oscuro |
| `VioletDeep` | `#5A3BE0` | Primario Light (contraste AA con blanco) |
| `VioletContainer` | `#2A1F5E` | Contenedores Dark |
| `VioletLightContainer` | `#E7E1FF` | Contenedores Light |
| `OnVioletLightContainer` | `#2A1F5E` | Texto sobre contenedor claro |

### 2.4 Cian (interacción y énfasis)

| Token | Hex | Uso |
|---|---|---|
| `Cyan` | `#38E1FF` | Secundario/énfasis sobre oscuro, progreso |
| `CyanDeep` | `#0093B8` | Secundario Light |
| `CyanContainer` | `#0E3A46` | Contenedores Dark |
| `CyanLightContainer` | `#C9F2FD` | Contenedores Light |
| `OnCyanLightContainer` | `#003441` | Texto sobre contenedor cian claro |

### 2.5 Magenta (acentos) y Turquesa (estados activos)

| Token | Hex | Uso |
|---|---|---|
| `Magenta` | `#FF4FD8` | Acentos Dark (p. ej. favorito) |
| `MagentaDeep` | `#C72BA6` | Terciario Light |
| `Turquoise` | `#2DD4A7` | Estados activos/detalles |
| `TurquoiseDeep` | `#0E9B7E` | Estados activos Light |

### 2.6 Neutros y error

| Token | Hex | Uso |
|---|---|---|
| `White` | `#FFFFFF` | Texto sobre primario, iconos |
| `OnDark` / `OnDarkMuted` | `#ECEEF6` / `#A6ACC4` | Texto principal/secundario Dark |
| `OutlineDark` | `#3A4160` | Bordes/divisores Dark |
| `OnLight` / `OnLightMuted` | `#14161F` / `#555A6E` | Texto principal/secundario Light |
| `OutlineLight` | `#C4C8D6` | Bordes/divisores Light |
| `SurfaceLight` / `SurfaceLightHigh` | `#F6F7FB` / `#ECEEF6` | Superficies Light |
| `BackgroundLight` | `#FAFBFF` | Fondo Light |
| `ErrorRed` | `#FF6B6B` | Errores (uso mínimo en FASE 3A) |

### 2.7 Gradientes

Permitidos **con moderación** y solo en zonas de identidad:
- Fondo de pantalla: vertical `DeepBlue@50% → SpaceBlack`.
- Hero: lineal `Violet@35% → Magenta@20% → Cyan@30%`.
- Miniaturas: lineal `Violet → Cyan` y `Magenta → Violet`.

No se aplican degradados a bordes, botones comunes ni texto.

---

## 3. Tres temas visuales

Implementados en `designsystem/Theme.kt` como `enum class AuroraThemeVariant`:

| Variante | Fondo | Superficies | Primario | Notas |
|---|---|---|---|---|
| `DARK` | `SpaceBlack` | `NebulaBlack` | `Violet` | Negro espacial + azul profundo; contraste cómodo |
| `AMOLED` | `PureBlack` | `PureBlack` | `Violet` | Negro auténtico; superficies elevadas casi negras (`OledGrey`); menos elementos luminosos |
| `LIGHT` | `BackgroundLight` | `SurfaceLight` | `VioletDeep` | Claridad con la misma identidad violeta/azul/cian; misma tipografía y formas |

- `AuroraTheme(variant = null)` → sigue el tema del sistema (`isSystemInDarkTheme()`).
- **Selector funcional desde FASE 3B**: `ui/components/ThemeSelector.kt`
  (menú desplegable con muestra de color, etiqueta y marca de selección),
  persistido con Preferences DataStore y aplicado en la raíz de la app
  (`MainActivity` → `AuroraTheme`), sin reiniciar. Inicial: **DARK**.
- Verificación: `@Preview` de las tres variantes en `DemoScreen.kt`
  (`DemoScreenDarkPreview`, `DemoScreenAmoledPreview`, `DemoScreenLightPreview`)
  y también en `LibraryScreen.kt` (3 previews más).

---

## 4. Tipografía (PROVISIONAL)

Token único: `designsystem/Type.kt` → `AuroraTypography`.

- **Familia**: la del sistema (Roboto) — *provisional*; la identidad tipográfica
  definitiva se adoptará cuando exista una fuente con **licencia verificada**
  (no se descargan fuentes de terceros sin licencia).
- **Jerarquía** (tamaño / interlínea / peso):

| Estilo | Uso | Valor |
|---|---|---|
| displaySmall | Logotipo de pantalla | 36/44 · SemiBold |
| titleLarge | Títulos de superficie (hero) | 22/28 · SemiBold |
| titleMedium | Títulos de tarjeta | 16/24 · Medium |
| bodyLarge/Medium | Texto de lectura | 16/24 · 14/20 |
| bodySmall | Metadatos (artista) | 12/16 |
| labelLarge | Etiquetas de sección | 14/20 · Medium |
| labelMedium | Duraciones, metadatos | 12/16 · Medium · +0.4 sp |
| labelSmall | Pie, distintivos | 11/16 · Medium · +0.5 sp |

Mínimo de texto: **11 sp** (nada por debajo).

---

## 5. Espaciado

Token único: `designsystem/Spacing.kt` → `AuroraSpacing` (escala de 4 dp):

| Token | dp | Uso típico |
|---|---|---|
| `xs` | 4 | Entre título y subtítulo |
| `sm` | 8 | Entre tarjetas, padding vertical fino |
| `md` | 16 | Padding interior de tarjeta |
| `lg` | 24 | Separación entre bloques |
| `xl` | 32 | Respiros grandes |
| `xxl` | 48 | Zonas de impacto |
| `screenHorizontal` | 20 | Margen horizontal de pantalla |

---

## 6. Formas

Token único: `designsystem/Shapes.kt` → `AuroraShapes`:

| Nivel | Radio | Uso |
|---|---|---|
| small | 8 dp | Miniaturas, chips pequeños |
| medium | 14 dp | Tarjetas de lista |
| large | 20 dp | Superficies destacadas (hero, panel) |
| extraLarge | 28 dp | Hojas/modales futuros |

---

## 7. Dimensiones

Token único: `designsystem/Dimensions.kt` → `AuroraDimensions`:
hero 196 dp · tarjeta de pista 76 dp · carátula 56/48 dp · iconos 18/24/32 dp ·
control primario 56 dp · objetivo táctil mínimo 48 dp · barra de progreso 4 dp ·
barras de onda 4 dp de ancho.

---

## 8. Componentes base (FASE 3A) y compartidos (FASE 3B)

Implementados y reutilizables hoy:

| Componente | Dónde | Notas |
|---|---|---|
| `AuroraTheme` + 3 esquemas | `designsystem/Theme.kt` | Punto de entrada único |
| Tokens de color/forma/espaciado/tipografía | `designsystem/*.kt` | Centralizados |
| **`TrackRow`** (fila de pista) | `ui/components/TrackRow.kt` *(FASE 3B)* | **Compartida** por Inicio y Biblioteca (antes era `TrackCard` privada de `DemoScreen`) |
| **`SectionLabel`** (etiqueta de sección) | `ui/components/SectionLabel.kt` *(FASE 3B)* | **Compartida** por Inicio y Biblioteca (antes privada de `DemoScreen`) |
| **`ThemeSelector`** (selector de tema) | `ui/components/ThemeSelector.kt` *(FASE 3B)* | Icono `Palette` + `DropdownMenu`: muestra de color, etiqueta y check en el tema activo |
| **`AuroraBottomBar`** (navegación inferior) | `navigation/AuroraBottomBar.kt` *(FASE 3B)* | Discreta: píldora violeta + icono; etiqueta visible solo en el destino activo; separador 1 dp |
| Panel "Reproduciendo ahora" | `DemoScreen.kt` (`NowPlayingCard`) | Con progreso y controles **inertes** |
| Distintivo (badge) | `DemoScreen.kt` (`DemoHeader`) | Chip violeta con borde (ahora junto al `ThemeSelector`) |
| Forma de onda estática | `DemoScreen.kt` (`StaticWaveform`) | Decorativa, sin datos reales |
| Tarjetas de categoría de Biblioteca | `ui/library/LibraryScreen.kt` *(FASE 3B)* | Sin `clickable` a propósito (sin función real detrás) |

*Previsto (NO implementado): biblioteca completa de componentes (botones,
chips, barras, tarjetas expandibles…), extractor a módulo `:core:designsystem`.*

---

## 9. Decisiones de diseño

1. **Un solo archivo por token**: color en `Color.kt`, no dispersos por pantallas.
2. **Gradientes solo donde aportan identidad** (fondo, hero, miniaturas).
3. **Sin AppCompat**: tema XML mínimo (`Theme.AuroraMusic` solo fija el fondo de
   ventana); Compose controla el color real. Evita dependencias innecesarias.
4. **Controles inertes** en la demo: `onClick` vacío a propósito — no se simula
   reproducción.
5. **Datos siempre etiquetados como ficticios** en la propia interfaz (pie).
6. **Edge-to-edge** con `enableEdgeToEdge()` + insets de sistema respetados.
7. **Icono monocromo-compatible** (capa `monochrome`) para temas adaptativos.

---

## 10. Elementos provisionales

| Elemento | Estado | Sustitución prevista |
|---|---|---|
| Icono de app (`ic_launcher_foreground.xml`) | **Provisional**: nota musical dibujada para el proyecto (sin recursos de terceros) | Logotipo definitivo cuando se apruebe |
| Logotipo tipográfico ("AURORA / MUSIC") | **Provisional**: tipografía del sistema | Fuente/wordmark definitivo |
| Fuente tipográfica | **Provisional**: Roboto del sistema | Fuente con licencia verificada |
| Datos de la pantalla demo | Ficticios por diseño | Biblioteca real (fase correspondiente) |
| **Datos de la pantalla Biblioteca** *(FASE 3B → FASE 3C)* | ~~Ficticios y etiquetados en pantalla~~ → **✅ FASE 3C: datos REALES de MediaStore**, distintivo `LOCAL`, pie «Biblioteca local · datos de tu dispositivo · sin reproducción» | Biblioteca real ya implementada; playlists siguen pendientes (KI-17) |
| **Búsqueda de Biblioteca** *(FASE 3B → FASE 3C)* | ~~Visual/local sobre demostración~~ → **✅ FASE 3C: búsqueda real** en memoria sobre las canciones recuperadas (sin red) | Filtros avanzados/ordenación configurable: fases posteriores |
| **Canciones/Álbumes/Artistas/Playlists** *(FASE 3B → FASE 3C)* | ~~Secciones de presentación~~ → **✅ FASE 3C: recuentos reales** en Canciones/Álbumes/Artistas; **Playlists sigue visual** («Próximamente», KI-17); sin `clickable` | Secciones funcionales con detalle en fases posteriores |
| **Vistas previas de Biblioteca** *(FASE 3C)* | Los `@Preview` siguen usando **datos de demostración**, separados de la implementación real por la nota «Vista previa con datos de demostración» (`library_preview_note`) | Compilado (5 previews) |
| **Glifo del tema en el menú** | Muestra de color (círculo con borde) tomada de `AuroraPalette` | Podría sustituirse por iconos dedicados |

---

## 11. Evolución prevista

1. ~~Selector de tema (Dark/AMOLED/Light) persistido con **DataStore**~~ →
   ✅ **implementado en FASE 3B** (ver §12).
2. Fuente tipográfica propia con licencia.
3. Biblioteca de componentes y extracción a módulo `:core:designsystem`.
4. Animaciones de identidad (transiciones de pantalla, respiración del hero).
5. Modo Now Playing completo con carátulas reales (Coil).

---

## 12. Aportes de identidad visual en FASE 3B (2026-12-06)

> Continúa la §1–§11 (FASE 3A). Todo lo de esta sección está implementado y
> compilado; **no probado en dispositivo** (sin emulador — BL-03).

| Elemento | Descripción | Verificación |
|---|---|---|
| **Selector de tema** | Icono `Palette` en la cabecera de Inicio y Biblioteca; menú con 3 opciones (muestra de color `DeepBlue`/`PureBlack`/`BackgroundLight`, etiqueta localizada «Oscuro / AMOLED / Claro», check en el activo). Sin tercera pantalla. | Compilado; `ThemeModeTest` (6) verifica el modelo |
| **Tema persistido** | Preferencia `theme_mode` en `aurora_settings` (Preferences DataStore). Inicial **DARK**; cambio **inmediato** en los dos destinos; error de lectura → DARK. | Compilado; `ThemePreferencesRepositoryTest` (4) con DataStore real |
| **AMOLED auténtico** | `background`/`surface` = `#000000` (`AuroraPalette.PureBlack`) — no es «oscuro renombrado». | Revisado en `Theme.kt` (esquema `AuroraAmoledColors`) |
| **Barra de navegación inferior** | `Surface` con separador de 1 dp + fila con `navigationBarsPadding()`; destino activo con píldora `secondaryContainer` + icono violeta + etiqueta; inactivo solo icono. | Compilado; no probado en ejecución |
| **Pantalla Biblioteca** | Mismo fondo degradado `DeepBlue@45% → SpaceBlack`, misma escala de espaciado y formas; cabecera «Biblioteca» + distintivo `DEMO`; campo de búsqueda con borde violeta; tarjetas de categoría con miniatura degradada; estado vacío con icono y texto; pie de datos ficticios. | 3 previews (DARK/AMOLED/LIGHT) en `LibraryScreen.kt` |
| **Componentes compartidos** | `TrackRow` y `SectionLabel` extraídos a `ui/components/` para que Inicio y Biblioteca usen el mismo componente (sin duplicación visual). | Compilado |

---

## 13. Aportes de identidad visual en FASE 3C (2026-12-06)

> Continúa la §12. Todo lo de esta sección está implementado y compilado;
> **no probado en dispositivo** (sin emulador — BL-03). La identidad visual
> no cambió: se reutilizaron los mismos tokens y componentes.

| Elemento | Descripción | Verificación |
|---|---|---|
| **`TrackRow` con carátula** | Parámetros opcionales `album` y `artworkUri`: la miniatura muestra primero el **gradiente `Violet → Cyan`** del Design System y encima la carátula local (Coil `AsyncImage`, recorte `Crop`); si no hay URI o la carga falla, se ve el sustituto. Nueva tercera línea (álbum) en `labelSmall`/`outline`, opcional para no romper Inicio. | Compilado; sin dependencias de red |
| **Estados de Biblioteca** | Seis estados con la **misma tarjeta** (`LibraryNoticeCard`: `AuroraShapes.large`, superficie del tema, borde `outlineVariant`, icono `VioletSoft`): permiso requerido (botón violeta «Permitir acceso a la música»), permiso denegado (botón «Intentar de nuevo» o «Abrir ajustes»), biblioteca vacía, error (botón outline «Reintentar»), carga (`CircularProgressIndicator` violeta de 3 dp) y éxito. | 5 previews nuevos en `LibraryScreen.kt` |
| **Distintivo `LOCAL`** | La cabecera de Biblioteca pasa de `DEMO` a `LOCAL` (mismo estilo `labelLarge` + `Cyan` + espaciado 10 sp). Los previews muestran la nota «Vista previa con datos de demostración». | Compilado |
| **Recuentos reales** | La cuadrícula de categorías conserva el diseño; Canciones/Álbumes/Artistas muestran recuentos reales y **Playlists** muestra «Próximamente» en `Cyan` (marcador visual de no implementado). | Compilado |
| **Pie** | «Biblioteca local · datos de tu dispositivo · sin reproducción» (sustituye al pie de datos ficticios de FASE 3B). | Compilado |

**Regla de identidad respetada**: ningún componente nuevo declara colores
hexadecimales propios; todos usan `AuroraPalette` y los tokens de
`AuroraSpacing`/`AuroraShapes`/`AuroraDimensions`. Las carátulas son las
únicas imágenes externas y provienen del propio dispositivo (`content://`).

---

## 14. Aportes de identidad visual en FASE 4 (2026-12-07)

> Continúa la §13. Todo lo de esta sección está implementado, compilado **y
> verificado en dispositivo físico** (Xiaomi, Android 12). **La identidad
> visual no cambió**: se reutilizaron los mismos tokens; no se introdujo
> `media3-ui` (cuya UI ajena habría alterado el aspecto de la app) y no se
> rediseñó ningún componente existente.

| Elemento | Descripción | Verificación |
|---|---|---|
| **`PlayerScreen`** | Reproductor propio con el mismo lenguaje visual: cabecera con la flecha de volver (`AuroraShapes`/`outline`), **artwork** de 196 dp con esquinas redondeadas del Design System, título en `headlineSmall`, artista/álbum en `bodyMedium`/`outline`, distintivo de estado «Reproduciendo/Pausado/…» y **cola** en `LazyColumn` reutilizando `TrackRow`. | Capturas en dispositivo (artwork, estado, cola) |
| **`Slider` de progreso** | Barra de seek con colores del tema (`Violet/Cyan` del Design System), posiciones `mm:ss` en `labelSmall`; sin colores propios. | Probado en dispositivo (`0:36 de 0:36`, scrubbing a ~98 %) |
| **Fila de controles** | Shuffle / anterior / **play-pausa** / siguiente / repeat con iconos de Material (`icons.extended`) y **`contentDescription` según estado** («Repetir desactivado», «Repetir una pista», «Repetir toda la cola», «Aleatorio», «Aleatorio activado»…). | Verificado con `uiautomator dump` (descriptores reales) |
| **`NowPlayingBar` (mini-barra)** | Barra inferior con carátula, título/artistas, y controles play-pausa/siguiente; se oculta dentro del Reproductor para no duplicar controles. Se muestra en Inicio y Biblioteca. | Capturas en dispositivo (Inicio y Biblioteca con reproducción activa) |
| **Destino `PLAYER`** | Pantalla completa **fuera** de la barra inferior (la barra desaparece dentro del reproductor para dar sitio a la cola). | Navegación probada (Inicio ↔ Biblioteca ↔ Reproductor) |
| **Notificación multimedia** | Hereda la apariencia de Material de Media3 (carátula + acciones), coherente con el tema oscuro de la app; **no se customizó** para no salirse del sistema ni alterar la identidad. | Captura de bandeja: «Aurora Music», carátula, anterior/pausa/siguiente, progreso `00:13 / 03:33` |
| **Pantalla de bloqueo** | Muestra la misma notificación con los mismos controles. | Captura del candado + árbol de accesibilidad |

**Regla de identidad respetada (FASE 4)**: ningún archivo de `ui/player/`
declara colores hexadecimales propios; todo usa `AuroraPalette`,
`AuroraSpacing`, `AuroraShapes` y `AuroraDimensions`. No se modificó ningún
componente de FASE 3A/3B/3C (solo se añadieron parámetros opcionales con
valor por defecto). La paleta, la tipografía y la simbología existentes
permanecen intactas.
