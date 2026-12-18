package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.MediaFileEntity
import com.example.data.local.MediaItemWithFiles
import com.example.data.local.SeriesWithItems
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetailViewModel(application: Application) : AndroidViewModel(application) {
    private val container = AppContainer.get(application)
    private val repo = container.libraryRepository

    private val _aiActionState = MutableStateFlow<IdentifyUiState>(IdentifyUiState.Idle)
    val aiActionState: StateFlow<IdentifyUiState> = _aiActionState.asStateFlow()

    fun observeMovie(mediaItemId: Long): StateFlow<MediaItemWithFiles?> {
        return repo.observeItem(mediaItemId).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    }

    fun observeSeries(seriesId: Long): StateFlow<SeriesWithItems?> {
        return repo.observeSeries(seriesId).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    }

    fun selectPrimaryVariant(canonicalKey: String, mediaItemId: Long, file: MediaFileEntity) {
        viewModelScope.launch {
            repo.overridePrimaryFile(canonicalKey, mediaItemId, file.id, file.sourcePath)
        }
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
