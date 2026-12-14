package com.auroramusic.app.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.auroramusic.app.R
import com.auroramusic.app.domain.theme.ThemeMode

/**
 * Geometría declarada por tema (FASE 7B — tokens del Premium Visual Pack V4).
 *
 * Solo **prepara** los valores: ningún componente consume todavía este dato y
 * su aplicación visual general queda para una fase posterior. Los ocho temas
 * existentes conservan la geometría actual de la app ([AuroraShapes], 14 dp
 * para tarjetas y portadas) mediante los valores por defecto.
 *
 * @param radiusDp radio principal de tarjetas del tema (dp).
 * @param artworkRadiusDp radio de la portada/artwork del tema (dp).
 */
data class AuroraGeometry(
    val radiusDp: Int = 14,
    val artworkRadiusDp: Int = 14,
)

/**
 * Descriptor inmutable de un tema visual de AURORA MUSIC (FASE 5B-1 → 5B-3.2).
 *
 * Cada tema se define como UNA entrada de datos de [ThemeCatalog]; añadir un
 * tema futuro no exige tocar pantallas ni repartir bloques `when`.
 *
 * @param mode tema de dominio del que deriva; su `storageValue` es el ID
 *   estable que persiste DataStore (no se duplica aquí).
 * @param labelRes nombre visible del tema (recurso de cadena).
 * @param group agrupación para el selector (ORIGINAL / BETA / PREMIUM).
 * @param swatch color representativo para el selector de temas.
 * @param isLight `true` = tema claro → las barras del sistema deben usar
 *   iconos oscuros (apariencia ligada al tema, no al modo del sistema).
 * @param colorScheme esquema Material 3 completo del tema.
 * @param extended colores extendidos propios de AURORA.
 * @param effects efectos visuales del tema; `null` = sin efectos.
 * @param backgroundRes fondo decorativo principal (drawable); `null` = sin
 *   fondo propio (los tres temas originales no declaran fondos).
 * @param playerBackgroundRes fondo decorativo del reproductor (drawable);
 *   `null` = sin fondo propio (FASE 5B-3.3).
 * @param auroraRes ilustración de aurora de identidad del tema (FASE 7C);
 *   registro `storageValue → recurso` para la futura sección Identidad Visual.
 *   Ningún composable lo consume todavía: no produce cambios visuales.
 * @param geometry radios declarados del tema (FASE 7B); solo preparados, sin
 *   consumo visual todavía.
 */
data class AuroraThemeDescriptor(
    val mode: ThemeMode,
    val labelRes: Int,
    val group: AuroraThemeGroup,
    val swatch: Color,
    val isLight: Boolean,
    val colorScheme: ColorScheme,
    val extended: AuroraExtendedColors,
    val effects: AuroraEffects? = null,
    val backgroundRes: Int? = null,
    val playerBackgroundRes: Int? = null,
    val auroraRes: Int? = null,
    val geometry: AuroraGeometry = AuroraGeometry(),
) {
    /** Identificador estable (= valor de persistencia de [ThemeMode]). */
    val id: String get() = mode.storageValue
}

/** Agrupación de temas para el selector (FASE 5B-3.2 → FASE 7B). */
enum class AuroraThemeGroup { ORIGINAL, BETA, PREMIUM }

/**
 * Catálogo central de temas de AURORA MUSIC.
 *
 * Contiene los **tres temas originales** (DARK, AMOLED, LIGHT; definidos en la
 * FASE 3A y trasladados literalmente en 5B-1), los **cinco temas Beta**
 * (FASE 5B-3.2) con sus paletas reales de `colors.json` y sus efectos de
 * `gradients/effects.json`, y los **cuatro temas Premium** (FASE 7B, Premium
 * Visual Pack V4) con sus paletas reales de `tokens.json`.
 *
 * **Protección de los originales:** los argumentos de sus constructores de
 * esquema son idénticos a los de la FASE 3A (incluidos los roles que quedan a
 * valores por defecto de Material 3). No se someten a la derivación de roles.
 *
 * ## Reglas de derivación determinista (solo temas Beta)
 *
 * Los paquetes externos aportan 31 tokens y **no** definen ciertos roles M3.
 * Los roles faltantes se derivan por reglas fijas basadas en el par
 * `background`/`onBackground` del propio tema (contraste por construcción):
 * - `onSecondaryContainer` = `onBackground`.
 * - `tertiaryContainer` = mezcla `surfaceVariant` 75 % + `tertiary` 25 %.
 * - `onTertiary` = `onBackground` (misma familia de reglas; el paquete no
 *   define `OnTertiary`).
 * - `onTertiaryContainer` = `onBackground`.
 * - `errorContainer` = mezcla `surfaceVariant` 75 % + `error` 25 %.
 * - `onErrorContainer` = `onBackground`.
 * - `inverseSurface` = `onBackground`; `inverseOnSurface` = `background`;
 *   `inversePrimary` = `primary`.
 * La mezcla es lineal en sRGB y determinista (ver [blend]).
 *
 * ## Regla de `selectedItem` para temas Beta (FASE 5B-3.2)
 *
 * `SelectedItem` del paquete es un **contenedor** (coincide con
 * `SurfaceVariant` en los cinco temas), no un color de icono. Para
 * `selectedItem` (tinte del icono seleccionado) se usa **`OnBackground`**:
 * color de primer plano del propio tema, con contraste AA garantizado frente a
 * `selectedItemContainer` (= `SelectedItem` del paquete). **No** se copia el
 * color de fondo como color del icono. Los temas originales conservan su
 * significado histórico (`selectedItem = VioletSoft`).
 */
object ThemeCatalog {

    // ── Descriptores de los tres temas originales ────────────────────────────

    /** Negro espacial + azul profundo, acentos violeta/cian/turquesa. */
    val DARK = AuroraThemeDescriptor(
        mode = ThemeMode.DARK,
        labelRes = R.string.theme_dark,
        group = AuroraThemeGroup.ORIGINAL,
        swatch = AuroraPalette.DeepBlue,
        isLight = false,
        colorScheme = auroraDarkColors(),
        auroraRes = R.drawable.aurora_identity_dark,
        extended = AuroraExtendedColors(
            success = AuroraPalette.Turquoise,
            warning = AuroraPalette.Magenta,
            playerBackground = AuroraPalette.SpaceBlack,
            playerControls = AuroraPalette.OnDark,
            playerProgress = AuroraPalette.Violet,
            selectedItem = AuroraPalette.VioletSoft,
            selectedItemContainer = AuroraPalette.CyanContainer,
            unselectedItem = AuroraPalette.OnDarkMuted,
            scrim = AuroraPalette.PureBlack,
            decorViolet = AuroraPalette.Violet,
            decorVioletSoft = AuroraPalette.VioletSoft,
            decorCyan = AuroraPalette.Cyan,
            decorMagenta = AuroraPalette.Magenta,
            decorDeepBlue = AuroraPalette.DeepBlue,
            decorSpaceBlack = AuroraPalette.SpaceBlack,
            decorOnDark = AuroraPalette.OnDark,
        ),
    )

    /** Negro auténtico (#000) en superficies principales. */
    val AMOLED = AuroraThemeDescriptor(
        mode = ThemeMode.AMOLED,
        labelRes = R.string.theme_amoled,
        group = AuroraThemeGroup.ORIGINAL,
        swatch = AuroraPalette.PureBlack,
        isLight = false,
        colorScheme = auroraAmoledColors(),
        auroraRes = R.drawable.aurora_identity_amoled,
        extended = AuroraExtendedColors(
            success = AuroraPalette.Turquoise,
            warning = AuroraPalette.Magenta,
            playerBackground = AuroraPalette.PureBlack,
            playerControls = AuroraPalette.OnDark,
            playerProgress = AuroraPalette.Violet,
            selectedItem = AuroraPalette.VioletSoft,
            selectedItemContainer = AuroraPalette.CyanContainer,
            unselectedItem = AuroraPalette.OnDarkMuted,
            scrim = AuroraPalette.PureBlack,
            decorViolet = AuroraPalette.Violet,
            decorVioletSoft = AuroraPalette.VioletSoft,
            decorCyan = AuroraPalette.Cyan,
            decorMagenta = AuroraPalette.Magenta,
            decorDeepBlue = AuroraPalette.DeepBlue,
            decorSpaceBlack = AuroraPalette.SpaceBlack,
            decorOnDark = AuroraPalette.OnDark,
        ),
    )

    /** Superficies claras conservando la identidad violeta/azul/cian. */
    val LIGHT = AuroraThemeDescriptor(
        mode = ThemeMode.LIGHT,
        labelRes = R.string.theme_light,
        group = AuroraThemeGroup.ORIGINAL,
        swatch = AuroraPalette.BackgroundLight,
        isLight = true,
        colorScheme = auroraLightColors(),
        auroraRes = R.drawable.aurora_identity_light,
        extended = AuroraExtendedColors(
            success = AuroraPalette.TurquoiseDeep,
            warning = AuroraPalette.MagentaDeep,
            playerBackground = AuroraPalette.BackgroundLight,
            playerControls = AuroraPalette.OnLight,
            playerProgress = AuroraPalette.VioletDeep,
            selectedItem = AuroraPalette.VioletSoft,
            selectedItemContainer = AuroraPalette.CyanLightContainer,
            unselectedItem = AuroraPalette.OnLightMuted,
            scrim = AuroraPalette.PureBlack,
            decorViolet = AuroraPalette.Violet,
            decorVioletSoft = AuroraPalette.VioletSoft,
            decorCyan = AuroraPalette.Cyan,
            decorMagenta = AuroraPalette.Magenta,
            decorDeepBlue = AuroraPalette.DeepBlue,
            decorSpaceBlack = AuroraPalette.SpaceBlack,
            decorOnDark = AuroraPalette.OnDark,
        ),
    )

    // ── Descriptores Beta (FASE 5B-3.2) — paletas reales de colors.json ──────

    /** Midnight Core — «Instrumentación orbital» (oscuro). */
    val MIDNIGHT_CORE = betaDescriptor(
        mode = ThemeMode.MIDNIGHT_CORE,
        labelRes = R.string.theme_midnight_core,
        isLight = false,
        p = BetaPalette(
            primary = c(0xFF91D8FF), onPrimary = c(0xFF091523),
            primaryContainer = c(0xFF233653), onPrimaryContainer = c(0xFFF1F6FF),
            secondary = c(0xFFB5A8F4), onSecondary = c(0xFF091523),
            secondaryContainer = c(0xFF17263D), tertiary = c(0xFFA3C0FA),
            background = c(0xFF101B31), onBackground = c(0xFFF1F6FF),
            surface = c(0xFF17263D), onSurface = c(0xFFF1F6FF),
            surfaceVariant = c(0xFF233653), onSurfaceVariant = c(0xFFBBCADD),
            surfaceContainerLowest = c(0xFF101B31), surfaceContainerLow = c(0xFF142037),
            surfaceContainer = c(0xFF17263D), surfaceContainerHigh = c(0xFF1D2E48),
            surfaceContainerHighest = c(0xFF233653),
            outline = c(0xFFBBCADD), outlineVariant = c(0xFF59687D),
            error = c(0xFFFFB4BE), onError = c(0xFF520C21), scrim = c(0xFF000000),
            success = c(0xFF9BE8BF), warning = c(0xFFFFDB91),
            playerBackground = c(0xFF101B31), playerControls = c(0xFFF1F6FF),
            playerProgress = c(0xFF91D8FF),
            selectedItem = c(0xFF233653), unselectedItem = c(0xFFBBCADD),
        ),
        effects = AuroraEffects(
            mainGradientStops = listOf(c(0xFF101B31), c(0xFF17263D), c(0xFF233653)),
            mainGradientAngleDegrees = 135,
            secondaryGradientStops = listOf(c(0xFF101B31), c(0xFF91D8FF)),
            secondaryGradientOpacity = 0.18f,
            glowOpacity = 0.12f, shadowOpacity = 0.16f, blurDp = 0f,
            scrimOpacity = 0.48f, borderDp = 1f, focusDp = 2f,
        ),
        backgroundRes = R.drawable.bg_midnight_core_main,
        playerBackgroundRes = R.drawable.bg_midnight_core_player,
        auroraRes = R.drawable.aurora_identity_midnight_core,
    )

    /** Black Infinity — negro auténtico con acento menta (oscuro). */
    val BLACK_INFINITY = betaDescriptor(
        mode = ThemeMode.BLACK_INFINITY,
        labelRes = R.string.theme_black_infinity,
        isLight = false,
        p = BetaPalette(
            primary = c(0xFFA9FFD9), onPrimary = c(0xFF001B10),
            primaryContainer = c(0xFF1D1D24), onPrimaryContainer = c(0xFFFFFFFF),
            secondary = c(0xFFB7A3FF), onSecondary = c(0xFF001B10),
            secondaryContainer = c(0xFF0B0B0D), tertiary = c(0xFFB0D1EC),
            background = c(0xFF000000), onBackground = c(0xFFFFFFFF),
            surface = c(0xFF0B0B0D), onSurface = c(0xFFFFFFFF),
            surfaceVariant = c(0xFF1D1D24), onSurfaceVariant = c(0xFFB8B8C1),
            surfaceContainerLowest = c(0xFF000000), surfaceContainerLow = c(0xFF060606),
            surfaceContainer = c(0xFF0B0B0D), surfaceContainerHigh = c(0xFF141418),
            surfaceContainerHighest = c(0xFF1D1D24),
            outline = c(0xFFB8B8C1), outlineVariant = c(0xFF505055),
            error = c(0xFFFFB4BE), onError = c(0xFF520C21), scrim = c(0xFF000000),
            success = c(0xFF9BE8BF), warning = c(0xFFFFDB91),
            playerBackground = c(0xFF000000), playerControls = c(0xFFFFFFFF),
            playerProgress = c(0xFFA9FFD9),
            selectedItem = c(0xFF1D1D24), unselectedItem = c(0xFFB8B8C1),
        ),
        effects = AuroraEffects(
            mainGradientStops = listOf(c(0xFF000000), c(0xFF0B0B0D), c(0xFF1D1D24)),
            mainGradientAngleDegrees = 135,
            secondaryGradientStops = listOf(c(0xFF000000), c(0xFFA9FFD9)),
            secondaryGradientOpacity = 0.18f,
            glowOpacity = 0.12f, shadowOpacity = 0.16f, blurDp = 0f,
            scrimOpacity = 0.48f, borderDp = 1f, focusDp = 2f,
        ),
        backgroundRes = R.drawable.bg_black_infinity_main,
        playerBackgroundRes = R.drawable.bg_black_infinity_player,
        auroraRes = R.drawable.aurora_identity_black_infinity,
    )

    /** Arctic Silver — «Editorial polar» (claro). */
    val ARCTIC_SILVER = betaDescriptor(
        mode = ThemeMode.ARCTIC_SILVER,
        labelRes = R.string.theme_arctic_silver,
        isLight = true,
        p = BetaPalette(
            primary = c(0xFF174C83), onPrimary = c(0xFFFFFFFF),
            primaryContainer = c(0xFFD8E4EF), onPrimaryContainer = c(0xFF14283D),
            secondary = c(0xFF654D92), onSecondary = c(0xFFFFFFFF),
            secondaryContainer = c(0xFFFFFFFF), tertiary = c(0xFF3E4C8A),
            background = c(0xFFE9EFF5), onBackground = c(0xFF14283D),
            surface = c(0xFFFFFFFF), onSurface = c(0xFF14283D),
            surfaceVariant = c(0xFFD8E4EF), onSurfaceVariant = c(0xFF45586E),
            surfaceContainerLowest = c(0xFFE9EFF5), surfaceContainerLow = c(0xFFF4F7FA),
            surfaceContainer = c(0xFFFFFFFF), surfaceContainerHigh = c(0xFFECF2F7),
            surfaceContainerHighest = c(0xFFD8E4EF),
            outline = c(0xFF45586E), outlineVariant = c(0xFFB5BCC5),
            error = c(0xFFA52B49), onError = c(0xFFFFFFFF), scrim = c(0xFF000000),
            success = c(0xFF17634D), warning = c(0xFF795000),
            playerBackground = c(0xFFE9EFF5), playerControls = c(0xFF14283D),
            playerProgress = c(0xFF174C83),
            selectedItem = c(0xFFD8E4EF), unselectedItem = c(0xFF45586E),
        ),
        effects = AuroraEffects(
            mainGradientStops = listOf(c(0xFFE9EFF5), c(0xFFFFFFFF), c(0xFFD8E4EF)),
            mainGradientAngleDegrees = 135,
            secondaryGradientStops = listOf(c(0xFFE9EFF5), c(0xFF174C83)),
            secondaryGradientOpacity = 0.18f,
            glowOpacity = 0.04f, shadowOpacity = 0.16f, blurDp = 0f,
            scrimOpacity = 0.48f, borderDp = 1f, focusDp = 2f,
        ),
        backgroundRes = R.drawable.bg_arctic_silver_main,
        playerBackgroundRes = R.drawable.bg_arctic_silver_player,
        auroraRes = R.drawable.aurora_identity_arctic_silver,
    )

    /** Cosmic Pulse — «Vórtice neón» violeta (oscuro). */
    val COSMIC_PULSE = betaDescriptor(
        mode = ThemeMode.COSMIC_PULSE,
        labelRes = R.string.theme_cosmic_pulse,
        isLight = false,
        p = BetaPalette(
            primary = c(0xFFF5A7EF), onPrimary = c(0xFF34103D),
            primaryContainer = c(0xFF43245F), onPrimaryContainer = c(0xFFFFF0FF),
            secondary = c(0xFFA9B6FF), onSecondary = c(0xFF34103D),
            secondaryContainer = c(0xFF2D1942), tertiary = c(0xFFCFAEF7),
            background = c(0xFF1D102D), onBackground = c(0xFFFFF0FF),
            surface = c(0xFF2D1942), onSurface = c(0xFFFFF0FF),
            surfaceVariant = c(0xFF43245F), onSurfaceVariant = c(0xFFD9BFEA),
            surfaceContainerLowest = c(0xFF1D102D), surfaceContainerLow = c(0xFF251438),
            surfaceContainer = c(0xFF2D1942), surfaceContainerHigh = c(0xFF381E50),
            surfaceContainerHighest = c(0xFF43245F),
            outline = c(0xFFD9BFEA), outlineVariant = c(0xFF725B85),
            error = c(0xFFFFB4BE), onError = c(0xFF520C21), scrim = c(0xFF000000),
            success = c(0xFF9BE8BF), warning = c(0xFFFFDB91),
            playerBackground = c(0xFF1D102D), playerControls = c(0xFFFFF0FF),
            playerProgress = c(0xFFF5A7EF),
            selectedItem = c(0xFF43245F), unselectedItem = c(0xFFD9BFEA),
        ),
        effects = AuroraEffects(
            mainGradientStops = listOf(c(0xFF1D102D), c(0xFF2D1942), c(0xFF43245F)),
            mainGradientAngleDegrees = 135,
            secondaryGradientStops = listOf(c(0xFF1D102D), c(0xFFF5A7EF)),
            secondaryGradientOpacity = 0.18f,
            glowOpacity = 0.12f, shadowOpacity = 0.16f, blurDp = 0f,
            scrimOpacity = 0.48f, borderDp = 1f, focusDp = 2f,
        ),
        backgroundRes = R.drawable.bg_cosmic_pulse_main,
        playerBackgroundRes = R.drawable.bg_cosmic_pulse_player,
        auroraRes = R.drawable.aurora_identity_cosmic_pulse,
    )

    /** Northern Lights — «Luz boreal» turquesa (oscuro). */
    val NORTHERN_LIGHTS = betaDescriptor(
        mode = ThemeMode.NORTHERN_LIGHTS,
        labelRes = R.string.theme_northern_lights,
        isLight = false,
        p = BetaPalette(
            primary = c(0xFF82F2CE), onPrimary = c(0xFF00291E),
            primaryContainer = c(0xFF1A454B), onPrimaryContainer = c(0xFFE7FFF7),
            secondary = c(0xFF80C9FA), onSecondary = c(0xFF00291E),
            secondaryContainer = c(0xFF102F36), tertiary = c(0xFF81DEE4),
            background = c(0xFF071F25), onBackground = c(0xFFE7FFF7),
            surface = c(0xFF102F36), onSurface = c(0xFFE7FFF7),
            surfaceVariant = c(0xFF1A454B), onSurfaceVariant = c(0xFFB5D8D5),
            surfaceContainerLowest = c(0xFF071F25), surfaceContainerLow = c(0xFF0C272E),
            surfaceContainer = c(0xFF102F36), surfaceContainerHigh = c(0xFF153A40),
            surfaceContainerHighest = c(0xFF1A454B),
            outline = c(0xFFB5D8D5), outlineVariant = c(0xFF527376),
            error = c(0xFFFFB4BE), onError = c(0xFF520C21), scrim = c(0xFF000000),
            success = c(0xFF9BE8BF), warning = c(0xFFFFDB91),
            playerBackground = c(0xFF071F25), playerControls = c(0xFFE7FFF7),
            playerProgress = c(0xFF82F2CE),
            selectedItem = c(0xFF1A454B), unselectedItem = c(0xFFB5D8D5),
        ),
        effects = AuroraEffects(
            mainGradientStops = listOf(c(0xFF071F25), c(0xFF102F36), c(0xFF1A454B)),
            mainGradientAngleDegrees = 135,
            secondaryGradientStops = listOf(c(0xFF071F25), c(0xFF82F2CE)),
            secondaryGradientOpacity = 0.18f,
            glowOpacity = 0.12f, shadowOpacity = 0.16f, blurDp = 0f,
            scrimOpacity = 0.48f, borderDp = 1f, focusDp = 2f,
        ),
        backgroundRes = R.drawable.bg_northern_lights_main,
        playerBackgroundRes = R.drawable.bg_northern_lights_player,
        auroraRes = R.drawable.aurora_identity_northern_lights,
    )

    // ── Descriptores Premium (FASE 7B) — Premium Visual Pack V4 ──────────────
    // Paletas literales de `tokens.json` (AARRGGBB solo en scrim). Los roles M3
    // ausentes se derivan con las mismas reglas que los paquetes Beta (ver
    // [premiumDescriptor]). SIN fondos gráficos todavía: los recursos del
    // paquete V4 no se importan en esta fase, así que `backgroundRes` y
    // `playerBackgroundRes` quedan en `null` (no se referencian recursos sin
    // importar).

    /** Aurora Luxe — «Cristal iridiscente» (oscuro, radio 28 / portada 24 dp). */
    val AURORA_LUXE = premiumDescriptor(
        mode = ThemeMode.AURORA_LUXE,
        labelRes = R.string.theme_aurora_luxe,
        p = PremiumPalette(
            background = c(0xFF090B24), backgroundSecondary = c(0xFF221B43),
            surface = c(0xFF221B43), surfaceVariant = c(0xFF221B43),
            surfaceElevated = c(0xFF221B43),
            primary = c(0xFFE8A0FF), secondary = c(0xFF45E8FF), tertiary = c(0xFFA88CFF),
            onBackground = c(0xFFFFFFFF), onSurface = c(0xFFFFFFFF), onPrimary = c(0xFF090B24),
            outline = c(0xFF45E8FF), divider = c(0xFF63758A),
            selected = c(0xFFE8A0FF), selectedContainer = c(0xFF221B43),
            unselected = c(0xFFC9D3E4),
            success = c(0xFF8EF0B1), warning = c(0xFFFFD28C), error = c(0xFFFFB4B4),
            scrim = c(0xCC000000),
            playerBackground = c(0xFF090B24), playerControls = c(0xFFFFFFFF),
            playerProgress = c(0xFFE8A0FF),
            gradientStart = c(0xFF090B24), gradientCenter = c(0xFF221B43),
            gradientEnd = c(0xFFE8A0FF),
            decorativeOpacity = 0.18f,
        ),
        geometry = AuroraGeometry(radiusDp = 28, artworkRadiusDp = 24),
        backgroundRes = R.drawable.bg_aurora_luxe_main,
        playerBackgroundRes = R.drawable.bg_aurora_luxe_player,
        // FASE 7D-5 (PROVISIONAL): fondo fotográfico V3 para evaluación visual;
        // la ilustración de aurora original queda en aurora_identity_aurora_luxe.
        auroraRes = R.drawable.aurora_identity_aurora_luxe_photo,
    )

    /** Polar Pulse — «Precisión glacial» (oscuro, radio 12 / portada 8 dp). */
    val POLAR_PULSE = premiumDescriptor(
        mode = ThemeMode.POLAR_PULSE,
        labelRes = R.string.theme_polar_pulse,
        p = PremiumPalette(
            background = c(0xFF041521), backgroundSecondary = c(0xFF12344A),
            surface = c(0xFF12344A), surfaceVariant = c(0xFF12344A),
            surfaceElevated = c(0xFF12344A),
            primary = c(0xFF53ECFF), secondary = c(0xFFC4E9FF), tertiary = c(0xFFA5B5FF),
            onBackground = c(0xFFFFFFFF), onSurface = c(0xFFFFFFFF), onPrimary = c(0xFF041521),
            outline = c(0xFFC4E9FF), divider = c(0xFF63758A),
            selected = c(0xFF53ECFF), selectedContainer = c(0xFF12344A),
            unselected = c(0xFFC9D3E4),
            success = c(0xFF8EF0B1), warning = c(0xFFFFD28C), error = c(0xFFFFB4B4),
            scrim = c(0xCC000000),
            playerBackground = c(0xFF041521), playerControls = c(0xFFFFFFFF),
            playerProgress = c(0xFF53ECFF),
            gradientStart = c(0xFF041521), gradientCenter = c(0xFF12344A),
            gradientEnd = c(0xFF53ECFF),
            decorativeOpacity = 0.18f,
        ),
        geometry = AuroraGeometry(radiusDp = 12, artworkRadiusDp = 8),
        backgroundRes = R.drawable.bg_polar_pulse_main,
        playerBackgroundRes = R.drawable.bg_polar_pulse_player,
        // FASE 7D-5 (PROVISIONAL): fondo fotográfico V3 para evaluación visual;
        // la ilustración de aurora original queda en aurora_identity_polar_pulse.
        auroraRes = R.drawable.aurora_identity_polar_pulse_photo,
    )

    /** Boreal Harmony — «Luz orgánica» (oscuro, radio 36 / portada 32 dp). */
    val BOREAL_HARMONY = premiumDescriptor(
        mode = ThemeMode.BOREAL_HARMONY,
        labelRes = R.string.theme_boreal_harmony,
        p = PremiumPalette(
            background = c(0xFF031D1A), backgroundSecondary = c(0xFF123B34),
            surface = c(0xFF123B34), surfaceVariant = c(0xFF123B34),
            surfaceElevated = c(0xFF123B34),
            primary = c(0xFF59F6AC), secondary = c(0xFF66DBEB), tertiary = c(0xFFE2A6FF),
            onBackground = c(0xFFFFFFFF), onSurface = c(0xFFFFFFFF), onPrimary = c(0xFF031D1A),
            outline = c(0xFF66DBEB), divider = c(0xFF63758A),
            selected = c(0xFF59F6AC), selectedContainer = c(0xFF123B34),
            unselected = c(0xFFC9D3E4),
            success = c(0xFF8EF0B1), warning = c(0xFFFFD28C), error = c(0xFFFFB4B4),
            scrim = c(0xCC000000),
            playerBackground = c(0xFF031D1A), playerControls = c(0xFFFFFFFF),
            playerProgress = c(0xFF59F6AC),
            gradientStart = c(0xFF031D1A), gradientCenter = c(0xFF123B34),
            gradientEnd = c(0xFF59F6AC),
            decorativeOpacity = 0.18f,
        ),
        geometry = AuroraGeometry(radiusDp = 36, artworkRadiusDp = 32),
        backgroundRes = R.drawable.bg_boreal_harmony_main,
        playerBackgroundRes = R.drawable.bg_boreal_harmony_player,
        // FASE 7D-5 (PROVISIONAL): fondo fotográfico V3 para evaluación visual;
        // la ilustración de aurora original queda en aurora_identity_boreal_harmony.
        auroraRes = R.drawable.aurora_identity_boreal_harmony_photo,
    )

    /** Solar Veil — «Elegancia dorada» (oscuro, radio 20 / portada 12 dp). */
    val SOLAR_VEIL = premiumDescriptor(
        mode = ThemeMode.SOLAR_VEIL,
        labelRes = R.string.theme_solar_veil,
        p = PremiumPalette(
            background = c(0xFF180D21), backgroundSecondary = c(0xFF422139),
            surface = c(0xFF422139), surfaceVariant = c(0xFF422139),
            surfaceElevated = c(0xFF422139),
            primary = c(0xFFFFD28C), secondary = c(0xFFFF899B), tertiary = c(0xFFE8A4D8),
            onBackground = c(0xFFFFFFFF), onSurface = c(0xFFFFFFFF), onPrimary = c(0xFF180D21),
            outline = c(0xFFFF899B), divider = c(0xFF63758A),
            selected = c(0xFFFFD28C), selectedContainer = c(0xFF422139),
            unselected = c(0xFFC9D3E4),
            success = c(0xFF8EF0B1), warning = c(0xFFFFD28C), error = c(0xFFFFB4B4),
            scrim = c(0xCC000000),
            playerBackground = c(0xFF180D21), playerControls = c(0xFFFFFFFF),
            playerProgress = c(0xFFFFD28C),
            gradientStart = c(0xFF180D21), gradientCenter = c(0xFF422139),
            gradientEnd = c(0xFFFFD28C),
            decorativeOpacity = 0.18f,
        ),
        geometry = AuroraGeometry(radiusDp = 20, artworkRadiusDp = 12),
        backgroundRes = R.drawable.bg_solar_veil_main,
        playerBackgroundRes = R.drawable.bg_solar_veil_player,
        // FASE 7D-5 (PROVISIONAL): fondo fotográfico V3 para evaluación visual;
        // la ilustración de aurora original queda en aurora_identity_solar_veil.
        auroraRes = R.drawable.aurora_identity_solar_veil_photo,
    )

    /**
     * P2.4: descriptor ambiental único de la aplicación. Copia estructural
     * de [DARK] (mismos slots que consumen app y widgets) con los fondos
     * estáticos anulados (el fondo lo aporta la capa dinámica) y la
     * identidad de Inicio fijada al recurso aprobado. **No** forma parte
     * de [all]: el selector histórico no lo lista y los widgets jamás lo
     * almacenan (resuelven su tema histórico congelado).
     */
    val AMBIENT: AuroraThemeDescriptor = DARK.copy(
        mode = ThemeMode.AMBIENT,
        labelRes = R.string.app_name,
        backgroundRes = null,
        playerBackgroundRes = null,
        auroraRes = R.drawable.aurora_identity_boreal_harmony_photo,
        // P2.4: los degradados de raiz de Inicio/Biblioteca/Buscar/Hotlist
        // usan estos tokens; transparentes en AMBIENT para que el fondo
        // ambiental dinamico sea la superficie visible global.
        extended = DARK.extended.copy(
            decorDeepBlue = androidx.compose.ui.graphics.Color.Transparent,
            decorSpaceBlack = androidx.compose.ui.graphics.Color.Transparent,
        ),
    )

    /**
     * P2.6: descriptor plano neutro de la aplicación (segundo modo interno,
     * seleccionado por `ambient_enabled = false`). Copia estructural de
     * [DARK] con la identidad de Inicio aprobada y sin fondos estáticos;
     * no forma parte de [all] ni se persiste jamás en `theme_mode`.
     * Sus tokens decor usan [AuroraPalette.FlatDecorTransparent] para que
     * los degradados de raíz (que aplican `copy(alpha = …)`) compongan el
     * fondo plano `#181C27` sin velo residual (alternativa B de R04).
     *
     * P3.3: el `background` del esquema pasa a [AuroraPalette.FlatBase]
     * (`#181C27` exacto y opaco) para que las superficies que consumen el
     * token (barra inferior, mini, cajas, filas) compartan la base raíz.
     * Los demás roles del esquema y los doce temas históricos no cambian.
     */
    val FLAT: AuroraThemeDescriptor = DARK.copy(
        mode = ThemeMode.FLAT,
        labelRes = R.string.app_name,
        backgroundRes = null,
        playerBackgroundRes = null,
        auroraRes = R.drawable.aurora_identity_boreal_harmony_photo,
        colorScheme = DARK.colorScheme.copy(
            background = AuroraPalette.FlatBase,
        ),
        extended = DARK.extended.copy(
            decorDeepBlue = AuroraPalette.FlatDecorTransparent,
            decorSpaceBlack = AuroraPalette.FlatDecorTransparent,
        ),
    )

    /** Los temas definidos, en orden estable: 3 originales + 5 Beta + 4 Premium. */
    val all: List<AuroraThemeDescriptor> = listOf(
        DARK, AMOLED, LIGHT,
        MIDNIGHT_CORE, BLACK_INFINITY, ARCTIC_SILVER, COSMIC_PULSE, NORTHERN_LIGHTS,
        AURORA_LUXE, POLAR_PULSE, BOREAL_HARMONY, SOLAR_VEIL,
    )

    /**
     * P3.7-C23: temas de widget ofrecidos en el selector (curación a 5, en
     * orden de presentación). [all] se conserva intacto (previews, tests de
     * catálogo y resolución de valores archivados ya guardados).
     */
    val widgetCurated: List<AuroraThemeDescriptor> = listOf(
        DARK, AMOLED, LIGHT, NORTHERN_LIGHTS, AURORA_LUXE,
    )

    // ── Resolución centralizada ──────────────────────────────────────────────

    /**
     * Resolución canónica de un tema desde el dominio. Es la única puerta
     * entre `ThemeMode` y la definición visual: añadir un tema futuro toca
     * este catálogo y `ThemeMode`, sin repartir `when` por las pantallas.
     */
    fun resolve(mode: ThemeMode): AuroraThemeDescriptor = when (mode) {
        ThemeMode.DARK -> DARK
        ThemeMode.AMOLED -> AMOLED
        ThemeMode.LIGHT -> LIGHT
        ThemeMode.MIDNIGHT_CORE -> MIDNIGHT_CORE
        ThemeMode.BLACK_INFINITY -> BLACK_INFINITY
        ThemeMode.ARCTIC_SILVER -> ARCTIC_SILVER
        ThemeMode.COSMIC_PULSE -> COSMIC_PULSE
        ThemeMode.NORTHERN_LIGHTS -> NORTHERN_LIGHTS
        ThemeMode.AURORA_LUXE -> AURORA_LUXE
        ThemeMode.POLAR_PULSE -> POLAR_PULSE
        ThemeMode.BOREAL_HARMONY -> BOREAL_HARMONY
        ThemeMode.SOLAR_VEIL -> SOLAR_VEIL
        ThemeMode.AMBIENT -> AMBIENT
        ThemeMode.FLAT -> FLAT
    }

    /**
     * Resolución desde la variante visual (puente de compatibilidad con
     * [AuroraTheme] y las Previews, cuya API pública no cambia).
     */
    fun resolve(variant: AuroraThemeVariant): AuroraThemeDescriptor = when (variant) {
        AuroraThemeVariant.DARK -> DARK
        AuroraThemeVariant.AMOLED -> AMOLED
        AuroraThemeVariant.LIGHT -> LIGHT
    }

    /**
     * Búsqueda por ID estable. Devuelve `null` si no existe: la degradación
     * segura de valores desconocidos la sigue haciendo el dominio
     * (`ThemeMode.fromStorageValue`).
     */
    fun byId(id: String): AuroraThemeDescriptor? = all.firstOrNull { it.id == id }
}

// ── Infraestructura de los temas Beta ─────────────────────────────────────────

/** Atajo legible para colores de paleta. */
private fun c(argb: Long): Color = Color(argb)

/** Los 31 tokens reales de `colors.json` de un tema Beta. */
private data class BetaPalette(
    val primary: Color, val onPrimary: Color,
    val primaryContainer: Color, val onPrimaryContainer: Color,
    val secondary: Color, val onSecondary: Color,
    val secondaryContainer: Color, val tertiary: Color,
    val background: Color, val onBackground: Color,
    val surface: Color, val onSurface: Color,
    val surfaceVariant: Color, val onSurfaceVariant: Color,
    val surfaceContainerLowest: Color, val surfaceContainerLow: Color,
    val surfaceContainer: Color, val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val outline: Color, val outlineVariant: Color,
    val error: Color, val onError: Color, val scrim: Color,
    val success: Color, val warning: Color,
    val playerBackground: Color, val playerControls: Color, val playerProgress: Color,
    val selectedItem: Color, val unselectedItem: Color,
)

/**
 * Mezcla lineal determinista en sRGB (FASE 5B-3.2). `baseWeight = 0.75f`
 * implementa las reglas «75 % surfaceVariant + 25 % acento» documentadas.
 */
private fun blend(base: Color, accent: Color, baseWeight: Float = 0.75f): Color {
    val a = 1f - baseWeight
    return Color(
        red = base.red * baseWeight + accent.red * a,
        green = base.green * baseWeight + accent.green * a,
        blue = base.blue * baseWeight + accent.blue * a,
        alpha = base.alpha * baseWeight + accent.alpha * a,
    )
}

/**
 * Construye el descriptor de un tema Beta aplicando las reglas de derivación
 * documentadas para los roles que `colors.json` no define.
 */
private fun betaDescriptor(
    mode: ThemeMode,
    labelRes: Int,
    isLight: Boolean,
    p: BetaPalette,
    effects: AuroraEffects,
    backgroundRes: Int,
    playerBackgroundRes: Int,
    auroraRes: Int,
): AuroraThemeDescriptor {
    val colorScheme = if (isLight) {
        lightColorScheme(
            primary = p.primary, onPrimary = p.onPrimary,
            primaryContainer = p.primaryContainer, onPrimaryContainer = p.onPrimaryContainer,
            secondary = p.secondary, onSecondary = p.onSecondary,
            secondaryContainer = p.secondaryContainer,
            onSecondaryContainer = p.onBackground,
            tertiary = p.tertiary, onTertiary = p.onBackground,
            tertiaryContainer = blend(p.surfaceVariant, p.tertiary),
            onTertiaryContainer = p.onBackground,
            background = p.background, onBackground = p.onBackground,
            surface = p.surface, onSurface = p.onSurface,
            surfaceVariant = p.surfaceVariant, onSurfaceVariant = p.onSurfaceVariant,
            inverseSurface = p.onBackground, inverseOnSurface = p.background,
            inversePrimary = p.primary,
            error = p.error, onError = p.onError,
            errorContainer = blend(p.surfaceVariant, p.error),
            onErrorContainer = p.onBackground,
            outline = p.outline, outlineVariant = p.outlineVariant,
            scrim = p.scrim,
            surfaceContainerLowest = p.surfaceContainerLowest,
            surfaceContainerLow = p.surfaceContainerLow,
            surfaceContainer = p.surfaceContainer,
            surfaceContainerHigh = p.surfaceContainerHigh,
            surfaceContainerHighest = p.surfaceContainerHighest,
        )
    } else {
        darkColorScheme(
            primary = p.primary, onPrimary = p.onPrimary,
            primaryContainer = p.primaryContainer, onPrimaryContainer = p.onPrimaryContainer,
            secondary = p.secondary, onSecondary = p.onSecondary,
            secondaryContainer = p.secondaryContainer,
            onSecondaryContainer = p.onBackground,
            tertiary = p.tertiary, onTertiary = p.onBackground,
            tertiaryContainer = blend(p.surfaceVariant, p.tertiary),
            onTertiaryContainer = p.onBackground,
            background = p.background, onBackground = p.onBackground,
            surface = p.surface, onSurface = p.onSurface,
            surfaceVariant = p.surfaceVariant, onSurfaceVariant = p.onSurfaceVariant,
            inverseSurface = p.onBackground, inverseOnSurface = p.background,
            inversePrimary = p.primary,
            error = p.error, onError = p.onError,
            errorContainer = blend(p.surfaceVariant, p.error),
            onErrorContainer = p.onBackground,
            outline = p.outline, outlineVariant = p.outlineVariant,
            scrim = p.scrim,
            surfaceContainerLowest = p.surfaceContainerLowest,
            surfaceContainerLow = p.surfaceContainerLow,
            surfaceContainer = p.surfaceContainer,
            surfaceContainerHigh = p.surfaceContainerHigh,
            surfaceContainerHighest = p.surfaceContainerHighest,
        )
    }
    return AuroraThemeDescriptor(
        mode = mode,
        labelRes = labelRes,
        group = AuroraThemeGroup.BETA,
        swatch = p.primary,
        isLight = isLight,
        colorScheme = colorScheme,
        extended = AuroraExtendedColors(
            success = p.success,
            warning = p.warning,
            playerBackground = p.playerBackground,
            playerControls = p.playerControls,
            playerProgress = p.playerProgress,
            // Regla documentada: el icono seleccionado usa el primer plano del
            // tema (OnBackground), con contraste AA garantizado frente al
            // contenedor; NO se copia el color de fondo como color de icono.
            selectedItem = p.onBackground,
            selectedItemContainer = p.selectedItem,
            unselectedItem = p.unselectedItem,
            scrim = p.scrim,
            decorViolet = p.primary,
            decorVioletSoft = p.onPrimaryContainer,
            decorCyan = p.secondary,
            decorMagenta = p.tertiary,
            decorDeepBlue = p.surfaceVariant,
            decorSpaceBlack = p.background,
            decorOnDark = p.onBackground,
        ),
        effects = effects,
        backgroundRes = backgroundRes,
        playerBackgroundRes = playerBackgroundRes,
        auroraRes = auroraRes,
    )
}

// ── Infraestructura de los temas Premium (FASE 7B — Premium Visual Pack V4) ───

/**
 * Tokens reales de `tokens.json` de un tema Premium (V4).
 *
 * Solo incluye los tokens del paquete; los roles M3 que el paquete no define
 * se derivan en [premiumDescriptor]. Los tokens `aurora*` del paquete quedan
 * reservados para la ilustración de aurora de Inicio (fase posterior, cuando
 * se importen sus recursos) y no forman parte de esta paleta.
 */
private data class PremiumPalette(
    val background: Color, val backgroundSecondary: Color,
    val surface: Color, val surfaceVariant: Color, val surfaceElevated: Color,
    val primary: Color, val secondary: Color, val tertiary: Color,
    val onBackground: Color, val onSurface: Color, val onPrimary: Color,
    val outline: Color, val divider: Color,
    val selected: Color, val selectedContainer: Color, val unselected: Color,
    val success: Color, val warning: Color, val error: Color,
    val scrim: Color,
    val playerBackground: Color, val playerControls: Color, val playerProgress: Color,
    val gradientStart: Color, val gradientCenter: Color, val gradientEnd: Color,
    val decorativeOpacity: Float,
)

/**
 * Construye el descriptor de un tema Premium (V4) aplicando el mapeo documentado
 * y las reglas de derivación de roles ausentes:
 *
 * - Mapeo directo: background/onBackground/surface/onSurface/primary/onPrimary/
 *   secondary/tertiary/outline/error/scrim (AARRGGBB) y player* (mismos
 *   nombres que [AuroraExtendedColors]).
 * - `outlineVariant` = token `divider` del paquete.
 * - Reglas heredadas de los paquetes Beta (verificadas en los 5):
 *   `onSecondaryContainer`/`onTertiary`/`onTertiaryContainer`/`onErrorContainer`
 *   = `onBackground`; `tertiaryContainer` = mezcla 75 % `surfaceVariant` +
 *   25 % `tertiary`; `errorContainer` = mezcla 75 % `surfaceVariant` + 25 %
 *   `error`; `inverseSurface` = `onBackground`; `inverseOnSurface` =
 *   `background`; `inversePrimary` = `primary`.
 * - Patrones constantes de los paquetes Beta, trasladados al vocabulario V4:
 *   `onSecondary` = `onPrimary` (onSecondary == onPrimary en los 5),
 *   `secondaryContainer` = `surface` (idem), `onSurfaceVariant` =
 *   `unselected` (onSurfaceVariant == unselectedItem en los 5),
 *   `surfaceContainerLowest` = `background`, `surfaceContainerLow` = mezcla
 *   50 % `background` + 50 % `surface`, `surfaceContainer` = `surface`,
 *   `surfaceContainerHighest` = `surfaceVariant`.
 * - `surfaceContainerHigh` = token `surfaceElevated` (TOKEN_MAPPING.md).
 * - `primaryContainer` = mezcla 75 % `surfaceVariant` + 25 % `primary`
 *   (misma familia que `tertiaryContainer`); `onPrimaryContainer` =
 *   `onBackground`. `onError` = `background` (patrón V4: primer plano oscuro
 *   sobre acentos claros, igual que `onPrimary`).
 * - **Selección (semántica del proyecto):** `selectedItem` = token `selected`
 *   del paquete (color del **contenido** seleccionado) y `selectedItemContainer`
 *   = token `selectedContainer` (su **contenedor**). El paquete V4 los nombra
 *   sin ambigüedad; no se aplica aquí la regla especial de los paquetes Beta,
 *   cuyo token `SelectedItem` era, pese al nombre, un contenedor.
 * - Efectos: `mainGradientStops` = gradientStart/Center/End del paquete;
 *   `secondaryGradientStops` = [background, primary]; opacidades de
 *   `decorativeOpacity` y `scrim` (alfa del propio scrim); `blurDp = 0`.
 *
 * Los cuatro temas Premium V4 son oscuros (`isLight = false`). Sus recursos
 * gráficos (FASE 7C) se asignan por parámetro: `backgroundRes` = variante
 * vertical de pantalla completa (`integrated`, 720×1280) y
 * `playerBackgroundRes` = variante de reproductor (`cinematic_player`,
 * 1080×1920), ambas con la misma función que los `bg_*` Beta; `auroraRes` =
 * ilustración de aurora del tema (`main`).
 */
private fun premiumDescriptor(
    mode: ThemeMode,
    labelRes: Int,
    p: PremiumPalette,
    geometry: AuroraGeometry,
    backgroundRes: Int,
    playerBackgroundRes: Int,
    auroraRes: Int,
): AuroraThemeDescriptor {
    val colorScheme = darkColorScheme(
        primary = p.primary, onPrimary = p.onPrimary,
        primaryContainer = blend(p.surfaceVariant, p.primary),
        onPrimaryContainer = p.onBackground,
        secondary = p.secondary, onSecondary = p.onPrimary,
        secondaryContainer = p.surface,
        onSecondaryContainer = p.onBackground,
        tertiary = p.tertiary, onTertiary = p.onBackground,
        tertiaryContainer = blend(p.surfaceVariant, p.tertiary),
        onTertiaryContainer = p.onBackground,
        background = p.background, onBackground = p.onBackground,
        surface = p.surface, onSurface = p.onSurface,
        surfaceVariant = p.surfaceVariant, onSurfaceVariant = p.unselected,
        inverseSurface = p.onBackground, inverseOnSurface = p.background,
        inversePrimary = p.primary,
        error = p.error, onError = p.background,
        errorContainer = blend(p.surfaceVariant, p.error),
        onErrorContainer = p.onBackground,
        outline = p.outline, outlineVariant = p.divider,
        scrim = p.scrim,
        surfaceContainerLowest = p.background,
        surfaceContainerLow = blend(p.background, p.surface, 0.5f),
        surfaceContainer = p.surface,
        surfaceContainerHigh = p.surfaceElevated,
        surfaceContainerHighest = p.surfaceVariant,
    )
    return AuroraThemeDescriptor(
        mode = mode,
        labelRes = labelRes,
        group = AuroraThemeGroup.PREMIUM,
        swatch = p.primary,
        isLight = false,
        colorScheme = colorScheme,
        extended = AuroraExtendedColors(
            success = p.success,
            warning = p.warning,
            playerBackground = p.playerBackground,
            playerControls = p.playerControls,
            playerProgress = p.playerProgress,
            // Semántica del proyecto (sin confundir): selectedItem es el color
            // del CONTENIDO seleccionado y selectedItemContainer su contenedor.
            selectedItem = p.selected,
            selectedItemContainer = p.selectedContainer,
            unselectedItem = p.unselected,
            scrim = p.scrim,
            decorViolet = p.primary,
            // Equivalente al mapeo Beta (onPrimaryContainer, derivado a
            // onBackground en los paquetes V4).
            decorVioletSoft = p.onBackground,
            decorCyan = p.secondary,
            decorMagenta = p.tertiary,
            decorDeepBlue = p.surfaceVariant,
            decorSpaceBlack = p.background,
            decorOnDark = p.onBackground,
        ),
        effects = AuroraEffects(
            mainGradientStops = listOf(p.gradientStart, p.gradientCenter, p.gradientEnd),
            mainGradientAngleDegrees = 135,
            secondaryGradientStops = listOf(p.background, p.primary),
            secondaryGradientOpacity = p.decorativeOpacity,
            glowOpacity = 0.12f, shadowOpacity = 0.16f, blurDp = 0f,
            scrimOpacity = p.scrim.alpha,
            borderDp = 1f, focusDp = 2f,
        ),
        backgroundRes = backgroundRes,
        playerBackgroundRes = playerBackgroundRes,
        auroraRes = auroraRes,
        geometry = geometry,
    )
}

// ── Esquemas de los tres temas originales ─────────────────────────────────────
// Trasladados LITERALMENTE desde Theme.kt (FASE 3A): mismos roles, mismos
// valores hexadecimales, mismos valores por defecto de Material 3 para los
// roles no definidos. No modificar valores: la regla de protección de los
// temas originales exige correspondencia exacta.

// ── Dark ─────────────────────────────────────────────────────────────────────
private fun auroraDarkColors(): ColorScheme = darkColorScheme(
    primary = AuroraPalette.Violet,
    onPrimary = AuroraPalette.White,
    primaryContainer = AuroraPalette.VioletContainer,
    onPrimaryContainer = AuroraPalette.VioletSoft,
    secondary = AuroraPalette.Cyan,
    onSecondary = AuroraPalette.SpaceBlack,
    secondaryContainer = AuroraPalette.CyanContainer,
    onSecondaryContainer = AuroraPalette.Cyan,
    tertiary = AuroraPalette.Magenta,
    onTertiary = AuroraPalette.White,
    background = AuroraPalette.SpaceBlack,
    onBackground = AuroraPalette.OnDark,
    surface = AuroraPalette.NebulaBlack,
    onSurface = AuroraPalette.OnDark,
    surfaceVariant = AuroraPalette.DeepBlue,
    onSurfaceVariant = AuroraPalette.OnDarkMuted,
    outline = AuroraPalette.OutlineDark,
    outlineVariant = AuroraPalette.OutlineDark.copy(alpha = 0.55f),
    inverseSurface = AuroraPalette.OnDark,
    inverseOnSurface = AuroraPalette.SpaceBlack,
    inversePrimary = AuroraPalette.VioletSoft,
    error = AuroraPalette.ErrorRed,
    onError = AuroraPalette.White,
)

// ── AMOLED (negro auténtico en superficies principales) ─────────────────────
private fun auroraAmoledColors(): ColorScheme = darkColorScheme(
    primary = AuroraPalette.Violet,
    onPrimary = AuroraPalette.White,
    primaryContainer = AuroraPalette.VioletContainer,
    onPrimaryContainer = AuroraPalette.VioletSoft,
    secondary = AuroraPalette.Cyan,
    onSecondary = AuroraPalette.PureBlack,
    secondaryContainer = AuroraPalette.CyanContainer,
    onSecondaryContainer = AuroraPalette.Cyan,
    tertiary = AuroraPalette.Magenta,
    onTertiary = AuroraPalette.White,
    background = AuroraPalette.PureBlack,
    onBackground = AuroraPalette.OnDark,
    surface = AuroraPalette.PureBlack,
    onSurface = AuroraPalette.OnDark,
    surfaceVariant = AuroraPalette.OledGrey,
    onSurfaceVariant = AuroraPalette.OnDarkMuted,
    outline = AuroraPalette.OutlineDark,
    outlineVariant = AuroraPalette.OutlineDark.copy(alpha = 0.45f),
    inverseSurface = AuroraPalette.OnDark,
    inverseOnSurface = AuroraPalette.PureBlack,
    inversePrimary = AuroraPalette.VioletSoft,
    error = AuroraPalette.ErrorRed,
    onError = AuroraPalette.White,
)

// ── Light ────────────────────────────────────────────────────────────────────
private fun auroraLightColors(): ColorScheme = lightColorScheme(
    primary = AuroraPalette.VioletDeep,
    onPrimary = AuroraPalette.White,
    primaryContainer = AuroraPalette.VioletLightContainer,
    onPrimaryContainer = AuroraPalette.OnVioletLightContainer,
    secondary = AuroraPalette.CyanDeep,
    onSecondary = AuroraPalette.White,
    secondaryContainer = AuroraPalette.CyanLightContainer,
    onSecondaryContainer = AuroraPalette.OnCyanLightContainer,
    tertiary = AuroraPalette.MagentaDeep,
    onTertiary = AuroraPalette.White,
    background = AuroraPalette.BackgroundLight,
    onBackground = AuroraPalette.OnLight,
    surface = AuroraPalette.SurfaceLight,
    onSurface = AuroraPalette.OnLight,
    surfaceVariant = AuroraPalette.SurfaceLightHigh,
    onSurfaceVariant = AuroraPalette.OnLightMuted,
    outline = AuroraPalette.OutlineLight,
    inverseSurface = AuroraPalette.OnLight,
    inverseOnSurface = AuroraPalette.BackgroundLight,
    inversePrimary = AuroraPalette.VioletSoft,
    error = AuroraPalette.ErrorRed,
    onError = AuroraPalette.White,
)
