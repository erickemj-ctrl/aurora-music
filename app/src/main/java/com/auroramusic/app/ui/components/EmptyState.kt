package com.auroramusic.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraSpacing

/**
 * Estado vacío honesto compartido (Etapa C).
 *
 * Icono sencillo, título, descripción opcional y acción opcional **solo si
 * existe una acción real** que ofrecer. Sin superficies de tarjeta: se
 * presenta limpio sobre el fondo de la pantalla, con el espaciado y los
 * tokens del sistema. Los mensajes de error no deben presentarse con este
 * componente (no son estados vacíos normales).
 *
 * Componente visual puro: recibe textos e icono por parámetros y no conoce
 * el origen de los datos.
 *
 * @param icon icono del estado.
 * @param title titular del estado.
 * @param description texto explicativo opcional.
 * @param actionLabel etiqueta de la acción, o `null` para no mostrarla.
 * @param onAction acción real asociada, requerida junto a [actionLabel].
 */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AuroraSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(AuroraDimensions.iconLg),
        )
        Spacer(Modifier.height(AuroraSpacing.md))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (description != null) {
            Spacer(Modifier.height(AuroraSpacing.xs))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(AuroraSpacing.sm))
            TextButton(onClick = onAction) {
                Text(text = actionLabel)
            }
        }
    }
}
