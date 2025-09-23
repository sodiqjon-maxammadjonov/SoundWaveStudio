package com.sdk.soundwavestudio.ui.screens.record

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.annotation.RequiresPermission
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.sdk.soundwavestudio.R
import com.sdk.soundwavestudio.data.preferences.SettingsDataStore
import com.sdk.soundwavestudio.domain.model.*
import com.sdk.soundwavestudio.domain.repository.SoundWaveRepository
import com.sdk.soundwavestudio.ui.components.VoiceEffectSlider
import com.sdk.soundwavestudio.utils.audio.AudioPlayer
import com.sdk.soundwavestudio.utils.audio.AudioRecorder
import com.sdk.soundwavestudio.utils.audio.VoiceEffectsProcessor
import com.sdk.soundwavestudio.utils.formatDuration
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.*
import javax.inject.Inject

data class RecordUiState(
    val isLoading: Boolean = false,
    val isPreviewPlaying: Boolean = false,
    val isSaving: Boolean = false,
    val isProcessingEffects: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null,
    val permissionGranted: Boolean = false
)

@HiltViewModel
class RecordViewModel @OptIn(UnstableApi::class)
@Inject constructor(
    private val audioRecorder: AudioRecorder,
    private val audioPlayer: AudioPlayer,
    private val voiceEffectsProcessor: VoiceEffectsProcessor,
    private val repository: SoundWaveRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecordUiState())
    val uiState: StateFlow<RecordUiState> = _uiState.asStateFlow()

    private val _selectedEffects = MutableStateFlow<List<AudioEffect>>(emptyList())
    val selectedEffects: StateFlow<List<AudioEffect>> = _selectedEffects.asStateFlow()

    private val _currentRecording = MutableStateFlow<AudioRecording?>(null)
    val currentRecording: StateFlow<AudioRecording?> = _currentRecording.asStateFlow()

    // Delegate to AudioRecorder
    val recordingState = audioRecorder.recordingState
    val amplitudes = audioRecorder.amplitudes

    // Settings
    private val settings = settingsDataStore.userSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserSettings()
        )

    init {
        observePlaybackState()
    }

    private fun observePlaybackState() {
        viewModelScope.launch {
            audioPlayer.playbackState.collect { playbackState ->
                _uiState.value = _uiState.value.copy(
                    isPreviewPlaying = playbackState.isPlaying
                )
            }
        }
    }

    /**
     * Check if audio recording permission is granted
     */
    fun checkAudioPermission(context: Context): Boolean {
        val permission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        )

        val isGranted = permission == PackageManager.PERMISSION_GRANTED
        _uiState.value = _uiState.value.copy(permissionGranted = isGranted)

        return isGranted
    }

    /**
     * Request audio permission
     */
    fun requestAudioPermission(activity: ComponentActivity) {
        val requestPermissionLauncher = activity.registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            _uiState.value = _uiState.value.copy(permissionGranted = isGranted)
            if (!isGranted) {
                _uiState.value = _uiState.value.copy(
                    error = "Audio recording permission is required to record audio"
                )
            }
        }

        requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    /**
     * Start audio recording
     */
    fun startRecording() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)

                val audioQuality = settings.value.audioQuality
                val filePath = audioRecorder.startRecording(audioQuality)

                if (filePath != null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = "Recording started"
                    )
                } else {
                    throw Exception("Failed to start recording")
                }

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to start recording"
                )
            }
        }
    }

    /**
     * Stop recording
     */
    fun stopRecording() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)

                val result = audioRecorder.stopRecording()

                if (result != null) {
                    // Create AudioRecording object
                    val recording = AudioRecording(
                        fileName = result.fileName,
                        filePath = result.filePath,
                        duration = result.duration,
                        fileSize = result.fileSize,
                        dateCreated = Date(),
                        dateModified = Date(),
                        category = AudioCategory.RECORDING
                    )

                    _currentRecording.value = recording

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = "Recording completed"
                    )
                } else {
                    throw Exception("Failed to stop recording")
                }

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to stop recording"
                )
            }
        }
    }

    /**
     * Pause recording
     */
    fun pauseRecording() {
        audioRecorder.pauseRecording()
    }

    /**
     * Resume recording
     */
    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun resumeRecording() {
        audioRecorder.resumeRecording()
    }

    /**
     * Cancel recording
     */
    fun cancelRecording() {
        audioRecorder.cancelRecording()
        _currentRecording.value = null
        _selectedEffects.value = emptyList()
    }

    /**
     * Preview recorded audio
     */
    fun previewRecording() {
        viewModelScope.launch {
            try {
                val recording = _currentRecording.value
                if (recording != null) {
                    if (_uiState.value.isPreviewPlaying) {
                        audioPlayer.pause()
                    } else {
                        audioPlayer.play(recording.filePath)
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to preview recording: ${e.message}"
                )
            }
        }
    }

    /**
     * Toggle voice effect
     */
    fun toggleEffect(effectType: EffectType, enabled: Boolean) {
        val currentEffects = _selectedEffects.value.toMutableList()
        val existingEffectIndex = currentEffects.indexOfFirst { it.type == effectType }

        if (existingEffectIndex >= 0) {
            if (enabled) {
                currentEffects[existingEffectIndex] = currentEffects[existingEffectIndex].copy(isEnabled = true)
            } else {
                currentEffects.removeAt(existingEffectIndex)
            }
        } else if (enabled) {
            currentEffects.add(AudioEffect(effectType, 1.0f, true))
        }

        _selectedEffects.value = currentEffects
    }

    /**
     * Update effect intensity
     */
    @OptIn(UnstableApi::class)
    fun updateEffectIntensity(effectType: EffectType, intensity: Float) {
        val currentEffects = _selectedEffects.value.toMutableList()
        val existingEffectIndex = currentEffects.indexOfFirst { it.type == effectType }

        if (existingEffectIndex >= 0) {
            val validatedEffect = voiceEffectsProcessor.validateEffect(
                currentEffects[existingEffectIndex].copy(intensity = intensity)
            )
            currentEffects[existingEffectIndex] = validatedEffect
            _selectedEffects.value = currentEffects
        }
    }

    /**
     * Apply effect preset
     */
    @OptIn(UnstableApi::class)
    fun applyEffectPreset(presetName: String) {
        val presets = voiceEffectsProcessor.getEffectPresets()
        val preset = presets.find { it.name == presetName }

        if (preset != null) {
            _selectedEffects.value = preset.effects
        }
    }

    /**
     * Save recording to database
     */
    fun saveRecording(customFileName: String? = null) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isSaving = true)

                val recording = _currentRecording.value
                if (recording == null) {
                    throw Exception("No recording to save")
                }

                // Process with effects if any are selected
                val finalRecording = if (_selectedEffects.value.isNotEmpty()) {
                    processRecordingWithEffects(recording)
                } else {
                    recording
                }

                // Update filename if provided
                val recordingToSave = if (customFileName != null) {
                    val newFile = File(finalRecording.filePath).let { originalFile ->
                        val parentDir = originalFile.parentFile
                        val extension = originalFile.extension
                        val newFileName = if (customFileName.endsWith(".$extension")) {
                            customFileName
                        } else {
                            "$customFileName.$extension"
                        }
                        File(parentDir, newFileName)
                    }

                    // Rename file if name is different
                    if (newFile.name != File(finalRecording.filePath).name) {
                        File(finalRecording.filePath).renameTo(newFile)
                    }

                    finalRecording.copy(
                        fileName = newFile.name,
                        filePath = newFile.absolutePath
                    )
                } else {
                    finalRecording
                }

                // Save to database
                val recordingId = repository.insertRecording(recordingToSave)

                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    successMessage = "Recording saved successfully"
                )

                // Clear current recording and effects
                _currentRecording.value = null
                _selectedEffects.value = emptyList()

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = "Failed to save recording: ${e.message}"
                )
            }
        }
    }

    /**
     * Process recording with selected effects
     */
    @OptIn(UnstableApi::class)
    private suspend fun processRecordingWithEffects(recording: AudioRecording): AudioRecording {
        return try {
            _uiState.value = _uiState.value.copy(isProcessingEffects = true)

            // Create output file for processed audio
            val inputFile = File(recording.filePath)
            val outputFile = File(
                inputFile.parentFile,
                "processed_${inputFile.nameWithoutExtension}.${inputFile.extension}"
            )

            // Apply effects
            val success = voiceEffectsProcessor.applyEffects(
                inputFilePath = recording.filePath,
                outputFilePath = outputFile.absolutePath,
                effects = _selectedEffects.value
            )

            if (success && outputFile.exists()) {
                // Update recording with processed file info
                recording.copy(
                    fileName = outputFile.name,
                    filePath = outputFile.absolutePath,
                    fileSize = outputFile.length(),
                    effects = _selectedEffects.value,
                    dateModified = Date()
                )
            } else {
                throw Exception("Effect processing failed")
            }

        } catch (e: Exception) {
            throw Exception("Failed to process effects: ${e.message}")
        } finally {
            _uiState.value = _uiState.value.copy(isProcessingEffects = false)
        }
    }

    /**
     * Share recording
     */
    fun shareRecording() {
        viewModelScope.launch {
            try {
                val recording = _currentRecording.value
                if (recording != null) {
                    // TODO: Implement sharing functionality
                    // This would typically use Android's share intent
                    _uiState.value = _uiState.value.copy(
                        successMessage = "Share functionality coming soon"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to share recording: ${e.message}"
                )
            }
        }
    }

    /**
     * Discard current recording
     */
    fun discardRecording() {
        val recording = _currentRecording.value
        if (recording != null) {
            // Delete file
            val file = File(recording.filePath)
            if (file.exists()) {
                file.delete()
            }

            _currentRecording.value = null
            _selectedEffects.value = emptyList()

            _uiState.value = _uiState.value.copy(
                successMessage = "Recording discarded"
            )
        }
    }

    /**
     * Clear error message
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    /**
     * Clear success message
     */
    fun clearSuccessMessage() {
        _uiState.value = _uiState.value.copy(successMessage = null)
    }

    /**
     * Get estimated processing time for current effects
     */
    @OptIn(UnstableApi::class)
    fun getEstimatedProcessingTime(): Long {
        val recording = _currentRecording.value
        return if (recording != null && _selectedEffects.value.isNotEmpty()) {
            voiceEffectsProcessor.estimateProcessingTime(
                recording.duration,
                _selectedEffects.value
            )
        } else {
            0L
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCleared() {
        super.onCleared()
        // Clean up resources
        audioRecorder.release()
        audioPlayer.release()
        voiceEffectsProcessor.release()
    }
}

// Helper functions and composables for RecordScreen

@Composable
fun EffectPresetChip(
    preset: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    FilterChip(
        onClick = onClick,
        label = { Text(preset) },
        selected = isSelected,
        enabled = enabled,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@Composable
fun EffectControlItem(
    effectType: EffectType,
    isEnabled: Boolean,
    intensity: Float,
    onToggle: (Boolean) -> Unit,
    onIntensityChange: (Float) -> Unit,
    enabled: Boolean = true
) {
    Column(
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = effectType.displayName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )

            Switch(
                checked = isEnabled,
                onCheckedChange = onToggle,
                enabled = enabled
            )
        }

        if (isEnabled) {
            VoiceEffectSlider(
                label = stringResource(R.string.effects_intensity),
                value = intensity,
                onValueChange = onIntensityChange,
                modifier = Modifier.padding(top = 8.dp),
                enabled = enabled,
                valueRange = getEffectRange(effectType)
            )
        }
    }
}

@Composable
fun RecordingInfoSection(
    filePath: String,
    duration: Long,
    onPlay: () -> Unit,
    onSave: (String?) -> Unit,
    onShare: () -> Unit,
    onDiscard: () -> Unit,
    isPlaying: Boolean
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var fileName by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Recording Ready",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.record_duration, formatDuration(duration)),
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = stringResource(
                        R.string.record_file_size,
                        formatFileSize(File(filePath).length())
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPlay,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isPlaying) "Pause" else "Play")
                }

                Button(
                    onClick = { showSaveDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share")
                }

                OutlinedButton(
                    onClick = onDiscard,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Discard")
                }
            }
        }
    }

    // Save dialog
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(stringResource(R.string.dialog_save_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.dialog_save_message))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = fileName,
                        onValueChange = { fileName = it },
                        label = { Text("File name (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSave(fileName.takeIf { it.isNotBlank() })
                        showSaveDialog = false
                    }
                ) {
                    Text(stringResource(R.string.button_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(stringResource(R.string.button_cancel))
                }
            }
        )
    }
}

@Composable
fun QuickActionsSection(
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onOpenLibrary,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.LibraryMusic,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("My Library")
        }

        OutlinedButton(
            onClick = onOpenSettings,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Settings")
        }
    }
}

// Helper functions
fun getEffectPresets(): List<String> {
    return listOf(
        "Robot Voice",
        "Chipmunk",
        "Deep Voice",
        "Echo Chamber",
        "Helium Balloon",
        "Slow Motion",
        "Fast Forward"
    )
}

private fun getEffectRange(effectType: EffectType): ClosedFloatingPointRange<Float> {
    return when (effectType) {
        EffectType.PITCH_HIGH, EffectType.PITCH_LOW -> 0.1f..3.0f
        EffectType.SPEED_FAST, EffectType.SPEED_SLOW -> 0.25f..4.0f
        EffectType.ECHO, EffectType.REVERB -> 0.0f..2.0f
        EffectType.ROBOT, EffectType.HELIUM -> 0.5f..2.0f
    }
}

private fun formatFileSize(sizeInBytes: Long): String {
    return when {
        sizeInBytes < 1024 -> "$sizeInBytes B"
        sizeInBytes < 1024 * 1024 -> "%.1f KB".format(sizeInBytes / 1024.0)
        sizeInBytes < 1024 * 1024 * 1024 -> "%.1f MB".format(sizeInBytes / (1024.0 * 1024.0))
        else -> "%.1f GB".format(sizeInBytes / (1024.0 * 1024.0 * 1024.0))
    }
}