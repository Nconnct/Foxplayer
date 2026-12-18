package com.example.data.scanner

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileInputStream
import java.security.MessageDigest

private const val TAG = "SafMediaScanner"
private const val CHUNK_BYTES = 64 * 1024 // 64 KB per slice

data class ScannedVideoFile(
    val uriString: String,
    val displayPath: String,
    val fileName: String,
    val fileSizeBytes: Long,
    val partialHash: String
)

class SafMediaScanner(private val context: Context) {

    private val videoExtensions = setOf(
        "mp4", "mkv", "avi", "mov", "webm", "m4v", "ts", "m2ts",
        "flv", "wmv", "3gp", "rmvb", "mpg", "mpeg", "vob", "ogv"
    )

    fun persistUriPermission(uri: Uri) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (e: SecurityException) {
            Log.w(TAG, "Persistable read permission not available for $uri", e)
        }
    }

    suspend fun scanFolderTree(treeUri: Uri): Pair<String, List<ScannedVideoFile>> = withContext(Dispatchers.IO) {
        persistUriPermission(treeUri)
        val resolver = context.contentResolver
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootName = queryDocumentName(resolver, treeUri, rootDocId) ?: "Video Folder"
        val results = mutableListOf<ScannedVideoFile>()

        fun traverse(parentDocId: String, currentPath: String) {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE
            )
            runCatching {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)

                    while (cursor.moveToNext()) {
                        val docId = cursor.getString(idIdx) ?: continue
                        val name = cursor.getString(nameIdx) ?: continue
                        if (name.startsWith(".")) continue
                        val mime = cursor.getString(mimeIdx) ?: ""
                        val size = if (!cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                        val childPath = "$currentPath/$name"

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            traverse(docId, childPath)
                        } else if (isVideoFile(name, mime)) {
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            val hash = computePartialHash(resolver, docUri, size)
                            results.add(
                                ScannedVideoFile(
                                    uriString = docUri.toString(),
                                    displayPath = childPath,
                                    fileName = name,
                                    fileSizeBytes = size,
                                    partialHash = hash
                                )
                            )
                        }
                    }
                }
            }.onFailure { e ->
                Log.w(TAG, "Error traversing $parentDocId", e)
            }
        }

        traverse(rootDocId, "/$rootName")
        rootName to results
    }

    suspend fun scanPickedFiles(uris: List<Uri>): List<ScannedVideoFile> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        uris.mapNotNull { uri ->
            persistUriPermission(uri)
            val meta = queryOpenableMetadata(resolver, uri)
            val name = meta.first ?: uri.lastPathSegment?.substringAfterLast('/') ?: "video.mp4"
            val size = meta.second
            val mime = resolver.getType(uri).orEmpty()
            if (!isVideoFile(name, mime)) return@mapNotNull null

            val hash = computePartialHash(resolver, uri, size)
            ScannedVideoFile(
                uriString = uri.toString(),
                displayPath = "/Picked/$name",
                fileName = name,
                fileSizeBytes = size,
                partialHash = hash
            )
        }
    }

    fun deleteDocument(uriString: String): Boolean {
        return try {
            val uri = Uri.parse(uriString)
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        } catch (e: Exception) {
            Log.w(TAG, "Could not delete document $uriString", e)
            false
        }
    }

    private fun isVideoFile(name: String, mime: String): Boolean {
        if (mime.startsWith("video/")) return true
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in videoExtensions
    }

    private fun queryDocumentName(resolver: ContentResolver, treeUri: Uri, docId: String): String? {
        return try {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            resolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun queryOpenableMetadata(resolver: ContentResolver, uri: Uri): Pair<String?, Long> {
        var name: String? = null
        var size = 0L
        try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nIdx >= 0) name = cursor.getString(nIdx)
                        if (sIdx >= 0 && !cursor.isNull(sIdx)) size = cursor.getLong(sIdx)
                    }
                }
        } catch (_: Exception) {
        }
        return name to size
    }

    /**
     * Tier-1 Binary Partial Fingerprint:
     * Size + SHA-256 over first 64KB, middle 64KB, and last 64KB without reading full file.
     */
    private fun computePartialHash(resolver: ContentResolver, uri: Uri, knownSize: Long): String {
        return try {
            resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                val actualSize = if (knownSize > 0) knownSize else pfd.statSize.coerceAtLeast(0L)
                val digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(CHUNK_BYTES)

                FileInputStream(pfd.fileDescriptor).use { fis ->
                    val channel = fis.channel
                    val totalSize = channel.size().coerceAtLeast(actualSize)
                    if (totalSize <= CHUNK_BYTES * 3L) {
                        var read: Int
                        while (fis.read(buffer).also { read = it } > 0) {
                            digest.update(buffer, 0, read)
                        }
                    } else {
                        val offsets = listOf(
                            0L,
                            (totalSize / 2L - CHUNK_BYTES / 2L).coerceAtLeast(0L),
                            (totalSize - CHUNK_BYTES).coerceAtLeast(0L)
                        )
                        val byteBuf = java.nio.ByteBuffer.allocate(CHUNK_BYTES)
                        for (offset in offsets) {
                            channel.position(offset)
                            byteBuf.clear()
                            val bytesRead = channel.read(byteBuf)
                            if (bytesRead > 0) {
                                byteBuf.flip()
                                digest.update(byteBuf)
                            }
                        }
                    }
                    val hex = digest.digest().joinToString("") { "%02x".format(it) }.take(16)
                    "${totalSize}_$hex"
                }
            } ?: ""
        } catch (e: Exception) {
            Log.w(TAG, "Partial hash fallback for $uri", e)
            ""
        }
    }
}
