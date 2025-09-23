package com.sdk.soundwavestudio.ui.screens.library


import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.sdk.soundwavestudio.R
import com.sdk.soundwavestudio.domain.model.AudioCategory
import com.sdk.soundwavestudio.domain.model.AudioRecording
import com.sdk.soundwavestudio.ui.components.*
import com.sdk.soundwavestudio.ui.theme.*
import com.sdk.soundwavestudio.utils.formatDate
import com.sdk.soundwavestudio.utils.formatDuration
import com.sdk.soundwavestudio.utils.formatFileSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    navController: NavController,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val recordings by viewModel.recordings.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val selectedRecordings by viewModel.selectedRecordings.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Bar with Search
        LibraryTopBar(
            searchQuery = searchQuery,
            onSearchQueryChange = { viewModel.updateSearchQuery(it) },
            onSortClick = { showSortDialog = true },
            isSelectionMode = isSelectionMode,
            selectedCount = selectedRecordings.size,
            onClearSelection = { viewModel.clearSelection() },
            onDeleteSelected = { showDeleteDialog = true },
            onSelectAll = { viewModel.selectAllRecordings() }
        )

        // Category Filter
        if (categories.isNotEmpty()) {
            CategoryFilterRow(
                categories = categories,
                selectedCategory = selectedCategory,
                onCategorySelected = { viewModel.selectCategory(it) }
            )
        }

        // Recordings List
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.isLoading -> {
                    LoadingAnimation(
                        modifier = Modifier.align(Alignment.Center),
                        text = "Loading recordings..."
                    )
                }
                recordings.isEmpty() && searchQuery.isBlank() -> {
                    EmptyStateMessage(
                        icon = Icons.Default.MusicNote,
                        title = stringResource(R.string.library_empty),
                        subtitle = stringResource(R.string.library_empty_subtitle),
                        actionText = "Start Recording",
                        onActionClick = { navController.navigate("record") },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                recordings.isEmpty() && searchQuery.isNotBlank() -> {
                    EmptyStateMessage(
                        icon = Icons.Default.SearchOff,
                        title = "No results found",
                        subtitle = "Try adjusting your search terms",
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    RecordingsList(
                        recordings = recordings,
                        isSelectionMode = isSelectionMode,
                        selectedRecordings = selectedRecordings,
                        currentlyPlaying = uiState.currentlyPlayingId,
                        onRecordingClick = { recording ->
                            if (isSelectionMode) {
                                viewModel.toggleRecordingSelection(recording.id)
                            } else {
                                viewModel.playRecording(recording)
                            }
                        },
                        onRecordingLongClick = { recording ->
                            viewModel.toggleSelectionMode(recording.id)
                        },
                        onFavoriteClick = { recording ->
                            viewModel.toggleFavorite(recording.id, !recording.isFavorite)
                        },
                        onShareClick = { recording ->
                            viewModel.shareRecording(recording)
                        },
                        onDeleteClick = { recording ->
                            viewModel.deleteRecording(recording)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    // Delete Confirmation Dialog
    if (showDeleteDialog) {
        DeleteConfirmationDialog(
            recordingsCount = selectedRecordings.size,
            onConfirm = {
                viewModel.deleteSelectedRecordings()
                showDeleteDialog = false
            },
            onDismiss = {
                showDeleteDialog = false
            }
        )
    }

    // Sort Options Dialog
    if (showSortDialog) {
        SortOptionsDialog(
            currentSortOption = sortOption,
            onSortOptionSelected = { option ->
                viewModel.updateSortOption(option)
                showSortDialog = false
            },
            onDismiss = {
                showSortDialog = false
            }
        )
    }

    // Error handling
    uiState.error?.let { error ->
        LaunchedEffect(error) {
            // Show error snackbar
            kotlinx.coroutines.delay(3000)
            viewModel.clearError()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryTopBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSortClick: () -> Unit,
    isSelectionMode: Boolean,
    selectedCount: Int,
    onClearSelection: () -> Unit,
    onDeleteSelected: () -> Unit,
    onSelectAll: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        if (isSelectionMode) {
            // Selection mode header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClearSelection) {
                        Icon(Icons.Default.Close, contentDescription = "Clear selection")
                    }
                    Text(
                        text = "$selectedCount selected",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row {
                    TextButton(onClick = onSelectAll) {
                        Text("Select All")
                    }

                    IconButton(onClick = onDeleteSelected) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete selected",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        } else {
            // Normal mode header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.library_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                IconButton(onClick = onSortClick) {
                    Icon(Icons.Default.Sort, contentDescription = "Sort")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.library_search)) },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

@Composable
private fun CategoryFilterRow(
    categories: List<AudioCategory>,
    selectedCategory: AudioCategory?,
    onCategorySelected: (AudioCategory?) -> Unit
) {
    LazyRow(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                onClick = { onCategorySelected(null) },
                label = { Text("All") },
                selected = selectedCategory == null
            )
        }

        items(categories) { category ->
            FilterChip(
                onClick = { onCategorySelected(category) },
                label = { Text(category.displayName) },
                selected = selectedCategory == category
            )
        }
    }
}

@Composable
private fun RecordingsList(
    recordings: List<AudioRecording>,
    isSelectionMode: Boolean,
    selectedRecordings: Set<Long>,
    currentlyPlaying: Long?,
    onRecordingClick: (AudioRecording) -> Unit,
    onRecordingLongClick: (AudioRecording) -> Unit,
    onFavoriteClick: (AudioRecording) -> Unit,
    onShareClick: (AudioRecording) -> Unit,
    onDeleteClick: (AudioRecording) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(recordings, key = { it.id }) { recording ->
            RecordingItem(
                recording = recording,
                isSelected = recording.id in selectedRecordings,
                isSelectionMode = isSelectionMode,
                isPlaying = currentlyPlaying == recording.id,
                onClick = { onRecordingClick(recording) },
                onLongClick = { onRecordingLongClick(recording) },
                onFavoriteClick = { onFavoriteClick(recording) },
                onShareClick = { onShareClick(recording) },
                onDeleteClick = { onDeleteClick(recording) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecordingItem(
    recording: AudioRecording,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isSelected -> MaterialTheme.colorScheme.primaryContainer
                isPlaying -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isPlaying) 8.dp else 2.dp
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Selection checkbox or play indicator
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() }
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaying) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (isPlaying) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isPlaying) {
                        PulseAnimation()
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Recording info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = recording.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (recording.isFavorite) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Red40,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(recording.duration),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = formatFileSize(recording.fileSize),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = formatDate(recording.dateCreated),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Actions menu
            if (!isSelectionMode) {
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options")
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (recording.isFavorite) "Remove from favorites" else "Add to favorites") },
                            onClick = {
                                onFavoriteClick()
                                showMenu = false
                            },
                            leadingIcon = {
                                Icon(
                                    if (recording.isFavorite) Icons.Default.FavoriteBorder else Icons.Default.Favorite,
                                    contentDescription = null
                                )
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Share") },
                            onClick = {
                                onShareClick()
                                showMenu = false
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Share, contentDescription = null)
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = {
                                onDeleteClick()
                                showMenu = false
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            colors = MenuDefaults.itemColors(
                                textColor = MaterialTheme.colorScheme.error
                            )
                        )
                    }
                }
            }
        }
    }
}