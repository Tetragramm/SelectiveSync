package com.example.selectivesync.data.local

import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class FileManager {

    // Returns true if MANAGE_EXTERNAL_STORAGE permission is granted.
    // This cannot be requested via requestPermissions(); the user must be
    // directed to Settings > Apps > Special app access > All files access.
    fun hasStoragePermission(): Boolean = Environment.isExternalStorageManager()

    // Recursively deletes the audiobook directory.
    // folderBasePath: the Syncthing folder's local path (e.g. /sdcard/Audiobooks)
    // bookFolderName: the raw directory name (e.g. "Dune [B0001]")
    // Returns true on success (including if the directory doesn't exist).
    suspend fun deleteAudioBook(folderBasePath: String, bookFolderName: String): Boolean =
        withContext(Dispatchers.IO) {
            val bookDir = File(folderBasePath, bookFolderName)
            if (!bookDir.exists()) return@withContext true
            bookDir.deleteRecursively()
        }
}
