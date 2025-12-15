package com.mcallzbl.screenshotsorter.organizer

import timber.log.Timber
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FileProgress(val total: Int, val done: Int, val current: String?)

class FileOrganizer(
    private val rootDir: File,
    private val cancelFlag: () -> Boolean,
    private val onProgress: (FileProgress) -> Unit
) {
    fun organize(): Int {
        require(rootDir.isDirectory) { "Root is not a directory: ${rootDir.absolutePath}" }
        val files = rootDir.listFiles()?.filter { it.isFile && it.name.isImage() } ?: emptyList()
        onProgress(FileProgress(files.size, 0, null))
        var moved = 0
        files.forEachIndexed { index, src ->
            if (cancelFlag()) return moved
            val ts = src.lastModified()
            val date = Date(if (ts > 0) ts else System.currentTimeMillis())
            val yyyy = SimpleDateFormat("yyyy", Locale.US).format(date)
            val mm = SimpleDateFormat("MM", Locale.US).format(date)
            val dd = SimpleDateFormat("dd", Locale.US).format(date)

            val yearDir = File(rootDir, yyyy)
            val monthDir = File(yearDir, mm)
            val dayDir = File(monthDir, dd)
            if (!dayDir.exists()) dayDir.mkdirs()

            val dst = File(dayDir, src.name)
            onProgress(FileProgress(files.size, index, src.name))

            if (dst.exists()) {
                // already sorted
                moved += 1
                return@forEachIndexed
            }

            try {
                Files.move(
                    src.toPath(),
                    dst.toPath(),
                    StandardCopyOption.ATOMIC_MOVE
                )
                moved += 1
            } catch (e: Exception) {
                Timber.w(e, "Move failed: %s -> %s", src.absolutePath, dst.absolutePath)
                // best effort fallback without breaking loop
            }
        }
        onProgress(FileProgress(files.size, files.size, null))
        return moved
    }
}

private fun String.isImage(): Boolean {
    val n = lowercase(Locale.getDefault())
    return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg")
}

