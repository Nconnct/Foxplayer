package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.DecoderMode
import com.example.data.local.EqualizerPreset
import com.example.data.local.MediaItemWithFiles
import com.example.data.local.PictureColorProfile
import com.example.data.local.PictureQualityMode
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

    private val _prevEpisodeId = MutableStateFlow<Long?>(null)
    val prevEpisodeId: StateFlow<Long?> = _prevEpisodeId.asStateFlow()

    private val _seriesEpisodes = MutableStateFlow<List<MediaItemWithFiles>>(emptyList())
    val seriesEpisodes: StateFlow<List<MediaItemWithFiles>> = _seriesEpisodes.asStateFlow()

    private val _authHeaders = MutableStateFlow<Map<String, String>>(emptyMap())
    val authHeaders: StateFlow<Map<String, String>> = _authHeaders.asStateFlow()

    fun loadMediaItem(mediaItemId: Long, overrideUrl: String? = null) {
        viewModelScope.launch {
            val loaded = repo.getItem(mediaItemId)
            _mediaItem.value = loaded
            val targetUrl = overrideUrl ?: loaded?.primaryFile?.sourcePath
            _authHeaders.value = if (targetUrl != null && targetUrl.startsWith("http")) {
                repo.getAuthHeadersForUrl(targetUrl)
            } else {
                emptyMap()
            }

            val seriesId = loaded?.item?.seriesId
            if (seriesId != null) {
                repo.observeSeries(seriesId).collect { seriesWithItems ->
                    val episodes = seriesWithItems?.episodes.orEmpty().sortedWith(
                        compareBy<MediaItemWithFiles> { it.item.season ?: 999 }
                            .thenBy { it.item.episodeStart ?: 999 }
                    )
                    _seriesEpisodes.value = episodes
                    val curIdx = episodes.indexOfFirst { it.item.id == mediaItemId }
                    _prevEpisodeId.value = if (curIdx > 0) episodes[curIdx - 1].item.id else null
                    _nextEpisodeId.value = if (curIdx >= 0 && curIdx + 1 < episodes.size) {
                        episodes[curIdx + 1].item.id
                    } else null
                }
            } else {
                _seriesEpisodes.value = emptyList()
                _prevEpisodeId.value = null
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

    fun updateHoldPlaybackSpeed(speed: Float) {
        viewModelScope.launch { settingsStore.setHoldPlaybackSpeed(speed) }
    }

    fun updateDoubleTapSeekSeconds(seconds: Int) {
        viewModelScope.launch { settingsStore.setDoubleTapSeekSeconds(seconds) }
    }

    fun updateAutoPlayNextEpisode(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoPlayNextEpisode(enabled) }
    }

    fun updateDecoderMode(mode: DecoderMode) {
        viewModelScope.launch { settingsStore.setDecoderMode(mode) }
    }

    fun updateHardwareAcceleration(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setHardwareAccelerationEnabled(enabled) }
    }

    fun updatePictureQualityMode(mode: PictureQualityMode) {
        viewModelScope.launch { settingsStore.setPictureQualityMode(mode) }
    }

    fun updatePictureColorProfile(profile: PictureColorProfile) {
        viewModelScope.launch { settingsStore.setPictureColorProfile(profile) }
    }

    fun updateVolumeBoostPercent(percent: Int) {
        viewModelScope.launch { settingsStore.setVolumeBoostPercent(percent) }
    }

    fun updateEqualizerEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setEqualizerEnabled(enabled) }
    }

    fun updateEqualizerPreset(preset: EqualizerPreset) {
        viewModelScope.launch { settingsStore.setEqualizerPreset(preset) }
    }

    fun updateEqualizerBand(bandIndex: Int, levelMb: Int) {
        val current = settings.value.equalizerBandsMb.toMutableList()
        if (bandIndex in current.indices) {
            current[bandIndex] = levelMb.coerceIn(-1200, 1200)
            viewModelScope.launch { settingsStore.setEqualizerBands(current) }
        }
    }
}
