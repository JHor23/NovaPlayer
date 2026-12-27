package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import android.view.View
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.example.NovaApplication
import com.example.audio.AudioSpectrumFrame
import com.example.audio.NovaAudioAnalyzer
import com.example.audio.PlaybackUiState
import com.example.audio.RepeatModeState
import com.example.audio.pickRandomStartIndex
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistWithTracks
import com.example.data.db.TrackEntity
import com.example.data.local.AudioCutResult
import com.example.data.local.AudioCutter
import com.example.data.local.FolderScanProgress
import com.example.data.local.RingtoneSaveResult
import com.example.data.local.TrackActionsHelper
import com.example.data.prefs.NovaPreferencesState
import com.example.ui.model.EqualizerPresets
import com.example.ui.model.VisualizerScenes
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SleepTimerState(
    val isActive: Boolean = false,
    val remainingMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val endOfTrackOnly: Boolean = false,
    val waitForCurrentTrackFinish: Boolean = false,
    val waitingForTrackEnd: Boolean = false
)

@OptIn(UnstableApi::class)
class NovaViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NovaApplication
    private val repository = app.repository
    private val prefsRepo = app.preferencesRepository
    private val playbackController = app.playbackController
    private val eqController = app.equalizerController

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state
    val spectrumState: StateFlow<AudioSpectrumFrame> = NovaAudioAnalyzer.spectrumFlow

    val preferences: StateFlow<NovaPreferencesState> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = NovaPreferencesState()
    )

    val allTracks: StateFlow<List<TrackEntity>> = repository.allTracks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val playlists: StateFlow<List<PlaylistWithTracks>> = repository.playlistsWithTracks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val favoriteTrackIds: StateFlow<Set<Long>> = repository.favoriteTrackIds.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    private val _scanProgress = MutableStateFlow(FolderScanProgress())
    val scanProgress: StateFlow<FolderScanProgress> = _scanProgress.asStateFlow()

    private val _sleepTimerState = MutableStateFlow(SleepTimerState())
    val sleepTimerState: StateFlow<SleepTimerState> = _sleepTimerState.asStateFlow()

    private var sleepTimerJob: Job? = null
    private var lastCountedTrackId: Long? = null
    private var lastObservedPositionMs: Long = 0L

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            delay(180L)
            playbackController.connect()
        }

        // Seed built-in cosmic tracks & Favorites playlist on first run and prepare initial queue
        viewModelScope.launch {
            repository.ensureFavoritesPlaylist()
            repository.initializeBuiltInSamplesIfEmpty()
        }

        viewModelScope.launch {
            val initialPrefs = prefsRepo.preferencesFlow.first()
            playbackController.setPlaybackSpeedAndPitch(initialPrefs.playbackSpeed, initialPrefs.playbackPitch)
            playbackController.setShuffleEnabled(initialPrefs.shuffleEnabled)
            val initialRepeat = runCatching { RepeatModeState.valueOf(initialPrefs.repeatMode) }
                .getOrDefault(RepeatModeState.ALL)
            playbackController.setRepeatMode(initialRepeat)

            val tracks = allTracks.first { it.isNotEmpty() }
            val startIndex = if (initialPrefs.shuffleEnabled && tracks.size > 1) {
                pickRandomStartIndex(
                    trackIds = tracks.map { it.id },
                    excludeTrackId = initialPrefs.lastShuffleStartTrackId
                )
            } else {
                0
            }
            val initialized = playbackController.setQueueIfEmpty(tracks, startIndex = startIndex)
            if (initialized && initialPrefs.shuffleEnabled) {
                prefsRepo.setLastShuffleStartTrackId(tracks[startIndex].id)
            }
        }

        // Sync persisted preferences to Equalizer, Playback Speed/Pitch, Shuffle, & Repeat Mode
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collectLatest { prefs ->
                eqController.updateSettings(
                    enabled = prefs.eqEnabled,
                    bandsMb = prefs.eqBandLevelsMb,
                    bass = prefs.bassBoostStrength,
                    virtualizerVal = prefs.virtualizerStrength
                )
                playbackController.setPlaybackSpeedAndPitch(prefs.playbackSpeed, prefs.playbackPitch)
                playbackController.setShuffleEnabled(prefs.shuffleEnabled)
                val repeatState = runCatching { RepeatModeState.valueOf(prefs.repeatMode) }
                    .getOrDefault(RepeatModeState.ALL)
                playbackController.setRepeatMode(repeatState)
            }
        }

        // Auto-cycle visualizer scenes when AUTO mode is active and playing
        viewModelScope.launch {
            combine(preferences, playbackState) { prefs, pb ->
                prefs.autoCycleScenes to pb.isPlaying
            }.collectLatest { (autoCycle, isPlaying) ->
                if (autoCycle && isPlaying) {
                    while (isActive) {
                        delay(18000L)
                        cycleScene(forward = true)
                    }
                }
            }
        }

        // Track play counts & recently played timestamps when tracks actively start playing
        viewModelScope.launch {
            playbackState.collect { pb ->
                val track = pb.currentTrack
                if (track == null) {
                    lastCountedTrackId = null
                    lastObservedPositionMs = 0L
                    return@collect
                }
                val loopedSameTrack = lastCountedTrackId == track.id &&
                    lastObservedPositionMs > 5000L &&
                    pb.positionMs < 1500L
                if (pb.isPlaying && (lastCountedTrackId != track.id || loopedSameTrack)) {
                    lastCountedTrackId = track.id
                    if (track.id > 0L) {
                        repository.recordTrackPlayed(track.id)
                    }
                }
                if (lastCountedTrackId == track.id) {
                    lastObservedPositionMs = pb.positionMs
                } else {
                    lastObservedPositionMs = 0L
                }
            }
        }
    }

    // Playback actions
    fun togglePlayPause() = playbackController.togglePlayPause()
    fun skipNext() = playbackController.skipNext()
    fun skipPrevious() = playbackController.skipPrevious()
    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)
    fun toggleShuffle() {
        val next = !playbackState.value.shuffleEnabled
        playbackController.setShuffleEnabled(next)
        viewModelScope.launch {
            prefsRepo.setShuffleEnabled(next)
        }
    }

    fun cycleRepeatMode() {
        val next = when (playbackState.value.repeatMode) {
            RepeatModeState.OFF -> RepeatModeState.ALL
            RepeatModeState.ALL -> RepeatModeState.ONE
            RepeatModeState.ONE -> RepeatModeState.OFF
        }
        playbackController.setRepeatMode(next)
        viewModelScope.launch {
            prefsRepo.setRepeatMode(next.name)
        }
    }
    fun playQueueIndex(index: Int) {
        lastCountedTrackId = null
        playbackController.playQueueIndex(index)
    }

    fun playTrackFromList(tracks: List<TrackEntity>, index: Int) {
        lastCountedTrackId = null
        playbackController.playQueue(tracks, index)
    }

    fun playPlaylist(playlistWithTracks: PlaylistWithTracks, startIndex: Int = 0) {
        if (playlistWithTracks.tracks.isEmpty()) {
            _events.tryEmit("This playlist has no tracks yet.")
            return
        }
        lastCountedTrackId = null
        playbackController.playQueue(playlistWithTracks.tracks, startIndex)
    }

    fun openExternalAudioUri(uri: Uri) {
        playbackController.connect()
        viewModelScope.launch {
            val track = repository.resolveExternalAudioTrack(uri)
            if (track == null) {
                _events.emit("Unable to open the selected audio file.")
                return@launch
            }
            lastCountedTrackId = null
            playbackController.playQueue(listOf(track), startIndex = 0)
        }
    }

    // Local import & Library actions
    fun importAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val added = repository.importLocalAudioUris(uris)
            if (added > 0) {
                _events.emit("Imported $added local audio ${if (added == 1) "track" else "tracks"}.")
            } else {
                _events.emit("Selected tracks are already in your library.")
            }
        }
    }

    fun importAudioFolder(treeUri: Uri?) {
        if (treeUri == null || _scanProgress.value.isScanning) return
        viewModelScope.launch {
            val added = repository.importLocalAudioFolder(treeUri) { progress ->
                _scanProgress.value = progress
            }
            if (added > 0) {
                _events.emit("Scanned folder and added $added ${if (added == 1) "track" else "tracks"}.")
            } else {
                _events.emit("No new audio files found in selected folder.")
            }
        }
    }

    fun deleteTrack(track: TrackEntity) {
        viewModelScope.launch {
            if (track.id > 0L) {
                repository.deleteTrack(track.id)
            }
            playbackController.removeTrackFromQueue(track.id)
            val destination = if (track.id > 0L) "library" else "queue"
            _events.emit("Removed \"${track.title}\" from $destination.")
        }
    }

    fun deleteTrackPermanently(track: TrackEntity) {
        viewModelScope.launch {
            val fileDeleted = TrackActionsHelper.deleteLocalFileIfPossible(app, track)
            if (track.id > 0L) {
                repository.deleteTrack(track.id)
            }
            playbackController.removeTrackFromQueue(track.id)
            val msg = if (fileDeleted) {
                "Permanently deleted \"${track.title}\" from device."
            } else {
                "Removed \"${track.title}\" from Nova Player."
            }
            _events.emit(msg)
        }
    }

    // Track Tools & Nested Menu actions
    fun setAbPointA(ms: Long = playbackState.value.positionMs) {
        playbackController.setAbPointA(ms)
    }

    fun setAbPointB(ms: Long = playbackState.value.positionMs) {
        playbackController.setAbPointB(ms)
    }

    fun setAbRange(startMs: Long, endMs: Long) {
        playbackController.setAbRange(startMs, endMs, enabled = true)
    }

    fun toggleAbRepeat() {
        playbackController.toggleAbRepeat()
    }

    fun clearAbRepeat() {
        playbackController.clearAbRepeat()
    }

    fun updateTrackTags(
        track: TrackEntity,
        title: String,
        artist: String,
        album: String,
        genre: String = track.genre,
        artworkKey: String
    ) {
        val cleanTitle = title.trim().ifBlank { track.title }
        val cleanArtist = artist.trim().ifBlank { "Unknown Artist" }
        val cleanAlbum = album.trim().ifBlank { "Unknown Album" }
        val cleanGenre = genre.trim().ifBlank { "Unknown Genre" }
        val updated = track.copy(
            title = cleanTitle,
            artist = cleanArtist,
            album = cleanAlbum,
            genre = cleanGenre,
            artworkKey = artworkKey
        )
        viewModelScope.launch {
            if (track.id > 0L) {
                repository.updateTrack(updated)
            }
            playbackController.updateTrackInQueue(updated)
            _events.emit("Updated tags for \"$cleanTitle\".")
        }
    }

    // Sleep Timer actions
    fun startSleepTimer(minutes: Int, finishCurrentTrackAfterTimer: Boolean = false) {
        val clampedMinutes = minutes.coerceIn(1, 360)
        val durationMs = clampedMinutes * 60_000L
        startSleepCountdown(
            remainingMs = durationMs,
            totalDurationMs = durationMs,
            finishCurrentTrackAfterTimer = finishCurrentTrackAfterTimer
        )
        _events.tryEmit("Sleep timer set for $clampedMinutes min.")
    }

    fun startSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        val anchorId = playbackState.value.currentTrack?.id
        if (anchorId == null || !playbackState.value.isPlaying) {
            _events.tryEmit("Play a track first to pause at the end of track.")
            return
        }
        _sleepTimerState.value = SleepTimerState(
            isActive = true,
            remainingMs = 0L,
            totalDurationMs = 0L,
            endOfTrackOnly = true,
            waitForCurrentTrackFinish = true,
            waitingForTrackEnd = true
        )
        sleepTimerJob = viewModelScope.launch {
            waitForTrackEndAndPause(anchorTrackId = anchorId, endOfTrackOnly = true)
        }
        _events.tryEmit("Sleep timer will pause after this track.")
    }

    fun extendSleepTimer(extraMinutes: Int) {
        val current = _sleepTimerState.value
        if (!current.isActive || current.endOfTrackOnly) return
        val extraMs = extraMinutes.coerceAtLeast(1) * 60_000L
        val newRemaining = current.remainingMs + extraMs
        val newTotal = maxOf(current.totalDurationMs + extraMs, newRemaining)
        startSleepCountdown(
            remainingMs = newRemaining,
            totalDurationMs = newTotal,
            finishCurrentTrackAfterTimer = current.waitForCurrentTrackFinish
        )
        _events.tryEmit("Extended sleep timer by +$extraMinutes min.")
    }

    fun cancelSleepTimer() {
        val wasActive = _sleepTimerState.value.isActive
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerState.value = SleepTimerState()
        if (wasActive) {
            _events.tryEmit("Sleep timer cancelled.")
        }
    }

    private fun startSleepCountdown(
        remainingMs: Long,
        totalDurationMs: Long,
        finishCurrentTrackAfterTimer: Boolean
    ) {
        sleepTimerJob?.cancel()
        val deadline = SystemClock.elapsedRealtime() + remainingMs
        _sleepTimerState.value = SleepTimerState(
            isActive = true,
            remainingMs = remainingMs,
            totalDurationMs = totalDurationMs,
            endOfTrackOnly = false,
            waitForCurrentTrackFinish = finishCurrentTrackAfterTimer,
            waitingForTrackEnd = false
        )
        sleepTimerJob = viewModelScope.launch {
            while (isActive) {
                val left = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _sleepTimerState.value = _sleepTimerState.value.copy(remainingMs = left)
                if (left <= 0L) break
                delay(minOf(1000L, left))
            }
            val currentPb = playbackState.value
            val anchorId = currentPb.currentTrack?.id
            if (finishCurrentTrackAfterTimer && currentPb.isPlaying && anchorId != null) {
                _sleepTimerState.value = _sleepTimerState.value.copy(
                    remainingMs = 0L,
                    waitingForTrackEnd = true
                )
                waitForTrackEndAndPause(anchorTrackId = anchorId, endOfTrackOnly = false)
            } else {
                playbackController.pause()
                _sleepTimerState.value = SleepTimerState()
                _events.emit("Sleep timer ended — playback paused.")
            }
        }
    }

    private suspend fun waitForTrackEndAndPause(anchorTrackId: Long, endOfTrackOnly: Boolean) {
        var maxObservedPos = playbackState.value.positionMs
        while (currentCoroutineContext().isActive) {
            delay(250L)
            val pb = playbackState.value
            val trackChanged = pb.currentTrack?.id != anchorTrackId
            val wrappedToStart = maxObservedPos > 3000L && pb.positionMs + 2500L < maxObservedPos
            val playbackStopped = !pb.isPlaying && (pb.durationMs > 0L && pb.positionMs >= pb.durationMs - 800L || pb.positionMs == 0L)
            if (pb.positionMs > maxObservedPos) {
                maxObservedPos = pb.positionMs
            }
            if (trackChanged || wrappedToStart || playbackStopped) {
                playbackController.pause()
                _sleepTimerState.value = SleepTimerState()
                _events.emit(
                    if (endOfTrackOnly) "Sleep timer paused after track finished."
                    else "Sleep timer ended — playback paused."
                )
                break
            }
        }
    }

    suspend fun loadLyricsForTrack(track: TrackEntity): String? {
        val resolved = repository.resolveLyrics(track)
        if (!resolved.isNullOrBlank() && resolved != track.lyrics) {
            playbackController.updateTrackInQueue(track.copy(lyrics = resolved))
        }
        return resolved
    }

    fun saveTrackLyrics(track: TrackEntity, lyrics: String) {
        val normalized = lyrics.trim().ifBlank { null }
        val updated = track.copy(lyrics = normalized)
        viewModelScope.launch {
            if (track.id > 0L) {
                repository.updateTrack(updated)
            }
            playbackController.updateTrackInQueue(updated)
            _events.emit(if (normalized != null) "Saved lyrics for \"${track.title}\"." else "Cleared lyrics.")
        }
    }

    fun cutAudioClip(
        track: TrackEntity,
        startMs: Long,
        endMs: Long,
        outputTitle: String,
        forRingtone: Boolean,
        onFinished: (Result<AudioCutResult>) -> Unit
    ) {
        viewModelScope.launch {
            val result = AudioCutter.trimTrack(
                context = app,
                track = track,
                startMs = startMs,
                endMs = endMs,
                outputTitle = outputTitle,
                forRingtone = forRingtone
            )
            result.onSuccess { cut ->
                val inserted = repository.insertSingleTrack(cut.createdTrack)
                onFinished(Result.success(cut.copy(createdTrack = inserted)))
            }.onFailure { err ->
                _events.emit("Audio cutter failed: ${err.localizedMessage ?: "Unsupported format"}")
                onFinished(Result.failure(err))
            }
        }
    }

    fun saveAsRingtone(
        track: TrackEntity,
        onSaved: (RingtoneSaveResult) -> Unit
    ) {
        viewModelScope.launch {
            val result = TrackActionsHelper.saveTrackToRingtones(app, track)
            result.onSuccess { saved ->
                onSaved(saved)
            }.onFailure { err ->
                _events.emit("Could not save ringtone: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    fun shareSong(track: TrackEntity) {
        viewModelScope.launch {
            TrackActionsHelper.shareTrack(app, track).onFailure { err ->
                _events.emit("Could not share track: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    fun shareScreenshot(rootView: View) {
        viewModelScope.launch {
            delay(260L) // Allow dropdown menu dismissal animation to complete before capturing
            TrackActionsHelper.shareScreenshot(app, rootView).onFailure { err ->
                _events.emit("Screenshot failed: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    // Playlist actions
    fun createPlaylist(name: String, description: String, artworkKey: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name, description, artworkKey)
            _events.emit("Created playlist \"$name\".")
        }
    }

    fun renamePlaylist(playlist: PlaylistEntity, name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.renamePlaylist(playlist, name, description)
            _events.emit("Updated playlist \"$name\".")
        }
    }

    fun deletePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist.id)
            _events.emit("Deleted playlist \"${playlist.name}\".")
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long, playlistName: String) {
        viewModelScope.launch {
            if (trackId <= 0L) {
                _events.emit("Import this file in Library to add it to a playlist.")
                return@launch
            }
            repository.addTrackToPlaylist(playlistId, trackId)
            _events.emit("Added track to \"$playlistName\".")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun toggleFavoriteTrack(track: TrackEntity) {
        viewModelScope.launch {
            if (track.id <= 0L) {
                _events.emit("Import this file in Library to add it to Favorites.")
                return@launch
            }
            val added = repository.toggleFavoriteTrack(track)
            _events.emit(
                if (added) "Added \"${track.title}\" to Favorites."
                else "Removed \"${track.title}\" from Favorites."
            )
        }
    }

    // Visualizer Scene actions
    fun selectScene(sceneId: String) {
        viewModelScope.launch {
            prefsRepo.setActiveScene(sceneId)
        }
    }

    fun cycleScene(forward: Boolean) {
        viewModelScope.launch {
            val currentPrefs = preferences.value
            val pool = if (currentPrefs.autoCycleScenes && currentPrefs.favoriteSceneIds.isNotEmpty()) {
                VisualizerScenes.all.filter { it.id in currentPrefs.favoriteSceneIds }
                    .ifEmpty { VisualizerScenes.all }
            } else {
                VisualizerScenes.all
            }
            val currentIdx = pool.indexOfFirst { it.id == currentPrefs.activeSceneId }
            val nextIdx = if (currentIdx == -1) {
                0
            } else if (forward) {
                (currentIdx + 1) % pool.size
            } else {
                (currentIdx - 1 + pool.size) % pool.size
            }
            prefsRepo.setActiveScene(pool[nextIdx].id)
        }
    }

    fun toggleAutoCycle() {
        viewModelScope.launch {
            prefsRepo.setAutoCycleScenes(!preferences.value.autoCycleScenes)
        }
    }

    fun toggleFavoriteScene(sceneId: String) {
        viewModelScope.launch {
            prefsRepo.toggleFavoriteScene(sceneId)
        }
    }

    // Equalizer & Sound Tools actions
    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setEqualizerEnabled(enabled)
        }
    }

    fun selectEqPreset(presetName: String) {
        val preset = EqualizerPresets.all.firstOrNull { it.name == presetName } ?: return
        viewModelScope.launch {
            prefsRepo.setEqualizerPreset(preset.name, preset.bandLevelsMb)
        }
    }

    fun setEqBandLevel(bandIndex: Int, levelMb: Int) {
        val current = preferences.value.eqBandLevelsMb.toMutableList()
        if (bandIndex !in current.indices) return
        current[bandIndex] = levelMb.coerceIn(-1200, 1200)
        viewModelScope.launch {
            prefsRepo.setEqualizerPreset("Custom", current)
        }
    }

    fun setBassBoost(strength: Int) {
        viewModelScope.launch {
            prefsRepo.setBassBoost(strength)
        }
    }

    fun setVirtualizer(strength: Int) {
        viewModelScope.launch {
            prefsRepo.setVirtualizer(strength)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch {
            prefsRepo.setPlaybackSpeed(speed)
        }
    }

    fun setPlaybackSpeedAndPitch(speed: Float, pitch: Float) {
        viewModelScope.launch {
            prefsRepo.setPlaybackSpeedAndPitch(speed, pitch)
        }
    }
}
