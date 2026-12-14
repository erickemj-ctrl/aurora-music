package com.auroramusic.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.auroramusic.app.designsystem.AuroraSpacing

/**
 * Contenedor horizontal reutilizable para colecciones musicales (Etapa C).
 *
 * Fila perezosa con elementos de ancho controlado por el llamante, espaciado
 * y márgenes iniciales consistentes con el sistema (padding horizontal de
 * pantalla y separación `sm` por defecto). Desplazar el carrusel **nunca**
 * inicia reproducción por sí solo: las acciones dependen de los callbacks de
 * cada elemento aportado en [content].
 *
 * Preparado en esta etapa para su adopción donde mejore la exploración
 * (p. ej. Inicio); no se impone en ninguna pantalla existente todavía.
 *
 * @param modifier modificador externo.
 * @param contentPadding relleno inicial/final de la fila.
 * @param itemSpacing separación entre elementos.
 * @param content elementos a mostrar.
 */
@Composable
fun MusicCarousel(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = AuroraSpacing.screenHorizontal),
    itemSpacing: androidx.compose.ui.unit.Dp = AuroraSpacing.sm,
    content: LazyListScope.() -> Unit,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(itemSpacing),
        content = content,
    )
}
