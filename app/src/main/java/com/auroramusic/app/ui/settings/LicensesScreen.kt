package com.auroramusic.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraShapes
import com.auroramusic.app.designsystem.AuroraSpacing

/**
 * Pantalla Licencias y atribuciones (FASE 6-2.2) — destino de pila abierto
 * desde Ajustes.
 *
 * Presenta la procedencia y las condiciones de uso de los recursos con rigor
 * documental: lo que consta en la documentación del proyecto y de los
 * paquetes de temas se cita como tal; **lo no confirmado se marca como
 * pendiente de verificación** (sin afirmaciones jurídicas ni atribuciones sin
 * documentación). No se incluyen enlaces externos ni el paquete Premium.
 *
 * Contenido desplazable (pantalla pequeña / fuentes ampliadas) y con botón de
 * regreso; hereda la identidad del tema activo.
 */
@Composable
fun LicensesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = AuroraSpacing.screenHorizontal,
                vertical = AuroraSpacing.md,
            ),
        verticalArrangement = Arrangement.spacedBy(AuroraSpacing.lg),
    ) {
        // Encabezado: volver + título.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.player_back_cd),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = stringResource(R.string.licenses_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        LicenseCard(body = stringResource(R.string.licenses_intro))

        LicenseSection(
            title = stringResource(R.string.licenses_app_title),
            body = stringResource(R.string.licenses_app_body),
        )
        LicenseSection(
            title = stringResource(R.string.licenses_beta_title),
            body = stringResource(R.string.licenses_beta_body),
        )
        LicenseSection(
            title = stringResource(R.string.licenses_typography_title),
            body = stringResource(R.string.licenses_typography_body),
        )
        // P3.3: texto íntegro de la SIL OFL 1.1 que acompaña a los
        // archivos Inter empaquetados en res/font (atribución completa).
        LicenseSection(
            title = stringResource(R.string.licenses_inter_ofl_title),
            body = stringResource(R.string.licenses_inter_ofl_body),
        )
        LicenseSection(
            title = stringResource(R.string.licenses_dependencies_title),
            body = stringResource(R.string.licenses_dependencies_body),
        )
        LicenseSection(
            title = stringResource(R.string.licenses_premium_title),
            body = stringResource(R.string.licenses_premium_body),
        )
    }
}

/** Sección con título y cuerpo dentro de una superficie del tema activo. */
@Composable
private fun LicenseSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(AuroraSpacing.sm)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        LicenseCard(body = body)
    }
}

/** Tarjeta de texto legible sobre la superficie del tema activo. */
@Composable
private fun LicenseCard(body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AuroraShapes.medium,
        color = MaterialTheme.colorScheme.background,
    ) {
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                horizontal = AuroraSpacing.md,
                vertical = AuroraSpacing.sm,
            ),
        )
    }
}
