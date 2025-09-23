package com.sdk.soundwavestudio.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButtonDefaults.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sdk.soundwavestudio.data.preferences.SettingsDataStore
import com.sdk.soundwavestudio.domain.model.*
import com.sdk.soundwavestudio.domain.repository.SoundWaveRepository
import com.sdk.soundwavestudio.ui.theme.Orange40
import com.sdk.soundwavestudio.utils.formatFileSize
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

data class SettingsUiState(
    val isLoading: Boolean = false,
    val appVersion: String = "1.0.0",
    val totalRecordings: Int = 0,
    val totalStorageUsed: Long = 0L,
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val repository: SoundWaveRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    // Settings
    val settings: StateFlow<UserSettings> = settingsDataStore.userSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserSettings()
        )

    init {
        loadStorageInfo()
        loadAppVersion()
    }

    private fun loadStorageInfo() {
        viewModelScope.launch {
            try {
                repository.getAllRecordings().collect { recordings ->
                    val totalSize = recordings.sumOf { it.fileSize }
                    _uiState.value = _uiState.value.copy(
                        totalRecordings = recordings.size,
                        totalStorageUsed = totalSize
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to load storage info: ${e.message}"
                )
            }
        }
    }

    private fun loadAppVersion() {
        // In a real app, you'd get this from BuildConfig or PackageManager
        _uiState.value = _uiState.value.copy(appVersion = "1.0.0")
    }

    // Language Settings
    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            try {
                settingsDataStore.updateLanguage(language)
                _uiState.value = _uiState.value.copy(
                    successMessage = "Language updated to ${language.displayName}"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to update language: ${e.message}"
                )
            }
        }
    }

    // Theme Settings
    fun updateTheme(theme: AppTheme) {
        viewModelScope.launch {
            try {
                settingsDataStore.updateTheme(theme)
                _uiState.value = _uiState.value.copy(
                    successMessage = "Theme updated to ${theme.displayName}"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to update theme: ${e.message}"
                )
            }
        }
    }

    // Audio Settings
    fun updateAudioQuality(quality: AudioQuality) {
        viewModelScope.launch {
            try {
                settingsDataStore.updateAudioQuality(quality)
                _uiState.value = _uiState.value.copy(
                    successMessage = "Audio quality updated to ${quality.displayName}"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to update audio quality: ${e.message}"
                )
            }
        }
    }

    fun updateDefaultVolume(volume: Float) {
        viewModelScope.launch {
            try {
                settingsDataStore.updateDefaultVolume(volume)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to update volume: ${e.message}"
                )
            }
        }
    }

    fun updateAutoDeleteDays(days: Int) {
        viewModelScope.launch {
            try {
                settingsDataStore.updateAutoDeleteDays(days)
                val message = if (days > 0) {
                    "Auto-delete set to $days days"
                } else {
                    "Auto-delete disabled"
                }
                _uiState.value = _uiState.value.copy(successMessage = message)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to update auto-delete: ${e.message}"
                )
            }
        }
    }

    // General Settings
    fun updateHapticFeedback(enabled: Boolean) {
        viewModelScope.launch {
            try {
                settingsDataStore.updateHapticFeedback(enabled)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to update haptic feedback: ${e.message}"
                )
            }
        }
    }

    fun updateAnalytics(enabled: Boolean) {
        viewModelScope.launch {
            try {
                settingsDataStore.updateAnalytics(enabled)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to update analytics: ${e.message}"
                )
            }
        }
    }

    // Premium
    fun purchasePremium() {
        viewModelScope.launch {
            try {
                // TODO: Implement actual premium purchase logic
                // This would integrate with Google Play Billing
                settingsDataStore.updatePremiumStatus(true)
                _uiState.value = _uiState.value.copy(
                    successMessage = "Welcome to Premium! 🎉"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to process purchase: ${e.message}"
                )
            }
        }
    }

    // Storage Management
    fun cleanupOldRecordings() {
        viewModelScope.launch {
            try {
                val currentSettings = settings.value
                if (currentSettings.autoDeleteAfterDays > 0) {
                    val cutoffTime = System.currentTimeMillis() -
                            (currentSettings.autoDeleteAfterDays * 24 * 60 * 60 * 1000L)

                    val deletedCount = repository.deleteOldRecordings(cutoffTime)
                    _uiState.value = _uiState.value.copy(
                        successMessage = "Deleted $deletedCount old recordings"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        successMessage = "Auto-delete is disabled. Enable it in settings to clean up old recordings."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to cleanup recordings: ${e.message}"
                )
            }
        }
    }

    // External Actions
    fun rateApp(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("market://details?id=${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback to browser
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Unable to open Play Store"
                )
            }
        }
    }

    fun shareApp(context: Context) {
        try {
            val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT,
                    "Check out SoundWave Studio - the best voice effects app! " +
                            "https://play.google.com/store/apps/details?id=${context.packageName}")
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share SoundWave Studio"))
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                error = "Unable to share app"
            )
        }
    }

    fun openPrivacyPolicy(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://your-privacy-policy-url.com")
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                error = "Unable to open privacy policy"
            )
        }
    }

    fun contactUs(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:support@soundwavestudio.com")
                putExtra(Intent.EXTRA_SUBJECT, "SoundWave Studio Feedback")
                putExtra(Intent.EXTRA_TEXT, "App Version: ${_uiState.value.appVersion}\n\n")
            }
            context.startActivity(Intent.createChooser(intent, "Contact Us"))
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                error = "Unable to open email client"
            )
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun clearSuccessMessage() {
        _uiState.value = _uiState.value.copy(successMessage = null)
    }
}

// Selection Dialog Composables
@Composable
fun LanguageSelectionDialog(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Language") },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                AppLanguage.entries.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = language == currentLanguage,
                                onClick = { onLanguageSelected(language) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = language == currentLanguage,
                            onClick = null // Handled by selectable modifier
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = language.displayName,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
fun ThemeSelectionDialog(
    currentTheme: AppTheme,
    onThemeSelected: (AppTheme) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Theme") },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                AppTheme.values().forEach { theme ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = theme == currentTheme,
                                onClick = { onThemeSelected(theme) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = theme == currentTheme,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = theme.displayName,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
fun AudioQualitySelectionDialog(
    currentQuality: AudioQuality,
    onQualitySelected: (AudioQuality) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Audio Quality") },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                AudioQuality.values().forEach { quality ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = quality == currentQuality,
                                onClick = { onQualitySelected(quality) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = quality == currentQuality,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = quality.displayName,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "${quality.sampleRate / 1000}kHz, ${quality.bitRate / 1000}kbps",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
fun AutoDeleteSelectionDialog(
    currentDays: Int,
    onDaysSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        0 to "Never",
        7 to "7 days",
        30 to "30 days",
        60 to "60 days",
        90 to "90 days"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Auto-delete recordings") },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                options.forEach { (days, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = days == currentDays,
                                onClick = { onDaysSelected(days) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = days == currentDays,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
fun PremiumUpgradeDialog(
    onUpgrade: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Orange40
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Upgrade to Premium")
            }
        },
        text = {
            Column {
                Text(
                    text = "Unlock all premium features:",
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                PremiumFeature("✓ Remove all advertisements")
                PremiumFeature("✓ Unlimited voice effects")
                PremiumFeature("✓ High quality audio recording")
                PremiumFeature("✓ Cloud backup & sync")
                PremiumFeature("✓ Advanced audio editing tools")
                PremiumFeature("✓ Priority customer support")

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "One-time purchase: $2.99",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(onClick = onUpgrade) {
                Text("Upgrade Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Maybe Later")
            }
        }
    )
}

@Composable
private fun PremiumFeature(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(vertical = 2.dp)
    )
}