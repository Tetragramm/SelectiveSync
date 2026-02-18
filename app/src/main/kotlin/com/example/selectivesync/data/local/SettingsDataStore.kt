package com.example.selectivesync.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsDataStore(private val context: Context) {

    companion object {
        val KEY_BASE_URL = stringPreferencesKey("base_url")
        val KEY_API_KEY = stringPreferencesKey("api_key")
        val KEY_FOLDER_ID = stringPreferencesKey("folder_id")
        val KEY_FOLDER_PATH = stringPreferencesKey("folder_path")
        val KEY_FOLDER_LABEL = stringPreferencesKey("folder_label")

        const val DEFAULT_URL = "http://localhost:8384"
    }

    data class Settings(
        val baseUrl: String = DEFAULT_URL,
        val apiKey: String = "",
        val folderId: String = "",
        val folderPath: String = "",
        val folderLabel: String = ""
    )

    val settingsFlow: Flow<Settings> = context.dataStore.data.map { prefs ->
        Settings(
            baseUrl = prefs[KEY_BASE_URL] ?: DEFAULT_URL,
            apiKey = prefs[KEY_API_KEY] ?: "",
            folderId = prefs[KEY_FOLDER_ID] ?: "",
            folderPath = prefs[KEY_FOLDER_PATH] ?: "",
            folderLabel = prefs[KEY_FOLDER_LABEL] ?: ""
        )
    }

    suspend fun saveConnectionSettings(baseUrl: String, apiKey: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_BASE_URL] = baseUrl
            prefs[KEY_API_KEY] = apiKey
        }
    }

    suspend fun saveSelectedFolder(folderId: String, folderPath: String, folderLabel: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FOLDER_ID] = folderId
            prefs[KEY_FOLDER_PATH] = folderPath
            prefs[KEY_FOLDER_LABEL] = folderLabel
        }
    }
}
