package com.example.selectivesync.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.selectivesync.data.local.SettingsDataStore
import com.example.selectivesync.data.model.SyncthingFolder
import com.example.selectivesync.data.repository.SyncthingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface SettingsUiState {
    data object Idle : SettingsUiState
    data object Loading : SettingsUiState
    data class FoldersLoaded(val folders: List<SyncthingFolder>) : SettingsUiState
    data class Error(val message: String) : SettingsUiState
    data object Saved : SettingsUiState
}

class SettingsViewModel(
    private val settingsDataStore: SettingsDataStore,
    private val repository: SyncthingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<SettingsUiState>(SettingsUiState.Idle)
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _baseUrl = MutableStateFlow(SettingsDataStore.DEFAULT_URL)
    val baseUrl: StateFlow<String> = _baseUrl.asStateFlow()

    private val _apiKey = MutableStateFlow("")
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    private val _selectedFolder = MutableStateFlow<SyncthingFolder?>(null)
    val selectedFolder: StateFlow<SyncthingFolder?> = _selectedFolder.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = settingsDataStore.settingsFlow.first()
            _baseUrl.value = settings.baseUrl
            _apiKey.value = settings.apiKey
            if (settings.folderId.isNotBlank()) {
                _selectedFolder.value = SyncthingFolder(
                    id = settings.folderId,
                    label = settings.folderLabel,
                    path = settings.folderPath
                )
            }
            if (settings.apiKey.isNotBlank()) {
                repository.buildApi(settings.baseUrl, settings.apiKey)
            }
        }
    }

    fun onBaseUrlChange(value: String) { _baseUrl.value = value }
    fun onApiKeyChange(value: String) { _apiKey.value = value }

    fun loadFolders() {
        _uiState.value = SettingsUiState.Loading
        repository.buildApi(_baseUrl.value, _apiKey.value)
        viewModelScope.launch {
            repository.getFolders()
                .onSuccess { folders ->
                    _uiState.value = SettingsUiState.FoldersLoaded(folders)
                }
                .onFailure { e ->
                    _uiState.value = SettingsUiState.Error(e.message ?: "Unknown error")
                }
        }
    }

    fun onFolderSelected(folder: SyncthingFolder) {
        _selectedFolder.value = folder
    }

    fun saveSettings() {
        val folder = _selectedFolder.value ?: run {
            _uiState.value = SettingsUiState.Error("Please select an audiobook folder")
            return
        }
        viewModelScope.launch {
            settingsDataStore.saveConnectionSettings(_baseUrl.value, _apiKey.value)
            settingsDataStore.saveSelectedFolder(folder.id, folder.path, folder.label)
            _uiState.value = SettingsUiState.Saved
        }
    }
}
