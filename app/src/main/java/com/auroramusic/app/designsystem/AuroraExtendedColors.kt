package com.auroramusic.app.designsystem

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colores extendidos de AURORA MUSIC (FASE 5B-1) — tokens propios fuera de
 * los roles estándar de Material 3.
 *
 * Material 3 no contempla los semánticos de la identidad AURORA: estados
 * success/warning, colores del reproductor y estados de selección. Este bloque
 * los centraliza igual que [AuroraPalette] hace con los valores crudos, y cada
 * tema del [ThemeCatalog] aporta su propia instancia inmutable.
 *
 * Acceso desde Compose: `LocalAuroraExtendedColors.current`.
 *
 * **Valores iniciales:** reproducen la apariencia actual de los tres temas
 * originales usando EXCLUSIVAMENTE tokens ya existentes de [AuroraPalette]
 * (sin valores hexadecimales nuevos):
 * - `success`/`warning`: los tokens de estado/acento ya presentes en la
 *   paleta (Turquoise/Magenta; variantes Deep sobre claro).
 * - `playerBackground`/`playerControls`/`playerProgress`: equivalen a los
 *   roles `background`/`onBackground`/`primary` que el Reproductor utiliza hoy.
 * - `selectedItem`: tinte exacto del elemento seleccionado (barra inferior) en
 *   cada tema; `selectedItemContainer` (FASE 5B-3.2): fondo/píldora del
 *   elemento seleccionado; `unselectedItem`: color del elemento sin selección.
 *   Corrección FASE 5B-2.1: `selectedItem` de los temas originales reproduce
 *   literalmente el color que la barra inferior pintaba antes de semantizar el
 *   token (`VioletSoft`), sin cambio visual alguno. Para los temas Beta,
 *   `selectedItem` es un **color de primer plano** con contraste garantizado
 *   frente a `selectedItemContainer` (regla documentada en `ThemeCatalog`).
 * - `scrim`: negro puro (el alfa se aplica en el punto de uso), como en los
 *   paquetes externos de temas.
 *
 * **Grupo decorativo (`decor*`) — añadido en FASE 5B-2:** identidad visual
 * decorativa (degradados de carátulas, acentos de marca, veladuras de
 * cabeceras) que hoy se dibuja con valores idénticos en los tres temas y que
 * NO puede representarse con roles M3 sin cambiar la apariencia de LIGHT
 * (p. ej. `primary` es `VioletDeep` en LIGHT, pero los elementos decorativos
 * pintan `Violet`). Sus valores reproducen exactamente los literales actuales
 * de [AuroraPalette] en los tres temas; los temas futuros aportarán aquí su
 * propia identidad decorativa.
 */
data class AuroraExtendedColors(
    /** Estado positivo/confirmación. */
    val success: Color,
    /** Estado de aviso. */
    val warning: Color,
    /** Fondo de la zona del reproductor. */
    val playerBackground: Color,
    /** Tinte de los controles del reproductor. */
    val playerControls: Color,
    /** Color de la barra de progreso activa. */
    val playerProgress: Color,
    /** Tinte de elementos seleccionados/activos (icono/contenido). */
    val selectedItem: Color,
    /** Fondo/píldora del elemento seleccionado (FASE 5B-3.2). */
    val selectedItemContainer: Color,
    /** Tinte de elementos no seleccionados/inactivos. */
    val unselectedItem: Color,
    /** Veladura (scrim); el alfa se define en el punto de uso. */
    val scrim: Color,
    /** Identidad decorativa: acento violeta (degradados, botones de marca). */
    val decorViolet: Color,
    /** Identidad decorativa: violeta suave (acentos de texto/iconos). */
    val decorVioletSoft: Color,
    /** Identidad decorativa: acento cian (destellos, progreso decorativo). */
    val decorCyan: Color,
    /** Identidad decorativa: acento magenta (degradados mixtos). */
    val decorMagenta: Color,
    /** Identidad decorativa: azul profundo (veladuras y superficies de héroe). */
    val decorDeepBlue: Color,
    /** Identidad decorativa: negro espacial (ancla de veladuras oscuras). */
    val decorSpaceBlack: Color,
    /** Identidad decorativa: texto claro sobre fondos decorativos oscuros. */
    val decorOnDark: Color,
)

/**
 * [androidx.compose.runtime.CompositionLocal] con los colores extendidos del
 * tema vigente. El valor por defecto replica el tema DARK (mismo criterio que
 * `ThemeMode.DEFAULT`), de modo que un componente leído fuera de
 * [AuroraTheme] nunca falla.
 */
val LocalAuroraExtendedColors = compositionLocalOf { ThemeCatalog.DARK.extended }
