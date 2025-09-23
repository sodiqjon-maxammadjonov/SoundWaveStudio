package com.sdk.soundwavestudio.ui.screens.library

import android.content.Context
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sdk.soundwavestudio.domain.model.AudioCategory
import com.sdk.soundwavestudio.domain.model.AudioRecording
import com.sdk.soundwavestudio.domain.repository.SoundWaveRepository
import com.sdk.soundwavestudio.utils.audio.AudioPlayer
import com.sdk.soundwavestudio.utils.shareAudioFile
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class LibraryUiState(
    val isLoading: Boolean = false,
    val currentlyPlayingId: Long? = null,
    val error: String? = null,
    val successMessage: String? = null
)

enum class SortOption(val displayName: String) {
    DATE_NEWEST("Newest First"),
    DATE_OLDEST("Oldest First"),
    NAME_A_Z("Name A-Z"),
    NAME_Z_A("Name Z-A"),
    DURATION_SHORTEST("Shortest First"),
    DURATION_LONGEST("Longest First"),
    SIZE_SMALLEST("Smallest First"),
    SIZE_LARGEST("Largest First")
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: SoundWaveRepository,
    private val audioPlayer: AudioPlayer,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<AudioCategory?>(null)
    val selectedCategory: StateFlow<AudioCategory?> = _selectedCategory.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.DATE_NEWEST)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    private val _selectedRecordings = MutableStateFlow<Set<Long>>(emptySet())
    val selectedRecordings: StateFlow<Set<Long>> = _selectedRecordings.asStateFlow()

    // Available categories
    val categories: StateFlow<List<AudioCategory>> = repository.getAllRecordings()
        .map { recordings ->
            recordings.map { it.category }.distinct()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Filtered and sorted recordings
    val recordings: StateFlow<List<AudioRecording>> = combine(
        repository.getAllRecordings(),
        searchQuery,
        selectedCategory,
        sortOption
    ) { allRecordings, query, category, sort ->
        allRecordings
            .filter { recording ->
                // Filter by search query
                val matchesQuery = if (query.isBlank()) {
                    true
                } else {
                    recording.fileName.contains(query, ignoreCase = true)
                }

                // Filter by category
                val matchesCategory = category == null || recording.category == category

                matchesQuery && matchesCategory
            }
            .sortedWith(getSortComparator(sort))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        observePlaybackState()
        loadRecordings()
    }

    private fun observePlaybackState() {
        viewModelScope.launch {
            audioPlayer.playbackState.collect { playbackState ->
                _uiState.value = _uiState.value.copy(
                    currentlyPlayingId = if (playbackState.isPlaying) {
                        _uiState.value.currentlyPlayingId
                    } else {
                        null
                    }
                )
            }
        }
    }

    private fun loadRecordings() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)
                // Recordings are loaded automatically via Flow
                _uiState.value = _uiState.value.copy(isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Failed to load recordings: ${e.message}"
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: AudioCategory?) {
        _selectedCategory.value = category
    }

    fun updateSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun playRecording(recording: AudioRecording) {
        viewModelScope.launch {
            try {
                val currentPlayingId = _uiState.value.currentlyPlayingId

                if (currentPlayingId == recording.id) {
                    // If same recording is playing, pause it
                    audioPlayer.pause()
                    _uiState.value = _uiState.value.copy(currentlyPlayingId = null)
                } else {
                    // Play new recording
                    audioPlayer.stop() // Stop any current playback
                    audioPlayer.play(recording.filePath)
                    _uiState.value = _uiState.value.copy(currentlyPlayingId = recording.id)
                }

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to play recording: ${e.message}"
                )
            }
        }
    }

    fun toggleFavorite(recordingId: Long, isFavorite: Boolean) {
        viewModelScope.launch {
            try {
                repository.updateFavoriteStatus(recordingId, isFavorite)

                _uiState.value = _uiState.value.copy(
                    successMessage = if (isFavorite) {
                        "Added to favorites"
                    } else {
                        "Removed from favorites"
                    }
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to update favorite: ${e.message}"
                )
            }
        }
    }

    fun shareRecording(recording: AudioRecording) {
        viewModelScope.launch {
            try {
                val file = File(recording.filePath)
                if (file.exists()) {
                    context.shareAudioFile(file, "Share Recording")
                } else {
                    _uiState.value = _uiState.value.copy(
                        error = "File not found: ${recording.fileName}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to share recording: ${e.message}"
                )
            }
        }
    }

    fun deleteRecording(recording: AudioRecording) {
        viewModelScope.launch {
            try {
                // Stop playback if this recording is playing
                if (_uiState.value.currentlyPlayingId == recording.id) {
                    audioPlayer.stop()
                    _uiState.value = _uiState.value.copy(currentlyPlayingId = null)
                }

                // Delete from database
                repository.deleteRecording(recording)

                // Delete file
                val file = File(recording.filePath)
                if (file.exists()) {
                    file.delete()
                }

                _uiState.value = _uiState.value.copy(
                    successMessage = "Recording deleted"
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to delete recording: ${e.message}"
                )
            }
        }
    }

    fun toggleSelectionMode(recordingId: Long? = null) {
        if (_isSelectionMode.value) {
            // Exit selection mode
            _isSelectionMode.value = false
            _selectedRecordings.value = emptySet()
        } else {
            // Enter selection mode
            _isSelectionMode.value = true
            if (recordingId != null) {
                _selectedRecordings.value = setOf(recordingId)
            }
        }
    }

    fun toggleRecordingSelection(recordingId: Long) {
        val currentSelection = _selectedRecordings.value
        _selectedRecordings.value = if (recordingId in currentSelection) {
            currentSelection - recordingId
        } else {
            currentSelection + recordingId
        }

        // Exit selection mode if no recordings selected
        if (_selectedRecordings.value.isEmpty()) {
            _isSelectionMode.value = false
        }
    }

    fun selectAllRecordings() {
        val allRecordingIds = recordings.value.map { it.id }.toSet()
        _selectedRecordings.value = allRecordingIds
    }

    fun clearSelection() {
        _isSelectionMode.value = false
        _selectedRecordings.value = emptySet()
    }

    fun deleteSelectedRecordings() {
        viewModelScope.launch {
            try {
                val recordingsToDelete = recordings.value.filter {
                    it.id in _selectedRecordings.value
                }

                val count = recordingsToDelete.size

                recordingsToDelete.forEach { recording ->
                    // Stop playback if any selected recording is playing
                    if (_uiState.value.currentlyPlayingId == recording.id) {
                        audioPlayer.stop()
                        _uiState.value = _uiState.value.copy(currentlyPlayingId = null)
                    }

                    // Delete from database
                    repository.deleteRecording(recording)

                    // Delete file
                    val file = File(recording.filePath)
                    if (file.exists()) {
                        file.delete()
                    }
                }

                // Clear selection and exit selection mode
                clearSelection()

                _uiState.value = _uiState.value.copy(
                    successMessage = "$count recording${if (count > 1) "s" else ""} deleted"
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to delete recordings: ${e.message}"
                )
            }
        }
    }

    private fun getSortComparator(sortOption: SortOption): Comparator<AudioRecording> {
        return when (sortOption) {
            SortOption.DATE_NEWEST -> compareByDescending { it.dateCreated }
            SortOption.DATE_OLDEST -> compareBy { it.dateCreated }
            SortOption.NAME_A_Z -> compareBy { it.fileName.lowercase() }
            SortOption.NAME_Z_A -> compareByDescending { it.fileName.lowercase() }
            SortOption.DURATION_SHORTEST -> compareBy { it.duration }
            SortOption.DURATION_LONGEST -> compareByDescending { it.duration }
            SortOption.SIZE_SMALLEST -> compareBy { it.fileSize }
            SortOption.SIZE_LARGEST -> compareByDescending { it.fileSize }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun clearSuccessMessage() {
        _uiState.value = _uiState.value.copy(successMessage = null)
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.stop()
    }
}

// Dialog Composables
@Composable
fun DeleteConfirmationDialog(
    recordingsCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (recordingsCount == 1) "Delete Recording" else "Delete Recordings"
            )
        },
        text = {
            Text(
                if (recordingsCount == 1) {
                    "Are you sure you want to delete this recording? This action cannot be undone."
                } else {
                    "Are you sure you want to delete $recordingsCount recordings? This action cannot be undone."
                }
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SortOptionsDialog(
    currentSortOption: SortOption,
    onSortOptionSelected: (SortOption) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sort by") },
        text = {
            Column {
                SortOption.values().forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSortOptionSelected(option) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option == currentSortOption,
                            onClick = { onSortOptionSelected(option) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = option.displayName,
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
fun PulseAnimation() {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")

    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .scale(scale)
            .background(
                color = MaterialTheme.colorScheme.primary.copy(alpha = alpha),
                shape = CircleShape
            )
    )
}