package com.sdk.soundwavestudio.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sdk.soundwavestudio.data.preferences.SettingsDataStore
import com.sdk.soundwavestudio.domain.model.*
import com.sdk.soundwavestudio.domain.repository.SoundWaveRepository
import com.sdk.soundwavestudio.utils.audio.AudioPlayer
import com.sdk.soundwavestudio.utils.ads.AdMobManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = false,
    val selectedCategory: AudioCategory? = null,
    val currentlyPlaying: String? = null,
    val error: String? = null,
    val actionCount: Int = 0 // Track user actions for ad frequency
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: SoundWaveRepository,
    private val audioPlayer: AudioPlayer,
    private val settingsDataStore: SettingsDataStore,
    val adManager: AdMobManager // Add AdMobManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    // Settings
    val settings: StateFlow<UserSettings> = settingsDataStore.userSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserSettings()
        )

    // Recent recordings (last 5)
    val recentRecordings: StateFlow<List<AudioRecording>> = repository
        .getAllRecordings()
        .map { recordings ->
            recordings.take(5)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Popular sound effects
    val popularEffects: StateFlow<List<SoundEffect>> = repository
        .getFreeSoundEffects()
        .map { effects ->
            effects.take(5)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // All sound effects by category
    private val _soundEffectsByCategory = MutableStateFlow<Map<AudioCategory, List<SoundEffect>>>(emptyMap())
    val soundEffectsByCategory: StateFlow<Map<AudioCategory, List<SoundEffect>>> = _soundEffectsByCategory.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)

                // Load sound effects by category
                repository.getAllSoundEffects().collect { allEffects ->
                    val groupedEffects = allEffects.groupBy { it.category }
                    _soundEffectsByCategory.value = groupedEffects
                }

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Unknown error occurred"
                )
            } finally {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun onCategorySelected(category: AudioCategory) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
        incrementActionCount()
        // Here you can implement navigation to category-specific screen
        // or filter the home screen content
    }

    fun playRecording(recording: AudioRecording) {
        viewModelScope.launch {
            try {
                if (_uiState.value.currentlyPlaying == recording.fileName) {
                    // If same file is playing, pause it
                    audioPlayer.pause()
                    _uiState.value = _uiState.value.copy(currentlyPlaying = null)
                } else {
                    // Play new recording
                    audioPlayer.play(recording.filePath)
                    _uiState.value = _uiState.value.copy(currentlyPlaying = recording.fileName)
                }
                incrementActionCount()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to play recording: ${e.message}"
                )
            }
        }
    }

    fun playEffect(effect: SoundEffect) {
        viewModelScope.launch {
            try {
                if (_uiState.value.currentlyPlaying == effect.name) {
                    // If same effect is playing, pause it
                    audioPlayer.pause()
                    _uiState.value = _uiState.value.copy(currentlyPlaying = null)
                } else {
                    // Play new effect
                    val filePath = "android_asset://${effect.fileName}"
                    audioPlayer.play(filePath)
                    _uiState.value = _uiState.value.copy(currentlyPlaying = effect.name)
                }
                incrementActionCount()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to play effect: ${e.message}"
                )
            }
        }
    }

    private fun incrementActionCount() {
        val currentCount = _uiState.value.actionCount + 1
        _uiState.value = _uiState.value.copy(actionCount = currentCount)
    }

    fun shouldShowInterstitialAd(): Boolean {
        val isPremium = settings.value.isPremium
        val actionCount = _uiState.value.actionCount
        val frequency = adManager.getAdFrequency(0, actionCount)

        return !isPremium &&
                adManager.canShowInterstitialAd() &&
                actionCount % frequency == 0
    }

    fun stopCurrentPlayback() {
        viewModelScope.launch {
            try {
                audioPlayer.stop()
                _uiState.value = _uiState.value.copy(currentlyPlaying = null)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to stop playback: ${e.message}"
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun refreshData() {
        loadData()
    }

    // Analytics events
    fun logCategoryClick(category: AudioCategory) {
        // Log analytics event for category selection
        adManager.trackAdEvent("category_selected", category.name)
    }

    fun logEffectPlay(effect: SoundEffect) {
        // Log analytics event for effect played
        adManager.trackAdEvent("effect_played", effect.name)
    }

    fun logRecordingPlay(recording: AudioRecording) {
        // Log analytics event for recording played
        adManager.trackAdEvent("recording_played", recording.fileName)
    }

    override fun onCleared() {
        super.onCleared()
        // Clean up audio player
        audioPlayer.release()
    }
}