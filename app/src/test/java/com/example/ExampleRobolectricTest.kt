package com.example

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.NovaAudioAnalyzer
import com.example.data.db.NovaDatabase
import com.example.data.local.CosmicAudioGenerator
import com.example.data.local.NovaRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.URI
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Nova Player`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Nova Player", appName)
    }

    @Test
    fun `cosmic audio generator produces playable wav files and seeds room database`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NovaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = NovaRepository(context, db.novaDao())

        repo.initializeBuiltInSamplesIfEmpty()

        val tracks = repo.allTracks.first()
        assertEquals(3, tracks.size)
        tracks.forEach { track ->
            val file = File(URI(track.uriString))
            assertTrue("Expected WAV file to exist: ${file.path}", file.exists())
            assertTrue("Expected non-empty WAV file", file.length() > 100_000L)
        }

        val playlists = repo.playlistsWithTracks.first()
        assertEquals(1, playlists.size)
        assertEquals(3, playlists.first().tracks.size)

        val newPlaylistId = repo.createPlaylist("Deep Space", "Test mix", "galaxy")
        repo.addTrackToPlaylist(newPlaylistId, tracks.first().id)
        val updatedPlaylists = repo.playlistsWithTracks.first()
        assertEquals(2, updatedPlaylists.size)
        assertEquals(1, updatedPlaylists.first { it.playlist.id == newPlaylistId }.tracks.size)

        db.close()
    }

    @OptIn(UnstableApi::class)
    @Test
    fun `audio analyzer extracts fft energy without mutating pcm buffer position`() {
        NovaAudioAnalyzer.flush(sampleRateHz = 44100, channelCount = 1, encoding = C.ENCODING_PCM_16BIT)
        NovaAudioAnalyzer.setPlaybackActive(true)

        val samples = 512
        val buffer = ByteBuffer.allocateDirect(samples * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until samples) {
            val s = (sin(2.0 * PI * 440.0 * i / 44100.0) * 16000.0).toInt().toShort()
            buffer.putShort(s)
        }
        buffer.flip()
        val originalPos = buffer.position()

        // Ensure throttling doesn't skip first call
        Thread.sleep(25)
        NovaAudioAnalyzer.handleBuffer(buffer)

        assertEquals("Buffer position must remain untouched", originalPos, buffer.position())
        val frame = NovaAudioAnalyzer.spectrumFlow.value
        assertTrue("Expected active spectrum frame", frame.isActive)
        assertTrue("Expected non-zero mid/peak energy", frame.peak > 0f)

        NovaAudioAnalyzer.setPlaybackActive(false)
    }
}
