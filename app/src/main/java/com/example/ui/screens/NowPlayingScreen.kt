package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import com.example.R
import com.example.audio.AudioSpectrumFrame
import com.example.audio.PlaybackUiState
import com.example.audio.RepeatModeState
import com.example.data.db.TrackEntity
import com.example.ui.components.BpmSignalPill
import com.example.ui.components.TrackMenuAction
import com.example.ui.components.TrackNestedMenuDropdown
import com.example.ui.components.formatDuration
import com.example.ui.components.formatSleepCountdown
import com.example.ui.model.VisualizerScene
import com.example.ui.model.VisualizerScenes
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.NebulaGlass
import com.example.ui.theme.NebulaSurfaceElevated
import com.example.ui.theme.NovaViolet
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StardustMuted
import com.example.ui.theme.SupernovaRose
import com.example.ui.viewmodel.SleepTimerState
import com.example.ui.visualizer.CosmicVisualizerCanvas

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    spectrum: AudioSpectrumFrame,
    activeScene: VisualizerScene,
    autoCycleEnabled: Boolean,
    isFullscreenVisualizer: Boolean,
    onToggleFullscreen: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onPrevScene: () -> Unit,
    onNextScene: () -> Unit,
    onToggleAutoCycle: () -> Unit,
    onOpenScenes: () -> Unit,
    onOpenQueue: () -> Unit,
    isFavorite: Boolean = false,
    sleepTimer: SleepTimerState = SleepTimerState(),
    onToggleFavorite: (TrackEntity) -> Unit = {},
    onOpenSongInfo: (TrackEntity) -> Unit = {},
    onOpenSleepTimer: () -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    onOpenAboutMe: () -> Unit = {},
    onTrackMenuAction: (TrackEntity, TrackMenuAction) -> Unit = { _, _ -> },
    onOpenAbRepeat: () -> Unit = {},
    onClearAbRepeat: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (isFullscreenVisualizer) {
        BackHandler { onToggleFullscreen() }
        FullscreenCosmicStage(
            playbackState = playbackState,
            spectrum = spectrum,
            activeScene = activeScene,
            autoCycleEnabled = autoCycleEnabled,
            onExitFullscreen = onToggleFullscreen,
            onTogglePlayPause = onTogglePlayPause,
            onSkipNext = onSkipNext,
            onSkipPrevious = onSkipPrevious,
            onNextScene = onNextScene,
            onToggleAutoCycle = onToggleAutoCycle,
            modifier = modifier
        )
        return
    }

    val currentTrack = playbackState.currentTrack
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var showMoreMenu by remember { mutableStateOf(false) }

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val liveFraction = (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val displayedFraction = if (isScrubbing) scrubFraction else liveFraction
    val displayedPositionMs = if (isScrubbing) (scrubFraction * durationMs).toLong() else playbackState.positionMs

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isLandscapeCompact = maxWidth > maxHeight && maxWidth >= 520.dp && maxHeight < 560.dp
        val compactHeight = maxHeight < 710.dp

        if (isLandscapeCompact) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NowPlayingTopBar(
                    currentTrack = currentTrack,
                    playbackState = playbackState,
                    spectrum = spectrum,
                    activeScene = activeScene,
                    isFavorite = isFavorite,
                    sleepTimer = sleepTimer,
                    showMoreMenu = showMoreMenu,
                    onShowMoreMenuChange = { showMoreMenu = it },
                    onOpenQueue = onOpenQueue,
                    onOpenAboutMe = onOpenAboutMe,
                    onTrackMenuAction = onTrackMenuAction
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left pane: full-height visualizer stage
                    VisualizerStageCard(
                        activeScene = activeScene,
                        spectrum = spectrum,
                        isPlaying = playbackState.isPlaying,
                        autoCycleEnabled = autoCycleEnabled,
                        onOpenScenes = onOpenScenes,
                        onToggleFullscreen = onToggleFullscreen,
                        onPrevScene = onPrevScene,
                        onNextScene = onNextScene,
                        onToggleAutoCycle = onToggleAutoCycle,
                        compactOverlay = true,
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                    )

                    // Right pane: track details, sleep timer / A-B pills, seek bar, and transport deck
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TrackTitleRow(
                            currentTrack = currentTrack,
                            isFavorite = isFavorite,
                            onOpenSongInfo = onOpenSongInfo,
                            onToggleFavorite = onToggleFavorite
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        UtilityPillsRow(
                            playbackState = playbackState,
                            sleepTimer = sleepTimer,
                            onOpenSleepTimer = onOpenSleepTimer,
                            onCancelSleepTimer = onCancelSleepTimer,
                            onOpenAbRepeat = onOpenAbRepeat,
                            onClearAbRepeat = onClearAbRepeat
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        SeekBarSection(
                            displayedFraction = displayedFraction,
                            displayedPositionMs = displayedPositionMs,
                            totalDurationMs = playbackState.durationMs,
                            activeColor = activeScene.primaryColor,
                            onValueChange = { value ->
                                isScrubbing = true
                                scrubFraction = value
                            },
                            onValueChangeFinished = {
                                isScrubbing = false
                                onSeekTo((scrubFraction * durationMs).toLong())
                            }
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        TransportDeckRow(
                            playbackState = playbackState,
                            activeScene = activeScene,
                            skipButtonSize = 50.dp,
                            playButtonSize = 60.dp,
                            onToggleShuffle = onToggleShuffle,
                            onSkipPrevious = onSkipPrevious,
                            onTogglePlayPause = onTogglePlayPause,
                            onSkipNext = onSkipNext,
                            onCycleRepeat = onCycleRepeat
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = if (compactHeight) 18.dp else 26.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NowPlayingTopBar(
                    currentTrack = currentTrack,
                    playbackState = playbackState,
                    spectrum = spectrum,
                    activeScene = activeScene,
                    isFavorite = isFavorite,
                    sleepTimer = sleepTimer,
                    showMoreMenu = showMoreMenu,
                    onShowMoreMenuChange = { showMoreMenu = it },
                    onOpenQueue = onOpenQueue,
                    onOpenAboutMe = onOpenAboutMe,
                    onTrackMenuAction = onTrackMenuAction
                )

                Spacer(modifier = Modifier.height(if (compactHeight) 6.dp else 12.dp))

                VisualizerStageCard(
                    activeScene = activeScene,
                    spectrum = spectrum,
                    isPlaying = playbackState.isPlaying,
                    autoCycleEnabled = autoCycleEnabled,
                    onOpenScenes = onOpenScenes,
                    onToggleFullscreen = onToggleFullscreen,
                    onPrevScene = onPrevScene,
                    onNextScene = onNextScene,
                    onToggleAutoCycle = onToggleAutoCycle,
                    compactOverlay = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .heightIn(min = 148.dp)
                )

                Spacer(modifier = Modifier.height(if (compactHeight) 10.dp else 14.dp))

                TrackTitleRow(
                    currentTrack = currentTrack,
                    isFavorite = isFavorite,
                    onOpenSongInfo = onOpenSongInfo,
                    onToggleFavorite = onToggleFavorite
                )

                Spacer(modifier = Modifier.height(if (compactHeight) 6.dp else 10.dp))

                UtilityPillsRow(
                    playbackState = playbackState,
                    sleepTimer = sleepTimer,
                    onOpenSleepTimer = onOpenSleepTimer,
                    onCancelSleepTimer = onCancelSleepTimer,
                    onOpenAbRepeat = onOpenAbRepeat,
                    onClearAbRepeat = onClearAbRepeat
                )

                SeekBarSection(
                    displayedFraction = displayedFraction,
                    displayedPositionMs = displayedPositionMs,
                    totalDurationMs = playbackState.durationMs,
                    activeColor = activeScene.primaryColor,
                    onValueChange = { value ->
                        isScrubbing = true
                        scrubFraction = value
                    },
                    onValueChangeFinished = {
                        isScrubbing = false
                        onSeekTo((scrubFraction * durationMs).toLong())
                    }
                )

                Spacer(modifier = Modifier.height(if (compactHeight) 4.dp else 8.dp))

                TransportDeckRow(
                    playbackState = playbackState,
                    activeScene = activeScene,
                    skipButtonSize = 54.dp,
                    playButtonSize = if (compactHeight) 64.dp else 70.dp,
                    onToggleShuffle = onToggleShuffle,
                    onSkipPrevious = onSkipPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipNext = onSkipNext,
                    onCycleRepeat = onCycleRepeat
                )
            }
        }
    }
}

@Composable
private fun NowPlayingTopBar(
    currentTrack: TrackEntity?,
    playbackState: PlaybackUiState,
    spectrum: AudioSpectrumFrame,
    activeScene: VisualizerScene,
    isFavorite: Boolean,
    sleepTimer: SleepTimerState,
    showMoreMenu: Boolean,
    onShowMoreMenuChange: (Boolean) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenAboutMe: () -> Unit,
    onTrackMenuAction: (TrackEntity, TrackMenuAction) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(activeScene.primaryColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "NOVA PLAYER",
                style = MaterialTheme.typography.labelLarge,
                color = StarWhite
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            BpmSignalPill(
                bpm = spectrum.bpm,
                isPlaying = playbackState.isPlaying,
                spectrum = spectrum
            )
            IconButton(
                onClick = onOpenQueue,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("queue_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlaylistPlay,
                    contentDescription = "Open playback queue",
                    tint = StarWhite
                )
            }
            Box {
                IconButton(
                    onClick = { onShowMoreMenuChange(true) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("now_playing_more_menu")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More track options",
                        tint = StarWhite
                    )
                }
                TrackNestedMenuDropdown(
                    expanded = showMoreMenu,
                    track = currentTrack,
                    isFavorite = isFavorite,
                    abRepeat = playbackState.abRepeat,
                    playbackSpeed = playbackState.playbackSpeed,
                    playbackPitch = playbackState.playbackPitch,
                    sleepTimer = sleepTimer,
                    includePlaybackOptions = true,
                    includeScreenshotOption = true,
                    onDismiss = { onShowMoreMenuChange(false) },
                    onAction = { action ->
                        if (action == TrackMenuAction.ABOUT_ME) {
                            onOpenAboutMe()
                        } else {
                            currentTrack?.let { onTrackMenuAction(it, action) }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun VisualizerStageCard(
    activeScene: VisualizerScene,
    spectrum: AudioSpectrumFrame,
    isPlaying: Boolean,
    autoCycleEnabled: Boolean,
    onOpenScenes: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onPrevScene: () -> Unit,
    onNextScene: () -> Unit,
    onToggleAutoCycle: () -> Unit,
    compactOverlay: Boolean,
    modifier: Modifier = Modifier
) {
    val overlayPadH = if (compactOverlay) 10.dp else 12.dp
    val overlayPadV = if (compactOverlay) 8.dp else 10.dp

    Surface(
        modifier = modifier.testTag("visualizer_stage"),
        shape = RoundedCornerShape(if (compactOverlay) 24.dp else 28.dp),
        color = SpaceVoid,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    activeScene.primaryColor.copy(alpha = 0.65f),
                    CosmicBorder,
                    activeScene.secondaryColor.copy(alpha = 0.65f)
                )
            )
        ),
        tonalElevation = 8.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CosmicVisualizerCanvas(
                scene = activeScene,
                spectrum = spectrum,
                isPlaying = isPlaying,
                centerYBias = if (compactOverlay) 0.5f else 0.46f,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onNextScene)
            )

            // Top overlay: Scene indicator & Fullscreen toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = overlayPadH, vertical = overlayPadV),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable(onClick = onOpenScenes)
                        .testTag("scene_badge_button"),
                    shape = CircleShape,
                    color = SpaceVoid.copy(alpha = 0.68f),
                    border = BorderStroke(1.dp, CosmicBorder.copy(alpha = 0.8f))
                ) {
                    Text(
                        text = "SCENE ${activeScene.index} OF ${VisualizerScenes.all.size} • ${activeScene.name.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StarWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = SpaceVoid.copy(alpha = 0.68f),
                    border = BorderStroke(1.dp, CosmicBorder.copy(alpha = 0.8f))
                ) {
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("fullscreen_visualizer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = "Expand visualizer",
                            tint = StarWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Bottom overlay: Prev/Next Scene + AUTO pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = overlayPadH, vertical = overlayPadV),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = SpaceVoid.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, CosmicBorder)
                    ) {
                        IconButton(
                            onClick = onPrevScene,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("prev_scene_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous visualizer scene",
                                tint = StarWhite
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = SpaceVoid.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, CosmicBorder)
                    ) {
                        IconButton(
                            onClick = onNextScene,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("next_scene_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next visualizer scene",
                                tint = StarWhite
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier = Modifier
                        .clickable(onClick = onToggleAutoCycle)
                        .testTag("auto_scene_pill"),
                    shape = CircleShape,
                    color = if (autoCycleEnabled) {
                        AuroraEmerald.copy(alpha = 0.22f)
                    } else {
                        SpaceVoid.copy(alpha = 0.68f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (autoCycleEnabled) AuroraEmerald else CosmicBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (autoCycleEnabled) AuroraEmerald else StardustMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "AUTO",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (autoCycleEnabled) AuroraEmerald else StarWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackTitleRow(
    currentTrack: TrackEntity?,
    isFavorite: Boolean,
    onOpenSongInfo: (TrackEntity) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { currentTrack?.let(onOpenSongInfo) },
            enabled = currentTrack != null,
            modifier = Modifier
                .size(48.dp)
                .testTag("now_playing_song_info_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "Song info",
                tint = if (currentTrack != null) PulsarCyan else StardustMuted
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = currentTrack?.title ?: "No Track Selected",
                style = MaterialTheme.typography.headlineSmall,
                color = StarWhite,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
            )
            Spacer(modifier = Modifier.height(4.dp))
            val displayAlbum = currentTrack?.album?.trim()
                ?.takeIf { it.isNotEmpty() && !it.equals("Local Library", ignoreCase = true) }
            Text(
                text = when {
                    currentTrack == null -> "Import local audio files in Library"
                    displayAlbum != null -> "${currentTrack.artist} • $displayAlbum"
                    else -> currentTrack.artist
                },
                style = MaterialTheme.typography.bodyMedium,
                color = StardustMuted,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
            )
        }
        IconButton(
            onClick = { currentTrack?.let(onToggleFavorite) },
            enabled = currentTrack != null,
            modifier = Modifier
                .size(48.dp)
                .testTag("now_playing_favorite_button")
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                tint = if (isFavorite) SupernovaRose else StardustMuted
            )
        }
    }
}

@Composable
private fun UtilityPillsRow(
    playbackState: PlaybackUiState,
    sleepTimer: SleepTimerState,
    onOpenSleepTimer: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    onOpenAbRepeat: () -> Unit,
    onClearAbRepeat: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpenSleepTimer)
                .testTag("now_playing_sleep_timer_pill"),
            shape = CircleShape,
            color = if (sleepTimer.isActive) NovaViolet.copy(alpha = 0.22f) else NebulaSurfaceElevated.copy(alpha = 0.78f),
            border = BorderStroke(
                1.dp,
                if (sleepTimer.isActive) NovaViolet else CosmicBorder
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = "Sleep timer",
                    tint = if (sleepTimer.isActive) NovaViolet else StardustMuted,
                    modifier = Modifier.size(14.dp)
                )
                val sleepLabel = when {
                    !sleepTimer.isActive -> "Sleep Timer"
                    sleepTimer.endOfTrackOnly || sleepTimer.waitingForTrackEnd -> "Track End"
                    else -> formatSleepCountdown(sleepTimer.remainingMs)
                }
                Text(
                    text = sleepLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (sleepTimer.isActive) StarWhite else StardustMuted,
                    maxLines = 1,
                    softWrap = false
                )
                if (sleepTimer.isActive) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel sleep timer",
                        tint = StardustMuted,
                        modifier = Modifier
                            .size(15.dp)
                            .clickable(onClick = onCancelSleepTimer)
                    )
                }
            }
        }

        AnimatedVisibility(visible = playbackState.abRepeat.startMs != null) {
            val ab = playbackState.abRepeat
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenAbRepeat)
                    .testTag("ab_repeat_status_pill"),
                shape = CircleShape,
                color = if (ab.enabled) AuroraEmerald.copy(alpha = 0.16f) else NebulaSurfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (ab.enabled) AuroraEmerald.copy(alpha = 0.7f) else CosmicBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        tint = if (ab.enabled) AuroraEmerald else StardustMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    val startLabel = formatDuration(ab.startMs ?: 0L)
                    val endLabel = ab.endMs?.let { formatDuration(it) } ?: "..."
                    Text(
                        text = "A $startLabel ⇄ B $endLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ab.enabled) AuroraEmerald else StarWhite,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear A-B repeat",
                        tint = StardustMuted,
                        modifier = Modifier
                            .size(15.dp)
                            .clickable(onClick = onClearAbRepeat)
                    )
                }
            }
        }
    }
}

@Composable
private fun SeekBarSection(
    displayedFraction: Float,
    displayedPositionMs: Long,
    totalDurationMs: Long,
    activeColor: Color,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = displayedFraction,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            colors = SliderDefaults.colors(
                thumbColor = StarWhite,
                activeTrackColor = activeColor,
                inactiveTrackColor = CosmicBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("seek_slider")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(displayedPositionMs),
                style = MaterialTheme.typography.labelMedium,
                color = StardustMuted
            )
            Text(
                text = formatDuration(totalDurationMs),
                style = MaterialTheme.typography.labelMedium,
                color = StardustMuted
            )
        }
    }
}

@Composable
private fun TransportDeckRow(
    playbackState: PlaybackUiState,
    activeScene: VisualizerScene,
    skipButtonSize: Dp,
    playButtonSize: Dp,
    onToggleShuffle: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleRepeat: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onToggleShuffle,
            modifier = Modifier
                .size(48.dp)
                .testTag("shuffle_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = stringResource(R.string.cd_shuffle),
                tint = if (playbackState.shuffleEnabled) PulsarCyan else StardustMuted
            )
        }

        Surface(
            shape = CircleShape,
            color = NebulaSurfaceElevated,
            border = BorderStroke(1.dp, CosmicBorder)
        ) {
            IconButton(
                onClick = onSkipPrevious,
                modifier = Modifier
                    .size(skipButtonSize)
                    .testTag("previous_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.cd_previous),
                    tint = StarWhite,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // Luminous Nova Play/Pause Orb
        Box(
            modifier = Modifier
                .size(playButtonSize)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(activeScene.primaryColor, NovaViolet)
                    )
                )
                .clickable(onClick = onTogglePlayPause)
                .testTag("play_pause_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.cd_play_pause),
                tint = StarWhite,
                modifier = Modifier.size(34.dp)
            )
        }

        Surface(
            shape = CircleShape,
            color = NebulaSurfaceElevated,
            border = BorderStroke(1.dp, CosmicBorder)
        ) {
            IconButton(
                onClick = onSkipNext,
                modifier = Modifier
                    .size(skipButtonSize)
                    .testTag("next_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.cd_next),
                    tint = StarWhite,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        var repeatFeedbackTrigger by remember { mutableIntStateOf(0) }
        val repeatBubbleState = remember { MutableTransitionState(false) }
        val bubbleOffsetY = with(LocalDensity.current) { (-38).dp.roundToPx() }
        val bubbleEndInsetX = with(LocalDensity.current) { (-8).dp.roundToPx() }

        LaunchedEffect(repeatFeedbackTrigger) {
            if (repeatFeedbackTrigger > 0) {
                repeatBubbleState.targetState = true
                delay(1800L)
                repeatBubbleState.targetState = false
            }
        }

        val (repeatIcon, repeatTint, repeatLabel) = when (playbackState.repeatMode) {
            RepeatModeState.OFF -> Triple(Icons.Rounded.Repeat, StardustMuted, "Repeat Off")
            RepeatModeState.ALL -> Triple(Icons.Rounded.Repeat, PulsarCyan, "Repeat All")
            RepeatModeState.ONE -> Triple(Icons.Rounded.RepeatOne, AuroraEmerald, "Repeat One")
        }

        Box(contentAlignment = Alignment.Center) {
            IconButton(
                onClick = {
                    onCycleRepeat()
                    repeatFeedbackTrigger++
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("repeat_button")
            ) {
                Icon(
                    imageVector = repeatIcon,
                    contentDescription = stringResource(R.string.cd_repeat),
                    tint = repeatTint
                )
            }

            if (repeatBubbleState.currentState || repeatBubbleState.targetState) {
                Popup(
                    alignment = Alignment.TopEnd,
                    offset = IntOffset(bubbleEndInsetX, bubbleOffsetY),
                    properties = PopupProperties(focusable = false)
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visibleState = repeatBubbleState,
                        enter = fadeIn(tween(140)) +
                            slideInVertically(tween(180)) { it / 2 } +
                            scaleIn(initialScale = 0.9f, animationSpec = tween(180)),
                        exit = fadeOut(tween(220)) +
                            slideOutVertically(tween(220)) { it / 3 } +
                            scaleOut(targetScale = 0.92f, animationSpec = tween(220))
                    ) {
                        Surface(
                            modifier = Modifier.testTag("repeat_mode_bubble"),
                            shape = CircleShape,
                            color = NebulaSurfaceElevated.copy(alpha = 0.96f),
                            border = BorderStroke(
                                1.dp,
                                if (playbackState.repeatMode == RepeatModeState.OFF) {
                                    CosmicBorder
                                } else {
                                    repeatTint.copy(alpha = 0.75f)
                                }
                            ),
                            shadowElevation = 10.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = repeatIcon,
                                    contentDescription = null,
                                    tint = repeatTint,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = repeatLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StarWhite,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-bleed Cinema / Minimal cosmic mode with adaptive portrait & landscape HUD.
 */
@Composable
private fun FullscreenCosmicStage(
    playbackState: PlaybackUiState,
    spectrum: AudioSpectrumFrame,
    activeScene: VisualizerScene,
    autoCycleEnabled: Boolean,
    onExitFullscreen: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onNextScene: () -> Unit,
    onToggleAutoCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscapeCompact = maxWidth > maxHeight && maxHeight < 560.dp

        CosmicVisualizerCanvas(
            scene = activeScene,
            spectrum = spectrum,
            isPlaying = playbackState.isPlaying,
            centerYBias = if (isLandscapeCompact) 0.45f else 0.35f,
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onNextScene)
        )

        // Subtle lower scrim so track info & controls remain legible above bright scenes
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isLandscapeCompact) 140.dp else 340.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            SpaceVoid.copy(alpha = 0.62f),
                            SpaceVoid.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        // Top HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(
                    WindowInsets.statusBars
                        .union(WindowInsets.navigationBars)
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .padding(horizontal = 20.dp, vertical = if (isLandscapeCompact) 10.dp else 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = SpaceVoid.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, CosmicBorder)
            ) {
                IconButton(
                    onClick = onExitFullscreen,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("exit_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloseFullscreen,
                        contentDescription = "Exit fullscreen visualizer",
                        tint = StarWhite
                    )
                }
            }

            BpmSignalPill(
                bpm = spectrum.bpm,
                isPlaying = playbackState.isPlaying,
                spectrum = spectrum
            )
        }

        val bottomHudInsets = WindowInsets.navigationBars
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

        if (isLandscapeCompact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(bottomHudInsets)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 16.dp)
                ) {
                    Text(
                        text = "▶ ${track?.title?.uppercase() ?: "COSMIC DRIFT '95"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = AuroraEmerald,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = activeScene.name.uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = StarWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "SCENE ${activeScene.index} OF ${VisualizerScenes.all.size}" +
                            if (autoCycleEnabled) " • AUTO" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = StardustMuted
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = NebulaGlass.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, CosmicBorder)
                    ) {
                        IconButton(
                            onClick = onSkipPrevious,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FastRewind,
                                contentDescription = stringResource(R.string.cd_previous),
                                tint = StarWhite,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(activeScene.primaryColor, NovaViolet)))
                            .clickable(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = StarWhite,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = NebulaGlass.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, CosmicBorder)
                    ) {
                        IconButton(
                            onClick = onSkipNext,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FastForward,
                                contentDescription = stringResource(R.string.cd_next),
                                tint = StarWhite,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.clickable(onClick = onToggleAutoCycle),
                        shape = CircleShape,
                        color = if (autoCycleEnabled) AuroraEmerald.copy(alpha = 0.22f) else NebulaGlass.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, if (autoCycleEnabled) AuroraEmerald else CosmicBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (autoCycleEnabled) AuroraEmerald else StardustMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "AUTO",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (autoCycleEnabled) AuroraEmerald else StarWhite
                            )
                        }
                    }
                }
            }
        } else {
            // Center-bottom floating minimal HUD raised cleanly above system navigation bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(bottomHudInsets)
                    .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "▶ ${track?.title?.uppercase() ?: "COSMIC DRIFT '95"}",
                    style = MaterialTheme.typography.labelLarge,
                    color = AuroraEmerald,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = activeScene.name.uppercase(),
                    style = MaterialTheme.typography.displaySmall,
                    color = StarWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "SCENE ${activeScene.index} OF ${VisualizerScenes.all.size}" +
                        if (autoCycleEnabled) " • AUTO" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = StardustMuted
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = NebulaGlass.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, CosmicBorder)
                    ) {
                        IconButton(
                            onClick = onSkipPrevious,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FastRewind,
                                contentDescription = stringResource(R.string.cd_previous),
                                tint = StarWhite,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(activeScene.primaryColor, NovaViolet)))
                            .clickable(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = StarWhite,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = NebulaGlass.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, CosmicBorder)
                    ) {
                        IconButton(
                            onClick = onSkipNext,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FastForward,
                                contentDescription = stringResource(R.string.cd_next),
                                tint = StarWhite,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier.clickable(onClick = onToggleAutoCycle),
                    shape = CircleShape,
                    color = if (autoCycleEnabled) AuroraEmerald.copy(alpha = 0.22f) else NebulaGlass.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, if (autoCycleEnabled) AuroraEmerald else CosmicBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (autoCycleEnabled) AuroraEmerald else StardustMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "AUTO",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (autoCycleEnabled) AuroraEmerald else StarWhite
                        )
                    }
                }
            }
        }
    }
}
