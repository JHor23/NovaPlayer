package com.example

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import com.example.audio.NovaAudioAnalyzer
import com.example.audio.pickRandomStartIndex
import com.example.data.db.TrackEntity
import com.example.data.local.LyricsExtractor
import com.example.data.local.SongInfoInspector
import com.example.ui.components.formatSleepCountdown
import com.example.ui.model.LibraryFilterCategory
import com.example.ui.model.LibraryFilterEngine
import com.example.ui.model.LibrarySortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class ExampleUnitTest {

    @OptIn(UnstableApi::class)
    @Test
    fun audioAnalyzer_extractsFftEnergy_withoutMutatingBufferPosition() {
        NovaAudioAnalyzer.flush(sampleRateHz = 44100, channelCount = 1, encoding = C.ENCODING_PCM_16BIT)
        NovaAudioAnalyzer.setPlaybackActive(true)

        val samples = 512
        val buffer = ByteBuffer.allocateDirect(samples * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until samples) {
            val s = (sin(2.0 * PI * 440.0 * i / 44100.0) * 18000.0).toInt().toShort()
            buffer.putShort(s)
        }
        buffer.flip()
        val originalPos = buffer.position()

        Thread.sleep(25)
        NovaAudioAnalyzer.handleBuffer(buffer)

        assertEquals(originalPos, buffer.position())
        val frame = NovaAudioAnalyzer.spectrumFlow.value
        assertTrue(frame.isActive)
        assertTrue(frame.peak > 0f)
        assertTrue(frame.mid > 0f)

        NovaAudioAnalyzer.setPlaybackActive(false)
    }

    @Test
    fun lyricsExtractor_parsesLrcTimestampsAndPlainLines() {
        val raw = """
            [ti:Nova Drift]
            [00:12.50] Starlight fades into cyan
            [01:05.25] Orbiting the pulsar core
            Plain un-timed chorus line
        """.trimIndent()

        val parsed = LyricsExtractor.parseLines(raw)
        assertEquals(3, parsed.size)
        assertEquals(12_500L, parsed[0].timestampMs)
        assertEquals("Starlight fades into cyan", parsed[0].text)
        assertEquals(65_250L, parsed[1].timestampMs)
        assertEquals("Orbiting the pulsar core", parsed[1].text)
        assertNull(parsed[2].timestampMs)
        assertEquals("Plain un-timed chorus line", parsed[2].text)
    }

    @Test
    fun songInfoInspector_formatsAudioSpecsCleanly() {
        assertEquals("FLAC", SongInfoInspector.formatFormatLabel("audio/flac", "track.flac"))
        assertEquals("M4A / AAC", SongInfoInspector.formatFormatLabel("audio/mp4a-latm", "song.m4a"))
        assertEquals("MP3", SongInfoInspector.formatFormatLabel(null, "cosmic_track.mp3"))
        assertEquals("44.1 kHz", SongInfoInspector.formatSampleRate(44100))
        assertEquals("48 kHz", SongInfoInspector.formatSampleRate(48000))
        assertEquals("Stereo (2 ch)", SongInfoInspector.formatChannels(2))
        assertEquals("Mono (1 ch)", SongInfoInspector.formatChannels(1))
        assertEquals("320 kbps", SongInfoInspector.formatBitrate(320))
        assertEquals("4.00 MB", SongInfoInspector.formatFileSize(4L * 1024L * 1024L))
        assertEquals("512 KB", SongInfoInspector.formatFileSize(512L * 1024L))
    }

    @Test
    fun libraryFilterEngine_groupsAndFiltersByArtistAlbumGenreYearAndFavorites() {
        val t1 = TrackEntity(
            id = 1L, uriString = "file:///1.mp3", title = "Solar Wind",
            artist = "Nova Synth", album = "Orbit I", durationMs = 200_000L,
            genre = "Synthwave", year = "1995"
        )
        val t2 = TrackEntity(
            id = 2L, uriString = "file:///2.mp3", title = "Lunar Drift",
            artist = "Nova Synth", album = "Orbit II", durationMs = 300_000L,
            genre = "Ambient", year = "2026"
        )
        val t3 = TrackEntity(
            id = 3L, uriString = "file:///3.mp3", title = "Cosmic Gate",
            artist = "Astro Pulse", album = "Orbit I", durationMs = 150_000L,
            genre = "Synthwave", year = "2026"
        )
        val all = listOf(t1, t2, t3)

        val genreGroups = LibraryFilterEngine.buildGroups(all, LibraryFilterCategory.GENRE, "")
        assertEquals(listOf("Ambient", "Synthwave"), genreGroups.map { it.title })
        assertEquals(2, genreGroups.first { it.title == "Synthwave" }.trackCount)

        val filteredByGenre = LibraryFilterEngine.filterAndSortTracks(
            tracks = all,
            category = LibraryFilterCategory.GENRE,
            selectedGroupKey = "synthwave",
            favoriteTrackIds = setOf(2L, 3L),
            searchQuery = "",
            sortOrder = LibrarySortOrder.DURATION_DESC
        )
        assertEquals(listOf(1L, 3L), filteredByGenre.map { it.id })

        val filteredFavs = LibraryFilterEngine.filterAndSortTracks(
            tracks = all,
            category = LibraryFilterCategory.FAVORITES,
            selectedGroupKey = null,
            favoriteTrackIds = setOf(2L),
            searchQuery = "",
            sortOrder = LibrarySortOrder.TITLE_ASC
        )
        assertEquals(listOf(2L), filteredFavs.map { it.id })
    }

    @Test
    fun sleepTimer_formatsCountdownStrings() {
        assertEquals("15:00", formatSleepCountdown(15 * 60_000L))
        assertEquals("00:05", formatSleepCountdown(4_200L))
        assertEquals("1:05:30", formatSleepCountdown(3930_000L))
    }

    @Test
    fun libraryFilterEngine_filtersAndOrdersMostPlayedAndRecentlyPlayed() {
        val unplayed = TrackEntity(
            id = 1L, uriString = "file:///1.mp3", title = "Unplayed",
            artist = "Artist", album = "Album", durationMs = 120_000L,
            playCount = 0, lastPlayedAt = null
        )
        val olderHit = TrackEntity(
            id = 2L, uriString = "file:///2.mp3", title = "Older Hit",
            artist = "Artist", album = "Album", durationMs = 180_000L,
            playCount = 12, lastPlayedAt = 1000L
        )
        val latestPlay = TrackEntity(
            id = 3L, uriString = "file:///3.mp3", title = "Latest Play",
            artist = "Artist", album = "Album", durationMs = 200_000L,
            playCount = 2, lastPlayedAt = 5000L
        )
        val all = listOf(unplayed, olderHit, latestPlay)

        val mostPlayed = LibraryFilterEngine.filterAndSortTracks(
            tracks = all,
            category = LibraryFilterCategory.MOST_PLAYED,
            selectedGroupKey = null,
            favoriteTrackIds = emptySet(),
            searchQuery = "",
            sortOrder = LibrarySortOrder.RECENT
        )
        assertEquals(listOf(2L, 3L), mostPlayed.map { it.id })

        val recentlyPlayed = LibraryFilterEngine.filterAndSortTracks(
            tracks = all,
            category = LibraryFilterCategory.RECENTLY_PLAYED,
            selectedGroupKey = null,
            favoriteTrackIds = emptySet(),
            searchQuery = "",
            sortOrder = LibrarySortOrder.RECENT
        )
        assertEquals(listOf(3L, 2L), recentlyPlayed.map { it.id })
    }

    @Test
    fun pickRandomStartIndex_excludesPreviousTrackWhenMultipleTracksExist() {
        assertEquals(0, pickRandomStartIndex(emptyList(), excludeTrackId = null))
        assertEquals(0, pickRandomStartIndex(listOf(10L), excludeTrackId = 10L))

        val ids = listOf(1L, 2L, 3L)
        repeat(25) { seed ->
            val pickedIdx = pickRandomStartIndex(
                trackIds = ids,
                excludeTrackId = 1L,
                random = Random(seed)
            )
            assertTrue("Expected index in bounds", pickedIdx in ids.indices)
            assertTrue("Expected a different song than last launch", ids[pickedIdx] != 1L)
        }
    }
}
