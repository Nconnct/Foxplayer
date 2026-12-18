package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.MediaItemWithFiles
import com.example.data.local.SubtitleColorChoice
import com.example.data.local.SubtitleFontChoice
import com.example.data.local.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val container = AppContainer.get(application)
    private val repo = container.libraryRepository
    private val settingsStore = container.settingsDataStore

    val settings: StateFlow<UserSettings> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserSettings()
    )

    private val _mediaItem = MutableStateFlow<MediaItemWithFiles?>(null)
    val mediaItem: StateFlow<MediaItemWithFiles?> = _mediaItem.asStateFlow()

    private val _nextEpisodeId = MutableStateFlow<Long?>(null)
    val nextEpisodeId: StateFlow<Long?> = _nextEpisodeId.asStateFlow()

    fun loadMediaItem(mediaItemId: Long) {
        viewModelScope.launch {
            val loaded = repo.getItem(mediaItemId)
            _mediaItem.value = loaded

            // Find next episode if episodic
            val seriesId = loaded?.item?.seriesId
            if (seriesId != null) {
                repo.observeSeries(seriesId).collect { seriesWithItems ->
                    val episodes = seriesWithItems?.episodes.orEmpty().sortedWith(
                        compareBy<MediaItemWithFiles> { it.item.season ?: 999 }
                            .thenBy { it.item.episodeStart ?: 999 }
                    )
                    val curIdx = episodes.indexOfFirst { it.item.id == mediaItemId }
                    _nextEpisodeId.value = if (curIdx >= 0 && curIdx + 1 < episodes.size) {
                        episodes[curIdx + 1].item.id
                    } else null
                }
            } else {
                _nextEpisodeId.value = null
            }
        }
    }

    fun saveProgress(mediaItemId: Long, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0L) return
        viewModelScope.launch {
            repo.updateWatchProgress(mediaItemId, positionMs, durationMs)
        }
    }

    fun updateSubtitleFont(font: SubtitleFontChoice) {
        viewModelScope.launch { settingsStore.setSubtitleFont(font) }
    }

    fun updateSubtitleSize(sizeSp: Float) {
        viewModelScope.launch { settingsStore.setSubtitleSize(sizeSp) }
    }

    fun updateSubtitleColor(color: SubtitleColorChoice) {
        viewModelScope.launch { settingsStore.setSubtitleColor(color) }
    }

    fun updateSubtitleBackdropAlpha(alpha: Float) {
        viewModelScope.launch { settingsStore.setSubtitleBackdropAlpha(alpha) }
    }
}
