package com.auroramusic.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auroramusic.app.R
import com.auroramusic.app.data.lyrics.Lyrics
import com.auroramusic.app.data.lyrics.LyricsQuery
import com.auroramusic.app.data.lyrics.LyricsSource
import com.auroramusic.app.designsystem.AuroraDimensions
import com.auroramusic.app.designsystem.AuroraPalette
import com.auroramusic.app.designsystem.AuroraSpacing

/**
 * Capa de letra sobre el Reproductor (P3.7-C22), siempre opcional: se abre
 * solo al tocar «Letra» y la red (LRCLIB) solo ocurre al tocar
 * «Buscar en línea». Con letra sincronizada resalta la línea actual según
 * [positionMs] y la mantiene visible.
 */
@Composable
internal fun LyricsOverlay(
    query: LyricsQuery,
    positionMs: Long,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LyricsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(query.identity) {
        viewModel.openFor(query)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            // Fondo opaco explícito (FlatBase #181C27): el `background` y
            // los decor del tema pueden ser transparentes y el reproductor
            // se vería detrás de la capa.
            .background(AuroraPalette.FlatBase),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = AuroraSpacing.screenHorizontal),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.player_back_cd),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.lyrics_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    val loaded = state as? LyricsUiState.Loaded
                    if (loaded != null) {
                        Text(
                            text = stringResource(
                                when (loaded.lyrics.source) {
                                    LyricsSource.LOCAL_FILE -> R.string.lyrics_source_local
                                    LyricsSource.CACHE -> R.string.lyrics_source_cache
                                    LyricsSource.LRCLIB -> R.string.lyrics_source_online
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            when (val current = state) {
                LyricsUiState.Idle,
                LyricsUiState.CheckingLocal,
                -> LyricsCentered {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(AuroraDimensions.iconLg),
                    )
                    Spacer(Modifier.height(AuroraSpacing.md))
                    Text(
                        text = stringResource(R.string.lyrics_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                LyricsUiState.LocalMissing -> LyricsCentered {
                    LyricsEmptyIcon()
                    Spacer(Modifier.height(AuroraSpacing.md))
                    Text(
                        text = stringResource(R.string.lyrics_none_local_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(AuroraSpacing.xs))
                    Text(
                        text = stringResource(R.string.lyrics_none_local_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(AuroraSpacing.lg))
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            viewModel.searchOnline(query)
                        },
                    ) {
                        Text(stringResource(R.string.lyrics_search_online))
                    }
                }

                LyricsUiState.LoadingOnline -> LyricsCentered {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(AuroraDimensions.iconLg),
                    )
                    Spacer(Modifier.height(AuroraSpacing.md))
                    Text(
                        text = stringResource(R.string.lyrics_loading_online),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                LyricsUiState.NotFound -> LyricsCentered {
                    LyricsEmptyIcon()
                    Spacer(Modifier.height(AuroraSpacing.md))
                    Text(
                        text = stringResource(R.string.lyrics_not_found_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(AuroraSpacing.xs))
                    Text(
                        text = stringResource(R.string.lyrics_not_found_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(AuroraSpacing.lg))
                    Button(onClick = { viewModel.searchOnline(query) }) {
                        Text(stringResource(R.string.lyrics_retry))
                    }
                }

                LyricsUiState.Error -> LyricsCentered {
                    LyricsEmptyIcon()
                    Spacer(Modifier.height(AuroraSpacing.md))
                    Text(
                        text = stringResource(R.string.lyrics_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(AuroraSpacing.lg))
                    Button(onClick = { viewModel.searchOnline(query) }) {
                        Text(stringResource(R.string.lyrics_retry))
                    }
                }

                is LyricsUiState.Loaded -> LyricsList(
                    lyrics = current.lyrics,
                    positionMs = positionMs,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LyricsCentered(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(AuroraSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        content()
    }
}

@Composable
private fun LyricsEmptyIcon() {
    Icon(
        imageVector = Icons.Filled.MusicNote,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(AuroraDimensions.iconLg),
    )
}

@Composable
private fun LyricsList(
    lyrics: Lyrics,
    positionMs: Long,
    modifier: Modifier = Modifier,
) {
    val currentIndex = remember(lyrics, positionMs) {
        if (!lyrics.synced) {
            -1
        } else {
            lyrics.lines.indexOfLast { (it.timeMs ?: Long.MAX_VALUE) <= positionMs }
        }
    }
    val listState = rememberLazyListState()

    LaunchedEffect(currentIndex) {
        if (currentIndex >= 0) {
            runCatching { listState.animateScrollToItem(currentIndex) }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = AuroraSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AuroraSpacing.xs),
    ) {
        itemsIndexed(
            items = lyrics.lines,
            key = { index, _ -> index },
        ) { index, line ->
            val isCurrent = index == currentIndex
            if (line.text.isBlank()) {
                Spacer(modifier = Modifier.height(AuroraSpacing.sm))
            } else {
                Text(
                    text = line.text,
                    style = if (isCurrent) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        isCurrent -> MaterialTheme.colorScheme.primary
                        lyrics.synced && index < currentIndex -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AuroraSpacing.xs, vertical = 2.dp),
                )
            }
        }
    }
}
