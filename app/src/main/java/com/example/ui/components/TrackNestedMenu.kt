package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.AbRepeatState
import com.example.data.db.TrackEntity
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.NebulaGlass
import com.example.ui.theme.NebulaSurfaceElevated
import com.example.ui.theme.NovaViolet
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StarlightAmber
import com.example.ui.theme.StardustMuted
import com.example.ui.theme.SupernovaRose
import com.example.ui.viewmodel.SleepTimerState
import java.util.Locale

enum class TrackMenuPage {
    ROOT,
    PLAYBACK_AUDIO,
    LIBRARY_TAGS,
    TOOLS_SHARE
}

enum class TrackMenuAction {
    SHOW_LYRICS,
    AB_REPEAT,
    SPEED_AND_PITCH,
    SLEEP_TIMER,
    TOGGLE_FAVORITE,
    SONG_INFO,
    ADD_TO_PLAYLISTS,
    EDIT_TAGS,
    AUDIO_CUTTER,
    SET_AS_RINGTONE,
    SHARE_SONG,
    SHARE_SCREENSHOT,
    DELETE_PERMANENTLY,
    ABOUT_ME
}

@Composable
fun TrackNestedMenuDropdown(
    expanded: Boolean,
    track: TrackEntity?,
    isFavorite: Boolean = false,
    abRepeat: AbRepeatState,
    playbackSpeed: Float,
    playbackPitch: Float,
    sleepTimer: SleepTimerState = SleepTimerState(),
    includePlaybackOptions: Boolean = true,
    includeScreenshotOption: Boolean = true,
    onDismiss: () -> Unit,
    onAction: (TrackMenuAction) -> Unit
) {
    var currentPage by remember { mutableStateOf(TrackMenuPage.ROOT) }

    LaunchedEffect(expanded) {
        if (expanded) {
            currentPage = TrackMenuPage.ROOT
        }
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = NebulaSurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CosmicBorder),
        modifier = Modifier.widthIn(min = 276.dp, max = 340.dp)
    ) {
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                if (targetState == TrackMenuPage.ROOT) {
                    (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 3 } + fadeOut())
                } else {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 3 } + fadeOut())
                }
            },
            label = "nested_track_menu"
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                when (page) {
                    TrackMenuPage.ROOT -> {
                        if (track != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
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
                            HorizontalDivider(color = CosmicBorder.copy(alpha = 0.7f))
                        }

                        if (track != null) {
                            if (includePlaybackOptions) {
                                NestedCategoryItem(
                                    icon = Icons.Rounded.Tune,
                                    tint = PulsarCyan,
                                    title = "Playback & Audio",
                                    subtitle = "Lyrics, A-B repeat, speed, sleep timer",
                                    testTag = "menu_cat_playback",
                                    onClick = { currentPage = TrackMenuPage.PLAYBACK_AUDIO }
                                )
                            } else {
                                NestedLeafItem(
                                    icon = Icons.Rounded.Lyrics,
                                    tint = PulsarCyan,
                                    title = "Show lyrics",
                                    testTag = "menu_show_lyrics",
                                    onClick = {
                                        onDismiss()
                                        onAction(TrackMenuAction.SHOW_LYRICS)
                                    }
                                )
                            }

                            NestedCategoryItem(
                                icon = Icons.Rounded.LibraryMusic,
                                tint = NovaViolet,
                                title = "Library & Tags",
                                subtitle = "Favorites, song info, playlists, tags",
                                testTag = "menu_cat_library",
                                onClick = { currentPage = TrackMenuPage.LIBRARY_TAGS }
                            )

                            NestedCategoryItem(
                                icon = Icons.Rounded.Share,
                                tint = AuroraEmerald,
                                title = "Tools & Share",
                                subtitle = if (includeScreenshotOption) {
                                    "Cutter, ringtone, share song & screen"
                                } else {
                                    "Audio cutter, ringtone, share song"
                                },
                                testTag = "menu_cat_tools",
                                onClick = { currentPage = TrackMenuPage.TOOLS_SHARE }
                            )

                            HorizontalDivider(
                                color = CosmicBorder.copy(alpha = 0.7f),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (track != null) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onDismiss()
                                            onAction(TrackMenuAction.DELETE_PERMANENTLY)
                                        }
                                        .padding(horizontal = 6.dp, vertical = 10.dp)
                                        .testTag("menu_delete_permanently"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteForever,
                                        contentDescription = "Delete",
                                        tint = SupernovaRose,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Delete",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SupernovaRose,
                                        maxLines = 1,
                                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                    )
                                }
                            } else {
                                Text(
                                    text = "Nova Player",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StardustMuted,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 6.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Surface(
                                shape = CircleShape,
                                color = NebulaGlass,
                                border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.45f))
                            ) {
                                IconButton(
                                    onClick = {
                                        onDismiss()
                                        onAction(TrackMenuAction.ABOUT_ME)
                                    },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("menu_about_me")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = "About Me",
                                        tint = PulsarCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    TrackMenuPage.PLAYBACK_AUDIO -> {
                        SubmenuBackHeader(
                            title = "Playback & Audio",
                            onBack = { currentPage = TrackMenuPage.ROOT }
                        )
                        HorizontalDivider(color = CosmicBorder.copy(alpha = 0.7f))

                        NestedLeafItem(
                            icon = Icons.Rounded.Lyrics,
                            tint = PulsarCyan,
                            title = "Show lyrics",
                            testTag = "menu_show_lyrics",
                            onClick = {
                                onDismiss()
                                onAction(TrackMenuAction.SHOW_LYRICS)
                            }
                        )

                        val abBadge = when {
                            abRepeat.enabled && abRepeat.startMs != null && abRepeat.endMs != null ->
                                "${formatDuration(abRepeat.startMs)}–${formatDuration(abRepeat.endMs)}"
                            abRepeat.startMs != null -> "A: ${formatDuration(abRepeat.startMs)}"
                            else -> "Off"
                        }
                        NestedLeafItem(
                            icon = Icons.Rounded.Repeat,
                            tint = if (abRepeat.enabled) AuroraEmerald else StarWhite,
                            title = "A-B repeat",
                            badge = abBadge,
                            badgeActive = abRepeat.enabled,
                            testTag = "menu_ab_repeat",
                            onClick = {
                                onDismiss()
                                onAction(TrackMenuAction.AB_REPEAT)
                            }
                        )

                        val speedPitchBadge = String.format(
                            Locale.US,
                            "%.2gx • %.2gx",
                            playbackSpeed,
                            playbackPitch
                        )
                        val modifiedSpeedPitch = playbackSpeed != 1.0f || playbackPitch != 1.0f
                        NestedLeafItem(
                            icon = Icons.Rounded.Speed,
                            tint = NovaViolet,
                            title = "Play speed and Pitch",
                            badge = speedPitchBadge,
                            badgeActive = modifiedSpeedPitch,
                            testTag = "menu_speed_pitch",
                            onClick = {
                                onDismiss()
                                onAction(TrackMenuAction.SPEED_AND_PITCH)
                            }
                        )

                        val sleepBadge = when {
                            !sleepTimer.isActive -> "Off"
                            sleepTimer.endOfTrackOnly || sleepTimer.waitingForTrackEnd -> "Track end"
                            else -> formatSleepCountdown(sleepTimer.remainingMs)
                        }
                        NestedLeafItem(
                            icon = Icons.Rounded.Bedtime,
                            tint = if (sleepTimer.isActive) AuroraEmerald else NovaViolet,
                            title = "Sleep timer",
                            badge = sleepBadge,
                            badgeActive = sleepTimer.isActive,
                            testTag = "menu_sleep_timer",
                            onClick = {
                                onDismiss()
                                onAction(TrackMenuAction.SLEEP_TIMER)
                            }
                        )
                    }

                    TrackMenuPage.LIBRARY_TAGS -> {
                        SubmenuBackHeader(
                            title = "Library & Tags",
                            onBack = { currentPage = TrackMenuPage.ROOT }
                        )
                        HorizontalDivider(color = CosmicBorder.copy(alpha = 0.7f))

                        NestedLeafItem(
                            icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            tint = if (isFavorite) SupernovaRose else StarWhite,
                            title = if (isFavorite) "Remove from favorites" else "Add to favorites",
                            badge = if (isFavorite) "Saved" else null,
                            badgeActive = isFavorite,
                            testTag = "menu_toggle_favorite",
                            onClick = {
                                onDismiss()
                                onAction(TrackMenuAction.TOGGLE_FAVORITE)
                            }
                        )
                        NestedLeafItem(
                            icon = Icons.Rounded.Info,
                            tint = PulsarCyan,
                            title = "Song info",
                            testTag = "menu_song_info",
                            onClick = {
                                onDismiss()
                                onAction(TrackMenuAction.SONG_INFO)
                            }
                        )
                        NestedLeafItem(
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            tint = PulsarCyan,
                            title = "Add to playlists",
                            testTag = "menu_add_playlists",
                            onClick = {
                                onDismiss()
                                onAction(TrackMenuAction.ADD_TO_PLAYLISTS)
                            }
                        )
                        NestedLeafItem(
                            icon = Icons.Rounded.Edit,
                            tint = StarlightAmber,
                            title = "Edit tags",
                            testTag = "menu_edit_tags",
                            onClick = {
                                onDismiss()
                                onAction(TrackMenuAction.EDIT_TAGS)
                            }
                        )
                    }

                    TrackMenuPage.TOOLS_SHARE -> {
                        SubmenuBackHeader(
                            title = "Tools & Share",
                            onBack = { currentPage = TrackMenuPage.ROOT }
                        )
                        HorizontalDivider(color = CosmicBorder.copy(alpha = 0.7f))

                        NestedLeafItem(
                            icon = Icons.Rounded.ContentCut,
                            tint = PulsarCyan,
                            title = "Audio cutter",
                            testTag = "menu_audio_cutter",
                            onClick = {
                                onDismiss()
                                onAction(TrackMenuAction.AUDIO_CUTTER)
                            }
                        )
                        NestedLeafItem(
                            icon = Icons.Rounded.NotificationsActive,
                            tint = StarlightAmber,
                            title = "Set as ringtone",
                            testTag = "menu_set_ringtone",
                            onClick = {
                                onDismiss()
                                onAction(TrackMenuAction.SET_AS_RINGTONE)
                            }
                        )
                        NestedLeafItem(
                            icon = Icons.Rounded.Share,
                            tint = AuroraEmerald,
                            title = "Share song",
                            testTag = "menu_share_song",
                            onClick = {
                                onDismiss()
                                onAction(TrackMenuAction.SHARE_SONG)
                            }
                        )
                        if (includeScreenshotOption) {
                            NestedLeafItem(
                                icon = Icons.Rounded.PhotoCamera,
                                tint = NovaViolet,
                                title = "Share ScreenShot",
                                testTag = "menu_share_screenshot",
                                onClick = {
                                    onDismiss()
                                    onAction(TrackMenuAction.SHARE_SCREENSHOT)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubmenuBackHeader(
    title: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onBack)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back to main menu",
            tint = PulsarCyan,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = PulsarCyan
        )
    }
}

@Composable
private fun NestedCategoryItem(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = StarWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = StardustMuted,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = StardustMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        },
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun NestedLeafItem(
    icon: ImageVector,
    tint: Color,
    title: String,
    titleColor: Color = StarWhite,
    badge: String? = null,
    badgeActive: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = titleColor,
                    modifier = Modifier
                        .weight(1f)
                        .basicMarquee(iterations = Int.MAX_VALUE),
                    maxLines = 1
                )
                if (badge != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (badgeActive) AuroraEmerald.copy(alpha = 0.2f) else NebulaGlass
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (badgeActive) AuroraEmerald else StardustMuted,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        },
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    )
}
