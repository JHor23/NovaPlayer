package com.example.data.local

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.PixelCopy
import android.view.View
import androidx.core.content.FileProvider
import com.example.data.db.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

data class RingtoneSaveResult(
    val uri: Uri,
    val title: String
)

enum class TrackDeleteScope {
    DEVICE_AND_APP,
    APP_ONLY_BUILT_IN,
    APP_ONLY_READ_ONLY
}

object TrackActionsHelper {

    private fun authority(context: Context): String = "${context.packageName}.fileprovider"

    /**
     * Shares a track audio file via Android's native Share Sheet using FileProvider when needed.
     */
    suspend fun shareTrack(context: Context, track: TrackEntity): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceUri = Uri.parse(track.uriString)
            val shareDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val ext = guessExtension(context, sourceUri)
            val safeName = track.title.replace(Regex("""[^\w\s\-()]"""), "_").take(48).ifBlank { "nova_track" }
            val cachedFile = File(shareDir, "$safeName.$ext")

            if (sourceUri.scheme == "file") {
                val src = File(sourceUri.path ?: error("Missing audio file"))
                if (!src.exists()) error("Audio file not found.")
                src.copyTo(cachedFile, overwrite = true)
            } else {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(cachedFile).use { output -> input.copyTo(output) }
                } ?: error("Unable to read audio stream.")
            }

            val contentUri = FileProvider.getUriForFile(context, authority(context), cachedFile)
            val mime = context.contentResolver.getType(sourceUri) ?: when (ext) {
                "wav" -> "audio/wav"
                "m4a" -> "audio/mp4"
                "flac" -> "audio/flac"
                "ogg" -> "audio/ogg"
                else -> "audio/*"
            }

            withContext(Dispatchers.Main) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_SUBJECT, track.title)
                    putExtra(Intent.EXTRA_TEXT, "${track.title} — ${track.artist}")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(intent, "Share \"${track.title}\"")
                if (context !is Activity) {
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
        }
    }

    /**
     * Captures the current screen cleanly via PixelCopy (API 26+) or View Canvas fallback and opens Share Sheet.
     */
    suspend fun shareScreenshot(context: Context, rootView: View): Result<Unit> = runCatching {
        val width = rootView.width
        val height = rootView.height
        if (width <= 0 || height <= 0) error("Screen is not ready for capture.")

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val window = findActivity(context)?.window
        val copied = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && window != null) {
            captureViaPixelCopy(window, bitmap)
        } else {
            false
        }
        if (!copied) {
            withContext(Dispatchers.Main) {
                val canvas = Canvas(bitmap)
                rootView.draw(canvas)
            }
        }

        val uri = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "screenshots").apply { mkdirs() }
            val outFile = File(dir, "nova_player_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bitmap.recycle()
            FileProvider.getUriForFile(context, authority(context), outFile)
        }

        withContext(Dispatchers.Main) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share ScreenShot")
            if (context !is Activity) {
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    /**
     * Copies [track] into the system Ringtones MediaStore collection (zero restricted permissions)
     * so it is ready to be chosen as the phone ringtone in Android Sound Settings.
     */
    suspend fun saveTrackToRingtones(context: Context, track: TrackEntity): Result<RingtoneSaveResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sourceUri = Uri.parse(track.uriString)
                val ext = guessExtension(context, sourceUri)
                val mime = context.contentResolver.getType(sourceUri) ?: when (ext) {
                    "wav" -> "audio/wav"
                    "m4a" -> "audio/mp4"
                    "flac" -> "audio/flac"
                    "ogg" -> "audio/ogg"
                    else -> "audio/mpeg"
                }
                val safeName = track.title.replace(Regex("""[^\w\s\-()]"""), "_").take(48).ifBlank { "nova_ringtone" }
                val fileName = "${safeName}_ringtone.$ext"

                val savedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val resolver = context.contentResolver
                    val values = ContentValues().apply {
                        put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Audio.Media.TITLE, track.title)
                        put(MediaStore.Audio.Media.ARTIST, track.artist)
                        put(MediaStore.Audio.Media.MIME_TYPE, mime)
                        put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_RINGTONES)
                        put(MediaStore.Audio.Media.IS_RINGTONE, 1)
                        put(MediaStore.Audio.Media.IS_MUSIC, 0)
                        put(MediaStore.Audio.Media.IS_PENDING, 1)
                    }
                    val destUri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("Could not register ringtone in MediaStore.")
                    resolver.openOutputStream(destUri)?.use { out ->
                        if (sourceUri.scheme == "file") {
                            File(sourceUri.path ?: error("Missing audio path")).inputStream().use { it.copyTo(out) }
                        } else {
                            context.contentResolver.openInputStream(sourceUri)?.use { it.copyTo(out) }
                                ?: error("Unable to read audio file.")
                        }
                    } ?: error("Unable to open ringtone output stream.")
                    resolver.update(
                        destUri,
                        ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) },
                        null,
                        null
                    )
                    destUri
                } else {
                    val dir = context.getExternalFilesDir(Environment.DIRECTORY_RINGTONES)
                        ?: File(context.filesDir, "ringtones").apply { mkdirs() }
                    val outFile = File(dir, fileName)
                    if (sourceUri.scheme == "file") {
                        File(sourceUri.path ?: error("Missing audio path")).copyTo(outFile, overwrite = true)
                    } else {
                        context.contentResolver.openInputStream(sourceUri)?.use { input ->
                            FileOutputStream(outFile).use { output -> input.copyTo(output) }
                        } ?: error("Unable to read audio file.")
                    }
                    Uri.fromFile(outFile)
                }

                RingtoneSaveResult(uri = savedUri, title = track.title)
            }
        }

    fun openSoundSettings(context: Context) {
        val intent = Intent(Settings.ACTION_SOUND_SETTINGS).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    /**
     * Checks ahead of time whether confirming deletion will permanently delete the underlying file
     * from device storage or only remove the entry from the Nova Player application.
     */
    suspend fun inspectDeleteScope(context: Context, track: TrackEntity): TrackDeleteScope = withContext(Dispatchers.IO) {
        if (track.isBuiltIn) return@withContext TrackDeleteScope.APP_ONLY_BUILT_IN
        runCatching {
            val uri = Uri.parse(track.uriString)
            when (uri.scheme) {
                "file" -> {
                    val f = uri.path?.let { File(it) }
                    if (f != null && f.exists() && f.canWrite()) {
                        TrackDeleteScope.DEVICE_AND_APP
                    } else {
                        TrackDeleteScope.APP_ONLY_READ_ONLY
                    }
                }
                "content" -> {
                    if (DocumentsContract.isDocumentUri(context, uri)) {
                        val supportsDelete = context.contentResolver.query(
                            uri,
                            arrayOf(DocumentsContract.Document.COLUMN_FLAGS),
                            null,
                            null,
                            null
                        )?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_FLAGS)
                                if (idx >= 0) {
                                    (cursor.getInt(idx) and DocumentsContract.Document.FLAG_SUPPORTS_DELETE) != 0
                                } else false
                            } else false
                        } ?: false
                        if (supportsDelete) {
                            TrackDeleteScope.DEVICE_AND_APP
                        } else {
                            TrackDeleteScope.APP_ONLY_READ_ONLY
                        }
                    } else if (uri.authority == MediaStore.AUTHORITY || uri.toString().startsWith("content://media/")) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val ownedByApp = context.contentResolver.query(
                                uri,
                                arrayOf(MediaStore.MediaColumns.OWNER_PACKAGE_NAME),
                                null,
                                null,
                                null
                            )?.use { cursor ->
                                if (cursor.moveToFirst()) {
                                    val idx = cursor.getColumnIndex(MediaStore.MediaColumns.OWNER_PACKAGE_NAME)
                                    idx >= 0 && cursor.getString(idx) == context.packageName
                                } else false
                            } ?: false
                            if (ownedByApp) TrackDeleteScope.DEVICE_AND_APP else TrackDeleteScope.APP_ONLY_READ_ONLY
                        } else {
                            TrackDeleteScope.DEVICE_AND_APP
                        }
                    } else {
                        TrackDeleteScope.APP_ONLY_READ_ONLY
                    }
                }
                else -> TrackDeleteScope.APP_ONLY_READ_ONLY
            }
        }.getOrDefault(TrackDeleteScope.APP_ONLY_READ_ONLY)
    }

    /**
     * Attempts to delete the underlying local file (when permitted via SAF/File) in addition to library removal.
     * Returns true if the underlying storage file itself was deleted, false if only removed from library.
     */
    suspend fun deleteLocalFileIfPossible(context: Context, track: TrackEntity): Boolean = withContext(Dispatchers.IO) {
        if (track.isBuiltIn) return@withContext false
        runCatching {
            val uri = Uri.parse(track.uriString)
            when (uri.scheme) {
                "file" -> {
                    val f = File(uri.path ?: return@runCatching false)
                    f.exists() && f.delete()
                }
                "content" -> {
                    if (DocumentsContract.isDocumentUri(context, uri)) {
                        DocumentsContract.deleteDocument(context.contentResolver, uri)
                    } else {
                        context.contentResolver.delete(uri, null, null) > 0
                    }
                }
                else -> false
            }
        }.getOrDefault(false)
    }

    private suspend fun captureViaPixelCopy(window: android.view.Window, bitmap: Bitmap): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return suspendCancellableCoroutine { cont ->
            try {
                PixelCopy.request(
                    window,
                    bitmap,
                    { result ->
                        if (cont.isActive) cont.resume(result == PixelCopy.SUCCESS)
                    },
                    Handler(Looper.getMainLooper())
                )
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(false)
            }
        }
    }

    private tailrec fun findActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }

    private fun guessExtension(context: Context, uri: Uri): String {
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        return when {
            mime.contains("wav") -> "wav"
            mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac") -> "m4a"
            mime.contains("flac") -> "flac"
            mime.contains("ogg") || mime.contains("opus") -> "ogg"
            mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
            else -> {
                val path = uri.lastPathSegment.orEmpty().lowercase()
                when {
                    path.endsWith(".wav") -> "wav"
                    path.endsWith(".m4a") -> "m4a"
                    path.endsWith(".flac") -> "flac"
                    path.endsWith(".ogg") -> "ogg"
                    else -> "mp3"
                }
            }
        }
    }
}
