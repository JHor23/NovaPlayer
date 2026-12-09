package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.db.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class AudioCutResult(
    val savedUri: Uri,
    val createdTrack: TrackEntity,
    val displayTitle: String
)

object AudioCutter {

    /**
     * Trims [startMs, endMs] from [track] into either a lossless M4A (when source is MP4/AAC)
     * or a clean stereo/mono PCM WAV file, saving to MediaStore (API 29+) or external files dir.
     */
    suspend fun trimTrack(
        context: Context,
        track: TrackEntity,
        startMs: Long,
        endMs: Long,
        outputTitle: String,
        forRingtone: Boolean
    ): Result<AudioCutResult> = withContext(Dispatchers.IO) {
        runCatching {
            val safeEndMs = endMs.coerceAtLeast(startMs + 500L)
            val safeTitle = outputTitle.trim().ifBlank { "${track.title} (Cut)" }
            val fileBaseName = safeTitle.replace(Regex("""[^\w\s\-()]"""), "_").take(64).ifBlank { "nova_cut" }
            val tempDir = File(context.cacheDir, "audio_cutter").apply { mkdirs() }

            val sourceUri = Uri.parse(track.uriString)
            val extractor = MediaExtractor()
            var selectedTrackIndex = -1
            var selectedFormat: MediaFormat? = null

            try {
                if (sourceUri.scheme == "file") {
                    extractor.setDataSource(sourceUri.path ?: error("Invalid file path"))
                } else {
                    extractor.setDataSource(context, sourceUri, null)
                }

                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("audio/")) {
                        selectedTrackIndex = i
                        selectedFormat = format
                        break
                    }
                }
                if (selectedTrackIndex == -1 || selectedFormat == null) {
                    error("No decodable audio track found.")
                }

                val mime = selectedFormat.getString(MediaFormat.KEY_MIME) ?: "audio/mpeg"
                val canDirectMuxMp4 = mime == MediaFormat.MIMETYPE_AUDIO_AAC || mime == "audio/mp4a-latm"

                val (tempOutFile, outExt, outMime) = if (canDirectMuxMp4) {
                    val m4aFile = File(tempDir, "${fileBaseName}_${System.currentTimeMillis()}.m4a")
                    val directOk = runCatching {
                        directMuxTrim(
                            extractor = extractor,
                            trackIndex = selectedTrackIndex,
                            format = selectedFormat,
                            startUs = startMs * 1000L,
                            endUs = safeEndMs * 1000L,
                            outFile = m4aFile
                        )
                    }.isSuccess
                    if (directOk && m4aFile.exists() && m4aFile.length() > 1024L) {
                        Triple(m4aFile, "m4a", "audio/mp4")
                    } else {
                        m4aFile.delete()
                        val wavFile = File(tempDir, "${fileBaseName}_${System.currentTimeMillis()}.wav")
                        decodeToWavTrim(
                            context = context,
                            sourceUri = sourceUri,
                            startUs = startMs * 1000L,
                            endUs = safeEndMs * 1000L,
                            outFile = wavFile
                        )
                        Triple(wavFile, "wav", "audio/wav")
                    }
                } else {
                    val wavFile = File(tempDir, "${fileBaseName}_${System.currentTimeMillis()}.wav")
                    decodeToWavTrim(
                        context = context,
                        sourceUri = sourceUri,
                        startUs = startMs * 1000L,
                        endUs = safeEndMs * 1000L,
                        outFile = wavFile
                    )
                    Triple(wavFile, "wav", "audio/wav")
                }

                val persistedUri = publishTrimmedAudio(
                    context = context,
                    tempFile = tempOutFile,
                    displayTitle = safeTitle,
                    ext = outExt,
                    mimeType = outMime,
                    forRingtone = forRingtone
                )
                tempOutFile.delete()

                val durationMs = (safeEndMs - startMs).coerceAtLeast(500L)
                val newTrack = TrackEntity(
                    uriString = persistedUri.toString(),
                    title = safeTitle,
                    artist = track.artist,
                    album = if (forRingtone) "Nova Ringtones" else "Nova Cuts",
                    durationMs = durationMs,
                    artworkKey = track.artworkKey,
                    isBuiltIn = false
                )
                AudioCutResult(
                    savedUri = persistedUri,
                    createdTrack = newTrack,
                    displayTitle = safeTitle
                )
            } finally {
                runCatching { extractor.release() }
            }
        }
    }

    private fun directMuxTrim(
        extractor: MediaExtractor,
        trackIndex: Int,
        format: MediaFormat,
        startUs: Long,
        endUs: Long,
        outFile: File
    ) {
        extractor.selectTrack(trackIndex)
        extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false
        try {
            val muxTrackIndex = muxer.addTrack(format)
            muxer.start()
            muxerStarted = true

            val maxInput = if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(64 * 1024)
            } else {
                256 * 1024
            }
            val buffer = ByteBuffer.allocate(maxInput)
            val info = MediaCodec.BufferInfo()
            var basePtsUs = -1L

            while (true) {
                info.offset = 0
                info.size = extractor.readSampleData(buffer, 0)
                if (info.size < 0) break
                val sampleTime = extractor.sampleTime
                if (sampleTime > endUs) break
                if (sampleTime >= startUs) {
                    if (basePtsUs < 0L) basePtsUs = sampleTime
                    info.presentationTimeUs = (sampleTime - basePtsUs).coerceAtLeast(0L)
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(muxTrackIndex, buffer, info)
                }
                if (!extractor.advance()) break
            }
        } finally {
            if (muxerStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
        }
    }

    private fun decodeToWavTrim(
        context: Context,
        sourceUri: Uri,
        startUs: Long,
        endUs: Long,
        outFile: File
    ) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            if (sourceUri.scheme == "file") {
                extractor.setDataSource(sourceUri.path ?: error("Invalid file path"))
            } else {
                extractor.setDataSource(context, sourceUri, null)
            }

            var audioIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val m = f.getString(MediaFormat.KEY_MIME) ?: ""
                if (m.startsWith("audio/")) {
                    audioIndex = i
                    format = f
                    break
                }
            }
            if (audioIndex == -1 || format == null) error("No audio track found.")

            val mime = format.getString(MediaFormat.KEY_MIME) ?: error("Missing audio MIME type.")
            extractor.selectTrack(audioIndex)
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44100
            var channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 2

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val pcmOut = ByteArrayOutputStream()
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inputBuf = codec.getInputBuffer(inIdx)
                        if (inputBuf != null) {
                            val sampleSize = extractor.readSampleData(inputBuf, 0)
                            val sampleTime = extractor.sampleTime
                            if (sampleSize < 0 || sampleTime > endUs) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            val pts = bufferInfo.presentationTimeUs
                            if (pts >= startUs && pts <= endUs) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                val chunk = ByteArray(bufferInfo.size)
                                outBuf.get(chunk)
                                pcmOut.write(chunk)
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            val pcmBytes = pcmOut.toByteArray()
            if (pcmBytes.isEmpty()) error("Selected trim range produced no audio frames.")
            writeWavFile(outFile, pcmBytes, sampleRate, channelCount)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun writeWavFile(
        outFile: File,
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int
    ) {
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val totalDataLen = pcmData.size + 36
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1.toShort()) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmData.size)
        }.array()

        FileOutputStream(outFile).use { fos ->
            fos.write(header)
            fos.write(pcmData)
        }
        // Validate RIFF size consistency
        RandomAccessFile(outFile, "rw").use { raf ->
            raf.seek(4)
            val len = (outFile.length() - 8).toInt()
            raf.write(
                ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(len).array()
            )
        }
    }

    private fun publishTrimmedAudio(
        context: Context,
        tempFile: File,
        displayTitle: String,
        ext: String,
        mimeType: String,
        forRingtone: Boolean
    ): Uri {
        val fileName = "${displayTitle.replace(Regex("""[^\w\s\-()]"""), "_").take(50)}.$ext"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val relPath = if (forRingtone) {
                Environment.DIRECTORY_RINGTONES
            } else {
                "${Environment.DIRECTORY_MUSIC}/NovaCuts"
            }
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.TITLE, displayTitle)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.RELATIVE_PATH, relPath)
                put(MediaStore.Audio.Media.IS_MUSIC, if (forRingtone) 0 else 1)
                put(MediaStore.Audio.Media.IS_RINGTONE, if (forRingtone) 1 else 0)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    tempFile.inputStream().use { input -> input.copyTo(out) }
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
                return uri
            }
        }

        val dirType = if (forRingtone) Environment.DIRECTORY_RINGTONES else Environment.DIRECTORY_MUSIC
        val destDir = context.getExternalFilesDir(dirType) ?: File(context.filesDir, "cosmic_tracks").apply { mkdirs() }
        val destFile = File(destDir, fileName)
        tempFile.copyTo(destFile, overwrite = true)
        return Uri.fromFile(destFile)
    }
}
