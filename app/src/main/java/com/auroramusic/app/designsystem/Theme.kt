package com.auroramusic.app.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.auroramusic.app.domain.theme.ThemeMode

/**
 * Tema raíz de AURORA MUSIC.
 *
 * Tres temas visuales originales (FASE 5B-1: definidos como descriptores
 * inmutables en [ThemeCatalog]):
 *
 * - [AuroraThemeVariant.DARK]: negro espacial + azul profundo, acentos violeta/cian/turquesa.
 * - [AuroraThemeVariant.AMOLED]: negro auténtico (#000) en superficies principales,
 *   elementos luminosos reducidos al mínimo imprescindible.
 * - [AuroraThemeVariant.LIGHT]: superficies claras conservando la identidad violeta/azul/cian.
 *
 * La resolución visual está centralizada en [ThemeCatalog]: este composable
 * solo traslada la variante elegida al descriptor correspondiente y publica
 * sus colores extendidos ([LocalAuroraExtendedColors]). Los valores de los
 * tres temas originales son exactamente los de la FASE 3A.
 */
enum class AuroraThemeVariant { DARK, AMOLED, LIGHT }

/**
 * Tema raíz de AURORA MUSIC por [ThemeMode] (FASE 5B-3.2) — vía canónica:
 * resuelve el descriptor del [ThemeCatalog] para cualquiera de los ocho temas
 * (originales y Beta) y publica sus colores extendidos.
 */
@Composable
fun AuroraTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    AuroraThemeContent(descriptor = ThemeCatalog.resolve(themeMode), content = content)
}

/**
 * Tema raíz de AURORA MUSIC.
 *
 * @param variant `null` (por defecto) → sigue el tema del sistema (DARK/LIGHT).
 *                 Pasar un valor explícito para forzar un tema (Previews, tests).
 */
@Composable
fun AuroraTheme(
    variant: AuroraThemeVariant? = null,
    content: @Composable () -> Unit,
) {
    val resolved = variant
        ?: if (isSystemInDarkTheme()) AuroraThemeVariant.DARK else AuroraThemeVariant.LIGHT

    AuroraThemeContent(descriptor = ThemeCatalog.resolve(resolved), content = content)
}

/**
 * Aplicación común del tema: publica el descriptor y los colores extendidos,
 * pinta el **fondo principal** del tema (capa decorativa; transparente en los
 * temas originales, que no declaran fondos) y compone el [MaterialTheme].
 */
@Composable
private fun AuroraThemeContent(
    descriptor: AuroraThemeDescriptor,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalAuroraThemeDescriptor provides descriptor,
        LocalAuroraExtendedColors provides descriptor.extended,
    ) {
        AuroraThemeBackground(player = false) {
            MaterialTheme(
                // P2.4: con el descriptor ambiental el fondo del esquema es
                // transparente para que la capa ambiental dinamica (debajo)
                // sea la superficie visible global; las superficies y textos
                // conservan sus tokens opacos del esquema base.
                colorScheme = if (descriptor.mode == ThemeMode.AMBIENT) {
                    descriptor.colorScheme.copy(background = Color.Transparent)
                } else {
                    descriptor.colorScheme
                },
                typography = AuroraTypography,
                shapes = AuroraShapes,
                content = content,
            )
        }
    }
}
