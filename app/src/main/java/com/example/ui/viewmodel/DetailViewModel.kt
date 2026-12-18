package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.MediaFileEntity
import com.example.data.local.MediaItemWithFiles
import com.example.data.local.SeriesWithItems
import com.example.data.local.UserSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModel(application: Application) : AndroidViewModel(application) {
    private val container = AppContainer.get(application)
    private val repo = container.libraryRepository
    private val settingsStore = container.settingsDataStore

    private val movieIdFlow = MutableStateFlow<Long?>(null)
    private val seriesIdFlow = MutableStateFlow<Long?>(null)

    val movieState: StateFlow<MediaItemWithFiles?> = movieIdFlow
        .filterNotNull()
        .flatMapLatest { id -> repo.observeItem(id) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val seriesState: StateFlow<SeriesWithItems?> = seriesIdFlow
        .filterNotNull()
        .flatMapLatest { id -> repo.observeSeries(id) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val settings: StateFlow<UserSettings> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserSettings()
    )

    private val _aiActionState = MutableStateFlow<IdentifyUiState>(IdentifyUiState.Idle)
    val aiActionState: StateFlow<IdentifyUiState> = _aiActionState.asStateFlow()

    fun setMovieId(mediaItemId: Long) {
        if (movieIdFlow.value != mediaItemId) {
            movieIdFlow.value = mediaItemId
        }
    }

    fun setSeriesId(seriesId: Long) {
        if (seriesIdFlow.value != seriesId) {
            seriesIdFlow.value = seriesId
        }
    }

    fun selectPrimaryVariant(canonicalKey: String, mediaItemId: Long, file: MediaFileEntity) {
        viewModelScope.launch {
            repo.overridePrimaryFile(canonicalKey, mediaItemId, file.id, file.sourcePath)
        }
    }

    fun toggleFavorite(key: String) {
        viewModelScope.launch { settingsStore.toggleFavorite(key) }
    }

    fun toggleWatchlist(key: String) {
        viewModelScope.launch { settingsStore.toggleWatchlist(key) }
    }

    fun reIdentifyWithAi(itemId: Long, hint: String?) {
        viewModelScope.launch {
            _aiActionState.value = IdentifyUiState.Identifying(itemId)
            repo.identifyItemWithAi(itemId, hint)
                .onSuccess { title ->
                    _aiActionState.value = IdentifyUiState.Success(title)
                }
                .onFailure { err ->
                    _aiActionState.value = IdentifyUiState.Error(
                        err.localizedMessage ?: "AI recognition failed."
                    )
                }
        }
    }

    fun clearAiActionState() {
        _aiActionState.value = IdentifyUiState.Idle
    }
}
