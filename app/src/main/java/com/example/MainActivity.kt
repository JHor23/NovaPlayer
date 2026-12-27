package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.db.TrackEntity
import com.example.data.local.RingtoneSaveResult
import com.example.data.local.TrackActionsHelper
import com.example.ui.components.AbRepeatDialog
import com.example.ui.components.AboutMeDialog
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.AudioCutterDialog
import com.example.ui.components.DeletePermanentlyDialog
import com.example.ui.components.EditTagsDialog
import com.example.ui.components.LyricsViewerDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.QueueBottomSheet
import com.example.ui.components.RingtoneSavedDialog
import com.example.ui.components.SleepTimerDialog
import com.example.ui.components.SongInfoDialog
import com.example.ui.components.SpeedAndPitchDialog
import com.example.ui.components.TrackMenuAction
import com.example.ui.model.VisualizerScenes
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.ScenesScreen
import com.example.ui.theme.NebulaGlass
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NovaPlayerTheme
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StardustMuted
import com.example.ui.viewmodel.NovaViewModel
import com.example.ui.visualizer.StarfieldBackground
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

object NovaRoutes {
    const val NOW_PLAYING = "now_playing"
    const val SCENES = "scenes"
    const val LIBRARY = "library"
    const val EQUALIZER = "equalizer"
}

private data class NovaNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val novaNavItems = listOf(
    NovaNavItem(
        route = NovaRoutes.NOW_PLAYING,
        label = "Player",
        selectedIcon = Icons.Rounded.GraphicEq,
        unselectedIcon = Icons.Outlined.GraphicEq
    ),
    NovaNavItem(
        route = NovaRoutes.SCENES,
        label = "Scenes",
        selectedIcon = Icons.Rounded.BlurOn,
        unselectedIcon = Icons.Outlined.BlurOn
    ),
    NovaNavItem(
        route = NovaRoutes.LIBRARY,
        label = "Library",
        selectedIcon = Icons.Rounded.LibraryMusic,
        unselectedIcon = Icons.Outlined.LibraryMusic
    ),
    NovaNavItem(
        route = NovaRoutes.EQUALIZER,
        label = "Equalizer",
        selectedIcon = Icons.Rounded.Equalizer,
        unselectedIcon = Icons.Outlined.Equalizer
    )
)

data class ExternalAudioRequest(
    val uri: Uri,
    val token: Long
)

internal fun extractExternalAudioUri(intent: Intent?): Uri? {
    if (intent == null || intent.action != Intent.ACTION_VIEW) return null
    val uri = intent.data
        ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
        ?: return null
    val scheme = uri.scheme?.lowercase()
    return if (scheme == "content" || scheme == "file") uri else null
}

class MainActivity : ComponentActivity() {
    private var pendingExternalAudio by mutableStateOf<ExternalAudioRequest?>(null)
    private var nextRequestToken = 1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            enqueueExternalAudio(intent)
        }
        enableEdgeToEdge()
        setContent {
            NovaPlayerTheme {
                NovaPlayerApp(
                    externalAudioRequest = pendingExternalAudio,
                    onExternalAudioConsumed = { token ->
                        if (pendingExternalAudio?.token == token) {
                            pendingExternalAudio = null
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        enqueueExternalAudio(intent)
    }

    private fun enqueueExternalAudio(intent: Intent?) {
        val uri = extractExternalAudioUri(intent) ?: return
        pendingExternalAudio = ExternalAudioRequest(uri = uri, token = nextRequestToken++)
    }
}

@Composable
fun NovaPlayerApp(
    viewModel: NovaViewModel = viewModel(),
    externalAudioRequest: ExternalAudioRequest? = null,
    onExternalAudioConsumed: (Long) -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NovaRoutes.NOW_PLAYING

    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val spectrum by viewModel.spectrumState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val tracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val favoriteTrackIds by viewModel.favoriteTrackIds.collectAsStateWithLifecycle()
    val scanProgress by viewModel.scanProgress.collectAsStateWithLifecycle()
    val sleepTimer by viewModel.sleepTimerState.collectAsStateWithLifecycle()

    val activeScene = remember(prefs.activeSceneId) { VisualizerScenes.byId(prefs.activeSceneId) }
    var isFullscreenVisualizer by rememberSaveable { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var activeModal by remember { mutableStateOf<TrackModalState?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val rootView = LocalView.current
    val uiScope = androidx.compose.runtime.rememberCoroutineScope()

    fun handleTrackMenuAction(track: TrackEntity, action: TrackMenuAction) {
        when (action) {
            TrackMenuAction.SHOW_LYRICS -> activeModal = TrackModalState.Lyrics(track)
            TrackMenuAction.AB_REPEAT -> activeModal = TrackModalState.AbRepeat(track)
            TrackMenuAction.SPEED_AND_PITCH -> activeModal = TrackModalState.SpeedPitch
            TrackMenuAction.SLEEP_TIMER -> activeModal = TrackModalState.SleepTimer
            TrackMenuAction.TOGGLE_FAVORITE -> viewModel.toggleFavoriteTrack(track)
            TrackMenuAction.SONG_INFO -> activeModal = TrackModalState.SongInfo(track)
            TrackMenuAction.ADD_TO_PLAYLISTS -> activeModal = TrackModalState.AddToPlaylist(track)
            TrackMenuAction.EDIT_TAGS -> activeModal = TrackModalState.EditTags(track)
            TrackMenuAction.AUDIO_CUTTER -> activeModal = TrackModalState.AudioCutter(track)
            TrackMenuAction.SET_AS_RINGTONE -> {
                viewModel.saveAsRingtone(track) { saved ->
                    activeModal = TrackModalState.RingtoneSaved(saved)
                }
            }
            TrackMenuAction.SHARE_SONG -> viewModel.shareSong(track)
            TrackMenuAction.SHARE_SCREENSHOT -> viewModel.shareScreenshot(rootView)
            TrackMenuAction.DELETE_PERMANENTLY -> activeModal = TrackModalState.DeletePermanently(track)
            TrackMenuAction.ABOUT_ME -> activeModal = TrackModalState.AboutMe
        }
    }

    // Request POST_NOTIFICATIONS politely on Android 13+ after initial window sync if not already granted
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        var hasRequestedNotifications by rememberSaveable { mutableStateOf(false) }
        val notificationPermLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { /* Optional permission; playback works either way */ }
        LaunchedEffect(Unit) {
            if (!hasRequestedNotifications) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    hasRequestedNotifications = true
                    delay(850L)
                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val isExpandedWidth = LocalConfiguration.current.screenWidthDp >= 720
    val hideBottomChrome = isFullscreenVisualizer && currentRoute == NovaRoutes.NOW_PLAYING

    fun navigateToRoute(route: String) {
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(externalAudioRequest?.token) {
        val request = externalAudioRequest ?: return@LaunchedEffect
        activeModal = null
        showQueueSheet = false
        navigateToRoute(NovaRoutes.NOW_PLAYING)
        viewModel.openExternalAudioUri(request.uri)
        onExternalAudioConsumed(request.token)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        StarfieldBackground()

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                if (!hideBottomChrome && !isExpandedWidth) {
                    Column(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        if (currentRoute != NovaRoutes.NOW_PLAYING && playbackState.currentTrack != null) {
                            MiniPlayerBar(
                                playbackState = playbackState,
                                activeScene = activeScene,
                                onOpenNowPlaying = { navigateToRoute(NovaRoutes.NOW_PLAYING) },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSkipNext = viewModel::skipNext
                            )
                        }
                        NavigationBar(
                            containerColor = NebulaSurface.copy(alpha = 0.94f),
                            tonalElevation = 0.dp
                        ) {
                            novaNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToRoute(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PulsarCyan,
                                        selectedTextColor = PulsarCyan,
                                        indicatorColor = NebulaGlass,
                                        unselectedIconColor = StardustMuted,
                                        unselectedTextColor = StardustMuted
                                    ),
                                    modifier = Modifier.testTag("nav_${item.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            val railInsets = WindowInsets.navigationBars
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Start)
            val contentHorizontalInsets = WindowInsets.navigationBars
                .union(WindowInsets.displayCutout)
                .only(
                    if (isExpandedWidth && !hideBottomChrome) WindowInsetsSides.End
                    else WindowInsetsSides.Horizontal
                )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpandedWidth && !hideBottomChrome) {
                    NavigationRail(
                        containerColor = NebulaSurface.copy(alpha = 0.9f),
                        windowInsets = railInsets,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        novaNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToRoute(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(item.label, style = MaterialTheme.typography.labelSmall)
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PulsarCyan,
                                    selectedTextColor = PulsarCyan,
                                    indicatorColor = NebulaGlass,
                                    unselectedIconColor = StardustMuted,
                                    unselectedTextColor = StardustMuted
                                )
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(
                            if (hideBottomChrome) Modifier
                            else Modifier.windowInsetsPadding(contentHorizontalInsets)
                        )
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = NovaRoutes.NOW_PLAYING,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(NovaRoutes.NOW_PLAYING) {
                            NowPlayingScreen(
                                playbackState = playbackState,
                                spectrum = spectrum,
                                activeScene = activeScene,
                                autoCycleEnabled = prefs.autoCycleScenes,
                                isFullscreenVisualizer = isFullscreenVisualizer,
                                onToggleFullscreen = { isFullscreenVisualizer = !isFullscreenVisualizer },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSkipNext = viewModel::skipNext,
                                onSkipPrevious = viewModel::skipPrevious,
                                onSeekTo = viewModel::seekTo,
                                onToggleShuffle = viewModel::toggleShuffle,
                                onCycleRepeat = viewModel::cycleRepeatMode,
                                onPrevScene = { viewModel.cycleScene(forward = false) },
                                onNextScene = { viewModel.cycleScene(forward = true) },
                                onToggleAutoCycle = viewModel::toggleAutoCycle,
                                onOpenScenes = { navigateToRoute(NovaRoutes.SCENES) },
                                onOpenQueue = { showQueueSheet = true },
                                isFavorite = playbackState.currentTrack?.id?.let { it in favoriteTrackIds } == true,
                                sleepTimer = sleepTimer,
                                onToggleFavorite = viewModel::toggleFavoriteTrack,
                                onOpenSongInfo = { track -> activeModal = TrackModalState.SongInfo(track) },
                                onOpenSleepTimer = { activeModal = TrackModalState.SleepTimer },
                                onCancelSleepTimer = viewModel::cancelSleepTimer,
                                onOpenAboutMe = { activeModal = TrackModalState.AboutMe },
                                onTrackMenuAction = ::handleTrackMenuAction,
                                onOpenAbRepeat = {
                                    playbackState.currentTrack?.let {
                                        activeModal = TrackModalState.AbRepeat(it)
                                    }
                                },
                                onClearAbRepeat = viewModel::clearAbRepeat
                            )
                        }

                        composable(NovaRoutes.SCENES) {
                            ScenesScreen(
                                activeSceneId = prefs.activeSceneId,
                                autoCycleEnabled = prefs.autoCycleScenes,
                                favoriteSceneIds = prefs.favoriteSceneIds,
                                onSelectScene = { scene ->
                                    viewModel.selectScene(scene.id)
                                    navigateToRoute(NovaRoutes.NOW_PLAYING)
                                },
                                onToggleFavorite = viewModel::toggleFavoriteScene,
                                onToggleAutoCycle = viewModel::toggleAutoCycle
                            )
                        }

                        composable(NovaRoutes.LIBRARY) {
                            LibraryScreen(
                                tracks = tracks,
                                playlists = playlists,
                                currentTrackId = playbackState.currentTrack?.id,
                                isPlaying = playbackState.isPlaying,
                                scanProgress = scanProgress,
                                onPlayTrackFromList = { list, idx ->
                                    viewModel.playTrackFromList(list, idx)
                                    navigateToRoute(NovaRoutes.NOW_PLAYING)
                                },
                                onPlayPlaylist = { pl, idx ->
                                    viewModel.playPlaylist(pl, idx)
                                    navigateToRoute(NovaRoutes.NOW_PLAYING)
                                },
                                onImportAudioUris = viewModel::importAudioUris,
                                onImportAudioFolder = viewModel::importAudioFolder,
                                onDeleteTrack = viewModel::deleteTrack,
                                onCreatePlaylist = viewModel::createPlaylist,
                                onRenamePlaylist = viewModel::renamePlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onAddTrackToPlaylist = viewModel::addTrackToPlaylist,
                                onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                                abRepeat = playbackState.abRepeat,
                                playbackSpeed = playbackState.playbackSpeed,
                                playbackPitch = playbackState.playbackPitch,
                                sleepTimer = sleepTimer,
                                favoriteTrackIds = favoriteTrackIds,
                                onTrackMenuAction = ::handleTrackMenuAction
                            )
                        }

                        composable(NovaRoutes.EQUALIZER) {
                            EqualizerScreen(
                                prefs = prefs,
                                sleepTimer = sleepTimer,
                                onToggleEq = viewModel::setEqEnabled,
                                onSelectPreset = viewModel::selectEqPreset,
                                onChangeBand = viewModel::setEqBandLevel,
                                onChangeBassBoost = viewModel::setBassBoost,
                                onChangeVirtualizer = viewModel::setVirtualizer,
                                onChangeSpeed = viewModel::setPlaybackSpeed,
                                onQuickStartSleepTimer = { mins -> viewModel.startSleepTimer(mins) },
                                onOpenSleepTimer = { activeModal = TrackModalState.SleepTimer },
                                onCancelSleepTimer = viewModel::cancelSleepTimer
                            )
                        }
                    }

                    if (isExpandedWidth && !hideBottomChrome &&
                        currentRoute != NovaRoutes.NOW_PLAYING && playbackState.currentTrack != null
                    ) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            activeScene = activeScene,
                            onOpenNowPlaying = { navigateToRoute(NovaRoutes.NOW_PLAYING) },
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onSkipNext = viewModel::skipNext
                        )
                    }
                }
            }
        }
    }

    if (showQueueSheet) {
        QueueBottomSheet(
            queue = playbackState.queue,
            currentIndex = playbackState.currentIndex,
            isPlaying = playbackState.isPlaying,
            onSelectIndex = viewModel::playQueueIndex,
            onDismiss = { showQueueSheet = false }
        )
    }

    when (val modal = activeModal) {
        is TrackModalState.Lyrics -> {
            val latestTrack = tracks.firstOrNull { it.id == modal.track.id } ?: modal.track
            LyricsViewerDialog(
                track = latestTrack,
                positionMs = if (playbackState.currentTrack?.id == latestTrack.id) playbackState.positionMs else 0L,
                onLoadEmbeddedLyrics = viewModel::loadLyricsForTrack,
                onSaveLyrics = { text -> viewModel.saveTrackLyrics(latestTrack, text) },
                onSeekTo = { targetMs ->
                    if (playbackState.currentTrack?.id == latestTrack.id) {
                        viewModel.seekTo(targetMs)
                    } else {
                        viewModel.playTrackFromList(listOf(latestTrack), 0)
                        viewModel.seekTo(targetMs)
                    }
                },
                onDismiss = { activeModal = null }
            )
        }
        is TrackModalState.AbRepeat -> {
            val isSameTrack = playbackState.currentTrack?.id == modal.track.id
            if (!isSameTrack) {
                LaunchedEffect(modal.track.id) {
                    viewModel.playTrackFromList(listOf(modal.track), 0)
                }
            }
            AbRepeatDialog(
                durationMs = if (isSameTrack) playbackState.durationMs else modal.track.durationMs,
                positionMs = if (isSameTrack) playbackState.positionMs else 0L,
                abRepeat = playbackState.abRepeat,
                onMarkA = { viewModel.setAbPointA(it) },
                onMarkB = { viewModel.setAbPointB(it) },
                onApplyRange = { a, b -> viewModel.setAbRange(a, b) },
                onToggleEnabled = viewModel::toggleAbRepeat,
                onClear = viewModel::clearAbRepeat,
                onDismiss = { activeModal = null }
            )
        }
        TrackModalState.SpeedPitch -> {
            SpeedAndPitchDialog(
                currentSpeed = prefs.playbackSpeed,
                currentPitch = prefs.playbackPitch,
                onApply = viewModel::setPlaybackSpeedAndPitch,
                onDismiss = { activeModal = null }
            )
        }
        is TrackModalState.AddToPlaylist -> {
            AddToPlaylistDialog(
                track = modal.track,
                playlists = playlists,
                onSelectPlaylist = { pl ->
                    viewModel.addTrackToPlaylist(pl.playlist.id, modal.track.id, pl.playlist.name)
                    activeModal = null
                },
                onCreateNewPlaylist = {
                    activeModal = null
                    navigateToRoute(NovaRoutes.LIBRARY)
                },
                onDismiss = { activeModal = null }
            )
        }
        is TrackModalState.EditTags -> {
            val latestTrack = tracks.firstOrNull { it.id == modal.track.id } ?: modal.track
            EditTagsDialog(
                track = latestTrack,
                onSave = { title, artist, album, genre, artKey ->
                    viewModel.updateTrackTags(latestTrack, title, artist, album, genre, artKey)
                },
                onDismiss = { activeModal = null }
            )
        }
        is TrackModalState.AudioCutter -> {
            val latestTrack = tracks.firstOrNull { it.id == modal.track.id } ?: modal.track
            val actualDur = if (playbackState.currentTrack?.id == latestTrack.id && playbackState.durationMs > 0L) {
                playbackState.durationMs
            } else {
                latestTrack.durationMs
            }
            AudioCutterDialog(
                track = latestTrack,
                actualDurationMs = actualDur,
                onPreviewSegment = { startMs ->
                    if (playbackState.currentTrack?.id != latestTrack.id) {
                        viewModel.playTrackFromList(listOf(latestTrack), 0)
                    } else if (!playbackState.isPlaying) {
                        viewModel.togglePlayPause()
                    }
                    viewModel.seekTo(startMs)
                },
                onCutAndSave = { startMs, endMs, title, forRingtone, onDone ->
                    viewModel.cutAudioClip(
                        track = latestTrack,
                        startMs = startMs,
                        endMs = endMs,
                        outputTitle = title,
                        forRingtone = forRingtone
                    ) { result ->
                        onDone()
                        result.onSuccess { cut ->
                            if (forRingtone) {
                                activeModal = TrackModalState.RingtoneSaved(
                                    RingtoneSaveResult(cut.savedUri, cut.displayTitle)
                                )
                            } else {
                                uiScope.launch {
                                    snackbarHostState.showSnackbar("Saved clip \"${cut.displayTitle}\" to Library.")
                                }
                            }
                        }
                    }
                },
                onDismiss = { activeModal = null }
            )
        }
        is TrackModalState.RingtoneSaved -> {
            RingtoneSavedDialog(
                saved = modal.result,
                onOpenSoundSettings = { TrackActionsHelper.openSoundSettings(context) },
                onDismiss = { activeModal = null }
            )
        }
        is TrackModalState.DeletePermanently -> {
            DeletePermanentlyDialog(
                track = modal.track,
                onConfirmDelete = { viewModel.deleteTrackPermanently(modal.track) },
                onDismiss = { activeModal = null }
            )
        }
        is TrackModalState.SongInfo -> {
            val latestTrack = tracks.firstOrNull { it.id == modal.track.id } ?: modal.track
            SongInfoDialog(
                track = latestTrack,
                isFavorite = latestTrack.id in favoriteTrackIds,
                onToggleFavorite = { viewModel.toggleFavoriteTrack(latestTrack) },
                onSaveTags = { title, artist, album, genre, artKey ->
                    viewModel.updateTrackTags(latestTrack, title, artist, album, genre, artKey)
                },
                onDismiss = { activeModal = null }
            )
        }
        TrackModalState.SleepTimer -> {
            SleepTimerDialog(
                sleepTimer = sleepTimer,
                onStartTimer = { mins, finishTrack -> viewModel.startSleepTimer(mins, finishTrack) },
                onStartEndOfTrack = viewModel::startSleepTimerEndOfTrack,
                onExtendTimer = viewModel::extendSleepTimer,
                onCancelTimer = viewModel::cancelSleepTimer,
                onDismiss = { activeModal = null }
            )
        }
        TrackModalState.AboutMe -> {
            AboutMeDialog(
                onDismiss = { activeModal = null }
            )
        }
        null -> Unit
    }
}

private sealed interface TrackModalState {
    data class Lyrics(val track: TrackEntity) : TrackModalState
    data class AbRepeat(val track: TrackEntity) : TrackModalState
    data object SpeedPitch : TrackModalState
    data object SleepTimer : TrackModalState
    data object AboutMe : TrackModalState
    data class AddToPlaylist(val track: TrackEntity) : TrackModalState
    data class EditTags(val track: TrackEntity) : TrackModalState
    data class AudioCutter(val track: TrackEntity) : TrackModalState
    data class RingtoneSaved(val result: RingtoneSaveResult) : TrackModalState
    data class DeletePermanently(val track: TrackEntity) : TrackModalState
    data class SongInfo(val track: TrackEntity) : TrackModalState
}
