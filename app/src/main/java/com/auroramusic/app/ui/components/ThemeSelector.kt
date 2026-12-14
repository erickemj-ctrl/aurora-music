package com.auroramusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.ThemeCatalog
import com.auroramusic.app.domain.theme.ThemeMode

/**
 * Selector de tema de widgets de AURORA MUSIC (FASE 3B → P3.7-C23).
 *
 * Componente SIN estado propio: recibe el tema vigente y notifica el cambio
 * (en caliente, sin reiniciar la aplicación). Un único botón de icono + menú
 * desplegable **plano** con los 5 temas curados de
 * [ThemeCatalog.widgetCurated] (P3.7-C23; los siete históricos restantes
 * quedan archivados y migran al leer). Sin cabeceras de grupo: con cinco
 * opciones ya no aportan.
 *
 * Nombres y swatches provienen del [ThemeCatalog]. No se mezcla con el futuro
 * selector de iconos (componente independiente).
 */
@Composable
fun ThemeSelector(
    currentThemeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.Palette,
                contentDescription = stringResource(R.string.theme_selector_cd),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(AuroraDimensions.iconMd),
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            // P3.7-C23: lista plana de curados; la selección se resuelve
            // sobre el modo efectivo (un valor archivado ya guardado marca
            // su curated migrado, nunca un hueco vacío).
            ThemeCatalog.widgetCurated.forEach { descriptor ->
                    val selected =
                        descriptor.mode == ThemeMode.curatedWidgetMode(currentThemeMode)
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(descriptor.labelRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(descriptor.swatch)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = CircleShape,
                                    ),
                            )
                        },
                        trailingIcon = {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(AuroraDimensions.iconSm),
                                )
                            }
                        },
                        onClick = {
                            expanded = false
                            onThemeModeChange(descriptor.mode)
                        },
                    )
            }
        }
    }
}
