package com.example.selectivesync.data.repository

import com.example.selectivesync.data.local.FileManager
import com.example.selectivesync.data.local.SettingsDataStore
import com.example.selectivesync.data.model.AudioBook
import com.example.selectivesync.data.model.IgnorePatternsRequest
import com.example.selectivesync.data.model.SyncthingFolder
import com.example.selectivesync.data.remote.RetrofitProvider
import com.example.selectivesync.data.remote.SyncthingApiService
import com.example.selectivesync.util.StignoreParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncthingRepository(
    private val settingsDataStore: SettingsDataStore,
    private val fileManager: FileManager
) {
    private var api: SyncthingApiService? = null

    fun buildApi(baseUrl: String, apiKey: String) {
        api = RetrofitProvider.create(baseUrl, apiKey)
    }

    private fun requireApi(): SyncthingApiService =
        api ?: throw IllegalStateException("API not initialized. Save settings first.")

    suspend fun getFolders(): Result<List<SyncthingFolder>> = withContext(Dispatchers.IO) {
        runCatching { requireApi().getFolders() }
    }

    suspend fun getAudioBooks(folderId: String): Result<List<AudioBook>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val browseResult = requireApi().browse(folderId, levels = 1, global = true)
                val ignoreResult = requireApi().getIgnores(folderId)

                val whitelistedNames = StignoreParser.extractWhitelistedNames(ignoreResult.ignore)

                // Each entry is {"name": "...", "type": "FILE_INFO_TYPE_DIRECTORY"|"FILE_INFO_TYPE_FILE", ...}
                // Only include directories (skip stray files at the folder root).
                browseResult.mapNotNull { element ->
                    val obj = element.asJsonObject
                    val name = obj.get("name")?.asString ?: return@mapNotNull null
                    val type = obj.get("type")?.asString ?: ""
                    if (type != "FILE_INFO_TYPE_DIRECTORY") return@mapNotNull null
                    AudioBook(folderName = name, isDownloaded = name in whitelistedNames)
                }.sortedBy { it.folderName.lowercase() }
            }
        }

    suspend fun addToWhitelist(folderId: String, rawFolderName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val current = requireApi().getIgnores(folderId)
                val patterns = current.ignore.ifEmpty { StignoreParser.buildDefaultIgnores() }
                val updated = StignoreParser.addToWhitelist(patterns, rawFolderName)
                requireApi().setIgnores(folderId, IgnorePatternsRequest(updated))
            }
        }

    // Removes from whitelist and deletes local files.
    // folderLocalPath: the Syncthing folder's local filesystem path (from folder config).
    suspend fun removeFromWhitelist(
        folderId: String,
        rawFolderName: String,
        folderLocalPath: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            // Update .stignore BEFORE deleting files. Once the folder is caught by
            // the "*" catch-all, Syncthing considers it ignored and will not attempt
            // to re-download it if it notices the local files are gone.
            val current = requireApi().getIgnores(folderId)
            val updated = StignoreParser.removeFromWhitelist(current.ignore, rawFolderName)
            requireApi().setIgnores(folderId, IgnorePatternsRequest(updated))

            if (fileManager.hasStoragePermission()) {
                fileManager.deleteAudioBook(folderLocalPath, rawFolderName)
            }
        }
    }
}
