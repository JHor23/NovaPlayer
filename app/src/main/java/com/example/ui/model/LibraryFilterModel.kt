package com.example.ui.model

import com.example.data.db.TrackEntity

enum class LibraryFilterCategory(val label: String) {
    ALL("All"),
    ARTIST("Artist"),
    ALBUM("Album"),
    GENRE("Genre"),
    MOST_PLAYED("Most Played"),
    RECENTLY_PLAYED("Recently Played"),
    FAVORITES("Favorites"),
    YEAR("Year")
}

enum class LibrarySortOrder(val label: String) {
    RECENT("Recent"),
    MOST_PLAYED("Most Played"),
    RECENTLY_PLAYED("Recently Played"),
    TITLE_ASC("Title A–Z"),
    ARTIST_ASC("Artist A–Z"),
    ALBUM_ASC("Album A–Z"),
    DURATION_DESC("Duration"),
    YEAR_DESC("Year")
}

data class LibraryGroupItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val artworkKey: String,
    val trackCount: Int,
    val totalDurationMs: Long
)

object LibraryFilterEngine {

    fun buildGroups(
        tracks: List<TrackEntity>,
        category: LibraryFilterCategory,
        searchQuery: String
    ): List<LibraryGroupItem> {
        if (category != LibraryFilterCategory.ARTIST &&
            category != LibraryFilterCategory.ALBUM &&
            category != LibraryFilterCategory.GENRE &&
            category != LibraryFilterCategory.YEAR
        ) {
            return emptyList()
        }

        val grouped: Map<String, List<TrackEntity>> = when (category) {
            LibraryFilterCategory.ARTIST -> tracks.groupBy {
                it.artist.trim().ifBlank { "Unknown Artist" }
            }
            LibraryFilterCategory.ALBUM -> tracks.groupBy {
                it.album.trim().ifBlank { "Unknown Album" }
            }
            LibraryFilterCategory.GENRE -> tracks.groupBy {
                it.genre.trim().ifBlank { "Unknown Genre" }
            }
            LibraryFilterCategory.YEAR -> tracks.groupBy {
                it.year?.trim()?.takeIf { y -> y.isNotEmpty() } ?: "Unknown Year"
            }
            else -> emptyMap()
        }

        val items = grouped.entries.map { (groupTitle, groupTracks) ->
            val first = groupTracks.first()
            val totalMs = groupTracks.sumOf { it.durationMs }
            val subtitle = when (category) {
                LibraryFilterCategory.ALBUM -> {
                    val distinctArtists = groupTracks.map { it.artist }.distinct()
                    val artistLine = if (distinctArtists.size == 1) distinctArtists.first() else "${distinctArtists.size} artists"
                    "$artistLine • ${groupTracks.size} ${if (groupTracks.size == 1) "track" else "tracks"}"
                }
                else -> "${groupTracks.size} ${if (groupTracks.size == 1) "track" else "tracks"}"
            }
            LibraryGroupItem(
                key = groupTitle.lowercase(),
                title = groupTitle,
                subtitle = subtitle,
                artworkKey = first.artworkKey,
                trackCount = groupTracks.size,
                totalDurationMs = totalMs
            )
        }

        val filtered = if (searchQuery.isBlank()) {
            items
        } else {
            items.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                    it.subtitle.contains(searchQuery, ignoreCase = true)
            }
        }

        return when (category) {
            LibraryFilterCategory.YEAR -> filtered.sortedWith(
                compareByDescending<LibraryGroupItem> { it.title != "Unknown Year" }
                    .thenByDescending { it.title }
            )
            else -> filtered.sortedBy { it.title.lowercase() }
        }
    }

    fun filterAndSortTracks(
        tracks: List<TrackEntity>,
        category: LibraryFilterCategory,
        selectedGroupKey: String?,
        favoriteTrackIds: Set<Long>,
        searchQuery: String,
        sortOrder: LibrarySortOrder
    ): List<TrackEntity> {
        val categoryFiltered = when (category) {
            LibraryFilterCategory.ALL -> tracks
            LibraryFilterCategory.FAVORITES -> tracks.filter { it.id in favoriteTrackIds }
            LibraryFilterCategory.MOST_PLAYED -> tracks.filter { it.playCount > 0 }
            LibraryFilterCategory.RECENTLY_PLAYED -> tracks.filter { it.lastPlayedAt != null }
            LibraryFilterCategory.ARTIST -> if (selectedGroupKey == null) tracks else tracks.filter {
                it.artist.trim().ifBlank { "Unknown Artist" }.equals(selectedGroupKey, ignoreCase = true)
            }
            LibraryFilterCategory.ALBUM -> if (selectedGroupKey == null) tracks else tracks.filter {
                it.album.trim().ifBlank { "Unknown Album" }.equals(selectedGroupKey, ignoreCase = true)
            }
            LibraryFilterCategory.GENRE -> if (selectedGroupKey == null) tracks else tracks.filter {
                it.genre.trim().ifBlank { "Unknown Genre" }.equals(selectedGroupKey, ignoreCase = true)
            }
            LibraryFilterCategory.YEAR -> if (selectedGroupKey == null) tracks else tracks.filter {
                (it.year?.trim()?.takeIf { y -> y.isNotEmpty() } ?: "Unknown Year")
                    .equals(selectedGroupKey, ignoreCase = true)
            }
        }

        val queryFiltered = if (searchQuery.isBlank()) {
            categoryFiltered
        } else {
            categoryFiltered.filter { track ->
                track.title.contains(searchQuery, ignoreCase = true) ||
                    track.artist.contains(searchQuery, ignoreCase = true) ||
                    track.album.contains(searchQuery, ignoreCase = true) ||
                    track.genre.contains(searchQuery, ignoreCase = true) ||
                    (track.year?.contains(searchQuery, ignoreCase = true) == true)
            }
        }

        val effectiveSort = if (sortOrder == LibrarySortOrder.RECENT) {
            when (category) {
                LibraryFilterCategory.MOST_PLAYED -> LibrarySortOrder.MOST_PLAYED
                LibraryFilterCategory.RECENTLY_PLAYED -> LibrarySortOrder.RECENTLY_PLAYED
                else -> LibrarySortOrder.RECENT
            }
        } else {
            sortOrder
        }

        return when (effectiveSort) {
            LibrarySortOrder.RECENT -> queryFiltered
            LibrarySortOrder.MOST_PLAYED -> queryFiltered.sortedWith(
                compareByDescending<TrackEntity> { it.playCount }
                    .thenByDescending { it.lastPlayedAt ?: 0L }
                    .thenBy { it.title.lowercase() }
            )
            LibrarySortOrder.RECENTLY_PLAYED -> queryFiltered.sortedWith(
                compareByDescending<TrackEntity> { it.lastPlayedAt ?: 0L }
                    .thenByDescending { it.playCount }
                    .thenBy { it.title.lowercase() }
            )
            LibrarySortOrder.TITLE_ASC -> queryFiltered.sortedBy { it.title.lowercase() }
            LibrarySortOrder.ARTIST_ASC -> queryFiltered.sortedWith(
                compareBy<TrackEntity> { it.artist.lowercase() }.thenBy { it.title.lowercase() }
            )
            LibrarySortOrder.ALBUM_ASC -> queryFiltered.sortedWith(
                compareBy<TrackEntity> { it.album.lowercase() }.thenBy { it.title.lowercase() }
            )
            LibrarySortOrder.DURATION_DESC -> queryFiltered.sortedByDescending { it.durationMs }
            LibrarySortOrder.YEAR_DESC -> queryFiltered.sortedWith(
                compareByDescending<TrackEntity> { !it.year.isNullOrBlank() }
                    .thenByDescending { it.year ?: "" }
                    .thenBy { it.title.lowercase() }
            )
        }
    }
}
