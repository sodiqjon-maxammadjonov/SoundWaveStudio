package com.sdk.soundwavestudio.ui.screens.home

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.sdk.soundwavestudio.R
import com.sdk.soundwavestudio.domain.model.AudioCategory
import com.sdk.soundwavestudio.ui.components.QuickRecordButton
import com.sdk.soundwavestudio.ui.components.SoundEffectCard
import com.sdk.soundwavestudio.ui.components.WaveAnimation
import com.sdk.soundwavestudio.ui.theme.*
import com.sdk.soundwavestudio.utils.ads.AdaptiveBannerAdView
import com.sdk.soundwavestudio.utils.ads.HomeScreenBannerAd

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val recentRecordings by viewModel.recentRecordings.collectAsState()
    val popularEffects by viewModel.popularEffects.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val adManager = hiltViewModel<com.sdk.soundwavestudio.ui.viewmodel.MainViewModel>().adManager


    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(0.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with gradient
        item {
            HeaderSection(
                onQuickRecord = {
                    navController.navigate("record")
                }
            )
        }

        item {
            HomeScreenBannerAd(
                adManager = adManager,
                isPremium = settings.isPremium
            )
        }

        // Sound Categories Grid
        item {
            CategorySection(
                onCategoryClick = { category ->
                    // Navigate to category screen or filter
                    viewModel.onCategorySelected(category)
                }
            )
        }

        // Recent Recordings
        if (recentRecordings.isNotEmpty()) {
            item {
                RecentRecordingsSection(
                    recordings = recentRecordings,
                    onRecordingClick = { recording ->
                        viewModel.playRecording(recording)

                        // Show interstitial ad occasionally
//                        if (shouldShowInterstitialAd()) {
//                            showInterstitialAd(adManager, settings.isPremium)
//                        }
                    },
                    onSeeAll = {
                        navController.navigate("library")
                    }
                )
            }
        }

        // Popular Effects
        if (popularEffects.isNotEmpty()) {
            item {
                PopularEffectsSection(
                    effects = popularEffects,
                    onEffectClick = { effect ->
                        viewModel.playEffect(effect)
                    },
                    onSeeAll = {
                        // Navigate to effects library
                    }
                )
            }
        }

        // Bottom Banner Ad
        item {
            AdaptiveBannerAdView(
                adManager = adManager,
                isPremium = settings.isPremium
            )
        }

        // Bottom padding for navigation bar
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}


@Composable
private fun HeaderSection(
    onQuickRecord: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        GradientStart,
                        GradientEnd
                    )
                )
            )
            .padding(24.dp)
    ) {
        Column {
            // Welcome text
            Text(
                text = stringResource(R.string.home_welcome),
                style = MaterialTheme.typography.headlineLarge,
                color = White,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = stringResource(R.string.home_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = White.copy(alpha = 0.9f),
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Quick Record Button
            QuickRecordButton(
                onClick = onQuickRecord,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            // Wave animation
            WaveAnimation(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(top = 16.dp),
                isAnimating = true
            )
        }
    }
}

@Composable
private fun CategorySection(
    onCategoryClick: (AudioCategory) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.sound_categories),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.height(300.dp) // Fixed height for grid
        ) {
            items(getCategoryList()) { category ->
                CategoryCard(
                    category = category,
                    onClick = { onCategoryClick(category.first) }
                )
            }
        }
    }
}

@Composable
private fun CategoryCard(
    category: Pair<AudioCategory, CategoryInfo>,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.2f)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = category.second.icon,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = category.second.displayName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = "${category.second.count} sounds",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecentRecordingsSection(
    recordings: List<com.sdk.soundwavestudio.domain.model.AudioRecording>,
    onRecordingClick: (com.sdk.soundwavestudio.domain.model.AudioRecording) -> Unit,
    onSeeAll: () -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.recent_recordings),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )

            TextButton(onClick = onSeeAll) {
                Text("See All")
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(recordings.take(5)) { recording ->
                RecordingCard(
                    recording = recording,
                    onClick = { onRecordingClick(recording) }
                )
            }
        }
    }
}

@Composable
private fun RecordingCard(
    recording: com.sdk.soundwavestudio.domain.model.AudioRecording,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(160.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AudioFile,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = recording.fileName,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = formatDuration(recording.duration),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PopularEffectsSection(
    effects: List<com.sdk.soundwavestudio.domain.model.SoundEffect>,
    onEffectClick: (com.sdk.soundwavestudio.domain.model.SoundEffect) -> Unit,
    onSeeAll: () -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.popular_effects),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )

            TextButton(onClick = onSeeAll) {
                Text("See All")
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(effects.take(5)) { effect ->
                SoundEffectCard(
                    soundEffect = effect,
                    onClick = { onEffectClick(effect) },
                    modifier = Modifier.width(120.dp)
                )
            }
        }
    }
}

// Helper data class for categories
data class CategoryInfo(
    val displayName: String,
    val icon: ImageVector,
    val count: Int
)

private fun getCategoryList() = listOf(
    AudioCategory.FUNNY to CategoryInfo("Funny", Icons.Default.EmojiEmotions, 12),
    AudioCategory.ANIMALS to CategoryInfo("Animals", Icons.Default.Pets, 8),
    AudioCategory.NATURE to CategoryInfo("Nature", Icons.Default.Eco, 6),
    AudioCategory.NOTIFICATIONS to CategoryInfo("Notifications", Icons.Default.Notifications, 10),
    AudioCategory.MUSIC to CategoryInfo("Music", Icons.Default.MusicNote, 5),
    AudioCategory.FAVORITES to CategoryInfo("Favorites", Icons.Default.Favorite, 0)
)

private fun formatDuration(milliseconds: Long): String {
    val seconds = (milliseconds / 1000) % 60
    val minutes = (milliseconds / (1000 * 60)) % 60
    return String.format("%02d:%02d", minutes, seconds)
}