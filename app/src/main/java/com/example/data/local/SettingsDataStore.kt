package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "foxplayer_settings")

enum class AppThemeMode(val label: String, val description: String) {
    SYSTEM("System", "Follow device Dark / Light mode"),
    DARK("Dark", "Obsidian cinema & smoked glass"),
    LIGHT("Light", "Pearl studio & bright frosted glass")
}

enum class DuplicateDisplayMode(val label: String, val description: String) {
    CLEAN_PILL("Clean Version Pill (2v)", "Collapse duplicates into one poster with a compact version pill"),
    STRICT_HIDE("Strict Silent Hide", "Show only the highest-scored primary file seamlessly"),
    SHOW_ALL("Show All Variants", "Display every file variant without hiding lower-scored copies")
}

enum class SubtitleFontChoice(val label: String) {
    PLUS_JAKARTA("Plus Jakarta Sans"),
    ROBOTO_SLAB("Roboto Slab"),
    OSWALD("Oswald Condensed"),
    JETBRAINS_MONO("JetBrains Mono"),
    LORA("Lora Serif")
}

enum class SubtitleColorChoice(val label: String, val colorHex: Long) {
    WHITE("Pure White", 0xFFFFFFFF),
    YELLOW("Cinema Yellow", 0xFFFFD54F),
    CYAN("Ice Cyan", 0xFF80DEEA),
    AMBER("Fox Amber", 0xFFFF8A50)
}

enum class DecoderMode(val shortLabel: String, val label: String, val description: String) {
    AUTO("AUTO", "Auto (HW Preferred)", "Hardware decoding with seamless software fallback"),
    HW("HW", "Hardware (HW)", "Dedicated GPU/SoC hardware acceleration for 4K/HDR & battery life"),
    SW("SW", "Software (SW)", "Software decoder priority for rare codecs or problematic HW drivers")
}

enum class PictureQualityMode(val shortLabel: String, val label: String, val description: String) {
    STANDARD("STD", "Balanced (1080p)", "Cap adaptive streams at 1080p for fast buffering"),
    HIGH("HIGH", "High Quality", "Prefer Full HD & 1440p+ with adaptive stream stability"),
    MAXIMUM("MAX", "Maximum Quality (4K/HDR)", "Force highest video bitrate & uncapped 4K/8K resolution")
}

enum class PictureColorProfile(val label: String) {
    ORIGINAL("Original"),
    CINEMA("Cinema HDR+"),
    VIVID("Vivid Max"),
    CRISP("Crisp Contrast")
}

enum class EqualizerPreset(val label: String, val bandLevelsMb: List<Int>) {
    FLAT("Flat", listOf(0, 0, 0, 0, 0)),
    CINEMA("Cinema", listOf(450, 250, 50, 300, 450)),
    DIALOGUE("Clear Voice", listOf(-250, 100, 550, 650, 200)),
    BASS_BOOST("Bass Boost", listOf(900, 650, 150, 0, -100)),
    ROCK("Rock", listOf(600, 300, -100, 400, 650)),
    POP("Pop", listOf(-100, 300, 500, 350, -50)),
    JAZZ("Jazz", listOf(350, 200, -150, 300, 450)),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0))
}

data class UserSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val duplicateMode: DuplicateDisplayMode = DuplicateDisplayMode.CLEAN_PILL,
    val tmdbApiKey: String = "",
    val aiRecognitionEnabled: Boolean = true,
    val subtitleFont: SubtitleFontChoice = SubtitleFontChoice.PLUS_JAKARTA,
    val subtitleSizeSp: Float = 20f,
    val subtitleColor: SubtitleColorChoice = SubtitleColorChoice.WHITE,
    val subtitleBackdropAlpha: Float = 0.65f,
    val defaultPlaybackSpeed: Float = 1.0f,
    val holdPlaybackSpeed: Float = 2.0f,
    val doubleTapSeekSeconds: Int = 10,
    val autoPlayNextEpisode: Boolean = true,
    val gesturesEnabled: Boolean = true,
    val showPlayerClockBattery: Boolean = true,
    val defaultAspectMode: String = "FIT",
    val decoderMode: DecoderMode = DecoderMode.AUTO,
    val hardwareAccelerationEnabled: Boolean = true,
    val pictureQualityMode: PictureQualityMode = PictureQualityMode.MAXIMUM,
    val pictureColorProfile: PictureColorProfile = PictureColorProfile.ORIGINAL,
    val volumeBoostPercent: Int = 100,
    val equalizerEnabled: Boolean = false,
    val equalizerPreset: EqualizerPreset = EqualizerPreset.FLAT,
    val equalizerBandsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val favoriteKeys: Set<String> = emptySet(),
    val watchlistKeys: Set<String> = emptySet()
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DUPLICATE_MODE = stringPreferencesKey("duplicate_mode")
        val TMDB_API_KEY = stringPreferencesKey("tmdb_api_key")
        val AI_RECOGNITION_ENABLED = booleanPreferencesKey("ai_recognition_enabled")
        val SUBTITLE_FONT = stringPreferencesKey("subtitle_font")
        val SUBTITLE_SIZE_SP = floatPreferencesKey("subtitle_size_sp")
        val SUBTITLE_COLOR = stringPreferencesKey("subtitle_color")
        val SUBTITLE_BG_ALPHA = floatPreferencesKey("subtitle_bg_alpha")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val HOLD_PLAYBACK_SPEED = floatPreferencesKey("hold_playback_speed")
        val DOUBLE_TAP_SEEK_SECONDS = intPreferencesKey("double_tap_seek_seconds")
        val AUTO_PLAY_NEXT_EPISODE = booleanPreferencesKey("auto_play_next_episode")
        val GESTURES_ENABLED = booleanPreferencesKey("gestures_enabled")
        val SHOW_PLAYER_CLOCK_BATTERY = booleanPreferencesKey("show_player_clock_battery")
        val DEFAULT_ASPECT_MODE = stringPreferencesKey("default_aspect_mode")
        val DECODER_MODE = stringPreferencesKey("decoder_mode")
        val HARDWARE_ACCEL = booleanPreferencesKey("hardware_acceleration_enabled")
        val PICTURE_QUALITY_MODE = stringPreferencesKey("picture_quality_mode")
        val PICTURE_COLOR_PROFILE = stringPreferencesKey("picture_color_profile")
        val VOLUME_BOOST_PERCENT = intPreferencesKey("volume_boost_percent")
        val EQUALIZER_ENABLED = booleanPreferencesKey("equalizer_enabled")
        val EQUALIZER_PRESET = stringPreferencesKey("equalizer_preset")
        val EQUALIZER_BANDS = stringPreferencesKey("equalizer_bands_mb")
        val FAVORITE_KEYS = androidx.datastore.preferences.core.stringSetPreferencesKey("favorite_keys")
        val WATCHLIST_KEYS = androidx.datastore.preferences.core.stringSetPreferencesKey("watchlist_keys")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val rawBands = prefs[Keys.EQUALIZER_BANDS]
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull()?.coerceIn(-1200, 1200) }
            ?.takeIf { it.size == 5 }
            ?: listOf(0, 0, 0, 0, 0)

        UserSettings(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.SYSTEM,
            duplicateMode = prefs[Keys.DUPLICATE_MODE]
                ?.let { runCatching { DuplicateDisplayMode.valueOf(it) }.getOrNull() }
                ?: DuplicateDisplayMode.CLEAN_PILL,
            tmdbApiKey = prefs[Keys.TMDB_API_KEY] ?: "",
            aiRecognitionEnabled = prefs[Keys.AI_RECOGNITION_ENABLED] ?: true,
            subtitleFont = prefs[Keys.SUBTITLE_FONT]
                ?.let { runCatching { SubtitleFontChoice.valueOf(it) }.getOrNull() }
                ?: SubtitleFontChoice.PLUS_JAKARTA,
            subtitleSizeSp = prefs[Keys.SUBTITLE_SIZE_SP] ?: 20f,
            subtitleColor = prefs[Keys.SUBTITLE_COLOR]
                ?.let { runCatching { SubtitleColorChoice.valueOf(it) }.getOrNull() }
                ?: SubtitleColorChoice.WHITE,
            subtitleBackdropAlpha = prefs[Keys.SUBTITLE_BG_ALPHA] ?: 0.65f,
            defaultPlaybackSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            holdPlaybackSpeed = prefs[Keys.HOLD_PLAYBACK_SPEED] ?: 2.0f,
            doubleTapSeekSeconds = prefs[Keys.DOUBLE_TAP_SEEK_SECONDS] ?: 10,
            autoPlayNextEpisode = prefs[Keys.AUTO_PLAY_NEXT_EPISODE] ?: true,
            gesturesEnabled = prefs[Keys.GESTURES_ENABLED] ?: true,
            showPlayerClockBattery = prefs[Keys.SHOW_PLAYER_CLOCK_BATTERY] ?: true,
            defaultAspectMode = prefs[Keys.DEFAULT_ASPECT_MODE] ?: "FIT",
            decoderMode = prefs[Keys.DECODER_MODE]
                ?.let { runCatching { DecoderMode.valueOf(it) }.getOrNull() }
                ?: DecoderMode.AUTO,
            hardwareAccelerationEnabled = prefs[Keys.HARDWARE_ACCEL] ?: true,
            pictureQualityMode = prefs[Keys.PICTURE_QUALITY_MODE]
                ?.let { runCatching { PictureQualityMode.valueOf(it) }.getOrNull() }
                ?: PictureQualityMode.MAXIMUM,
            pictureColorProfile = prefs[Keys.PICTURE_COLOR_PROFILE]
                ?.let { runCatching { PictureColorProfile.valueOf(it) }.getOrNull() }
                ?: PictureColorProfile.ORIGINAL,
            volumeBoostPercent = (prefs[Keys.VOLUME_BOOST_PERCENT] ?: 100).coerceIn(100, 300),
            equalizerEnabled = prefs[Keys.EQUALIZER_ENABLED] ?: false,
            equalizerPreset = prefs[Keys.EQUALIZER_PRESET]
                ?.let { runCatching { EqualizerPreset.valueOf(it) }.getOrNull() }
                ?: EqualizerPreset.FLAT,
            equalizerBandsMb = rawBands,
            favoriteKeys = prefs[Keys.FAVORITE_KEYS] ?: emptySet(),
            watchlistKeys = prefs[Keys.WATCHLIST_KEYS] ?: emptySet()
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun toggleFavorite(key: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_KEYS] ?: emptySet()
            prefs[Keys.FAVORITE_KEYS] = if (key in current) current - key else current + key
        }
    }

    suspend fun toggleWatchlist(key: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.WATCHLIST_KEYS] ?: emptySet()
            prefs[Keys.WATCHLIST_KEYS] = if (key in current) current - key else current + key
        }
    }

    suspend fun setDuplicateMode(mode: DuplicateDisplayMode) {
        context.dataStore.edit { it[Keys.DUPLICATE_MODE] = mode.name }
    }

    suspend fun setTmdbApiKey(apiKey: String) {
        context.dataStore.edit { it[Keys.TMDB_API_KEY] = apiKey.trim() }
    }

    suspend fun setAiRecognitionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AI_RECOGNITION_ENABLED] = enabled }
    }

    suspend fun setSubtitleFont(font: SubtitleFontChoice) {
        context.dataStore.edit { it[Keys.SUBTITLE_FONT] = font.name }
    }

    suspend fun setSubtitleSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.SUBTITLE_SIZE_SP] = sizeSp.coerceIn(14f, 34f) }
    }

    suspend fun setSubtitleColor(color: SubtitleColorChoice) {
        context.dataStore.edit { it[Keys.SUBTITLE_COLOR] = color.name }
    }

    suspend fun setSubtitleBackdropAlpha(alpha: Float) {
        context.dataStore.edit { it[Keys.SUBTITLE_BG_ALPHA] = alpha.coerceIn(0f, 0.95f) }
    }

    suspend fun setDefaultSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.DEFAULT_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setHoldPlaybackSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.HOLD_PLAYBACK_SPEED] = if (speed <= 1.6f) 1.5f else 2.0f }
    }

    suspend fun setDoubleTapSeekSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.DOUBLE_TAP_SEEK_SECONDS] = seconds.coerceIn(5, 30) }
    }

    suspend fun setAutoPlayNextEpisode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_PLAY_NEXT_EPISODE] = enabled }
    }

    suspend fun setGesturesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GESTURES_ENABLED] = enabled }
    }

    suspend fun setShowPlayerClockBattery(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_PLAYER_CLOCK_BATTERY] = show }
    }

    suspend fun setDefaultAspectMode(mode: String) {
        context.dataStore.edit { it[Keys.DEFAULT_ASPECT_MODE] = mode }
    }

    suspend fun setDecoderMode(mode: DecoderMode) {
        context.dataStore.edit {
            it[Keys.DECODER_MODE] = mode.name
            it[Keys.HARDWARE_ACCEL] = mode != DecoderMode.SW
        }
    }

    suspend fun setHardwareAccelerationEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.HARDWARE_ACCEL] = enabled
            it[Keys.DECODER_MODE] = if (enabled) DecoderMode.HW.name else DecoderMode.SW.name
        }
    }

    suspend fun setPictureQualityMode(mode: PictureQualityMode) {
        context.dataStore.edit { it[Keys.PICTURE_QUALITY_MODE] = mode.name }
    }

    suspend fun setPictureColorProfile(profile: PictureColorProfile) {
        context.dataStore.edit { it[Keys.PICTURE_COLOR_PROFILE] = profile.name }
    }

    suspend fun setVolumeBoostPercent(percent: Int) {
        context.dataStore.edit { it[Keys.VOLUME_BOOST_PERCENT] = percent.coerceIn(100, 300) }
    }

    suspend fun setEqualizerEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EQUALIZER_ENABLED] = enabled }
    }

    suspend fun setEqualizerPreset(preset: EqualizerPreset) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EQUALIZER_PRESET] = preset.name
            if (preset != EqualizerPreset.CUSTOM) {
                prefs[Keys.EQUALIZER_BANDS] = preset.bandLevelsMb.joinToString(",")
                if (preset != EqualizerPreset.FLAT) {
                    prefs[Keys.EQUALIZER_ENABLED] = true
                }
            }
        }
    }

    suspend fun setEqualizerBands(bandsMb: List<Int>) {
        val sanitized = bandsMb.take(5).map { it.coerceIn(-1200, 1200) }
        if (sanitized.size == 5) {
            context.dataStore.edit { prefs ->
                prefs[Keys.EQUALIZER_PRESET] = EqualizerPreset.CUSTOM.name
                prefs[Keys.EQUALIZER_BANDS] = sanitized.joinToString(",")
                prefs[Keys.EQUALIZER_ENABLED] = true
            }
        }
    }
}
