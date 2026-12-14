package com.auroramusic.app.ui.spotify

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auroramusic.app.R
import com.auroramusic.app.designsystem.AuroraSpacing
import com.auroramusic.app.designsystem.LocalAuroraExtendedColors
import com.auroramusic.app.domain.library.LibraryCatalog
import com.auroramusic.app.ui.library.LibraryStateCard
import com.auroramusic.app.ui.library.PlayingVuBars

/**
 * Cola de Spotify (P3.7-C20): contexto desde el que se inició la
 * reproducción (lista/álbum/guardadas/búsqueda), con el tema actual
 * resaltado y salto directo al tocar cualquier fila. Si no hay contexto
 * (p. ej. se abrió sin reproducir desde Spotify), vacío honesto.
 */
@Composable
fun SpotifyQueueScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SpotifyViewModel = hiltViewModel(),
) {
    val context by viewModel.queueContext.collectAsStateWithLifecycle()
    val nowPlaying by viewModel.remoteState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        LocalAuroraExtendedColors.current.decorDeepBlue.copy(
                            alpha = LocalAuroraExtendedColors.current.decorDeepBlue.alpha * 0.45f,
                        ),
                        LocalAuroraExtendedColors.current.decorSpaceBlack,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = AuroraSpacing.screenHorizontal, vertical = AuroraSpacing.md),
        ) {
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
                    text = stringResource(R.string.spotify_queue_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            val current = context
            if (!current?.title.isNullOrBlank()) {
                Text(
                    text = current!!.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(vertical = AuroraSpacing.xs),
                )
            }
            message?.let { currentMessage ->
                Text(
                    text = stringResource(currentMessage.messageRes()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = AuroraSpacing.sm),
                )
            }
            if (current == null || current.items.isEmpty()) {
                LibraryStateCard(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    title = stringResource(R.string.spotify_queue_empty_title),
                    body = stringResource(R.string.spotify_queue_empty_body),
                )
            } else {
                val currentId = nowPlaying.trackUri?.substringAfterLast(':')
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(
                        items = current.items,
                        key = { index, item -> "$index-${item.id}" },
                    ) { index, item ->
                        val isCurrent = nowPlaying.isActive && item.id == currentId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClickLabel = item.name) {
                                    viewModel.jumpToQueueIndex(index)
                                }
                                .padding(vertical = AuroraSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SpotifyArtworkThumb(
                                imageUrl = item.imageUrl,
                                fallbackIcon = Icons.Filled.MusicNote,
                            )
                            Spacer(Modifier.width(AuroraSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val subtitle = listOf(item.artistsText, item.albumName)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (isCurrent) {
                                Spacer(Modifier.width(AuroraSpacing.sm))
                                PlayingVuBars(animating = !nowPlaying.isPaused)
                                Spacer(Modifier.width(AuroraSpacing.sm))
                            }
                            Text(
                                text = LibraryCatalog.formatDuration(item.durationMs),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
