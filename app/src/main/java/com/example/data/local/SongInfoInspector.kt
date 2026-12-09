package com.example.data.local

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.db.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class SongTechnicalInfo(
    val formatLabel: String,
    val mimeType: String? = null,
    val bitrateKbps: Int? = null,
    val sampleRateHz: Int? = null,
    val channelCount: Int? = null,
    val fileSizeBytes: Long? = null,
    val year: String? = null,
    val genre: String? = null,
    val trackNumber: String? = null,
    val composer: String? = null,
    val fileName: String? = null,
    val sourceLocation: String
)

object SongInfoInspector {

    suspend fun inspect(context: Context, track: TrackEntity): SongTechnicalInfo =
        withContext(Dispatchers.IO) {
            val uri = Uri.parse(track.uriString)
            var mimeType: String? = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            var bitrateKbps: Int? = null
            var sampleRateHz: Int? = null
            var channelCount: Int? = null
            var fileSizeBytes: Long? = null
            var year: String? = null
            var genre: String? = null
            var trackNumber: String? = null
            var composer: String? = null
            var fileName: String? = null

            // 1. Inspect file size & display name
            when (uri.scheme) {
                "file" -> {
                    val file = uri.path?.let(::File)
                    if (file != null && file.exists()) {
                        fileSizeBytes = file.length().takeIf { it > 0L }
                        fileName = file.name
                    }
                }
                "content" -> {
                    runCatching {
                        context.contentResolver.query(
                            uri,
                            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                            null,
                            null,
                            null
                        )?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                                if (nameIdx >= 0) {
                                    fileName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }
                                }
                                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                                    fileSizeBytes = cursor.getLong(sizeIdx).takeIf { it > 0L }
                                }
                            }
                        }
                    }
                }
                "android.resource" -> {
                    val resName = uri.lastPathSegment
                    fileName = resName?.let { "$it (bundled)" }
                    val resId = resName?.toIntOrNull()
                    if (resId != null) {
                        runCatching {
                            context.resources.openRawResourceFd(resId)?.use { afd ->
                                if (afd.length > 0L) fileSizeBytes = afd.length
                            }
                        }
                    }
                }
            }

            // 2. Inspect rich metadata via MediaMetadataRetriever
            val retriever = MediaMetadataRetriever()
            try {
                val configured = configureRetriever(context, retriever, uri)
                if (configured) {
                    if (mimeType.isNullOrBlank()) {
                        mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                    }
                    bitrateKbps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                        ?.toIntOrNull()
                        ?.takeIf { it > 0 }
                        ?.let { it / 1000 }
                    year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                        ?.trim()?.takeIf { it.isNotEmpty() }
                    genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                        ?.trim()?.takeIf { it.isNotEmpty() }
                    trackNumber = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                        ?.trim()?.takeIf { it.isNotEmpty() }
                    composer = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COMPOSER)
                        ?.trim()?.takeIf { it.isNotEmpty() }
                }
            } catch (_: Throwable) {
                // Ignore unsupported retriever fields on exotic containers
            } finally {
                runCatching { retriever.release() }
            }

            // 3. Inspect exact audio track sample rate / channels via MediaExtractor
            val extractor = MediaExtractor()
            try {
                if (configureExtractor(context, extractor, uri)) {
                    for (i in 0 until extractor.trackCount) {
                        val format = extractor.getTrackFormat(i)
                        val trackMime = format.getString(MediaFormat.KEY_MIME)
                        if (trackMime?.startsWith("audio/") == true) {
                            if (mimeType.isNullOrBlank()) {
                                mimeType = trackMime
                            }
                            if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                sampleRateHz = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).takeIf { it > 0 }
                            }
                            if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).takeIf { it > 0 }
                            }
                            if (bitrateKbps == null && format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                                bitrateKbps = format.getInteger(MediaFormat.KEY_BIT_RATE)
                                    .takeIf { it > 0 }
                                    ?.let { it / 1000 }
                            }
                            break
                        }
                    }
                }
            } catch (_: Throwable) {
                // Fallback gracefully when container doesn't expose MediaFormat track details
            } finally {
                runCatching { extractor.release() }
            }

            if (track.isBuiltIn && mimeType.isNullOrBlank()) {
                mimeType = "audio/wav"
            }

            val sourceLocation = when {
                track.isBuiltIn -> "Built-in Nova Audio"
                uri.scheme == "file" -> uri.path ?: track.uriString
                else -> uri.lastPathSegment?.takeIf { it.isNotBlank() } ?: track.uriString
            }

            SongTechnicalInfo(
                formatLabel = formatFormatLabel(mimeType, fileName ?: track.uriString),
                mimeType = mimeType,
                bitrateKbps = bitrateKbps,
                sampleRateHz = sampleRateHz,
                channelCount = channelCount,
                fileSizeBytes = fileSizeBytes,
                year = year ?: track.year,
                genre = genre ?: track.genre.takeIf { it != "Unknown Genre" },
                trackNumber = trackNumber,
                composer = composer,
                fileName = fileName,
                sourceLocation = sourceLocation
            )
        }

    private fun configureRetriever(
        context: Context,
        retriever: MediaMetadataRetriever,
        uri: Uri
    ): Boolean = runCatching {
        when (uri.scheme) {
            "file" -> {
                val path = uri.path ?: return false
                retriever.setDataSource(path)
                true
            }
            "android.resource" -> {
                val resId = uri.lastPathSegment?.toIntOrNull() ?: return false
                context.resources.openRawResourceFd(resId)?.use { afd ->
                    retriever.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                } ?: return false
                true
            }
            else -> {
                retriever.setDataSource(context, uri)
                true
            }
        }
    }.getOrDefault(false)

    private fun configureExtractor(
        context: Context,
        extractor: MediaExtractor,
        uri: Uri
    ): Boolean = runCatching {
        when (uri.scheme) {
            "file" -> {
                val path = uri.path ?: return false
                extractor.setDataSource(path)
                true
            }
            "android.resource" -> {
                val resId = uri.lastPathSegment?.toIntOrNull() ?: return false
                context.resources.openRawResourceFd(resId)?.use { afd ->
                    extractor.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                } ?: return false
                true
            }
            else -> {
                extractor.setDataSource(context, uri, null)
                true
            }
        }
    }.getOrDefault(false)

    fun formatFormatLabel(mimeType: String?, pathOrName: String?): String {
        val mime = mimeType.orEmpty().lowercase(Locale.US)
        val ext = pathOrName.orEmpty().substringAfterLast('.', "").lowercase(Locale.US)
        return when {
            mime.contains("flac") || ext == "flac" -> "FLAC"
            mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac") || ext == "m4a" || ext == "aac" -> "M4A / AAC"
            mime.contains("wav") || mime.contains("x-wav") || ext == "wav" -> "WAV (PCM)"
            mime.contains("opus") || ext == "opus" -> "OPUS"
            mime.contains("ogg") || mime.contains("vorbis") || ext == "ogg" -> "OGG Vorbis"
            mime.contains("mpeg") || mime.contains("mp3") || ext == "mp3" -> "MP3"
            mime.contains("raw") -> "PCM Audio"
            mime.isNotBlank() -> mime.substringAfter('/').uppercase(Locale.US)
            ext.isNotBlank() -> ext.uppercase(Locale.US)
            else -> "Audio"
        }
    }

    fun formatFileSize(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return "Unknown"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(Locale.US, "%.2f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun formatSampleRate(hz: Int?): String {
        if (hz == null || hz <= 0) return "Unknown"
        val khz = hz / 1000.0
        return if (hz % 1000 == 0) {
            "${hz / 1000} kHz"
        } else {
            String.format(Locale.US, "%.1f kHz", khz)
        }
    }

    fun formatChannels(count: Int?): String = when (count) {
        null -> "Unknown"
        1 -> "Mono (1 ch)"
        2 -> "Stereo (2 ch)"
        else -> "$count Channels"
    }

    fun formatBitrate(kbps: Int?): String =
        if (kbps != null && kbps > 0) "$kbps kbps" else "Unknown"
}
