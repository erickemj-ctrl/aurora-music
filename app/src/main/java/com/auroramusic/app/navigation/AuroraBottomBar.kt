package com.auroramusic.app.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraPalette
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors
import com.auroramusic.app.designsystem.LocalAuroraThemeDescriptor
import com.auroramusic.app.domain.theme.ThemeMode

/**
 * Navegación inferior de AURORA MUSIC — piel P3.3 (referencia Anton Lapko).
 *
 * Cambios de la fase (solo piel; orden, cantidad y lógica de destinos
 * intactos — las cinco rutas de gestos siguen siendo Inicio → Buscar →
 * Biblioteca → Hotlist → Queue):
 *
 * - **Superficie**: token `background` en lugar de `surface` (corrección
 *   P2.6-H incorporada en esta fase). En FLAT es opaco `#181C27` = la base
 *   plana (desaparece la franja NebulaBlack `#0A0D1A`). **P3.5-C:** en
 *   AMBIENT el token `background` es transparente (`Theme.kt` aplica
 *   `copy(background = Transparent)` para el fondo global), así que la
 *   barra usa directamente [AuroraPalette.FlatBase] (`#181C27` opaco):
 *   oscura, uniforme e independiente del ambiente en ambos modos, sin
 *   tocar el token compartido ni otras superficies ([auroraBottomBarColor]).
 * - **Sin divisor visual**: la separación la aportan el contraste y el
 *   espaciado (la referencia no dibuja línea divisoria).
 * - **Etiquetas siempre visibles** bajo el icono (distribución vertical
 *   icono+etiqueta, como la referencia).
 * - **Estados**: activo = icono de relleno + tinta plena; inactivo =
 *   icono de contorno + primer plano apagado (`unselectedItem`). Sin
 *   píldora cromática: la jerarquía es de contraste neutro (P3.3 §2.2).
 * - Los destinos se distribuyen con `weight(1f)` (ancho igualitario),
 *   coherente con la distribución uniforme de la referencia.
 *
 * El glow sutil del estado activo observado en la referencia queda
 * **preparado** en [com.auroramusic.app.designsystem.AuroraDepth], sin
 * aplicar todavía (validación visual pendiente de fase física).
 */
/**
 * Superficie de la barra inferior por modo (P3.5-C).
 *
 * - AMBIENT: [AuroraPalette.FlatBase] (`#181C27` opaco), independiente del
 *   fondo ambiental global — el token `background` del esquema es
 *   transparente en este modo a propósito (fondo de pantallas) y no debe
 *   gobernar esta superficie propia.
 * - FLAT y temas históricos: el token `background` del esquema sin cambios
 *   (en FLAT ya es exactamente `#181C27`).
 *
 * Función pura sobre el modo y el token, verificable en JVM.
 */
internal fun auroraBottomBarColor(mode: ThemeMode, schemeBackground: Color): Color =
    if (mode == ThemeMode.AMBIENT) AuroraPalette.FlatBase else schemeBackground

@Composable
fun AuroraBottomBar(
    currentRoute: String?,
    destinations: List<AuroraDestination>,
    onNavigate: (AuroraDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    // P3.5-C: superficie opaca e independiente del ambiente en AMBIENT;
    // en FLAT/históricos se conserva el token `background` (ver función).
    val barColor = auroraBottomBarColor(
        mode = LocalAuroraThemeDescriptor.current.mode,
        schemeBackground = MaterialTheme.colorScheme.background,
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = barColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    horizontal = AuroraSpacing.md,
                    vertical = AuroraSpacing.sm,
                ),
            horizontalArrangement = Arrangement.spacedBy(AuroraSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEach { destination ->
                AuroraBottomItem(
                    destination = destination,
                    selected = destination.route == currentRoute,
                    onClick = { onNavigate(destination) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AuroraBottomItem(
    destination: AuroraDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalAuroraExtendedColors.current
    // P3.3: contraste neutro (sin píldora cromática): activo a tinta
    // plena, inactivo apagado pero legible.
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        extended.unselectedItem
    }

    Column(
        modifier = modifier
            // FASE 6-2.5A (F2): `selectable` expone el estado «seleccionado»
            // y el rol de pestaña al árbol de accesibilidad (la interacción
            // física y la navegación no cambian).
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = AuroraSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = if (selected) destination.icon else destination.iconInactive,
            // FASE 6-2.5A (F2): descripción accesible del destino (reutiliza
            // `nav_home_cd`/`nav_library_cd`, ya conectadas en AuroraDestination).
            contentDescription = stringResource(destination.contentDescriptionRes),
            tint = contentColor,
            modifier = Modifier.size(AuroraDimensions.iconMd),
        )
        Spacer(modifier = Modifier.height(AuroraSpacing.xs))
        Text(
            text = stringResource(destination.labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // Etiqueta visual redundante con la descripción accesible del
            // icono: se silencia en semántica para no anunciarla dos veces.
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}
