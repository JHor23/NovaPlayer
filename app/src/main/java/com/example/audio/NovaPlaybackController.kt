package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.db.TrackEntity
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

internal fun pickRandomStartIndex(
    trackIds: List<Long>,
    excludeTrackId: Long?,
    random: Random = Random.Default
): Int {
    if (trackIds.size <= 1) return 0
    val candidates = if (excludeTrackId != null) {
        trackIds.indices.filter { trackIds[it] != excludeTrackId }
    } else {
        trackIds.indices.toList()
    }
    val pool = candidates.ifEmpty { trackIds.indices.toList() }
    return pool[random.nextInt(pool.size)]
}

enum class RepeatModeState {
    OFF, ALL, ONE
}

data class AbRepeatState(
    val startMs: Long? = null,
    val endMs: Long? = null,
    val enabled: Boolean = false
)

data class PlaybackUiState(
    val queue: List<TrackEntity> = emptyList(),
    val currentIndex: Int = -1,
    val currentTrack: TrackEntity? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.ALL,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val abRepeat: AbRepeatState = AbRepeatState(),
    val isConnected: Boolean = false
)

class NovaPlaybackController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var pendingTracks: Pair<List<TrackEntity>, Int>? = null

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(
            context,
            ComponentName(context, NovaPlaybackService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val controller = future.get()
                mediaController = controller
                val desiredShuffle = _state.value.shuffleEnabled
                val desiredRepeat = _state.value.repeatMode
                controller.shuffleModeEnabled = desiredShuffle
                controller.repeatMode = toPlayerRepeatMode(desiredRepeat)
                attachListener(controller)
                _state.update {
                    it.copy(
                        isConnected = true,
                        shuffleEnabled = desiredShuffle,
                        repeatMode = desiredRepeat
                    )
                }
                val pending = pendingTracks
                when {
                    pending != null -> {
                        pendingTracks = null
                        playQueueInternal(pending.first, pending.second, autoPlay = true)
                    }
                    controller.mediaItemCount == 0 && _state.value.queue.isNotEmpty() -> {
                        val queued = _state.value.queue
                        val startIdx = _state.value.currentIndex.coerceIn(0, queued.lastIndex)
                        playQueueInternal(queued, startIdx, autoPlay = false)
                    }
                    else -> syncFromController(controller)
                }
                startProgressLoop()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun attachListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                _state.update { it.copy(abRepeat = AbRepeatState()) }
                syncFromController(controller)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncFromController(controller)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _state.update { it.copy(repeatMode = mapRepeatMode(repeatMode)) }
            }
        })
    }

    private fun syncFromController(controller: MediaController) {
        val index = controller.currentMediaItemIndex
        val currentQueue = _state.value.queue
        val track = currentQueue.getOrNull(index)
        val dur = controller.duration.takeIf { it > 0L } ?: (track?.durationMs ?: 0L)
        _state.update {
            it.copy(
                currentIndex = index,
                currentTrack = track,
                isPlaying = controller.isPlaying,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = dur
            )
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val c = mediaController
                val currentAb = _state.value.abRepeat
                if (c != null) {
                    var pos = c.currentPosition.coerceAtLeast(0L)
                    if (currentAb.enabled && currentAb.startMs != null && currentAb.endMs != null &&
                        currentAb.endMs > currentAb.startMs + 250L && c.isPlaying
                    ) {
                        if (pos >= currentAb.endMs) {
                            c.seekTo(currentAb.startMs)
                            pos = currentAb.startMs
                        }
                    }
                    val dur = c.duration.takeIf { it > 0L } ?: (_state.value.currentTrack?.durationMs ?: 0L)
                    _state.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            isPlaying = c.isPlaying
                        )
                    }
                }
                delay(if (currentAb.enabled) 110L else 250L)
            }
        }
    }

    fun setQueueIfEmpty(tracks: List<TrackEntity>, startIndex: Int = 0): Boolean {
        if (tracks.isEmpty()) return false
        if (_state.value.queue.isEmpty()) {
            val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
            playQueueInternal(tracks, startIndex = safeIndex, autoPlay = false)
            return true
        }
        return false
    }

    fun playQueue(tracks: List<TrackEntity>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        playQueueInternal(tracks, startIndex.coerceIn(0, tracks.lastIndex), autoPlay = true)
    }

    private fun playQueueInternal(tracks: List<TrackEntity>, startIndex: Int, autoPlay: Boolean) {
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = startIndex,
                currentTrack = tracks.getOrNull(startIndex),
                durationMs = tracks.getOrNull(startIndex)?.durationMs ?: 0L
            )
        }
        val controller = mediaController
        if (controller == null) {
            if (autoPlay) pendingTracks = tracks to startIndex
            return
        }

        val mediaItems = tracks.map { track ->
            MediaItem.Builder()
                .setMediaId(track.id.toString())
                .setUri(Uri.parse(track.uriString))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .build()
                )
                .build()
        }
        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.shuffleModeEnabled = _state.value.shuffleEnabled
        controller.repeatMode = toPlayerRepeatMode(_state.value.repeatMode)
        controller.prepare()
        controller.playbackParameters = PlaybackParameters(
            _state.value.playbackSpeed,
            _state.value.playbackPitch
        )
        _state.update { it.copy(abRepeat = AbRepeatState()) }
        if (autoPlay) {
            controller.play()
        }
    }

    fun playQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun togglePlayPause() {
        val controller = mediaController
        if (controller == null) {
            connect()
            return
        }
        if (controller.mediaItemCount == 0 && _state.value.queue.isNotEmpty()) {
            playQueueInternal(_state.value.queue, _state.value.currentIndex.coerceAtLeast(0), autoPlay = true)
            return
        }
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0L)
            }
            controller.play()
        }
    }

    fun pause() {
        mediaController?.pause()
    }

    fun skipNext() {
        mediaController?.let { c ->
            if (c.hasNextMediaItem()) {
                c.seekToNextMediaItem()
                c.play()
            } else if (c.mediaItemCount > 0) {
                c.seekToDefaultPosition(0)
                c.play()
            }
        }
    }

    fun skipPrevious() {
        mediaController?.let { c ->
            if (c.currentPosition > 3500L) {
                c.seekTo(0L)
            } else if (c.hasPreviousMediaItem()) {
                c.seekToPreviousMediaItem()
                c.play()
            } else if (c.mediaItemCount > 0) {
                c.seekToDefaultPosition(c.mediaItemCount - 1)
                c.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun setShuffleEnabled(enabled: Boolean) {
        _state.update { it.copy(shuffleEnabled = enabled) }
        mediaController?.shuffleModeEnabled = enabled
    }

    fun toggleShuffle() {
        setShuffleEnabled(!_state.value.shuffleEnabled)
    }

    fun setRepeatMode(mode: RepeatModeState) {
        _state.update { it.copy(repeatMode = mode) }
        mediaController?.repeatMode = toPlayerRepeatMode(mode)
    }

    fun cycleRepeatMode() {
        val nextMode = when (_state.value.repeatMode) {
            RepeatModeState.OFF -> RepeatModeState.ALL
            RepeatModeState.ALL -> RepeatModeState.ONE
            RepeatModeState.ONE -> RepeatModeState.OFF
        }
        setRepeatMode(nextMode)
    }

    fun setPlaybackSpeed(speed: Float) {
        setPlaybackSpeedAndPitch(speed, _state.value.playbackPitch)
    }

    fun setPlaybackSpeedAndPitch(speed: Float, pitch: Float) {
        val clampedSpeed = speed.coerceIn(0.5f, 2.0f)
        val clampedPitch = pitch.coerceIn(0.5f, 2.0f)
        _state.update {
            it.copy(
                playbackSpeed = clampedSpeed,
                playbackPitch = clampedPitch
            )
        }
        mediaController?.playbackParameters = PlaybackParameters(clampedSpeed, clampedPitch)
    }

    fun setAbPointA(ms: Long) {
        val dur = _state.value.durationMs.coerceAtLeast(1L)
        val clampedA = ms.coerceIn(0L, dur)
        _state.update { state ->
            val oldB = state.abRepeat.endMs
            val validB = if (oldB != null && oldB > clampedA + 300L) oldB else null
            state.copy(
                abRepeat = AbRepeatState(
                    startMs = clampedA,
                    endMs = validB,
                    enabled = validB != null
                )
            )
        }
    }

    fun setAbPointB(ms: Long) {
        val dur = _state.value.durationMs.coerceAtLeast(1L)
        val clampedB = ms.coerceIn(0L, dur)
        _state.update { state ->
            val currentA = state.abRepeat.startMs ?: 0L
            val finalA = if (clampedB > currentA + 300L) currentA else (clampedB - 1000L).coerceAtLeast(0L)
            val valid = clampedB > finalA + 300L
            state.copy(
                abRepeat = AbRepeatState(
                    startMs = finalA,
                    endMs = if (valid) clampedB else null,
                    enabled = valid
                )
            )
        }
        val startMs = _state.value.abRepeat.startMs
        if (startMs != null && _state.value.abRepeat.enabled) {
            mediaController?.seekTo(startMs)
        }
    }

    fun setAbRange(startMs: Long, endMs: Long, enabled: Boolean = true) {
        val dur = _state.value.durationMs.coerceAtLeast(1L)
        val a = startMs.coerceIn(0L, dur)
        val b = endMs.coerceIn(0L, dur)
        if (b <= a + 300L) return
        _state.update {
            it.copy(abRepeat = AbRepeatState(startMs = a, endMs = b, enabled = enabled))
        }
    }

    fun toggleAbRepeat() {
        _state.update { state ->
            val ab = state.abRepeat
            val canEnable = ab.startMs != null && ab.endMs != null && ab.endMs > ab.startMs + 300L
            if (!canEnable) state
            else state.copy(abRepeat = ab.copy(enabled = !ab.enabled))
        }
    }

    fun clearAbRepeat() {
        _state.update { it.copy(abRepeat = AbRepeatState()) }
    }

    fun updateTrackInQueue(updated: TrackEntity) {
        _state.update { state ->
            val newQueue = state.queue.map { if (it.id == updated.id) updated else it }
            val newCurrent = if (state.currentTrack?.id == updated.id) updated else state.currentTrack
            state.copy(queue = newQueue, currentTrack = newCurrent)
        }
    }

    fun removeTrackFromQueue(trackId: Long) {
        val state = _state.value
        val idx = state.queue.indexOfFirst { it.id == trackId }
        if (idx == -1) return
        val remaining = state.queue.filterNot { it.id == trackId }
        val wasCurrent = state.currentTrack?.id == trackId
        if (remaining.isEmpty()) {
            mediaController?.stop()
            mediaController?.clearMediaItems()
            _state.update {
                it.copy(
                    queue = emptyList(),
                    currentIndex = -1,
                    currentTrack = null,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = 0L,
                    abRepeat = AbRepeatState()
                )
            }
            return
        }
        val controller = mediaController
        if (controller != null && idx in 0 until controller.mediaItemCount) {
            controller.removeMediaItem(idx)
            val newIdx = controller.currentMediaItemIndex.coerceIn(0, remaining.lastIndex)
            _state.update {
                it.copy(
                    queue = remaining,
                    currentIndex = newIdx,
                    currentTrack = remaining.getOrNull(newIdx),
                    abRepeat = if (wasCurrent) AbRepeatState() else it.abRepeat
                )
            }
        } else {
            val newIdx = state.currentIndex.coerceIn(0, remaining.lastIndex)
            _state.update {
                it.copy(
                    queue = remaining,
                    currentIndex = newIdx,
                    currentTrack = remaining.getOrNull(newIdx),
                    abRepeat = if (wasCurrent) AbRepeatState() else it.abRepeat
                )
            }
        }
    }

    private fun mapRepeatMode(mode: Int): RepeatModeState = when (mode) {
        Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
        Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
        else -> RepeatModeState.OFF
    }

    private fun toPlayerRepeatMode(mode: RepeatModeState): Int = when (mode) {
        RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
        RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
        RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
    }

    fun release() {
        progressJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }
}
