package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.AppThemeMode
import com.example.data.local.DecoderMode
import com.example.data.local.DuplicateDisplayMode
import com.example.data.local.EqualizerPreset
import com.example.data.local.MediaServerEntity
import com.example.data.local.PictureColorProfile
import com.example.data.local.PictureQualityMode
import com.example.data.local.ScanFolderEntity
import com.example.data.local.SubtitleColorChoice
import com.example.data.local.SubtitleFontChoice
import com.example.data.local.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val container = AppContainer.get(application)
    private val repo = container.libraryRepository
    private val settingsStore = container.settingsDataStore

    val settings: StateFlow<UserSettings> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserSettings()
    )

    val folders: StateFlow<List<ScanFolderEntity>> = repo.scanFolders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val servers: StateFlow<List<MediaServerEntity>> = repo.mediaServers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setDuplicateMode(mode: DuplicateDisplayMode) {
        viewModelScope.launch { settingsStore.setDuplicateMode(mode) }
    }

    fun saveTmdbApiKey(key: String) {
        viewModelScope.launch {
            settingsStore.setTmdbApiKey(key)
            _statusMessage.value = if (key.isBlank()) {
                "TMDB key cleared (using keyless TVmaze / AniList / iTunes)"
            } else {
                "TMDB API key saved locally"
            }
        }
    }

    fun setAiRecognitionEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAiRecognitionEnabled(enabled) }
    }

    fun setSubtitleFont(font: SubtitleFontChoice) {
        viewModelScope.launch { settingsStore.setSubtitleFont(font) }
    }

    fun setSubtitleSize(sizeSp: Float) {
        viewModelScope.launch { settingsStore.setSubtitleSize(sizeSp) }
    }

    fun setSubtitleColor(color: SubtitleColorChoice) {
        viewModelScope.launch { settingsStore.setSubtitleColor(color) }
    }

    fun setSubtitleBackdropAlpha(alpha: Float) {
        viewModelScope.launch { settingsStore.setSubtitleBackdropAlpha(alpha) }
    }

    fun setDefaultPlaybackSpeed(speed: Float) {
        viewModelScope.launch { settingsStore.setDefaultSpeed(speed) }
    }

    fun setGesturesEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setGesturesEnabled(enabled) }
    }

    fun setShowPlayerClockBattery(show: Boolean) {
        viewModelScope.launch { settingsStore.setShowPlayerClockBattery(show) }
    }

    fun setDefaultAspectMode(mode: String) {
        viewModelScope.launch { settingsStore.setDefaultAspectMode(mode) }
    }

    fun setHoldPlaybackSpeed(speed: Float) {
        viewModelScope.launch { settingsStore.setHoldPlaybackSpeed(speed) }
    }

    fun setDoubleTapSeekSeconds(seconds: Int) {
        viewModelScope.launch { settingsStore.setDoubleTapSeekSeconds(seconds) }
    }

    fun setAutoPlayNextEpisode(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoPlayNextEpisode(enabled) }
    }

    fun setDecoderMode(mode: DecoderMode) {
        viewModelScope.launch { settingsStore.setDecoderMode(mode) }
    }

    fun setHardwareAccelerationEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setHardwareAccelerationEnabled(enabled) }
    }

    fun setPictureQualityMode(mode: PictureQualityMode) {
        viewModelScope.launch { settingsStore.setPictureQualityMode(mode) }
    }

    fun setPictureColorProfile(profile: PictureColorProfile) {
        viewModelScope.launch { settingsStore.setPictureColorProfile(profile) }
    }

    fun setVolumeBoostPercent(percent: Int) {
        viewModelScope.launch { settingsStore.setVolumeBoostPercent(percent) }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setEqualizerEnabled(enabled) }
    }

    fun setEqualizerPreset(preset: EqualizerPreset) {
        viewModelScope.launch { settingsStore.setEqualizerPreset(preset) }
    }

    fun clearMatchCache() {
        viewModelScope.launch {
            repo.clearMatchCache()
            _statusMessage.value = "Match cache cleared"
        }
    }

    fun refreshAllPosters() {
        viewModelScope.launch {
            _statusMessage.value = "Refreshing posters…"
            val count = repo.refreshAllPosters(settings.value.tmdbApiKey)
            _statusMessage.value = "Updated $count posters"
        }
    }

    fun removeFolder(uriString: String) {
        viewModelScope.launch { repo.removeFolder(uriString) }
    }

    fun clearStatus() {
        _statusMessage.value = null
    }
}
