package com.sdk.soundwavestudio.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sdk.soundwavestudio.data.preferences.SettingsDataStore
import com.sdk.soundwavestudio.domain.model.UserSettings
import com.sdk.soundwavestudio.domain.repository.SoundWaveRepository
import com.sdk.soundwavestudio.utils.ads.AdMobManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val repository: SoundWaveRepository,
    val adManager: AdMobManager // Add AdMobManager
) : ViewModel() {

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _permissionsGranted = MutableStateFlow(false)
    val permissionsGranted: StateFlow<Boolean> = _permissionsGranted.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Settings
    val settings: StateFlow<UserSettings> = settingsDataStore.userSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserSettings()
        )

    val isFirstLaunch: StateFlow<Boolean> = settingsDataStore.isFirstLaunch
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val isPremium: StateFlow<Boolean> = settingsDataStore.isPremium
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    init {
        initializeApp()
    }

    private fun initializeApp() {
        viewModelScope.launch {
            try {
                // Initialize built-in sound effects if first launch
                if (isFirstLaunch.value) {
                    initializeBuiltInSounds()
                    settingsDataStore.setFirstLaunchCompleted()
                }

                // App is ready
                _isLoading.value = false

            } catch (e: Exception) {
                _errorMessage.value = "Failed to initialize app: ${e.message}"
                _isLoading.value = false
            }
        }
    }

    private suspend fun initializeBuiltInSounds() {
        val builtInSounds = listOf(
            com.sdk.soundwavestudio.domain.model.SoundEffect(
                id = "fart_1",
                name = "Fart Sound",
                category = com.sdk.soundwavestudio.domain.model.AudioCategory.FUNNY,
                fileName = "fart_1.mp3",
                duration = 2000L,
                isPreloaded = true,
                isPremium = false
            ),
            com.sdk.soundwavestudio.domain.model.SoundEffect(
                id = "dog_bark",
                name = "Dog Bark",
                category = com.sdk.soundwavestudio.domain.model.AudioCategory.ANIMALS,
                fileName = "dog_bark.mp3",
                duration = 1500L,
                isPreloaded = true,
                isPremium = false
            ),
            com.sdk.soundwavestudio.domain.model.SoundEffect(
                id = "air_horn",
                name = "Air Horn",
                category = com.sdk.soundwavestudio.domain.model.AudioCategory.NOTIFICATIONS,
                fileName = "air_horn.mp3",
                duration = 3000L,
                isPreloaded = true,
                isPremium = false
            ),
            com.sdk.soundwavestudio.domain.model.SoundEffect(
                id = "rain_drops",
                name = "Rain Drops",
                category = com.sdk.soundwavestudio.domain.model.AudioCategory.NATURE,
                fileName = "rain_drops.mp3",
                duration = 10000L,
                isPreloaded = true,
                isPremium = false
            )
        )

        repository.insertSoundEffects(builtInSounds)
    }

    fun onPermissionsResult(permissions: Map<String, Boolean>) {
        val allGranted = permissions.values.all { it }
        _permissionsGranted.value = allGranted

        if (!allGranted) {
            _errorMessage.value = "Audio recording permission is required for the app to work properly."
        }
    }

    fun onPermissionsGranted() {
        _permissionsGranted.value = true
    }

    fun onAppResumed() {
        // Handle app resume (analytics, ads refresh, etc.)
        viewModelScope.launch {
            // Log analytics event
            // Refresh ads
            // Check for premium status
        }
    }

    fun onAppPaused() {
        // Handle app pause (save state, pause audio, etc.)
        viewModelScope.launch {
            // Save any pending data
            // Pause current playback
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun updateSettings(settings: UserSettings) {
        viewModelScope.launch {
            try {
                settingsDataStore.updateLanguage(settings.language)
                settingsDataStore.updateTheme(settings.theme)
                settingsDataStore.updateAudioQuality(settings.audioQuality)
                settingsDataStore.updateHapticFeedback(settings.isHapticFeedbackEnabled)
                settingsDataStore.updateAnalytics(settings.isAnalyticsEnabled)
                settingsDataStore.updateDefaultVolume(settings.defaultVolume)
                settingsDataStore.updateAutoDeleteDays(settings.autoDeleteAfterDays)
            } catch (e: Exception) {
                _errorMessage.value = "Failed to update settings: ${e.message}"
            }
        }
    }

    fun purchasePremium() {
        viewModelScope.launch {
            try {
                // Handle premium purchase logic here
                settingsDataStore.updatePremiumStatus(true)
            } catch (e: Exception) {
                _errorMessage.value = "Failed to process premium purchase: ${e.message}"
            }
        }
    }
}