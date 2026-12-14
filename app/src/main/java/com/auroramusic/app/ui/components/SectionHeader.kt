package com.auroramusic.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.auroramusic.app.designsystem.AuroraSpacing

/**
 * Encabezado reutilizable de sección (Etapa C).
 *
 * Compone [SectionLabel] (identidad visual existente: guion decorativo +
 * `labelLarge`) con subtítulo opcional y acción secundaria opcional. La
 * acción **solo** se muestra cuando el llamante aporta una acción real
 * (`actionLabel` + `onAction`): nunca botones decorativos sin comportamiento.
 *
 * Componente visual puro: no conoce pantallas, ViewModels ni navegación.
 *
 * @param title título de la sección.
 * @param subtitle texto secundario opcional bajo el título.
 * @param actionLabel etiqueta de la acción secundaria, o `null` para no mostrarla.
 * @param onAction acción real asociada, requerida junto a [actionLabel].
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel(text = title, modifier = Modifier.weight(1f))
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) {
                    Text(text = actionLabel)
                }
            }
        }
        if (subtitle != null) {
            Spacer(Modifier.height(AuroraSpacing.xs))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}
