package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.data.db.NovaDao
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistTrackCrossRef
import com.example.data.db.PlaylistWithTracks
import com.example.data.db.TrackEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class FolderScanProgress(
    val isScanning: Boolean = false,
    val discoveredCount: Int = 0,
    val processedCount: Int = 0,
    val totalNewCount: Int = 0
)

class NovaRepository(
    private val context: Context,
    private val dao: NovaDao
) {

    val allTracks: Flow<List<TrackEntity>> = dao.observeAllTracks()
    val playlistsWithTracks: Flow<List<PlaylistWithTracks>> = dao.observePlaylistsWithTracks()
    val favoriteTrackIds: Flow<Set<Long>> = dao.observeFavoriteTrackIds().map { it.toSet() }

    fun observePlaylist(playlistId: Long): Flow<PlaylistWithTracks?> =
        dao.observePlaylistWithTracks(playlistId)

    suspend fun ensureFavoritesPlaylist(): PlaylistEntity {
        dao.getFavoritesPlaylist()?.let { return it }
        dao.findPlaylistByName("Favorites")?.let { existing ->
            val promoted = existing.copy(isFavorites = true)
            dao.updatePlaylist(promoted)
            return promoted
        }
        val fav = PlaylistEntity(
            name = "Favorites",
            description = "Your favorite tracks in Nova Player.",
            artworkKey = "pulsar",
            isFavorites = true
        )
        val id = dao.insertPlaylist(fav)
        return fav.copy(id = id)
    }

    suspend fun initializeBuiltInSamplesIfEmpty() {
        ensureFavoritesPlaylist()
        if (dao.getTrackCount() == 0) {
            val samples = CosmicAudioGenerator.ensureCosmicSamples(context)
            val insertedIds = dao.insertTracks(samples)
            val playlistId = dao.insertPlaylist(
                PlaylistEntity(
                    name = "Cosmic Drift '95",
                    description = "Built-in galactic synthesizer sessions ready for visualizer playback.",
                    artworkKey = "nebula"
                )
            )
            insertedIds.forEachIndexed { index, trackId ->
                dao.addTrackToPlaylist(
                    PlaylistTrackCrossRef(
                        playlistId = playlistId,
                        trackId = trackId,
                        sortOrder = index
                    )
                )
            }
        }
    }

    suspend fun importLocalAudioUris(uris: List<Uri>): Int {
        val existing = dao.getAllTrackUris().toHashSet()
        val imported = LocalAudioImporter.importAudioUris(context, uris, existing)
        if (imported.isNotEmpty()) {
            dao.insertTracks(imported)
        }
        return imported.size
    }

    suspend fun resolveExternalAudioTrack(uri: Uri): TrackEntity? {
        val uriStr = uri.toString()
        dao.findTrackByUri(uriStr)?.let { return it }
        val inspected = LocalAudioImporter.inspectExternalAudioUri(context, uri) ?: return null
        return if (inspected.hasPersistablePermission) {
            val id = dao.insertTrack(inspected.track)
            inspected.track.copy(id = id)
        } else {
            val ephemeralId = -((uriStr.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L))
            inspected.track.copy(id = ephemeralId)
        }
    }

    suspend fun importLocalAudioFolder(
        treeUri: Uri,
        onProgress: suspend (FolderScanProgress) -> Unit = {}
    ): Int {
        onProgress(FolderScanProgress(isScanning = true))
        val existing = dao.getAllTrackUris().toHashSet()
        var discoveredTotal = 0
        return try {
            LocalAudioImporter.importAudioFolderTreeBatched(
                context = context,
                treeUri = treeUri,
                existingUris = existing,
                onDiscoveryProgress = { discovered ->
                    discoveredTotal = discovered
                    onProgress(
                        FolderScanProgress(
                            isScanning = true,
                            discoveredCount = discovered,
                            processedCount = 0,
                            totalNewCount = 0
                        )
                    )
                },
                onBatchImported = { batch, processed, totalNew ->
                    if (batch.isNotEmpty()) {
                        dao.insertTracks(batch)
                    }
                    onProgress(
                        FolderScanProgress(
                            isScanning = true,
                            discoveredCount = discoveredTotal,
                            processedCount = processed,
                            totalNewCount = totalNew
                        )
                    )
                }
            )
        } finally {
            onProgress(FolderScanProgress(isScanning = false))
        }
    }

    suspend fun updateTrack(track: TrackEntity) {
        dao.updateTrack(track)
    }

    suspend fun insertSingleTrack(track: TrackEntity): TrackEntity {
        val id = dao.insertTrack(track)
        return track.copy(id = id)
    }

    suspend fun resolveLyrics(track: TrackEntity): String? {
        if (!track.lyrics.isNullOrBlank()) return track.lyrics
        val extracted = LyricsExtractor.extractEmbeddedLyrics(context, track.uriString)
        if (!extracted.isNullOrBlank() && track.id > 0L) {
            dao.updateTrack(track.copy(lyrics = extracted))
        }
        return extracted
    }

    suspend fun deleteTrack(trackId: Long) {
        dao.deleteTrackById(trackId)
    }

    suspend fun recordTrackPlayed(trackId: Long) {
        dao.recordTrackPlayed(trackId, System.currentTimeMillis())
    }

    suspend fun createPlaylist(name: String, description: String, artworkKey: String): Long {
        return dao.insertPlaylist(
            PlaylistEntity(
                name = name.trim(),
                description = description.trim(),
                artworkKey = artworkKey
            )
        )
    }

    suspend fun renamePlaylist(playlist: PlaylistEntity, newName: String, newDescription: String) {
        dao.updatePlaylist(
            playlist.copy(
                name = newName.trim(),
                description = newDescription.trim()
            )
        )
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylistById(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        val order = dao.nextSortOrder(playlistId)
        dao.addTrackToPlaylist(
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = trackId,
                sortOrder = order
            )
        )
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    /**
     * Toggles [track] inside the built-in Favorites playlist.
     * Returns true if added to Favorites, false if removed.
     */
    suspend fun toggleFavoriteTrack(track: TrackEntity): Boolean {
        val favoritesPlaylist = ensureFavoritesPlaylist()
        return if (dao.isTrackInPlaylist(favoritesPlaylist.id, track.id)) {
            dao.removeTrackFromPlaylist(favoritesPlaylist.id, track.id)
            false
        } else {
            val order = dao.nextSortOrder(favoritesPlaylist.id)
            dao.addTrackToPlaylist(
                PlaylistTrackCrossRef(
                    playlistId = favoritesPlaylist.id,
                    trackId = track.id,
                    sortOrder = order
                )
            )
            true
        }
    }
}
