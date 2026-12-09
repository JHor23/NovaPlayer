package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.AbRepeatState
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistWithTracks
import com.example.data.db.TrackEntity
import com.example.data.local.FolderScanProgress
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.TrackMenuAction
import com.example.ui.components.TrackNestedMenuDropdown
import com.example.ui.components.formatDuration
import com.example.ui.model.LibraryFilterCategory
import com.example.ui.model.LibraryFilterEngine
import com.example.ui.model.LibraryGroupItem
import com.example.ui.model.LibrarySortOrder
import com.example.ui.model.artworkDrawableForKey
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.NebulaGlass
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NebulaSurfaceElevated
import com.example.ui.theme.NovaViolet
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StardustMuted
import com.example.ui.theme.SupernovaRose
import com.example.ui.viewmodel.SleepTimerState

@Composable
fun LibraryScreen(
    tracks: List<TrackEntity>,
    playlists: List<PlaylistWithTracks>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    scanProgress: FolderScanProgress = FolderScanProgress(),
    onPlayTrackFromList: (List<TrackEntity>, Int) -> Unit,
    onPlayPlaylist: (PlaylistWithTracks, Int) -> Unit,
    onImportAudioUris: (List<Uri>) -> Unit,
    onImportAudioFolder: (Uri?) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit,
    onCreatePlaylist: (String, String, String) -> Unit,
    onRenamePlaylist: (PlaylistEntity, String, String) -> Unit,
    onDeletePlaylist: (PlaylistEntity) -> Unit,
    onAddTrackToPlaylist: (Long, Long, String) -> Unit,
    onRemoveTrackFromPlaylist: (Long, Long) -> Unit,
    abRepeat: AbRepeatState = AbRepeatState(),
    playbackSpeed: Float = 1.0f,
    playbackPitch: Float = 1.0f,
    sleepTimer: SleepTimerState = SleepTimerState(),
    favoriteTrackIds: Set<Long> = emptySet(),
    onTrackMenuAction: (TrackEntity, TrackMenuAction) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var selectedSegment by remember { mutableIntStateOf(0) } // 0 = Tracks, 1 = Playlists
    var filterCategory by remember { mutableStateOf(LibraryFilterCategory.ALL) }
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }
    var selectedGroupLabel by remember { mutableStateOf<String?>(null) }
    var sortOrder by remember { mutableStateOf(LibrarySortOrder.RECENT) }
    var showSortMenu by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchOpen by remember { mutableStateOf(false) }
    var showImportMenu by remember { mutableStateOf(false) }
    var openedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var trackForPlaylistDialog by remember { mutableStateOf<TrackEntity?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var showAddTracksSheetForPlaylist by remember { mutableStateOf<PlaylistWithTracks?>(null) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isSearchOpen) {
        if (isSearchOpen) {
            searchFocusRequester.requestFocus()
        }
    }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportAudioUris(uris)
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        onImportAudioFolder(treeUri)
    }

    val openedPlaylist = playlists.firstOrNull { it.playlist.id == openedPlaylistId }
    if (openedPlaylist != null) {
        BackHandler { openedPlaylistId = null }
        PlaylistDetailView(
            playlistWithTracks = openedPlaylist,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBack = { openedPlaylistId = null },
            onPlayAll = { onPlayPlaylist(openedPlaylist, 0) },
            onPlayTrack = { idx -> onPlayPlaylist(openedPlaylist, idx) },
            onOpenAddTracks = { showAddTracksSheetForPlaylist = openedPlaylist },
            onRemoveTrack = { trackId -> onRemoveTrackFromPlaylist(openedPlaylist.playlist.id, trackId) },
            onEditPlaylist = { editingPlaylist = openedPlaylist.playlist },
            modifier = modifier
        )
    } else {
        val isGroupingMode = filterCategory in setOf(
            LibraryFilterCategory.ARTIST,
            LibraryFilterCategory.ALBUM,
            LibraryFilterCategory.GENRE,
            LibraryFilterCategory.YEAR
        )

        if (selectedSegment == 0 && selectedGroupKey != null) {
            BackHandler {
                selectedGroupKey = null
                selectedGroupLabel = null
            }
        } else if (selectedSegment == 0 && filterCategory != LibraryFilterCategory.ALL) {
            BackHandler {
                filterCategory = LibraryFilterCategory.ALL
                selectedGroupKey = null
                selectedGroupLabel = null
            }
        }

        val groupItems = remember(tracks, filterCategory, searchQuery) {
            LibraryFilterEngine.buildGroups(
                tracks = tracks,
                category = filterCategory,
                searchQuery = searchQuery
            )
        }

        val filteredTracks = remember(
            tracks,
            filterCategory,
            selectedGroupKey,
            favoriteTrackIds,
            searchQuery,
            sortOrder
        ) {
            LibraryFilterEngine.filterAndSortTracks(
                tracks = tracks,
                category = filterCategory,
                selectedGroupKey = selectedGroupKey,
                favoriteTrackIds = favoriteTrackIds,
                searchQuery = searchQuery,
                sortOrder = sortOrder
            )
        }

        val filteredPlaylists = remember(playlists, searchQuery) {
            if (searchQuery.isBlank()) playlists
            else playlists.filter {
                it.playlist.name.contains(searchQuery, ignoreCase = true) ||
                    it.playlist.description.contains(searchQuery, ignoreCase = true)
            }
        }

        BoxWithConstraints(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val wideControlsRow = maxWidth >= 430.dp
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp)
            ) {
                // Row 1: Compact Header + Search Toggle + Import Menu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cosmic Library",
                            style = MaterialTheme.typography.titleLarge,
                            color = StarWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${tracks.size} tracks • ${playlists.size} playlists",
                            style = MaterialTheme.typography.labelMedium,
                            color = StardustMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val searchActive = isSearchOpen || searchQuery.isNotEmpty()
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clickable {
                                    if (isSearchOpen && searchQuery.isEmpty()) {
                                        isSearchOpen = false
                                    } else {
                                        isSearchOpen = !isSearchOpen
                                    }
                                }
                                .testTag("toggle_search_button"),
                            shape = CircleShape,
                            color = if (searchActive) NebulaGlass else NebulaSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (searchActive) PulsarCyan.copy(alpha = 0.8f) else CosmicBorder
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = if (searchActive) "Hide search" else "Search library",
                                    tint = if (searchActive) PulsarCyan else StardustMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Box {
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { showImportMenu = true }
                                    .testTag("import_menu_button"),
                                shape = RoundedCornerShape(19.dp),
                                color = NebulaSurfaceElevated,
                                border = BorderStroke(1.dp, NovaViolet.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = PulsarCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (scanProgress.isScanning) "Scanning" else "Import",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = StarWhite,
                                        maxLines = 1
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showImportMenu,
                                onDismissRequest = { showImportMenu = false },
                                containerColor = NebulaSurfaceElevated,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CosmicBorder)
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = "Import Files",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = StarWhite
                                            )
                                            Text(
                                                text = "Pick MP3, FLAC, WAV, or M4A",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StardustMuted
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.AudioFile,
                                            contentDescription = null,
                                            tint = PulsarCyan
                                        )
                                    },
                                    onClick = {
                                        showImportMenu = false
                                        audioFilePicker.launch(arrayOf("audio/*"))
                                    },
                                    modifier = Modifier.testTag("import_files_button")
                                )
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = if (scanProgress.isScanning) "Scanning Folder..." else "Scan Folder",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = StarWhite
                                            )
                                            Text(
                                                text = "Recursively add all audio in folder",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StardustMuted
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.FolderOpen,
                                            contentDescription = null,
                                            tint = NovaViolet
                                        )
                                    },
                                    enabled = !scanProgress.isScanning,
                                    onClick = {
                                        showImportMenu = false
                                        folderPicker.launch(null)
                                    },
                                    modifier = Modifier.testTag("scan_folder_button")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Row 2: Segment Switcher + Unified Filter/Sort Menu + Play / Shuffle / New Playlist Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NebulaSurfaceElevated,
                        border = BorderStroke(1.dp, CosmicBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            listOf("Tracks", "Playlists").forEachIndexed { idx, label ->
                                val selected = selectedSegment == idx
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedSegment = idx }
                                        .testTag(if (idx == 0) "tab_tracks" else "tab_playlists"),
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (selected) NebulaGlass else NebulaSurfaceElevated
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) PulsarCyan else StardustMuted,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    if (selectedSegment == 0) {
                        val hasCustomFilter = filterCategory != LibraryFilterCategory.ALL
                        val hasCustomSort = sortOrder != LibrarySortOrder.RECENT
                        val filterSortLabel = when {
                            hasCustomFilter && selectedGroupLabel != null -> selectedGroupLabel!!
                            hasCustomFilter -> filterCategory.label
                            hasCustomSort -> sortOrder.label
                            else -> "Filter"
                        }

                        Box {
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { showSortMenu = true }
                                    .testTag("library_filter_sort_button"),
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    hasCustomFilter -> PulsarCyan.copy(alpha = 0.2f)
                                    hasCustomSort -> NovaViolet.copy(alpha = 0.22f)
                                    else -> NebulaSurfaceElevated
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        hasCustomFilter -> PulsarCyan
                                        hasCustomSort -> NovaViolet
                                        else -> CosmicBorder
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Filter and sort tracks",
                                        tint = when {
                                            hasCustomFilter -> PulsarCyan
                                            hasCustomSort -> NovaViolet
                                            else -> StarWhite
                                        },
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = filterSortLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (hasCustomFilter) PulsarCyan else StarWhite,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 92.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                containerColor = NebulaSurfaceElevated,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, CosmicBorder),
                                modifier = Modifier
                                    .widthIn(min = 248.dp, max = 296.dp)
                                    .heightIn(max = 460.dp)
                                    .testTag("library_filter_sort_menu")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "FILTER BY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StardustMuted
                                    )
                                    if (hasCustomFilter || hasCustomSort) {
                                        Text(
                                            text = "Reset",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PulsarCyan,
                                            modifier = Modifier.clickable {
                                                filterCategory = LibraryFilterCategory.ALL
                                                selectedGroupKey = null
                                                selectedGroupLabel = null
                                                sortOrder = LibrarySortOrder.RECENT
                                                showSortMenu = false
                                            }
                                        )
                                    }
                                }

                                LibraryFilterCategory.entries.forEach { cat ->
                                    val isSelected = filterCategory == cat
                                    val catIcon = when (cat) {
                                        LibraryFilterCategory.ALL -> Icons.Rounded.MusicNote
                                        LibraryFilterCategory.ARTIST -> Icons.Rounded.Person
                                        LibraryFilterCategory.ALBUM -> Icons.Rounded.Album
                                        LibraryFilterCategory.GENRE -> Icons.Rounded.Category
                                        LibraryFilterCategory.MOST_PLAYED -> Icons.Rounded.BarChart
                                        LibraryFilterCategory.RECENTLY_PLAYED -> Icons.Rounded.History
                                        LibraryFilterCategory.FAVORITES -> Icons.Rounded.Favorite
                                        LibraryFilterCategory.YEAR -> Icons.Rounded.CalendarMonth
                                    }
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                imageVector = catIcon,
                                                contentDescription = null,
                                                tint = when {
                                                    cat == LibraryFilterCategory.FAVORITES -> SupernovaRose
                                                    isSelected -> PulsarCyan
                                                    else -> StardustMuted
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        text = {
                                            Text(
                                                text = if (cat == LibraryFilterCategory.ALL) "All Tracks" else cat.label,
                                                color = if (isSelected) PulsarCyan else StarWhite,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        },
                                        trailingIcon = {
                                            when {
                                                isSelected -> Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = PulsarCyan,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                cat == LibraryFilterCategory.FAVORITES && favoriteTrackIds.isNotEmpty() -> Text(
                                                    text = "${favoriteTrackIds.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StardustMuted
                                                )
                                                cat in setOf(
                                                    LibraryFilterCategory.ARTIST,
                                                    LibraryFilterCategory.ALBUM,
                                                    LibraryFilterCategory.GENRE,
                                                    LibraryFilterCategory.YEAR
                                                ) -> Icon(
                                                    imageVector = Icons.Rounded.ChevronRight,
                                                    contentDescription = null,
                                                    tint = StardustMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        },
                                        onClick = {
                                            filterCategory = cat
                                            selectedGroupKey = null
                                            selectedGroupLabel = null
                                            showSortMenu = false
                                        },
                                        modifier = Modifier.testTag("filter_option_${cat.name.lowercase()}")
                                    )
                                }

                                HorizontalDivider(
                                    color = CosmicBorder,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                Text(
                                    text = "SORT BY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StardustMuted,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )

                                LibrarySortOrder.entries.forEach { order ->
                                    val isSelected = sortOrder == order
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = order.label,
                                                color = if (isSelected) NovaViolet else StarWhite,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        },
                                        trailingIcon = if (isSelected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = NovaViolet,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            sortOrder = order
                                            showSortMenu = false
                                        },
                                        modifier = Modifier.testTag("sort_option_${order.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        if (filteredTracks.isNotEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onPlayTrackFromList(filteredTracks, 0) }
                                    .testTag("play_all_button"),
                                shape = RoundedCornerShape(12.dp),
                                color = PulsarCyan
                            ) {
                                if (wideControlsRow) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Play tracks",
                                            tint = SpaceVoid,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "Play",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SpaceVoid,
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier.size(38.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Play tracks",
                                            tint = SpaceVoid,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clickable {
                                        onPlayTrackFromList(filteredTracks.shuffled(), 0)
                                    }
                                    .testTag("shuffle_button"),
                                shape = RoundedCornerShape(12.dp),
                                color = NebulaSurfaceElevated,
                                border = BorderStroke(1.dp, CosmicBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shuffle,
                                        contentDescription = "Shuffle tracks",
                                        tint = StarWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else if (selectedSegment == 1) {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { showCreatePlaylistDialog = true }
                                .testTag("create_playlist_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = NovaViolet
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreateNewFolder,
                                    contentDescription = null,
                                    tint = StarWhite,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "New",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StarWhite,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Expandable Search Bar (hidden when not searching to maximize song list space)
                AnimatedVisibility(
                    visible = isSearchOpen || searchQuery.isNotEmpty(),
                    enter = expandVertically(animationSpec = spring()) + fadeIn(),
                    exit = shrinkVertically(animationSpec = spring()) + fadeOut()
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = if (selectedSegment == 0) "Search tracks, artists..." else "Search playlists...",
                                    color = StardustMuted
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = PulsarCyan)
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        if (searchQuery.isNotEmpty()) {
                                            searchQuery = ""
                                        } else {
                                            isSearchOpen = false
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = if (searchQuery.isNotEmpty()) "Clear search" else "Close search",
                                        tint = StardustMuted
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PulsarCyan,
                                unfocusedBorderColor = CosmicBorder,
                                focusedContainerColor = NebulaSurface,
                                unfocusedContainerColor = NebulaSurface,
                                focusedTextColor = StarWhite,
                                unfocusedTextColor = StarWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                                .testTag("library_search_input")
                        )
                    }
                }

                // Folder Scan Progress Card (only visible while scanning)
                AnimatedVisibility(visible = scanProgress.isScanning && selectedSegment == 0) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("folder_scan_progress_card"),
                            shape = RoundedCornerShape(12.dp),
                            color = NebulaSurfaceElevated,
                            border = BorderStroke(1.dp, NovaViolet.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                val statusText = if (scanProgress.totalNewCount > 0) {
                                    "Importing ${scanProgress.processedCount} / ${scanProgress.totalNewCount} songs..."
                                } else if (scanProgress.discoveredCount > 0) {
                                    "Found ${scanProgress.discoveredCount} audio files..."
                                } else {
                                    "Scanning folder for audio files..."
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StarWhite
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                if (scanProgress.totalNewCount > 0) {
                                    LinearProgressIndicator(
                                        progress = {
                                            (scanProgress.processedCount.toFloat() / scanProgress.totalNewCount.toFloat())
                                                .coerceIn(0f, 1f)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = PulsarCyan,
                                        trackColor = CosmicBorder
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = NovaViolet,
                                        trackColor = CosmicBorder
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Active non-default Filter summary bar (only shown when a filter is active)
                if (selectedSegment == 0 && filterCategory != LibraryFilterCategory.ALL && selectedGroupKey == null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = NebulaGlass,
                        border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val summaryText = if (isGroupingMode) {
                                "Browse by ${filterCategory.label} (${groupItems.size})"
                            } else {
                                "${filterCategory.label} (${filteredTracks.size})"
                            }
                            Text(
                                text = summaryText,
                                style = MaterialTheme.typography.labelLarge,
                                color = PulsarCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    filterCategory = LibraryFilterCategory.ALL
                                    selectedGroupKey = null
                                    selectedGroupLabel = null
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear filter",
                                    tint = StardustMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (selectedSegment == 0) {
                    val showingGroupIndex = isGroupingMode && selectedGroupKey == null
                    if (showingGroupIndex) {
                        if (groupItems.isEmpty()) {
                            EmptyCosmicState(
                                icon = Icons.Rounded.Category,
                                title = "No ${filterCategory.label}s Found",
                                subtitle = if (searchQuery.isNotBlank()) {
                                    "No ${filterCategory.label.lowercase()}s matched \"$searchQuery\"."
                                } else {
                                    "Import local songs to browse by ${filterCategory.label.lowercase()}."
                                }
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 2.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(groupItems, key = { it.key }) { group ->
                                    LibraryGroupCard(
                                        category = filterCategory,
                                        group = group,
                                        onClick = {
                                            selectedGroupKey = group.key
                                            selectedGroupLabel = group.title
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        if (selectedGroupKey != null) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = NebulaGlass,
                                border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                selectedGroupKey = null
                                                selectedGroupLabel = null
                                            },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Back to ${filterCategory.label}s",
                                            tint = PulsarCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${filterCategory.label}: ${selectedGroupLabel.orEmpty()} (${filteredTracks.size})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = StarWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            filterCategory = LibraryFilterCategory.ALL
                                            selectedGroupKey = null
                                            selectedGroupLabel = null
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear filter",
                                            tint = StardustMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (filteredTracks.isEmpty()) {
                            EmptyCosmicState(
                                icon = when (filterCategory) {
                                    LibraryFilterCategory.MOST_PLAYED -> Icons.Rounded.BarChart
                                    LibraryFilterCategory.RECENTLY_PLAYED -> Icons.Rounded.History
                                    else -> Icons.Rounded.MusicNote
                                },
                                title = when {
                                    searchQuery.isNotBlank() -> "No Matching Tracks"
                                    filterCategory == LibraryFilterCategory.FAVORITES -> "No Favorite Tracks Yet"
                                    filterCategory == LibraryFilterCategory.MOST_PLAYED -> "No Most Played Tracks Yet"
                                    filterCategory == LibraryFilterCategory.RECENTLY_PLAYED -> "No Recently Played Tracks"
                                    else -> "No Tracks Found"
                                },
                                subtitle = when {
                                    searchQuery.isNotBlank() -> "Try another title, artist, album, or genre keyword."
                                    filterCategory == LibraryFilterCategory.FAVORITES -> "Tap the heart icon on any song to save it to Favorites."
                                    filterCategory == LibraryFilterCategory.MOST_PLAYED -> "Play songs in Nova Player to track your most played favorites."
                                    filterCategory == LibraryFilterCategory.RECENTLY_PLAYED -> "Songs you play will appear here in order of last playback."
                                    else -> "Import local MP3, FLAC, WAV, or M4A files or scan an entire music folder."
                                },
                                primaryActionLabel = if (searchQuery.isBlank() && filterCategory == LibraryFilterCategory.ALL) "Import Files" else null,
                                onPrimaryAction = { audioFilePicker.launch(arrayOf("audio/*")) },
                                secondaryActionLabel = if (searchQuery.isBlank() && filterCategory == LibraryFilterCategory.ALL && !scanProgress.isScanning) "Scan Folder" else null,
                                onSecondaryAction = { folderPicker.launch(null) }
                            )
                        } else {
                            val showPlayCounts = filterCategory == LibraryFilterCategory.MOST_PLAYED ||
                                sortOrder == LibrarySortOrder.MOST_PLAYED
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 2.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                itemsIndexed(filteredTracks, key = { _, t -> t.id }) { idx, track ->
                                    TrackRowCard(
                                        track = track,
                                        isCurrent = track.id == currentTrackId,
                                        isPlaying = isPlaying,
                                        isFavorite = track.id in favoriteTrackIds,
                                        showPlayCount = showPlayCounts,
                                        abRepeat = abRepeat,
                                        playbackSpeed = playbackSpeed,
                                        playbackPitch = playbackPitch,
                                        sleepTimer = sleepTimer,
                                        onClick = { onPlayTrackFromList(filteredTracks, idx) },
                                        onAddToPlaylist = { trackForPlaylistDialog = track },
                                        onTrackMenuAction = { action ->
                                            if (action == TrackMenuAction.ADD_TO_PLAYLISTS) {
                                                trackForPlaylistDialog = track
                                            } else {
                                                onTrackMenuAction(track, action)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (filteredPlaylists.isEmpty()) {
                        EmptyCosmicState(
                            icon = Icons.Rounded.QueueMusic,
                            title = "No Playlists Yet",
                            subtitle = "Create a custom offline playlist to organize your galactic mixes."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredPlaylists, key = { it.playlist.id }) { pl ->
                                PlaylistCard(
                                    playlistWithTracks = pl,
                                    onOpen = { openedPlaylistId = pl.playlist.id },
                                    onPlay = { onPlayPlaylist(pl, 0) },
                                    onEdit = { editingPlaylist = pl.playlist },
                                    onDelete = { onDeletePlaylist(pl.playlist) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    trackForPlaylistDialog?.let { track ->
        AddToPlaylistDialog(
            track = track,
            playlists = playlists,
            onSelectPlaylist = { pl ->
                onAddTrackToPlaylist(pl.playlist.id, track.id, pl.playlist.name)
                trackForPlaylistDialog = null
            },
            onCreateNewPlaylist = {
                trackForPlaylistDialog = null
                showCreatePlaylistDialog = true
            },
            onDismiss = { trackForPlaylistDialog = null }
        )
    }

    if (showCreatePlaylistDialog) {
        PlaylistEditorDialog(
            initialName = "",
            initialDescription = "",
            initialArtworkKey = "nebula",
            title = "New Offline Playlist",
            confirmLabel = "Create",
            onConfirm = { name, desc, artKey ->
                onCreatePlaylist(name, desc, artKey)
                showCreatePlaylistDialog = false
            },
            onDismiss = { showCreatePlaylistDialog = false }
        )
    }

    editingPlaylist?.let { pl ->
        PlaylistEditorDialog(
            initialName = pl.name,
            initialDescription = pl.description,
            initialArtworkKey = pl.artworkKey,
            title = "Edit Playlist",
            confirmLabel = "Save",
            onConfirm = { name, desc, _ ->
                onRenamePlaylist(pl, name, desc)
                editingPlaylist = null
            },
            onDismiss = { editingPlaylist = null }
        )
    }

    showAddTracksSheetForPlaylist?.let { targetPl ->
        val existingIds = targetPl.tracks.map { it.id }.toSet()
        val available = tracks.filter { it.id !in existingIds }
        AlertDialog(
            onDismissRequest = { showAddTracksSheetForPlaylist = null },
            containerColor = NebulaSurfaceElevated,
            title = {
                Text("Add Tracks to ${targetPl.playlist.name}", color = StarWhite)
            },
            text = {
                if (available.isEmpty()) {
                    Text(
                        "All tracks in your library are already in this playlist.",
                        color = StardustMuted
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(available, key = { it.id }) { t ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddTrackToPlaylist(targetPl.playlist.id, t.id, targetPl.playlist.name)
                                        showAddTracksSheetForPlaylist = null
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = NebulaGlass,
                                border = BorderStroke(1.dp, CosmicBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.title, style = MaterialTheme.typography.titleSmall, color = StarWhite)
                                        Text(t.artist, style = MaterialTheme.typography.bodySmall, color = StardustMuted)
                                    }
                                    Icon(Icons.Rounded.Add, contentDescription = "Add", tint = PulsarCyan)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddTracksSheetForPlaylist = null }) {
                    Text("Done", color = PulsarCyan)
                }
            }
        )
    }
}

@Composable
private fun TrackRowCard(
    track: TrackEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    showPlayCount: Boolean = false,
    abRepeat: AbRepeatState,
    playbackSpeed: Float,
    playbackPitch: Float,
    sleepTimer: SleepTimerState,
    onClick: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onTrackMenuAction: (TrackMenuAction) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("track_card_${track.id}"),
        shape = RoundedCornerShape(14.dp),
        color = if (isCurrent) NebulaGlass else NebulaSurfaceElevated.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, if (isCurrent) PulsarCyan.copy(alpha = 0.7f) else CosmicBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(44.dp)) {
                Image(
                    painter = painterResource(id = artworkDrawableForKey(track.artworkKey)),
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SpaceVoid.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = PulsarCyan
                        )
                    }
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isFavorite) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favorite",
                            tint = SupernovaRose,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    val playSuffix = if (showPlayCount && track.playCount > 0) {
                        " • ${track.playCount} ${if (track.playCount == 1) "play" else "plays"}"
                    } else {
                        ""
                    }
                    Text(
                        text = "${track.artist} • ${formatDuration(track.durationMs)}$playSuffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = StardustMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onAddToPlaylist,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    contentDescription = "Add to playlist",
                    tint = PulsarCyan
                )
            }

            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("track_more_button_${track.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Track options",
                        tint = StardustMuted
                    )
                }
                TrackNestedMenuDropdown(
                    expanded = showMenu,
                    track = track,
                    isFavorite = isFavorite,
                    abRepeat = abRepeat,
                    playbackSpeed = playbackSpeed,
                    playbackPitch = playbackPitch,
                    sleepTimer = sleepTimer,
                    includePlaybackOptions = true,
                    includeScreenshotOption = false,
                    onDismiss = { showMenu = false },
                    onAction = onTrackMenuAction
                )
            }
        }
    }
}

@Composable
private fun PlaylistCard(
    playlistWithTracks: PlaylistWithTracks,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val pl = playlistWithTracks.playlist
    val totalMs = playlistWithTracks.tracks.sumOf { it.durationMs }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("playlist_card_${pl.id}"),
        shape = RoundedCornerShape(18.dp),
        color = NebulaSurfaceElevated.copy(alpha = 0.78f),
        border = BorderStroke(
            1.dp,
            if (pl.isFavorites) SupernovaRose.copy(alpha = 0.55f) else CosmicBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(58.dp)) {
                Image(
                    painter = painterResource(id = artworkDrawableForKey(pl.artworkKey)),
                    contentDescription = pl.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                )
                if (pl.isFavorites) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SpaceVoid.copy(alpha = 0.42f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favorites",
                            tint = SupernovaRose,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = pl.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = StarWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (pl.isFavorites) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SupernovaRose.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "PINNED",
                                style = MaterialTheme.typography.labelSmall,
                                color = SupernovaRose,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${playlistWithTracks.tracks.size} tracks • ${formatDuration(totalMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (pl.isFavorites) SupernovaRose else PulsarCyan
                )
                if (pl.description.isNotBlank()) {
                    Text(
                        text = pl.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = StardustMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onPlay,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play playlist", tint = PulsarCyan)
            }
            if (!pl.isFavorites) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit playlist", tint = StardustMuted)
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = SupernovaRose)
                }
            }
        }
    }
}

@Composable
private fun PlaylistDetailView(
    playlistWithTracks: PlaylistWithTracks,
    currentTrackId: Long?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onPlayTrack: (Int) -> Unit,
    onOpenAddTracks: () -> Unit,
    onRemoveTrack: (Long) -> Unit,
    onEditPlaylist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pl = playlistWithTracks.playlist

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to playlists",
                        tint = StarWhite
                    )
                }
                Text(
                    text = pl.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = StarWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (pl.isFavorites) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favorites playlist",
                            tint = SupernovaRose
                        )
                    }
                } else {
                    IconButton(onClick = onEditPlaylist, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit playlist", tint = StardustMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPlayAll,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PulsarCyan,
                        contentColor = SpaceVoid
                    )
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play Playlist")
                }
                OutlinedButton(
                    onClick = onOpenAddTracks,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NovaViolet.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = NovaViolet)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Tracks", color = StarWhite)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (playlistWithTracks.tracks.isEmpty()) {
                EmptyCosmicState(
                    icon = Icons.Rounded.QueueMusic,
                    title = "Playlist is Empty",
                    subtitle = "Tap Add Tracks to populate this offline playlist."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(playlistWithTracks.tracks, key = { _, t -> t.id }) { idx, track ->
                        val isCurrent = track.id == currentTrackId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlayTrack(idx) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) NebulaGlass else NebulaSurfaceElevated.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, if (isCurrent) PulsarCyan else CosmicBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isCurrent) PulsarCyan else StardustMuted,
                                    modifier = Modifier.width(26.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isCurrent) PulsarCyan else StarWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${track.artist} • ${formatDuration(track.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StardustMuted
                                    )
                                }
                                if (isCurrent && isPlaying) {
                                    Icon(
                                        Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = PulsarCyan,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveTrack(track.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove from playlist",
                                        tint = StardustMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistEditorDialog(
    initialName: String,
    initialDescription: String,
    initialArtworkKey: String,
    title: String,
    confirmLabel: String,
    onConfirm: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var desc by remember { mutableStateOf(initialDescription) }
    var artKey by remember { mutableStateOf(initialArtworkKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NebulaSurfaceElevated,
        title = { Text(title, color = StarWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PulsarCyan,
                        unfocusedBorderColor = CosmicBorder,
                        focusedTextColor = StarWhite,
                        unfocusedTextColor = StarWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PulsarCyan,
                        unfocusedBorderColor = CosmicBorder,
                        focusedTextColor = StarWhite,
                        unfocusedTextColor = StarWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Cosmic Theme", style = MaterialTheme.typography.labelMedium, color = StardustMuted)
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
                onClick = { onConfirm(name, desc, artKey) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PulsarCyan, contentColor = SpaceVoid)
            ) {
                Text(confirmLabel)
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
private fun EmptyCosmicState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        shape = RoundedCornerShape(20.dp),
        color = NebulaSurfaceElevated.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, CosmicBorder)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(NebulaGlass),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = PulsarCyan, modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = StarWhite)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = StardustMuted,
                textAlign = TextAlign.Center
            )
            if (primaryActionLabel != null && onPrimaryAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPrimaryAction,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("empty_import_files_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            Icons.Rounded.AudioFile,
                            contentDescription = null,
                            tint = PulsarCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(primaryActionLabel, color = StarWhite, maxLines = 1)
                    }
                    if (secondaryActionLabel != null && onSecondaryAction != null) {
                        OutlinedButton(
                            onClick = onSecondaryAction,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("empty_scan_folder_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NovaViolet.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = NovaViolet,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(secondaryActionLabel, color = StarWhite, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryGroupCard(
    category: LibraryFilterCategory,
    group: LibraryGroupItem,
    onClick: () -> Unit
) {
    val icon = when (category) {
        LibraryFilterCategory.ARTIST -> Icons.Rounded.Person
        LibraryFilterCategory.ALBUM -> Icons.Rounded.Album
        LibraryFilterCategory.GENRE -> Icons.Rounded.Category
        LibraryFilterCategory.YEAR -> Icons.Rounded.CalendarMonth
        else -> Icons.Rounded.MusicNote
    }
    val tint = when (category) {
        LibraryFilterCategory.ARTIST -> PulsarCyan
        LibraryFilterCategory.ALBUM -> NovaViolet
        LibraryFilterCategory.GENRE -> AuroraEmerald
        else -> StarWhite
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("library_group_${category.name.lowercase()}_${group.key}"),
        shape = RoundedCornerShape(14.dp),
        color = NebulaSurfaceElevated.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, CosmicBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (category == LibraryFilterCategory.ALBUM) {
                Image(
                    painter = painterResource(id = artworkDrawableForKey(group.artworkKey)),
                    contentDescription = group.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = StarWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${group.subtitle} • ${formatDuration(group.totalDurationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StardustMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open ${group.title}",
                tint = StardustMuted
            )
        }
    }
}
