package com.example.selectivesync

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.selectivesync.data.local.FileManager
import com.example.selectivesync.data.local.SettingsDataStore
import com.example.selectivesync.data.repository.SyncthingRepository
import com.example.selectivesync.ui.navigation.AppNavigation
import com.example.selectivesync.ui.theme.SelectiveSyncTheme

class MainActivity : ComponentActivity() {

    private val settingsDataStore by lazy { SettingsDataStore(applicationContext) }
    private val fileManager by lazy { FileManager() }
    private val repository by lazy { SyncthingRepository(settingsDataStore, fileManager) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SelectiveSyncTheme {
                AppNavigation(
                    settingsDataStore = settingsDataStore,
                    repository = repository,
                    fileManager = fileManager
                )
            }
        }
    }
}
