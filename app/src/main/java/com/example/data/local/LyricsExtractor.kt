package com.example.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

data class LyricLine(
    val timestampMs: Long?,
    val text: String
)

object LyricsExtractor {

    private val lrcLineRegex = Regex("""^\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]\s*(.*)$""")

    /**
     * Parses raw lyrics or LRC text into timestamped (if synced) or plain lines.
     */
    fun parseLines(rawLyrics: String): List<LyricLine> {
        if (rawLyrics.isBlank()) return emptyList()
        val rawLines = rawLyrics.lines()
        val parsed = mutableListOf<LyricLine>()
        for (line in rawLines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) {
                parsed.add(LyricLine(null, ""))
                continue
            }
            val match = lrcLineRegex.matchEntire(trimmed)
            if (match != null) {
                val mins = match.groupValues[1].toLongOrNull() ?: 0L
                val secs = match.groupValues[2].toLongOrNull() ?: 0L
                val fracStr = match.groupValues[3]
                val fracMs = when (fracStr.length) {
                    0 -> 0L
                    1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                    else -> fracStr.take(3).toLongOrNull() ?: 0L
                }
                val ts = (mins * 60_000L) + (secs * 1000L) + fracMs
                val lyricText = match.groupValues[4].trim()
                if (lyricText.isNotEmpty()) {
                    parsed.add(LyricLine(ts, lyricText))
                }
            } else if (!trimmed.startsWith("[ti:") && !trimmed.startsWith("[ar:") &&
                !trimmed.startsWith("[al:") && !trimmed.startsWith("[by:")
            ) {
                parsed.add(LyricLine(null, trimmed))
            }
        }
        return parsed
    }

    /**
     * Attempts to extract embedded ID3v2 USLT lyrics or FLAC Vorbis LYRICS from a local audio file.
     * Returns null if no embedded lyrics tag is present.
     */
    suspend fun extractEmbeddedLyrics(context: Context, uriString: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            val bytes = if (uri.scheme == "file") {
                val f = File(uri.path ?: return@runCatching null)
                if (!f.exists()) return@runCatching null
                f.inputStream().use { input ->
                    val buf = ByteArray(minOf(f.length(), 512L * 1024L).toInt())
                    val read = input.read(buf)
                    if (read > 0) buf.copyOf(read) else ByteArray(0)
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val out = ByteArray(512 * 1024)
                    var total = 0
                    while (total < out.size) {
                        val n = input.read(out, total, out.size - total)
                        if (n <= 0) break
                        total += n
                    }
                    out.copyOf(total)
                } ?: ByteArray(0)
            }

            if (bytes.size < 16) return@runCatching null

            // Check ID3v2 header
            if (bytes[0] == 'I'.code.toByte() && bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte()) {
                parseId3Uslt(bytes)?.takeIf { it.isNotBlank() }?.let { return@runCatching it.trim() }
            }

            // Check FLAC Vorbis comment LYRICS=
            if (bytes[0] == 'f'.code.toByte() && bytes[1] == 'L'.code.toByte() &&
                bytes[2] == 'a'.code.toByte() && bytes[3] == 'C'.code.toByte()
            ) {
                parseFlacLyrics(bytes)?.takeIf { it.isNotBlank() }?.let { return@runCatching it.trim() }
            }

            null
        }.getOrNull()
    }

    private fun parseId3Uslt(data: ByteArray): String? {
        if (data.size < 10) return null
        val majorVersion = data[3].toInt() and 0xFF
        val flags = data[5].toInt() and 0xFF
        val tagSize = syncSafeInt(data, 6)
        val endOffset = minOf(data.size, 10 + tagSize)
        var pos = 10

        // Skip extended header if flag bit 6 is set
        if ((flags and 0x40) != 0 && pos + 4 <= endOffset) {
            val extSize = if (majorVersion >= 4) syncSafeInt(data, pos) else bigEndianInt(data, pos)
            pos += extSize + if (majorVersion == 3) 4 else 0
        }

        val headerSize = if (majorVersion >= 3) 10 else 6
        while (pos + headerSize <= endOffset) {
            if (data[pos] == 0.toByte()) break // padding
            val frameId = if (majorVersion >= 3) {
                String(data, pos, 4, StandardCharsets.ISO_8859_1)
            } else {
                String(data, pos, 3, StandardCharsets.ISO_8859_1)
            }
            val frameSize = when {
                majorVersion >= 4 -> syncSafeInt(data, pos + 4)
                majorVersion == 3 -> bigEndianInt(data, pos + 4)
                else -> ((data[pos + 3].toInt() and 0xFF) shl 16) or
                    ((data[pos + 4].toInt() and 0xFF) shl 8) or
                    (data[pos + 5].toInt() and 0xFF)
            }
            pos += headerSize
            if (frameSize <= 0 || pos + frameSize > data.size) break

            if (frameId == "USLT" || frameId == "ULT") {
                return decodeUsltFrame(data, pos, frameSize)
            }
            pos += frameSize
        }
        return null
    }

    private fun decodeUsltFrame(data: ByteArray, start: Int, length: Int): String? {
        if (length < 5) return null
        val encoding = data[start].toInt() and 0xFF
        // Next 3 bytes are language (e.g. "eng"), followed by content descriptor (null-terminated)
        var cursor = start + 4
        val end = start + length
        val isUtf16 = encoding == 1 || encoding == 2
        // Skip null-terminated content descriptor
        while (cursor < end) {
            if (isUtf16) {
                if (cursor + 1 < end && data[cursor] == 0.toByte() && data[cursor + 1] == 0.toByte()) {
                    cursor += 2
                    break
                }
                cursor += 2
            } else {
                if (data[cursor] == 0.toByte()) {
                    cursor += 1
                    break
                }
                cursor += 1
            }
        }
        if (cursor >= end) return null
        val charset: Charset = when (encoding) {
            1 -> StandardCharsets.UTF_16
            2 -> StandardCharsets.UTF_16BE
            3 -> StandardCharsets.UTF_8
            else -> StandardCharsets.ISO_8859_1
        }
        return String(data, cursor, end - cursor, charset)
            .replace("\u0000", "")
            .replace("\r\n", "\n")
    }

    private fun parseFlacLyrics(data: ByteArray): String? {
        var pos = 4
        while (pos + 4 <= data.size) {
            val header = data[pos].toInt() and 0xFF
            val isLast = (header and 0x80) != 0
            val blockType = header and 0x7F
            val blockLen = ((data[pos + 1].toInt() and 0xFF) shl 16) or
                ((data[pos + 2].toInt() and 0xFF) shl 8) or
                (data[pos + 3].toInt() and 0xFF)
            pos += 4
            if (blockLen < 0 || pos + blockLen > data.size) break
            if (blockType == 4) { // VORBIS_COMMENT
                val block = String(data, pos, blockLen, StandardCharsets.UTF_8)
                val idx = block.indexOf("LYRICS=", ignoreCase = true)
                if (idx >= 0) {
                    val after = block.substring(idx + 7)
                    // Trim at next control byte < 0x09 or non-printable separator
                    val sb = StringBuilder()
                    for (ch in after) {
                        if (ch == '\u0000') break
                        sb.append(ch)
                    }
                    return sb.toString()
                }
            }
            pos += blockLen
            if (isLast) break
        }
        return null
    }

    private fun syncSafeInt(data: ByteArray, offset: Int): Int {
        return ((data[offset].toInt() and 0x7F) shl 21) or
            ((data[offset + 1].toInt() and 0x7F) shl 14) or
            ((data[offset + 2].toInt() and 0x7F) shl 7) or
            (data[offset + 3].toInt() and 0x7F)
    }

    private fun bigEndianInt(data: ByteArray, offset: Int): Int {
        return ((data[offset].toInt() and 0xFF) shl 24) or
            ((data[offset + 1].toInt() and 0xFF) shl 16) or
            ((data[offset + 2].toInt() and 0xFF) shl 8) or
            (data[offset + 3].toInt() and 0xFF)
    }
}
