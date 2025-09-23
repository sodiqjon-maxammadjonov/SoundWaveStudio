package com.sdk.soundwavestudio.ui.screens.record

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.sdk.soundwavestudio.R
import com.sdk.soundwavestudio.domain.model.AudioEffect
import com.sdk.soundwavestudio.domain.model.EffectType
import com.sdk.soundwavestudio.ui.components.*
import com.sdk.soundwavestudio.ui.theme.*
import com.sdk.soundwavestudio.utils.formatDuration
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordScreen(
    navController: NavController,
    viewModel: RecordViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val recordingState by viewModel.recordingState.collectAsState()
    val amplitudes by viewModel.amplitudes.collectAsState()
    val effects by viewModel.selectedEffects.collectAsState()
    val context = LocalContext.current

    // Permission check dialog
    var showPermissionDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Header
        item {
            RecordHeader(
                isRecording = recordingState.isRecording,
                isPaused = recordingState.isPaused
            )
        }

        // Recording Controls
        item {
            RecordingControls(
                recordingState = recordingState,
                onStartRecord = {
                    if (viewModel.checkAudioPermission(context)) {
                        viewModel.startRecording()
                    } else {
                        showPermissionDialog = true
                    }
                },
                onStopRecord = { viewModel.stopRecording() },
                onPauseRecord = { viewModel.pauseRecording() },
                onResumeRecord = { viewModel.resumeRecording() },
                onCancelRecord = { viewModel.cancelRecording() }
            )
        }

        // Waveform Visualization
        if (recordingState.isRecording || amplitudes.isNotEmpty()) {
            item {
                WaveformSection(
                    amplitudes = amplitudes,
                    isRecording = recordingState.isRecording,
                    duration = recordingState.duration
                )
            }
        }

        // Voice Effects Section
        if (!recordingState.isRecording || recordingState.outputFile != null) {
            item {
                VoiceEffectsSection(
                    selectedEffects = effects,
                    onEffectToggle = { effect, enabled ->
                        viewModel.toggleEffect(effect, enabled)
                    },
                    onEffectIntensityChange = { effect, intensity ->
                        viewModel.updateEffectIntensity(effect, intensity)
                    },
                    onPresetSelected = { preset ->
                        viewModel.applyEffectPreset(preset)
                    },
                    isEnabled = !recordingState.isRecording
                )
            }
        }

        // Recording Info
        if (recordingState.outputFile != null && !recordingState.isRecording) {
            item {
                RecordingInfoSection(
                    filePath = recordingState.outputFile!!,
                    duration = recordingState.duration,
                    onPlay = { viewModel.previewRecording() },
                    onSave = { fileName ->
                        viewModel.saveRecording(fileName)
                    },
                    onShare = { viewModel.shareRecording() },
                    onDiscard = { viewModel.discardRecording() },
                    isPlaying = uiState.isPreviewPlaying
                )
            }
        }

        // Quick Actions
        if (!recordingState.isRecording) {
            item {
                QuickActionsSection(
                    onOpenLibrary = {
                        navController.navigate("library")
                    },
                    onOpenSettings = {
                        navController.navigate("settings")
                    }
                )
            }
        }
    }

    // Error handling
    uiState.error?.let { error ->
        LaunchedEffect(error) {
            // Show error snackbar or dialog
            delay(3000)
            viewModel.clearError()
        }
    }

    // Permission dialog
    if (showPermissionDialog) {
        ConfirmationDialog(
            title = stringResource(R.string.dialog_permission_title),
            message = stringResource(R.string.dialog_permission_message),
            confirmText = stringResource(R.string.button_grant_permission),
            dismissText = stringResource(R.string.button_cancel),
            onConfirm = {
                showPermissionDialog = false
                viewModel.requestAudioPermission(context as androidx.activity.ComponentActivity)
            },
            onDismiss = {
                showPermissionDialog = false
            },
            isVisible = showPermissionDialog
        )
    }
}

@Composable
private fun RecordHeader(
    isRecording: Boolean,
    isPaused: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.record_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        AnimatedVisibility(
            visible = isRecording || isPaused,
            enter = slideInVertically() + fadeIn(),
            exit = slideOutVertically() + fadeOut()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (isRecording && !isPaused) Red40 else Orange40
                        )
                )

                Text(
                    text = if (isPaused) "Paused" else "Recording...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RecordingControls(
    recordingState: com.sdk.soundwavestudio.utils.audio.RecordingState,
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onPauseRecord: () -> Unit,
    onResumeRecord: () -> Unit,
    onCancelRecord: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Duration display
            Text(
                text = formatDuration(recordingState.duration),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Main record button
            QuickRecordButton(
                onClick = if (recordingState.isRecording) onStopRecord else onStartRecord,
                isRecording = recordingState.isRecording,
                modifier = Modifier.size(100.dp)
            )

            // Secondary controls
            AnimatedVisibility(
                visible = recordingState.isRecording
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Pause/Resume button
                    IconButton(
                        onClick = if (recordingState.isPaused) onResumeRecord else onPauseRecord,
                        modifier = Modifier
                            .size(56.dp)
                            .background(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = if (recordingState.isPaused)
                                Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    // Cancel button
                    IconButton(
                        onClick = onCancelRecord,
                        modifier = Modifier
                            .size(56.dp)
                            .background(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WaveformSection(
    amplitudes: List<Int>,
    isRecording: Boolean,
    duration: Long
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Waveform",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            RecordingWaveform(
                amplitudes = amplitudes.takeLast(50), // Show last 50 samples
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                isRecording = isRecording
            )
        }
    }
}

@Composable
private fun VoiceEffectsSection(
    selectedEffects: List<AudioEffect>,
    onEffectToggle: (EffectType, Boolean) -> Unit,
    onEffectIntensityChange: (EffectType, Float) -> Unit,
    onPresetSelected: (String) -> Unit,
    isEnabled: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.effects_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Effect presets
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                items(getEffectPresets()) { preset ->
                    EffectPresetChip(
                        preset = preset,
                        isSelected = false, // TODO: Track selected preset
                        onClick = { onPresetSelected(preset) },
                        enabled = isEnabled
                    )
                }
            }

            // Individual effects
            EffectType.values().forEach { effectType ->
                val effect = selectedEffects.find { it.type == effectType }

                EffectControlItem(
                    effectType = effectType,
                    isEnabled = effect?.isEnabled ?: false,
                    intensity = effect?.intensity ?: 1.0f,
                    onToggle = { enabled ->
                        onEffectToggle(effectType, enabled)
                    },
                    onIntensityChange = { intensity ->
                        onEffectIntensityChange(effectType, intensity)
                    },
                    enabled = isEnabled
                )
            }
        }
    }
}