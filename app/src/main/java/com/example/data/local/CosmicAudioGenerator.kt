package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.data.db.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object CosmicAudioGenerator {

    private const val SAMPLE_RATE = 22050
    private const val DURATION_SECONDS = 16

    suspend fun ensureCosmicSamples(context: Context): List<TrackEntity> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "cosmic_tracks").apply { mkdirs() }

        val specs = listOf(
            CosmicSpec(
                fileName = "nebula_drift_95.wav",
                title = "Nebula Drift '95",
                artist = "Nova Synthesizer",
                album = "Cosmic Drift Sessions",
                genre = "Synthwave",
                year = "1995",
                artworkKey = "nebula",
                bpm = 118.0,
                rootHz = 110.0, // A2
                chordRatios = listOf(1.0, 1.2, 1.5, 1.8),
                arpRatios = listOf(2.0, 2.4, 3.0, 3.6, 4.0, 3.0),
                warmth = 0.55
            ),
            CosmicSpec(
                fileName = "pulsar_echo.wav",
                title = "Pulsar Echo",
                artist = "Nova Synthesizer",
                album = "Deep Field Telemetry",
                genre = "Cosmic Electronic",
                year = "2026",
                artworkKey = "pulsar",
                bpm = 128.0,
                rootHz = 98.0, // G2
                chordRatios = listOf(1.0, 1.25, 1.5, 1.875),
                arpRatios = listOf(2.0, 2.5, 3.0, 4.0, 3.0, 2.5),
                warmth = 0.72
            ),
            CosmicSpec(
                fileName = "event_horizon.wav",
                title = "Event Horizon",
                artist = "Nova Synthesizer",
                album = "Andromeda Suite",
                genre = "Ambient Space",
                year = "2026",
                artworkKey = "galaxy",
                bpm = 96.0,
                rootHz = 82.41, // E2
                chordRatios = listOf(1.0, 1.189, 1.498, 1.782),
                arpRatios = listOf(2.0, 2.378, 2.996, 3.564, 4.0, 2.996),
                warmth = 0.45
            )
        )

        specs.map { spec ->
            val file = File(dir, spec.fileName)
            if (!file.exists() || file.length() < 1024L) {
                writeSynthesizedWav(file, spec)
            }
            TrackEntity(
                uriString = Uri.fromFile(file).toString(),
                title = spec.title,
                artist = spec.artist,
                album = spec.album,
                durationMs = DURATION_SECONDS * 1000L,
                artworkKey = spec.artworkKey,
                isBuiltIn = true,
                genre = spec.genre,
                year = spec.year
            )
        }
    }

    private fun writeSynthesizedWav(file: File, spec: CosmicSpec) {
        val totalSamples = SAMPLE_RATE * DURATION_SECONDS
        val dataSize = totalSamples * 2
        val beatSec = 60.0 / spec.bpm
        val halfBeatSec = beatSec / 2.0

        BufferedOutputStream(FileOutputStream(file), 32768).use { out ->
            // RIFF Header
            out.write("RIFF".toByteArray(Charsets.US_ASCII))
            writeIntLE(out, 36 + dataSize)
            out.write("WAVE".toByteArray(Charsets.US_ASCII))
            out.write("fmt ".toByteArray(Charsets.US_ASCII))
            writeIntLE(out, 16) // Subchunk1Size (PCM)
            writeShortLE(out, 1) // AudioFormat = 1 (PCM)
            writeShortLE(out, 1) // NumChannels = 1 (Mono)
            writeIntLE(out, SAMPLE_RATE)
            writeIntLE(out, SAMPLE_RATE * 2) // ByteRate
            writeShortLE(out, 2) // BlockAlign
            writeShortLE(out, 16) // BitsPerSample
            out.write("data".toByteArray(Charsets.US_ASCII))
            writeIntLE(out, dataSize)

            val twoPi = 2.0 * PI
            val arpCount = spec.arpRatios.size

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE

                // Smooth global fade-in & fade-out (0.6s)
                val fadeIn = (t / 0.6).coerceIn(0.0, 1.0)
                val fadeOut = ((DURATION_SECONDS - t) / 0.6).coerceIn(0.0, 1.0)
                val masterEnv = fadeIn * fadeOut

                // Rhythmic kick / sub-bass pulse on each beat for crisp BPM & WMP burst response
                val beatPhase = (t % beatSec) / beatSec
                val kickEnv = exp(-beatPhase * 8.5)
                val kickFreq = spec.rootHz * (0.6 + 1.4 * exp(-beatPhase * 22.0))
                val kick = sin(twoPi * kickFreq * t) * kickEnv * 0.48

                // Warm cosmic pad chord (slow LFO shimmer)
                val lfo = 0.5 + 0.5 * sin(twoPi * 0.25 * t)
                var pad = 0.0
                for (r in spec.chordRatios) {
                    val f = spec.rootHz * 2.0 * r
                    pad += sin(twoPi * f * t) * 0.14
                    pad += sin(twoPi * (f * 1.003) * t) * 0.08 * lfo
                }

                // Sparkling starlight arpeggio on eighth notes
                val stepIndex = (t / halfBeatSec).toInt()
                val stepPhase = (t % halfBeatSec) / halfBeatSec
                val arpEnv = exp(-stepPhase * 5.0)
                val arpFreq = spec.rootHz * 2.0 * spec.arpRatios[stepIndex % arpCount]
                val arp = (sin(twoPi * arpFreq * t) + 0.35 * sin(twoPi * arpFreq * 2.0 * t)) *
                    arpEnv * 0.24 * spec.warmth

                // High cosmic shimmer harmonic
                val shimmer = sin(twoPi * (spec.rootHz * 8.0) * t) *
                    (0.04 + 0.05 * sin(twoPi * 0.5 * t))

                val mixed = ((kick + pad + arp + shimmer) * masterEnv).coerceIn(-0.98, 0.98)
                val sampleInt = (mixed * 32767.0).toInt().coerceIn(-32768, 32767)
                out.write(sampleInt and 0xFF)
                out.write((sampleInt shr 8) and 0xFF)
            }
        }
    }

    private fun writeIntLE(out: BufferedOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value shr 8) and 0xFF)
        out.write((value shr 16) and 0xFF)
        out.write((value shr 24) and 0xFF)
    }

    private fun writeShortLE(out: BufferedOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value shr 8) and 0xFF)
    }

    private data class CosmicSpec(
        val fileName: String,
        val title: String,
        val artist: String,
        val album: String,
        val genre: String,
        val year: String,
        val artworkKey: String,
        val bpm: Double,
        val rootHz: Double,
        val chordRatios: List<Double>,
        val arpRatios: List<Double>,
        val warmth: Double
    )
}
