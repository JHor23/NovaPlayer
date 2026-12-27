package com.example.data.local

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.data.db.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class DiscoveredAudioDocument(
    val uri: Uri,
    val displayName: String?
)

data class ExternalAudioResult(
    val track: TrackEntity,
    val hasPersistablePermission: Boolean
)

object LocalAudioImporter {

    private val audioExtensions = setOf("mp3", "wav", "flac", "m4a", "aac", "ogg", "opus", "wma", "alac", "aiff")
    private val artworkKeys = listOf("nebula", "galaxy", "pulsar")
    private const val BATCH_SIZE = 30

    suspend fun importAudioUris(
        context: Context,
        uris: List<Uri>,
        existingUris: Set<String> = emptySet()
    ): List<TrackEntity> = withContext(Dispatchers.IO) {
        uris.mapNotNull { uri ->
            val uriStr = uri.toString()
            if (uriStr in existingUris) return@mapNotNull null
            runCatching {
                takePersistableReadPermission(context, uri)
                extractTrackMetadata(context, uri, displayNameHint = null)
            }.getOrNull()
        }
    }

    suspend fun inspectExternalAudioUri(
        context: Context,
        uri: Uri
    ): ExternalAudioResult? = withContext(Dispatchers.IO) {
        val scheme = uri.scheme?.lowercase() ?: return@withContext null
        if (scheme != "content" && scheme != "file") return@withContext null

        if (scheme == "file") {
            val file = uri.path?.let(::File) ?: return@withContext null
            val canonicalPath = runCatching { file.canonicalPath }.getOrNull() ?: return@withContext null
            val appDataPath = runCatching { File(context.applicationInfo.dataDir).canonicalPath }.getOrNull()
            if (appDataPath != null && (canonicalPath == appDataPath || canonicalPath.startsWith("$appDataPath${File.separator}"))) {
                return@withContext null
            }
            if (!file.isFile || !file.canRead()) return@withContext null
        } else {
            val readable = runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
            }.getOrDefault(false)
            if (!readable) return@withContext null
        }

        val persisted = if (scheme == "content") {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            }.getOrDefault(false)
        } else {
            false
        }

        val fallbackName = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        val displayName = if (scheme == "content") {
            queryDisplayName(context, uri) ?: fallbackName
        } else {
            fallbackName
        }
        val track = extractTrackMetadata(context, uri, displayNameHint = displayName)
        ExternalAudioResult(track = track, hasPersistablePermission = persisted)
    }

    suspend fun importAudioFolderTreeBatched(
        context: Context,
        treeUri: Uri,
        existingUris: Set<String>,
        onDiscoveryProgress: suspend (discoveredCount: Int) -> Unit = {},
        onBatchImported: suspend (batch: List<TrackEntity>, processedCount: Int, totalNewCount: Int) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        takePersistableReadPermission(context, treeUri)
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val discovered = collectAllAudioDocuments(context, treeUri, rootDocId, onDiscoveryProgress)

        val newDocs = discovered.filter { it.uri.toString() !in existingUris }
        val totalNew = newDocs.size
        if (totalNew == 0) return@withContext 0

        var addedTotal = 0
        val batch = ArrayList<TrackEntity>(BATCH_SIZE)

        newDocs.forEachIndexed { index, doc ->
            val track = runCatching {
                extractTrackMetadata(context, doc.uri, displayNameHint = doc.displayName)
            }.getOrNull()
            if (track != null) {
                batch.add(track)
                addedTotal++
            }
            if (batch.size >= BATCH_SIZE || index == newDocs.lastIndex) {
                if (batch.isNotEmpty()) {
                    onBatchImported(batch.toList(), index + 1, totalNew)
                    batch.clear()
                } else {
                    onBatchImported(emptyList(), index + 1, totalNew)
                }
            }
        }
        addedTotal
    }

    private suspend fun collectAllAudioDocuments(
        context: Context,
        treeUri: Uri,
        rootDocId: String,
        onDiscoveryProgress: suspend (Int) -> Unit
    ): List<DiscoveredAudioDocument> {
        val out = ArrayList<DiscoveredAudioDocument>()
        val folderQueue = ArrayDeque<String>()
        val visitedFolders = HashSet<String>()
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )

        folderQueue.addLast(rootDocId)
        visitedFolders.add(rootDocId)

        var lastReportedCount = 0
        while (folderQueue.isNotEmpty()) {
            val parentDocId = folderQueue.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            runCatching {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)

                    while (cursor.moveToNext()) {
                        val docId = if (idCol >= 0) cursor.getString(idCol) else continue
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "" else ""
                        val name = if (nameCol >= 0) cursor.getString(nameCol) ?: "" else ""

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (visitedFolders.add(docId)) {
                                folderQueue.addLast(docId)
                            }
                        } else if (isAudioFile(mime, name)) {
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            out.add(DiscoveredAudioDocument(uri = docUri, displayName = name.takeIf { it.isNotBlank() }))
                            if (out.size - lastReportedCount >= 50) {
                                lastReportedCount = out.size
                                onDiscoveryProgress(out.size)
                            }
                        }
                    }
                }
            }
        }
        if (out.size != lastReportedCount) {
            onDiscoveryProgress(out.size)
        }
        return out
    }

    private fun isAudioFile(mime: String, name: String): Boolean {
        if (mime.startsWith("audio/")) return true
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in audioExtensions
    }

    private fun takePersistableReadPermission(context: Context, uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    private fun extractTrackMetadata(
        context: Context,
        uri: Uri,
        displayNameHint: String?
    ): TrackEntity {
        val displayName = displayNameHint ?: queryDisplayName(context, uri)
        val fallbackTitle = displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: "Local Track"

        val retriever = MediaMetadataRetriever()
        var title = fallbackTitle
        var artist = "Local Artist"
        var album = "Local Library"
        var genre = "Unknown Genre"
        var year: String? = null
        var durationMs = 0L

        try {
            retriever.setDataSource(context, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: fallbackTitle
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                    ?.takeIf { it.isNotBlank() }
                ?: "Local Artist"
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() } ?: "Local Library"
            genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: "Unknown Genre"
            year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            // Keep safe fallback metadata if retriever fails for a file
        } finally {
            runCatching { retriever.release() }
        }

        val keyIndex = (title.hashCode().let { if (it < 0) -it else it }) % artworkKeys.size
        return TrackEntity(
            uriString = uri.toString(),
            title = title.trim(),
            artist = artist.trim(),
            album = album.trim(),
            durationMs = durationMs.coerceAtLeast(0L),
            artworkKey = artworkKeys[keyIndex],
            isBuiltIn = false,
            genre = genre,
            year = year
        )
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }
}
