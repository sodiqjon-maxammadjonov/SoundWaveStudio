package com.sdk.soundwavestudio.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.util.Date

/**
 * Audio recording model
 */
@Parcelize
data class AudioRecording(
    val id: Long = 0,
    val fileName: String,
    val filePath: String,
    val duration: Long, // milliseconds
    val fileSize: Long, // bytes
    val dateCreated: Date,
    val dateModified: Date,
    val isFavorite: Boolean = false,
    val category: AudioCategory = AudioCategory.RECORDING,
    val effects: List<AudioEffect> = emptyList(),
    val thumbnailPath: String? = null
) : Parcelable

/**
 * Audio categories
 */
enum class AudioCategory(val displayName: String, val iconRes: String) {
    RECORDING("Recordings", "mic"),
    FUNNY("Funny", "laugh"),
    ANIMALS("Animals", "pets"),
    NATURE("Nature", "eco"),
    NOTIFICATIONS("Notifications", "notifications"),
    MUSIC("Music", "music_note"),
    FAVORITES("Favorites", "favorite")
}

/**
 * Audio effects that can be applied
 */
@Parcelize
open class AudioEffect(
    val type: EffectType,
    val intensity: Float = 1.0f,
    val isEnabled: Boolean = true
) : Parcelable {
    fun copy(
        type: EffectType = this.type,
        intensity: Float = this.intensity,
        isEnabled: Boolean = this.isEnabled
    ) = AudioEffect(type, intensity, isEnabled)
}


enum class EffectType(val displayName: String, val description: String) {
    PITCH_HIGH("High Pitch", "Makes voice higher"),
    PITCH_LOW("Low Pitch", "Makes voice deeper"),
    SPEED_FAST("Fast Speed", "Increases playback speed"),
    SPEED_SLOW("Slow Speed", "Decreases playback speed"),
    ECHO("Echo", "Adds echo effect"),
    REVERB("Reverb", "Adds reverb effect"),
    ROBOT("Robot Voice", "Makes voice sound robotic"),
    HELIUM("Helium", "Helium gas effect")
}

/**
 * Built-in sound effect
 */
@Parcelize
data class SoundEffect(
    val id: String,
    val name: String,
    val category: AudioCategory,
    val fileName: String,
    val duration: Long,
    val isPreloaded: Boolean = true,
    val isPremium: Boolean = false,
    val iconRes: String? = null
) : Parcelable

/**
 * User settings
 */
@Parcelize
data class UserSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val theme: AppTheme = AppTheme.SYSTEM,
    val audioQuality: AudioQuality = AudioQuality.MEDIUM,
    val isHapticFeedbackEnabled: Boolean = true,
    val isAnalyticsEnabled: Boolean = true,
    val isPremium: Boolean = false,
    val defaultVolume: Float = 0.7f,
    val autoDeleteAfterDays: Int = 30
) : Parcelable

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    RUSSIAN("ru", "Русский"),
    UZBEK("uz", "O'zbek"),
    TURKISH("tr", "Türkçe")
}

enum class AppTheme(val displayName: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System Default")
}

enum class AudioQuality(val displayName: String, val sampleRate: Int, val bitRate: Int) {
    LOW("Low Quality", 22050, 64000),
    MEDIUM("Medium Quality", 44100, 128000),
    HIGH("High Quality", 44100, 320000)
}

/**
 * Playback state
 */
data class PlaybackState(
    val isPlaying: Boolean = false,
    val currentPosition: Long = 0L,
    val duration: Long = 0L,
    val currentAudio: AudioRecording? = null,
    val playbackSpeed: Float = 1.0f,
    val volume: Float = 1.0f,
    val isLooping: Boolean = false
)

/**
 * Recording state
 */
data class RecordingState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val duration: Long = 0L,
    val amplitude: Int = 0,
    val outputFile: String? = null,
    val maxDuration: Long = 600_000L // 10 minutes
)

/**
 * Ad state
 */
data class AdState(
    val isBannerLoaded: Boolean = false,
    val isInterstitialLoaded: Boolean = false,
    val isRewardedLoaded: Boolean = false,
    val showInterstitial: Boolean = false,
    val lastInterstitialShown: Long = 0L
)

/**
 * App state wrapper
 */
data class AppState(
    val settings: UserSettings = UserSettings(),
    val playbackState: PlaybackState = PlaybackState(),
    val recordingState: RecordingState = RecordingState(),
    val adState: AdState = AdState(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)