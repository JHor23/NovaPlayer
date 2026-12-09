package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.AbRepeatState
import com.example.data.db.TrackEntity
import com.example.data.local.LyricsExtractor
import com.example.data.local.RingtoneSaveResult
import com.example.data.local.TrackActionsHelper
import com.example.data.local.TrackDeleteScope
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.NebulaGlass
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NebulaSurfaceElevated
import com.example.ui.theme.NovaViolet
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StarlightAmber
import com.example.ui.theme.StardustMuted
import com.example.ui.theme.SupernovaRose
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun LyricsViewerDialog(
    track: TrackEntity,
    positionMs: Long,
    onLoadEmbeddedLyrics: suspend (TrackEntity) -> String?,
    onSaveLyrics: (String) -> Unit,
    onSeekTo: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var lyricsText by remember(track.id) { mutableStateOf(track.lyrics ?: "") }
    var isLoading by remember(track.id) { mutableStateOf(track.lyrics.isNullOrBlank()) }
    var isEditing by remember(track.id) { mutableStateOf(false) }

    LaunchedEffect(track.id) {
        if (track.lyrics.isNullOrBlank()) {
            isLoading = true
            val found = onLoadEmbeddedLyrics(track)
            if (!found.isNullOrBlank()) {
                lyricsText = found
            }
            isLoading = false
        }
    }

    val parsedLines = remember(lyricsText) { LyricsExtractor.parseLines(lyricsText) }
    val hasSyncedTimestamps = remember(parsedLines) { parsedLines.any { it.timestampMs != null } }
    val activeLineIdx = remember(parsedLines, positionMs, hasSyncedTimestamps) {
        if (!hasSyncedTimestamps) -1
        else parsedLines.indexOfLast { line ->
            val ts = line.timestampMs ?: Long.MAX_VALUE
            ts <= positionMs
        }
    }
    val listState = rememberLazyListState()

    LaunchedEffect(activeLineIdx) {
        if (activeLineIdx >= 0 && !isEditing) {
            listState.animateScrollToItem((activeLineIdx - 2).coerceAtLeast(0))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NebulaSurfaceElevated,
        icon = {
            Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = PulsarCyan)
        },
        title = {
            Column {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = StarWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (hasSyncedTimestamps) "Synced LRC Lyrics • Tap line to seek" else "Lyrics",
                    style = MaterialTheme.typography.bodySmall,
                    color = StardustMuted
                )
            }
        },
        text = {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PulsarCyan)
                    }
                }
                isEditing || lyricsText.isBlank() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (lyricsText.isBlank() && !isEditing) {
                            Text(
                                text = "No embedded lyrics tag was found in this file. Paste plain lyrics or synced [mm:ss.xx] LRC lines below:",
                                style = MaterialTheme.typography.bodySmall,
                                color = StardustMuted
                            )
                        }
                        OutlinedTextField(
                            value = lyricsText,
                            onValueChange = { lyricsText = it },
                            placeholder = {
                                Text("[00:12.00] Across the quiet nebula...", color = StardustMuted)
                            },
                            minLines = 6,
                            maxLines = 10,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PulsarCyan,
                                unfocusedBorderColor = CosmicBorder,
                                focusedTextColor = StarWhite,
                                unfocusedTextColor = StarWhite,
                                focusedContainerColor = NebulaSurface,
                                unfocusedContainerColor = NebulaSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lyrics_input")
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(parsedLines) { idx, line ->
                            val isActive = idx == activeLineIdx
                            Text(
                                text = line.text.ifEmpty { " " },
                                style = if (isActive) {
                                    MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                } else {
                                    MaterialTheme.typography.bodyMedium
                                },
                                color = if (isActive) PulsarCyan else StarWhite.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (line.timestampMs != null) {
                                            Modifier.clickable { onSeekTo(line.timestampMs) }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isEditing || lyricsText.isBlank()) {
                Button(
                    onClick = {
                        onSaveLyrics(lyricsText)
                        isEditing = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PulsarCyan, contentColor = SpaceVoid)
                ) {
                    Text("Save Lyrics")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = PulsarCyan)
                }
            }
        },
        dismissButton = {
            if (!isLoading) {
                TextButton(
                    onClick = {
                        if (isEditing) {
                            isEditing = false
                        } else {
                            isEditing = true
                        }
                    }
                ) {
                    Text(if (isEditing) "Preview" else "Edit", color = StardustMuted)
                }
            }
        }
    )
}

@Composable
fun AbRepeatDialog(
    durationMs: Long,
    positionMs: Long,
    abRepeat: AbRepeatState,
    onMarkA: (Long) -> Unit,
    onMarkB: (Long) -> Unit,
    onApplyRange: (Long, Long) -> Unit,
    onToggleEnabled: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val safeDur = durationMs.coerceAtLeast(2000L)
    var rangeStart by remember(abRepeat.startMs, safeDur) {
        mutableLongStateOf((abRepeat.startMs ?: positionMs).coerceIn(0L, safeDur - 500L))
    }
    var rangeEnd by remember(abRepeat.endMs, safeDur) {
        mutableLongStateOf(
            (abRepeat.endMs ?: (rangeStart + 10_000L).coerceAtMost(safeDur))
                .coerceIn(rangeStart + 500L, safeDur)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NebulaSurfaceElevated,
        icon = {
            Icon(Icons.Rounded.Repeat, contentDescription = null, tint = AuroraEmerald)
        },
        title = {
            Text("A-B Repeat Loop", color = StarWhite)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Loop any section between markers A and B during playback.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StardustMuted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val newA = positionMs.coerceIn(0L, safeDur - 500L)
                            rangeStart = newA
                            if (rangeEnd <= newA + 400L) {
                                rangeEnd = (newA + 5000L).coerceAtMost(safeDur)
                            }
                            onMarkA(newA)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.7f))
                    ) {
                        Text("Set A (${formatDuration(positionMs)})", color = StarWhite, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            val newB = positionMs.coerceIn(rangeStart + 400L, safeDur)
                            rangeEnd = newB
                            onMarkB(newB)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AuroraEmerald.copy(alpha = 0.7f))
                    ) {
                        Text("Set B (${formatDuration(positionMs)})", color = StarWhite, maxLines = 1)
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "A: ${formatDuration(rangeStart)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = PulsarCyan
                        )
                        Text(
                            text = "Loop: ${formatDuration((rangeEnd - rangeStart).coerceAtLeast(0L))}",
                            style = MaterialTheme.typography.labelMedium,
                            color = StardustMuted
                        )
                        Text(
                            text = "B: ${formatDuration(rangeEnd)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = AuroraEmerald
                        )
                    }
                    RangeSlider(
                        value = rangeStart.toFloat()..rangeEnd.toFloat(),
                        onValueChange = { range ->
                            rangeStart = range.start.toLong()
                            rangeEnd = range.endInclusive.toLong().coerceAtLeast(rangeStart + 400L)
                        },
                        valueRange = 0f..safeDur.toFloat(),
                        onValueChangeFinished = {
                            onApplyRange(rangeStart, rangeEnd)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = StarWhite,
                            activeTrackColor = AuroraEmerald,
                            inactiveTrackColor = CosmicBorder
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Loop Active", style = MaterialTheme.typography.titleSmall, color = StarWhite)
                    Switch(
                        checked = abRepeat.enabled,
                        onCheckedChange = {
                            if (abRepeat.startMs == null || abRepeat.endMs == null) {
                                onApplyRange(rangeStart, rangeEnd)
                            } else {
                                onToggleEnabled()
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = SpaceVoid,
                            checkedTrackColor = AuroraEmerald
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApplyRange(rangeStart, rangeEnd)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = AuroraEmerald, contentColor = SpaceVoid)
            ) {
                Text("Apply Loop")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onClear()
                    onDismiss()
                }
            ) {
                Text("Clear A-B", color = SupernovaRose)
            }
        }
    )
}

@Composable
fun SpeedAndPitchDialog(
    currentSpeed: Float,
    currentPitch: Float,
    onApply: (Float, Float) -> Unit,
    onDismiss: () -> Unit
) {
    var speed by remember { mutableFloatStateOf(currentSpeed.coerceIn(0.5f, 2.0f)) }
    var pitch by remember { mutableFloatStateOf(currentPitch.coerceIn(0.5f, 2.0f)) }
    var linkPitchToSpeed by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NebulaSurfaceElevated,
        icon = {
            Icon(Icons.Rounded.Speed, contentDescription = null, tint = NovaViolet)
        },
        title = {
            Text("Play Speed & Pitch", color = StarWhite)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Speed slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tempo / Speed", style = MaterialTheme.typography.titleSmall, color = StarWhite)
                        Text(
                            text = String.format(Locale.US, "%.2fx", speed),
                            style = MaterialTheme.typography.labelLarge,
                            color = PulsarCyan
                        )
                    }
                    Slider(
                        value = speed,
                        onValueChange = { newSpeed ->
                            speed = (newSpeed * 20f).toInt() / 20f
                            if (linkPitchToSpeed) {
                                pitch = speed
                            }
                            onApply(speed, pitch)
                        },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = PulsarCyan,
                            activeTrackColor = PulsarCyan,
                            inactiveTrackColor = CosmicBorder
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { preset ->
                            FilterChip(
                                selected = abs(speed - preset) < 0.03f,
                                onClick = {
                                    speed = preset
                                    if (linkPitchToSpeed) pitch = preset
                                    onApply(speed, pitch)
                                },
                                label = { Text("${preset}x", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PulsarCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = PulsarCyan
                                )
                            )
                        }
                    }
                }

                // Pitch slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Pitch Shift", style = MaterialTheme.typography.titleSmall, color = StarWhite)
                        Text(
                            text = String.format(Locale.US, "%.2fx", pitch),
                            style = MaterialTheme.typography.labelLarge,
                            color = NovaViolet
                        )
                    }
                    Slider(
                        value = pitch,
                        onValueChange = { newPitch ->
                            pitch = (newPitch * 20f).toInt() / 20f
                            onApply(speed, pitch)
                        },
                        valueRange = 0.5f..2.0f,
                        enabled = !linkPitchToSpeed,
                        colors = SliderDefaults.colors(
                            thumbColor = NovaViolet,
                            activeTrackColor = NovaViolet,
                            inactiveTrackColor = CosmicBorder
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Link,
                            contentDescription = null,
                            tint = StarlightAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Link Pitch to Speed", style = MaterialTheme.typography.bodySmall, color = StarWhite)
                    }
                    Switch(
                        checked = linkPitchToSpeed,
                        onCheckedChange = { linked ->
                            linkPitchToSpeed = linked
                            if (linked) {
                                pitch = speed
                                onApply(speed, pitch)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = SpaceVoid,
                            checkedTrackColor = StarlightAmber
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = PulsarCyan, contentColor = SpaceVoid)
            ) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    speed = 1.0f
                    pitch = 1.0f
                    linkPitchToSpeed = false
                    onApply(1.0f, 1.0f)
                }
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset 1.0x", color = StardustMuted)
            }
        }
    )
}

@Composable
fun EditTagsDialog(
    track: TrackEntity,
    onSave: (title: String, artist: String, album: String, genre: String, artworkKey: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var album by remember(track.id) { mutableStateOf(track.album) }
    var genre by remember(track.id) { mutableStateOf(track.genre) }
    var artKey by remember(track.id) { mutableStateOf(track.artworkKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NebulaSurfaceElevated,
        icon = {
            Icon(Icons.Rounded.Edit, contentDescription = null, tint = StarlightAmber)
        },
        title = {
            Text("Edit Track Tags", color = StarWhite)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PulsarCyan,
                        unfocusedBorderColor = CosmicBorder,
                        focusedTextColor = StarWhite,
                        unfocusedTextColor = StarWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artist") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PulsarCyan,
                        unfocusedBorderColor = CosmicBorder,
                        focusedTextColor = StarWhite,
                        unfocusedTextColor = StarWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text("Album") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PulsarCyan,
                        unfocusedBorderColor = CosmicBorder,
                        focusedTextColor = StarWhite,
                        unfocusedTextColor = StarWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text("Genre") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PulsarCyan,
                        unfocusedBorderColor = CosmicBorder,
                        focusedTextColor = StarWhite,
                        unfocusedTextColor = StarWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Cover Artwork", style = MaterialTheme.typography.labelMedium, color = StardustMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("nebula" to "Nebula", "galaxy" to "Galaxy", "pulsar" to "Pulsar").forEach { (k, label) ->
                        FilterChip(
                            selected = artKey == k,
                            onClick = { artKey = k },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PulsarCyan.copy(alpha = 0.22f),
                                selectedLabelColor = PulsarCyan
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(title, artist, album, genre, artKey)
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PulsarCyan, contentColor = SpaceVoid)
            ) {
                Text("Save Tags")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = StardustMuted)
            }
        }
    )
}

@Composable
fun AudioCutterDialog(
    track: TrackEntity,
    actualDurationMs: Long,
    onPreviewSegment: (startMs: Long) -> Unit,
    onCutAndSave: (startMs: Long, endMs: Long, outputTitle: String, forRingtone: Boolean, onDone: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val totalMs = actualDurationMs.coerceAtLeast(track.durationMs).coerceAtLeast(2000L)
    var startMs by remember(track.id) { mutableLongStateOf(0L) }
    var endMs by remember(track.id) { mutableLongStateOf((totalMs / 2L).coerceIn(1000L, totalMs)) }
    var outputTitle by remember(track.id) { mutableStateOf("${track.title} (Cut)") }
    var isProcessing by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        containerColor = NebulaSurfaceElevated,
        icon = {
            Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = PulsarCyan)
        },
        title = {
            Text("Audio Cutter", color = StarWhite)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = outputTitle,
                    onValueChange = { outputTitle = it },
                    label = { Text("Clip Title") },
                    singleLine = true,
                    enabled = !isProcessing,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PulsarCyan,
                        unfocusedBorderColor = CosmicBorder,
                        focusedTextColor = StarWhite,
                        unfocusedTextColor = StarWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Visual waveform selection bar
                val startFrac = (startMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                val endFrac = (endMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SpaceVoid)
                ) {
                    val bars = 48
                    val slotW = size.width / bars
                    for (i in 0 until bars) {
                        val frac = i.toFloat() / bars
                        val inRange = frac in startFrac..endFrac
                        val amp = 0.25f + 0.7f * abs(sin((i + track.id.toInt()) * 0.65f))
                        val barH = size.height * amp * 0.8f
                        drawRoundRect(
                            color = if (inRange) PulsarCyan else CosmicBorder,
                            topLeft = Offset(i * slotW + 1.5f, (size.height - barH) / 2f),
                            size = Size((slotW - 3f).coerceAtLeast(2f), barH),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }
                }

                RangeSlider(
                    value = startMs.toFloat()..endMs.toFloat(),
                    onValueChange = { range ->
                        if (!isProcessing) {
                            startMs = range.start.toLong()
                            endMs = range.endInclusive.toLong().coerceAtLeast(startMs + 500L)
                        }
                    },
                    valueRange = 0f..totalMs.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = StarWhite,
                        activeTrackColor = PulsarCyan,
                        inactiveTrackColor = CosmicBorder
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Start: ${formatDuration(startMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = PulsarCyan
                    )
                    Text(
                        text = "Clip: ${formatDuration((endMs - startMs).coerceAtLeast(0L))}",
                        style = MaterialTheme.typography.labelMedium,
                        color = AuroraEmerald
                    )
                    Text(
                        text = "End: ${formatDuration(endMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = StarlightAmber
                    )
                }

                // Precision steppers & Preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = { startMs = (startMs - 1000L).coerceAtLeast(0L) },
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("-1s A", style = MaterialTheme.typography.labelSmall, color = StarWhite) }
                        OutlinedButton(
                            onClick = { endMs = (endMs + 1000L).coerceAtMost(totalMs) },
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("+1s B", style = MaterialTheme.typography.labelSmall, color = StarWhite) }
                    }

                    TextButton(
                        onClick = { onPreviewSegment(startMs) },
                        enabled = !isProcessing
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = AuroraEmerald, modifier = Modifier.size(18.dp))
                        Text("Preview", color = AuroraEmerald)
                    }
                }

                if (isProcessing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PulsarCyan, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Trimming audio clip...", style = MaterialTheme.typography.bodySmall, color = StarWhite)
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        isProcessing = true
                        onCutAndSave(startMs, endMs, outputTitle, true) {
                            isProcessing = false
                            onDismiss()
                        }
                    },
                    enabled = !isProcessing && endMs > startMs + 500L,
                    border = BorderStroke(1.dp, StarlightAmber.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = StarlightAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ringtone", color = StarWhite)
                }

                Button(
                    onClick = {
                        isProcessing = true
                        onCutAndSave(startMs, endMs, outputTitle, false) {
                            isProcessing = false
                            onDismiss()
                        }
                    },
                    enabled = !isProcessing && endMs > startMs + 500L,
                    colors = ButtonDefaults.buttonColors(containerColor = PulsarCyan, contentColor = SpaceVoid)
                ) {
                    Text("Save Clip")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isProcessing) {
                Text("Cancel", color = StardustMuted)
            }
        }
    )
}

@Composable
fun RingtoneSavedDialog(
    saved: RingtoneSaveResult,
    onOpenSoundSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NebulaSurfaceElevated,
        icon = {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = StarlightAmber)
        },
        title = {
            Text("Saved to Ringtones", color = StarWhite)
        },
        text = {
            Text(
                text = "\"${saved.title}\" has been exported to your device's Ringtones collection. Open Sound Settings to select it as your phone ringtone.",
                style = MaterialTheme.typography.bodyMedium,
                color = StardustMuted
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onOpenSoundSettings()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PulsarCyan, contentColor = SpaceVoid)
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sound Settings")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = StardustMuted)
            }
        }
    )
}

@Composable
fun DeletePermanentlyDialog(
    track: TrackEntity,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var deleteScope by remember(track.id, track.uriString, track.isBuiltIn) {
        mutableStateOf(if (track.isBuiltIn) TrackDeleteScope.APP_ONLY_BUILT_IN else null)
    }

    LaunchedEffect(track.id, track.uriString, track.isBuiltIn) {
        if (!track.isBuiltIn) {
            deleteScope = TrackActionsHelper.inspectDeleteScope(context, track)
        }
    }

    val isDeviceDelete = deleteScope == TrackDeleteScope.DEVICE_AND_APP
    val scopeBadgeText = when (deleteScope) {
        TrackDeleteScope.DEVICE_AND_APP -> "Deletes from Device & App"
        TrackDeleteScope.APP_ONLY_BUILT_IN -> "Deletes from App Only (Built-In)"
        TrackDeleteScope.APP_ONLY_READ_ONLY -> "Deletes from App Only (Keeps Device File)"
        null -> "Checking File Permissions…"
    }
    val scopeBadgeColor = when (deleteScope) {
        TrackDeleteScope.DEVICE_AND_APP -> SupernovaRose
        TrackDeleteScope.APP_ONLY_BUILT_IN, TrackDeleteScope.APP_ONLY_READ_ONLY -> PulsarCyan
        null -> StardustMuted
    }
    val dialogTitle = when (deleteScope) {
        TrackDeleteScope.DEVICE_AND_APP -> "Delete from Device?"
        TrackDeleteScope.APP_ONLY_BUILT_IN, TrackDeleteScope.APP_ONLY_READ_ONLY -> "Delete from App?"
        null -> "Delete Track?"
    }
    val confirmLabel = when (deleteScope) {
        TrackDeleteScope.DEVICE_AND_APP -> "Delete Permanently"
        TrackDeleteScope.APP_ONLY_BUILT_IN, TrackDeleteScope.APP_ONLY_READ_ONLY -> "Delete from App"
        null -> "Delete"
    }
    val explanationText = when (deleteScope) {
        TrackDeleteScope.DEVICE_AND_APP ->
            "This file will be permanently deleted from your device storage and removed from Nova Player. This cannot be undone."
        TrackDeleteScope.APP_ONLY_BUILT_IN ->
            "This built-in cosmic track will only be deleted from your Nova Player library and queue. No personal files on your device will be removed."
        TrackDeleteScope.APP_ONLY_READ_ONLY ->
            "This track will only be deleted from the Nova Player app (library and queue). Your original audio file on the device will not be deleted because storage permissions for this file are read-only."
        null ->
            "Checking whether this track can be deleted from device storage or only removed from Nova Player…"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NebulaSurfaceElevated,
        icon = {
            Icon(
                Icons.Rounded.DeleteForever,
                contentDescription = null,
                tint = if (isDeviceDelete) SupernovaRose else StarlightAmber
            )
        },
        title = {
            Text(dialogTitle, color = StarWhite)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NebulaSurface,
                    border = BorderStroke(1.dp, SupernovaRose.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = StarWhite,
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
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = scopeBadgeColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, scopeBadgeColor.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("delete_scope_badge")
                ) {
                    Text(
                        text = scopeBadgeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scopeBadgeColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = explanationText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StardustMuted
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmDelete()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = SupernovaRose, contentColor = StarWhite),
                modifier = Modifier.testTag("confirm_delete_permanently_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_delete_permanently_button")
            ) {
                Text("Cancel", color = StarWhite)
            }
        }
    )
}
