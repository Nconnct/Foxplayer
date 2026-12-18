package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.DuplicateDisplayMode
import com.example.data.local.MediaFileEntity
import com.example.data.local.MediaItemWithFiles
import com.example.data.local.MediaServerEntity
import com.example.data.local.ScanFolderEntity
import com.example.data.local.SeriesWithItems
import com.example.data.local.UserSettings
import com.example.data.remote.MediaServerType
import com.example.data.repository.ScanProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryFilter(val label: String) {
    ALL("All"),
    MOVIES("Movies"),
    SERIES("Web Series"),
    ANIME("Anime")
}

sealed interface IdentifyUiState {
    data object Idle : IdentifyUiState
    data class Identifying(val itemId: Long) : IdentifyUiState
    data class Success(val resolvedTitle: String) : IdentifyUiState
    data class Error(val message: String) : IdentifyUiState
}

data class HomeUiState(
    val series: List<SeriesWithItems> = emptyList(),
    val movies: List<MediaItemWithFiles> = emptyList(),
    val continueWatching: List<MediaItemWithFiles> = emptyList(),
    val unsortedItems: List<MediaItemWithFiles> = emptyList(),
    val duplicateItems: List<MediaItemWithFiles> = emptyList(),
    val scanFolders: List<ScanFolderEntity> = emptyList(),
    val mediaServers: List<MediaServerEntity> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val activeFilter: LibraryFilter = LibraryFilter.ALL,
    val isScanning: Boolean = false,
    val scanProgress: ScanProgress? = null,
    val identifyState: IdentifyUiState = IdentifyUiState.Idle
) {
    val isEmpty: Boolean
        get() = series.isEmpty() && movies.isEmpty() && unsortedItems.isEmpty()
}

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val container = AppContainer.get(application)
    private val repo = container.libraryRepository
    private val settingsStore = container.settingsDataStore

    private val activeFilter = MutableStateFlow(LibraryFilter.ALL)
    private val isScanning = MutableStateFlow(false)
    private val scanProgress = MutableStateFlow<ScanProgress?>(null)
    private val _identifyState = MutableStateFlow<IdentifyUiState>(IdentifyUiState.Idle)
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { repo.enrichMissingArtworkBackground() }
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repo.seriesList,
        repo.movies,
        repo.continueWatching,
        repo.unsortedItems,
        repo.duplicateItems,
        repo.scanFolders,
        repo.mediaServers,
        settingsStore.settingsFlow,
        activeFilter,
        isScanning,
        scanProgress,
        _identifyState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        HomeUiState(
            series = values[0] as List<SeriesWithItems>,
            movies = values[1] as List<MediaItemWithFiles>,
            continueWatching = values[2] as List<MediaItemWithFiles>,
            unsortedItems = values[3] as List<MediaItemWithFiles>,
            duplicateItems = values[4] as List<MediaItemWithFiles>,
            scanFolders = values[5] as List<ScanFolderEntity>,
            mediaServers = values[6] as List<MediaServerEntity>,
            settings = values[7] as UserSettings,
            activeFilter = values[8] as LibraryFilter,
            isScanning = values[9] as Boolean,
            scanProgress = values[10] as ScanProgress?,
            identifyState = values[11] as IdentifyUiState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun setFilter(filter: LibraryFilter) {
        activeFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun scanFolder(treeUri: Uri) {
        viewModelScope.launch {
            isScanning.value = true
            try {
                val result = repo.scanAndImportFolder(treeUri) { progress ->
                    scanProgress.value = progress
                }
                scanProgress.value = result
            } finally {
                isScanning.value = false
            }
        }
    }

    fun importPickedVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            isScanning.value = true
            try {
                val result = repo.importPickedFiles(uris) { progress ->
                    scanProgress.value = progress
                }
                scanProgress.value = result
            } finally {
                isScanning.value = false
            }
        }
    }

    fun rescanAll() {
        viewModelScope.launch {
            isScanning.value = true
            try {
                val result = repo.rescanAllFolders { progress ->
                    scanProgress.value = progress
                }
                scanProgress.value = result
            } finally {
                isScanning.value = false
            }
        }
    }

    fun identifyItemWithAi(itemId: Long, manualHint: String? = null) {
        viewModelScope.launch {
            _identifyState.value = IdentifyUiState.Identifying(itemId)
            val result = repo.identifyItemWithAi(itemId, manualHint)
            result.onSuccess { title ->
                _identifyState.value = IdentifyUiState.Success(title)
            }.onFailure { err ->
                _identifyState.value = IdentifyUiState.Error(
                    err.localizedMessage ?: "AI recognition failed."
                )
            }
        }
    }

    fun clearIdentifyState() {
        _identifyState.value = IdentifyUiState.Idle
    }

    fun clearScanBanner() {
        scanProgress.value = null
    }

    fun overridePrimaryVariant(canonicalKey: String, mediaItemId: Long, file: MediaFileEntity) {
        viewModelScope.launch {
            repo.overridePrimaryFile(canonicalKey, mediaItemId, file.id, file.sourcePath)
        }
    }

    fun deleteVariant(file: MediaFileEntity, deleteFromDevice: Boolean) {
        viewModelScope.launch {
            repo.deleteMediaFileVariant(file, deleteFromDevice)
        }
    }

    fun updateDuplicateMode(mode: DuplicateDisplayMode) {
        viewModelScope.launch {
            settingsStore.setDuplicateMode(mode)
        }
    }

    fun addAndSyncMediaServer(
        serverType: MediaServerType,
        name: String,
        baseUrl: String,
        username: String,
        secret: String,
        onComplete: (Result<ScanProgress>) -> Unit
    ) {
        viewModelScope.launch {
            isScanning.value = true
            try {
                val res = repo.addAndSyncMediaServer(serverType, name, baseUrl, username, secret) { p ->
                    scanProgress.value = p
                }
                res.onSuccess { scanProgress.value = it }
                onComplete(res)
            } finally {
                isScanning.value = false
            }
        }
    }

    fun syncMediaServer(server: MediaServerEntity) {
        viewModelScope.launch {
            isScanning.value = true
            try {
                val res = repo.syncMediaServer(server) { p -> scanProgress.value = p }
                res.onSuccess { scanProgress.value = it }
                res.onFailure { err ->
                    scanProgress.value = ScanProgress("Sync failed", 0, 0, err.localizedMessage)
                }
            } finally {
                isScanning.value = false
            }
        }
    }

    fun removeMediaServer(serverId: Long) {
        viewModelScope.launch {
            repo.removeMediaServer(serverId)
        }
    }

    fun removeFolder(uriString: String) {
        viewModelScope.launch {
            repo.removeFolder(uriString)
        }
    }
}
