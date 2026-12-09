package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.db.TrackEntity
import com.example.data.local.SongInfoInspector
import com.example.data.local.SongTechnicalInfo
import com.example.ui.model.artworkDrawableForKey
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.NebulaGlass
import com.example.ui.theme.NebulaSurfaceElevated
import com.example.ui.theme.NovaViolet
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StarlightAmber
import com.example.ui.theme.StardustMuted
import com.example.ui.theme.SupernovaRose
import java.util.Locale

@Composable
fun SongInfoDialog(
    track: TrackEntity,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onSaveTags: (title: String, artist: String, album: String, genre: String, artworkKey: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var techInfo by remember(track.id, track.uriString) { mutableStateOf<SongTechnicalInfo?>(null) }
    var isEditingTags by remember(track.id) { mutableStateOf(false) }

    var editTitle by remember(track.id) { mutableStateOf(track.title) }
    var editArtist by remember(track.id) { mutableStateOf(track.artist) }
    var editAlbum by remember(track.id) { mutableStateOf(track.album) }
    var editGenre by remember(track.id) { mutableStateOf(track.genre) }
    var editArtworkKey by remember(track.id) { mutableStateOf(track.artworkKey) }

    // Keep fields synced whenever track metadata updates externally or after saving
    LaunchedEffect(track.title, track.artist, track.album, track.genre, track.artworkKey) {
        if (!isEditingTags) {
            editTitle = track.title
            editArtist = track.artist
            editAlbum = track.album
            editGenre = track.genre
            editArtworkKey = track.artworkKey
        }
    }

    LaunchedEffect(track.id, track.uriString) {
        techInfo = SongInfoInspector.inspect(context, track)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .heightIn(max = 680.dp)
                .testTag("song_info_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = NebulaSurfaceElevated,
            border = BorderStroke(1.dp, CosmicBorder),
            tonalElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = PulsarCyan
                        )
                        Text(
                            text = if (isEditingTags) "Song Info • Edit Tags" else "Song Info",
                            style = MaterialTheme.typography.titleLarge,
                            color = StarWhite
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("song_info_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                                tint = if (isFavorite) SupernovaRose else StardustMuted
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("song_info_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close song info",
                                tint = StardustMuted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Track Banner Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = NebulaGlass,
                        border = BorderStroke(1.dp, CosmicBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val previewArt = if (isEditingTags) editArtworkKey else track.artworkKey
                            Image(
                                painter = painterResource(id = artworkDrawableForKey(previewArt)),
                                contentDescription = stringResource(R.string.cd_album_art),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StarWhite,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${track.artist} • ${track.album}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StardustMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = CircleShape,
                                        color = PulsarCyan.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = formatDuration(track.durationMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PulsarCyan,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (isFavorite) {
                                        Surface(
                                            shape = CircleShape,
                                            color = SupernovaRose.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = "Favorite",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SupernovaRose,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Tags Section (Inline View <-> Edit)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SpaceVoid.copy(alpha = 0.6f),
                        border = BorderStroke(
                            1.dp,
                            if (isEditingTags) StarlightAmber.copy(alpha = 0.7f) else CosmicBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Album,
                                        contentDescription = null,
                                        tint = StarlightAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Track Tags",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StarWhite
                                    )
                                }
                                if (!isEditingTags) {
                                    OutlinedButton(
                                        onClick = {
                                            editTitle = track.title
                                            editArtist = track.artist
                                            editAlbum = track.album
                                            editGenre = track.genre
                                            editArtworkKey = track.artworkKey
                                            isEditingTags = true
                                        },
                                        border = BorderStroke(1.dp, StarlightAmber.copy(alpha = 0.65f)),
                                        modifier = Modifier.testTag("song_info_edit_tags_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = null,
                                            tint = StarlightAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Edit Tags", color = StarlightAmber)
                                    }
                                }
                            }

                            AnimatedContent(
                                targetState = isEditingTags,
                                label = "song_info_tags_mode"
                            ) { editing ->
                                if (editing) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = editTitle,
                                            onValueChange = { editTitle = it },
                                            label = { Text("Title") },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = PulsarCyan,
                                                unfocusedBorderColor = CosmicBorder,
                                                focusedTextColor = StarWhite,
                                                unfocusedTextColor = StarWhite
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("song_info_title_input")
                                        )
                                        OutlinedTextField(
                                            value = editArtist,
                                            onValueChange = { editArtist = it },
                                            label = { Text("Artist") },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = PulsarCyan,
                                                unfocusedBorderColor = CosmicBorder,
                                                focusedTextColor = StarWhite,
                                                unfocusedTextColor = StarWhite
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("song_info_artist_input")
                                        )
                                        OutlinedTextField(
                                            value = editAlbum,
                                            onValueChange = { editAlbum = it },
                                            label = { Text("Album") },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = PulsarCyan,
                                                unfocusedBorderColor = CosmicBorder,
                                                focusedTextColor = StarWhite,
                                                unfocusedTextColor = StarWhite
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("song_info_album_input")
                                        )
                                        OutlinedTextField(
                                            value = editGenre,
                                            onValueChange = { editGenre = it },
                                            label = { Text("Genre") },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = PulsarCyan,
                                                unfocusedBorderColor = CosmicBorder,
                                                focusedTextColor = StarWhite,
                                                unfocusedTextColor = StarWhite
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("song_info_genre_input")
                                        )

                                        Text(
                                            text = "Cover Artwork Theme",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = StardustMuted
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf(
                                                "nebula" to "Nebula",
                                                "galaxy" to "Galaxy",
                                                "pulsar" to "Pulsar"
                                            ).forEach { (key, label) ->
                                                FilterChip(
                                                    selected = editArtworkKey == key,
                                                    onClick = { editArtworkKey = key },
                                                    label = { Text(label) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = NovaViolet.copy(alpha = 0.28f),
                                                        selectedLabelColor = StarWhite
                                                    )
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    editTitle = track.title
                                                    editArtist = track.artist
                                                    editAlbum = track.album
                                                    editGenre = track.genre
                                                    editArtworkKey = track.artworkKey
                                                    isEditingTags = false
                                                },
                                                modifier = Modifier.testTag("song_info_cancel_edit_button")
                                            ) {
                                                Text("Cancel", color = StardustMuted)
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Button(
                                                onClick = {
                                                    val cleanTitle = editTitle.trim().ifEmpty { track.title }
                                                    val cleanArtist = editArtist.trim().ifEmpty { track.artist }
                                                    val cleanAlbum = editAlbum.trim().ifEmpty { track.album }
                                                    val cleanGenre = editGenre.trim().ifEmpty { track.genre }
                                                    onSaveTags(cleanTitle, cleanArtist, cleanAlbum, cleanGenre, editArtworkKey)
                                                    isEditingTags = false
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = StarlightAmber,
                                                    contentColor = SpaceVoid
                                                ),
                                                modifier = Modifier.testTag("song_info_save_tags_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Save Tags")
                                            }
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        InfoDetailRow(label = "Title", value = track.title)
                                        InfoDetailRow(label = "Artist", value = track.artist)
                                        InfoDetailRow(label = "Album", value = track.album)
                                        InfoDetailRow(label = "Genre", value = track.genre)
                                        InfoDetailRow(
                                            label = "Artwork",
                                            value = track.artworkKey.replaceFirstChar {
                                                if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Audio & File Technical Specs Section
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SpaceVoid.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, CosmicBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AudioFile,
                                    contentDescription = null,
                                    tint = AuroraEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Audio & File Details",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StarWhite
                                )
                            }

                            val info = techInfo
                            if (info == null) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = PulsarCyan,
                                    trackColor = CosmicBorder
                                )
                            } else {
                                InfoDetailRow(label = "Format", value = info.formatLabel)
                                InfoDetailRow(label = "Duration", value = formatDuration(track.durationMs))
                                InfoDetailRow(label = "Plays", value = "${track.playCount}")
                                InfoDetailRow(
                                    label = "Bitrate",
                                    value = SongInfoInspector.formatBitrate(info.bitrateKbps)
                                )
                                InfoDetailRow(
                                    label = "Sample Rate",
                                    value = SongInfoInspector.formatSampleRate(info.sampleRateHz)
                                )
                                InfoDetailRow(
                                    label = "Channels",
                                    value = SongInfoInspector.formatChannels(info.channelCount)
                                )
                                InfoDetailRow(
                                    label = "File Size",
                                    value = SongInfoInspector.formatFileSize(info.fileSizeBytes)
                                )
                                info.year?.let { InfoDetailRow(label = "Year", value = it) }
                                info.genre?.let { InfoDetailRow(label = "Genre", value = it) }
                                info.trackNumber?.let { InfoDetailRow(label = "Track #", value = it) }
                                info.composer?.let { InfoDetailRow(label = "Composer", value = it) }
                                info.fileName?.let { InfoDetailRow(label = "File Name", value = it) }
                                InfoDetailRow(label = "Location", value = info.sourceLocation)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = CosmicBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PulsarCyan,
                            contentColor = SpaceVoid
                        ),
                        modifier = Modifier.testTag("song_info_done_button")
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoDetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = StardustMuted,
            modifier = Modifier.widthIn(min = 96.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = StarWhite,
            modifier = Modifier.weight(1f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}
