package com.sdk.soundwavestudio.data.preferences


import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.sdk.soundwavestudio.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsDataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    companion object {
        // Settings keys
        val LANGUAGE_KEY = stringPreferencesKey("language")
        val THEME_KEY = stringPreferencesKey("theme")
        val AUDIO_QUALITY_KEY = stringPreferencesKey("audio_quality")
        val HAPTIC_FEEDBACK_KEY = booleanPreferencesKey("haptic_feedback")
        val ANALYTICS_KEY = booleanPreferencesKey("analytics")
        val IS_PREMIUM_KEY = booleanPreferencesKey("is_premium")
        val DEFAULT_VOLUME_KEY = floatPreferencesKey("default_volume")
        val AUTO_DELETE_DAYS_KEY = intPreferencesKey("auto_delete_days")
        val FIRST_LAUNCH_KEY = booleanPreferencesKey("first_launch")
        val ONBOARDING_COMPLETED_KEY = booleanPreferencesKey("onboarding_completed")
        val LAST_AD_SHOWN_KEY = longPreferencesKey("last_ad_shown")
        val AD_FREE_UNTIL_KEY = longPreferencesKey("ad_free_until")
    }

    val userSettings: Flow<UserSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            UserSettings(
                language = AppLanguage.entries.find {
                    it.code == preferences[LANGUAGE_KEY]
                } ?: AppLanguage.ENGLISH,
                theme = AppTheme.entries.find {
                    it.name == preferences[THEME_KEY]
                } ?: AppTheme.SYSTEM,
                audioQuality = AudioQuality.values().find {
                    it.name == preferences[AUDIO_QUALITY_KEY]
                } ?: AudioQuality.MEDIUM,
                isHapticFeedbackEnabled = preferences[HAPTIC_FEEDBACK_KEY] ?: true,
                isAnalyticsEnabled = preferences[ANALYTICS_KEY] ?: true,
                isPremium = preferences[IS_PREMIUM_KEY] ?: false,
                defaultVolume = preferences[DEFAULT_VOLUME_KEY] ?: 0.7f,
                autoDeleteAfterDays = preferences[AUTO_DELETE_DAYS_KEY] ?: 30
            )
        }

    suspend fun updateLanguage(language: AppLanguage) {
        dataStore.edit { preferences ->
            preferences[LANGUAGE_KEY] = language.code
        }
    }

    suspend fun updateTheme(theme: AppTheme) {
        dataStore.edit { preferences ->
            preferences[THEME_KEY] = theme.name
        }
    }

    suspend fun updateAudioQuality(quality: AudioQuality) {
        dataStore.edit { preferences ->
            preferences[AUDIO_QUALITY_KEY] = quality.name
        }
    }

    suspend fun updateHapticFeedback(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[HAPTIC_FEEDBACK_KEY] = enabled
        }
    }

    suspend fun updateAnalytics(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[ANALYTICS_KEY] = enabled
        }
    }

    suspend fun updatePremiumStatus(isPremium: Boolean) {
        dataStore.edit { preferences ->
            preferences[IS_PREMIUM_KEY] = isPremium
        }
    }

    suspend fun updateDefaultVolume(volume: Float) {
        dataStore.edit { preferences ->
            preferences[DEFAULT_VOLUME_KEY] = volume
        }
    }

    suspend fun updateAutoDeleteDays(days: Int) {
        dataStore.edit { preferences ->
            preferences[AUTO_DELETE_DAYS_KEY] = days
        }
    }

    suspend fun setFirstLaunchCompleted() {
        dataStore.edit { preferences ->
            preferences[FIRST_LAUNCH_KEY] = false
        }
    }

    suspend fun setOnboardingCompleted() {
        dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED_KEY] = true
        }
    }

    suspend fun updateLastAdShown(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[LAST_AD_SHOWN_KEY] = timestamp
        }
    }

    suspend fun setAdFreeUntil(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[AD_FREE_UNTIL_KEY] = timestamp
        }
    }

    // Helper flows for specific settings
    val isFirstLaunch: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[FIRST_LAUNCH_KEY] ?: true
    }

    val isOnboardingCompleted: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[ONBOARDING_COMPLETED_KEY] ?: false
    }

    val isPremium: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[IS_PREMIUM_KEY] ?: false
    }

    val currentTheme: Flow<AppTheme> = dataStore.data.map { preferences ->
        AppTheme.values().find {
            it.name == preferences[THEME_KEY]
        } ?: AppTheme.SYSTEM
    }

    val currentLanguage: Flow<AppLanguage> = dataStore.data.map { preferences ->
        AppLanguage.values().find {
            it.code == preferences[LANGUAGE_KEY]
        } ?: AppLanguage.ENGLISH
    }

    suspend fun clearAllSettings() {
        dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}