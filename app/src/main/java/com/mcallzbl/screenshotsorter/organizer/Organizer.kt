package com.mcallzbl.screenshotsorter.organizer

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import timber.log.Timber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class Progress(val total: Int, val done: Int, val current: String?)

class Organizer(
    private val cr: ContentResolver,
    private val treeUri: Uri,
    private val cancelFlag: () -> Boolean
) {
    private val _progress = MutableStateFlow(Progress(0, 0, null))
    val progress: StateFlow<Progress> = _progress

    suspend fun organize(): Int {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)

        val files = queryFiles(treeUri, rootDocId)
        _progress.value = Progress(files.size, 0, null)
        var moved = 0
        for (index in files.indices) {
            if (cancelFlag()) break
            val child = files[index]
            val mod = statModified(child) ?: 0L
            val date = Date(if (mod > 0) mod else System.currentTimeMillis())
            val yyyy = SimpleDateFormat("yyyy", Locale.US).format(date)
            val mm = SimpleDateFormat("MM", Locale.US).format(date)
            val dd = SimpleDateFormat("dd", Locale.US).format(date)

            val yearDir = ensureDir(treeUri, rootDocId, yyyy)
            val monthDir = ensureDir(treeUri, getDocumentId(yearDir), mm)
            val dayDir = ensureDir(treeUri, getDocumentId(monthDir), dd)

            val name = getDisplayName(child)
            _progress.value = Progress(files.size, index, name)
            val exists = findChild(treeUri, getDocumentId(dayDir), name)
            if (exists != null) {
                moved += 1
                continue
            }
            try {
                DocumentsContract.moveDocument(cr, child, rootDocUri, dayDir)
                moved += 1
            } catch (e: Exception) {
                Timber.w(e, "moveDocument failed for %s, fallback to copy+delete", name)
                // Fallback: copy to temp then rename and delete source
                val mime = getMime(child) ?: "application/octet-stream"
                val tmpName = ".moving_${UUID.randomUUID()}_$name"
                val tmp = DocumentsContract.createDocument(cr, dayDir, mime, tmpName)
                if (tmp == null) {
                    Timber.w("create temp failed for %s", name)
                } else {
                    try {
                        copy(child, tmp)
                        try { DocumentsContract.renameDocument(cr, tmp, name) } catch (_: Exception) {}
                        try { DocumentsContract.deleteDocument(cr, child) } catch (_: Exception) {}
                        moved += 1
                    } catch (ex: Exception) {
                        Timber.w(ex, "copy fallback failed for %s", name)
                        try { DocumentsContract.deleteDocument(cr, tmp) } catch (_: Exception) {}
                    }
                }
            }
        }
        _progress.value = Progress(files.size, files.size, null)
        return moved
    }

    private fun getDocumentId(documentUri: Uri): String = DocumentsContract.getDocumentId(documentUri)

    private fun isImageName(name: String): Boolean {
        val n = name.lowercase(Locale.getDefault())
        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg")
    }

    private fun queryFiles(treeUri: Uri, parentDocId: String): List<Uri> {
        val out = mutableListOf<Uri>()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val cursor = cr.query(childrenUri, arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        ), null, null, null)
        cursor?.use {
            while (it.moveToNext()) {
                val docId = it.getString(0)
                val mime = it.getString(1)
                val name = it.getString(2)
                if (DocumentsContract.Document.MIME_TYPE_DIR == mime) continue
                if (!isImageName(name)) continue
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                out += docUri
            }
        }
        return out
    }

    private fun ensureDir(treeUri: Uri, parentDocId: String, name: String): Uri {
        findChild(treeUri, parentDocId, name)?.let { return it }
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        return DocumentsContract.createDocument(cr, parentUri, DocumentsContract.Document.MIME_TYPE_DIR, name)
            ?: throw IllegalStateException("Failed to create dir $name")
    }

    private fun findChild(treeUri: Uri, parentDocId: String, name: String): Uri? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val cursor = cr.query(childrenUri, arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        ), null, null, null)
        cursor?.use {
            while (it.moveToNext()) {
                val docId = it.getString(0)
                val title = it.getString(1)
                val mime = it.getString(2)
                if (title == name && mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                }
                if (title == name && mime != DocumentsContract.Document.MIME_TYPE_DIR) {
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                }
            }
        }
        return null
    }

    private fun statModified(uri: Uri): Long? {
        val c = cr.query(uri, arrayOf(DocumentsContract.Document.COLUMN_LAST_MODIFIED), null, null, null)
        c?.use {
            if (it.moveToFirst()) return it.getLong(0)
        }
        return null
    }

    private fun getDisplayName(uri: Uri): String {
        val c = cr.query(uri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
        c?.use {
            if (it.moveToFirst()) return it.getString(0)
        }
        return uri.lastPathSegment ?: "file"
    }

    private fun getMime(uri: Uri): String? {
        // Try provider first
        val c = cr.query(uri, arrayOf(DocumentsContract.Document.COLUMN_MIME_TYPE), null, null, null)
        c?.use {
            if (it.moveToFirst()) return it.getString(0)
        }
        return cr.getType(uri)
    }

    private fun copy(src: Uri, dst: Uri) {
        cr.openInputStream(src).use { input ->
            cr.openOutputStream(dst, "w").use { output ->
                if (input == null || output == null) throw IllegalStateException("stream null")
                val buf = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    if (cancelFlag()) throw RuntimeException("cancelled")
                    val r = input.read(buf)
                    if (r <= 0) break
                    output.write(buf, 0, r)
                }
                output.flush()
            }
        }
    }
}
