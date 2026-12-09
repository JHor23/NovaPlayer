package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioSpectrumFrame
import com.example.audio.PlaybackUiState
import com.example.data.db.PlaylistWithTracks
import com.example.data.db.TrackEntity
import com.example.ui.model.VisualizerScene
import com.example.ui.model.artworkDrawableForKey
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.NebulaGlass
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NebulaSurfaceElevated
import com.example.ui.theme.NovaViolet
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StardustMuted
import java.util.Locale

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSec / 60L
    val seconds = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

@Composable
fun BpmSignalPill(
    bpm: Int?,
    isPlaying: Boolean,
    spectrum: AudioSpectrumFrame,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = NebulaSurfaceElevated.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, CosmicBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (isPlaying) AuroraEmerald else StardustMuted,
                modifier = Modifier.size(14.dp)
            )
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (isPlaying) AuroraEmerald else StardustMuted.copy(alpha = 0.5f))
            )
            Text(
                text = if (isPlaying && bpm != null) "$bpm BPM" else "--- BPM",
                style = MaterialTheme.typography.labelMedium,
                color = StarWhite
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.height(12.dp)
            ) {
                val levels = listOf(
                    if (isPlaying) spectrum.bass else 0.2f,
                    if (isPlaying) spectrum.mid else 0.35f,
                    if (isPlaying) spectrum.treble else 0.25f,
                    if (isPlaying) spectrum.peak else 0.15f
                )
                levels.forEach { lvl ->
                    val h by animateFloatAsState(
                        targetValue = (0.25f + lvl * 0.75f).coerceIn(0.2f, 1f),
                        label = "bar"
                    )
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height((12f * h).dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) PulsarCyan else StardustMuted.copy(alpha = 0.35f))
                    )
                }
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    playbackState: PlaybackUiState,
    activeScene: VisualizerScene,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clickable(onClick = onOpenNowPlaying)
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(18.dp),
        color = NebulaSurfaceElevated.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, activeScene.primaryColor.copy(alpha = 0.45f)),
        tonalElevation = 6.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = artworkDrawableForKey(track.artworkKey)),
                    contentDescription = stringResource(R.string.cd_album_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = StarWhite,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = StardustMuted,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mini_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = StarWhite
                    )
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mini_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = StarWhite
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = activeScene.primaryColor,
                trackColor = CosmicBorder.copy(alpha = 0.4f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    queue: List<TrackEntity>,
    currentIndex: Int,
    isPlaying: Boolean,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NebulaSurface,
        contentColor = StarWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlaylistPlay,
                    contentDescription = null,
                    tint = PulsarCyan
                )
                Text(
                    text = "Up Next (${queue.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = StarWhite
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = CosmicBorder)
            Spacer(modifier = Modifier.height(8.dp))

            if (queue.isEmpty()) {
                Text(
                    text = "Your playback queue is empty. Pick a track or playlist from Library.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StardustMuted,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(queue, key = { idx, item -> "${item.id}_$idx" }) { idx, track ->
                        val isCurrent = idx == currentIndex
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectIndex(idx)
                                    onDismiss()
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) NebulaGlass else NebulaSurfaceElevated.copy(alpha = 0.55f),
                            border = if (isCurrent) BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.6f)) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isCurrent) {
                                                Brush.linearGradient(listOf(PulsarCyan, NovaViolet))
                                            } else {
                                                Brush.linearGradient(listOf(NebulaGlass, NebulaGlass))
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCurrent && isPlaying) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            tint = StarWhite,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isCurrent) StarWhite else StardustMuted
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isCurrent) PulsarCyan else StarWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StardustMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = formatDuration(track.durationMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StardustMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddToPlaylistDialog(
    track: TrackEntity,
    playlists: List<PlaylistWithTracks>,
    onSelectPlaylist: (PlaylistWithTracks) -> Unit,
    onCreateNewPlaylist: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NebulaSurfaceElevated,
        titleContentColor = StarWhite,
        textContentColor = StardustMuted,
        title = {
            Text(
                text = "Add to Playlist",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PulsarCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (playlists.isEmpty()) {
                    Text(
                        text = "No offline playlists yet. Create one below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StardustMuted
                    )
                } else {
                    playlists.forEach { pl ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectPlaylist(pl) },
                            shape = RoundedCornerShape(12.dp),
                            color = NebulaGlass,
                            border = BorderStroke(1.dp, CosmicBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pl.playlist.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StarWhite
                                    )
                                    Text(
                                        text = "${pl.tracks.size} tracks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StardustMuted
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add",
                                    tint = PulsarCyan
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = onCreateNewPlaylist,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = PulsarCyan)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create New Playlist", color = PulsarCyan)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = StardustMuted)
            }
        }
    )
}
