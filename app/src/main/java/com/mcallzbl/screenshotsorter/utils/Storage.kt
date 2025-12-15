package com.mcallzbl.screenshotsorter.utils

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.Settings
import timber.log.Timber
import java.io.File

object StoragePerms {
    fun hasAllFilesAccess(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else true

    fun openAllFilesAccessSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Exception) {
                Timber.e(e, "Failed to open manage all files settings")
            }
        }
    }
}

object UriPaths {
    // Derive a real path (best-effort) from a SAF tree Uri under ExternalStorageProvider
    fun treeToPath(context: Context, treeUri: Uri): String? {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val parts = docId.split(":", limit = 2)
        if (parts.isEmpty()) return null
        val volume = parts[0]
        val rel = if (parts.size > 1) parts[1] else ""
        return when (volume) {
            "primary" -> File(Environment.getExternalStorageDirectory(), rel).absolutePath
            else -> File("/storage/$volume", rel).absolutePath
        }
    }

    fun takePersistablePermission(cr: ContentResolver, treeUri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            cr.takePersistableUriPermission(treeUri, flags)
        } catch (e: Exception) {
            Timber.w(e, "takePersistableUriPermission failed")
        }
    }
}

