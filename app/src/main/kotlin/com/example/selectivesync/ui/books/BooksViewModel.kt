package com.example.selectivesync.ui.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.selectivesync.data.local.FileManager
import com.example.selectivesync.data.local.SettingsDataStore
import com.example.selectivesync.data.model.AudioBook
import com.example.selectivesync.data.repository.SyncthingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class BookFilter { ALL, DOWNLOADED, NOT_DOWNLOADED }

sealed interface BooksUiState {
    data object Loading : BooksUiState
    data class Success(
        val books: List<AudioBook>,
        val totalCount: Int,
        val downloadedCount: Int
    ) : BooksUiState
    data class Error(val message: String) : BooksUiState
}

class BooksViewModel(
    private val settingsDataStore: SettingsDataStore,
    private val repository: SyncthingRepository,
    private val fileManager: FileManager
) : ViewModel() {

    private val _allBooks = MutableStateFlow<List<AudioBook>>(emptyList())

    private val _uiState = MutableStateFlow<BooksUiState>(BooksUiState.Loading)
    val uiState: StateFlow<BooksUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeFilter = MutableStateFlow(BookFilter.ALL)
    val activeFilter: StateFlow<BookFilter> = _activeFilter.asStateFlow()

    // Tracks books currently being toggled (shows spinner per item)
    private val _togglingBooks = MutableStateFlow<Set<String>>(emptySet())
    val togglingBooks: StateFlow<Set<String>> = _togglingBooks.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var currentFolderId = ""
    private var currentFolderPath = ""

    val hasStoragePermission: Boolean get() = fileManager.hasStoragePermission()

    init {
        viewModelScope.launch {
            val settings = settingsDataStore.settingsFlow.first()
            currentFolderId = settings.folderId
            currentFolderPath = settings.folderPath
            if (settings.apiKey.isNotBlank() && settings.folderId.isNotBlank()) {
                repository.buildApi(settings.baseUrl, settings.apiKey)
                loadBooks()
            } else {
                _uiState.value = BooksUiState.Error("Settings not configured. Tap the settings icon to get started.")
            }
        }
    }

    fun loadBooks() {
        _uiState.value = BooksUiState.Loading
        viewModelScope.launch {
            // Refresh settings in case they changed after navigating back from settings screen
            val settings = settingsDataStore.settingsFlow.first()
            currentFolderId = settings.folderId
            currentFolderPath = settings.folderPath
            if (settings.apiKey.isBlank() || settings.folderId.isBlank()) {
                _uiState.value = BooksUiState.Error("Settings not configured. Tap the settings icon to get started.")
                return@launch
            }
            repository.buildApi(settings.baseUrl, settings.apiKey)

            repository.getAudioBooks(currentFolderId)
                .onSuccess { books ->
                    _allBooks.value = books
                    applyFilters()
                }
                .onFailure { e ->
                    _uiState.value = BooksUiState.Error(e.message ?: "Failed to load audiobooks")
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        applyFilters()
    }

    fun onFilterChange(filter: BookFilter) {
        _activeFilter.value = filter
        applyFilters()
    }

    private fun applyFilters() {
        val query = _searchQuery.value.trim().lowercase()
        val filter = _activeFilter.value
        val all = _allBooks.value

        val filtered = all
            .filter { book ->
                when (filter) {
                    BookFilter.ALL -> true
                    BookFilter.DOWNLOADED -> book.isDownloaded
                    BookFilter.NOT_DOWNLOADED -> !book.isDownloaded
                }
            }
            .filter { book ->
                query.isEmpty() || book.folderName.lowercase().contains(query)
            }

        _uiState.value = BooksUiState.Success(
            books = filtered,
            totalCount = all.size,
            downloadedCount = all.count { it.isDownloaded }
        )
    }

    // Called after user confirms deletion in the UI
    fun confirmRemoveBook(book: AudioBook) {
        if (book.folderName in _togglingBooks.value) return
        _togglingBooks.value = _togglingBooks.value + book.folderName
        viewModelScope.launch {
            repository.removeFromWhitelist(currentFolderId, book.folderName, currentFolderPath)
                .onSuccess { loadBooks() }
                .onFailure { e ->
                    _errorMessage.value = "Failed to remove ${book.folderName}: ${e.message}"
                    _togglingBooks.value = _togglingBooks.value - book.folderName
                }
        }
    }

    fun addBook(book: AudioBook) {
        if (book.folderName in _togglingBooks.value) return
        _togglingBooks.value = _togglingBooks.value + book.folderName
        viewModelScope.launch {
            repository.addToWhitelist(currentFolderId, book.folderName)
                .onSuccess { loadBooks() }
                .onFailure { e ->
                    _errorMessage.value = "Failed to add ${book.folderName}: ${e.message}"
                    _togglingBooks.value = _togglingBooks.value - book.folderName
                }
        }
    }

    fun clearError() { _errorMessage.value = null }
}
