package com.sdk.soundwavestudio.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.sdk.soundwavestudio.R
import com.sdk.soundwavestudio.domain.model.*
import com.sdk.soundwavestudio.ui.components.ConfirmationDialog
import com.sdk.soundwavestudio.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current

    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAudioQualityDialog by remember { mutableStateOf(false) }
    var showAutoDeleteDialog by remember { mutableStateOf(false) }
    var showPremiumDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        // General Settings Section
        item {
            SettingsSection(
                title = stringResource(R.string.settings_general)
            )
        }

        item {
            SettingsItem(
                icon = Icons.Default.Language,
                title = stringResource(R.string.settings_language),
                subtitle = settings.language.displayName,
                onClick = { showLanguageDialog = true }
            )
        }

        item {
            SettingsItem(
                icon = Icons.Default.Palette,
                title = stringResource(R.string.settings_theme),
                subtitle = settings.theme.displayName,
                onClick = { showThemeDialog = true }
            )
        }

        item {
            SettingsItemWithSwitch(
                icon = Icons.Default.Vibration,
                title = stringResource(R.string.settings_haptic),
                subtitle = "Feel vibration feedback on interactions",
                isChecked = settings.isHapticFeedbackEnabled,
                onToggle = { viewModel.updateHapticFeedback(it) }
            )
        }

        item {
            SettingsItemWithSwitch(
                icon = Icons.Default.Analytics,
                title = stringResource(R.string.settings_analytics),
                subtitle = "Help improve the app with usage data",
                isChecked = settings.isAnalyticsEnabled,
                onToggle = { viewModel.updateAnalytics(it) }
            )
        }

        // Audio Settings Section
        item {
            SettingsSection(
                title = stringResource(R.string.settings_audio),
                modifier = Modifier.padding(top = 24.dp)
            )
        }

        item {
            SettingsItem(
                icon = Icons.Default.HighQuality,
                title = stringResource(R.string.settings_audio_quality),
                subtitle = "${settings.audioQuality.displayName}",
                onClick = { showAudioQualityDialog = true }
            )
        }

        item {
            SettingsItemWithSlider(
                icon = Icons.Default.VolumeUp,
                title = stringResource(R.string.settings_default_volume),
                value = settings.defaultVolume,
                onValueChange = { viewModel.updateDefaultVolume(it) },
                valueRange = 0f..1f,
                valueLabel = "${(settings.defaultVolume * 100).toInt()}%"
            )
        }

        item {
            SettingsItem(
                icon = Icons.Default.DeleteSweep,
                title = stringResource(R.string.settings_auto_delete),
                subtitle = if (settings.autoDeleteAfterDays > 0)
                    "Delete recordings after ${settings.autoDeleteAfterDays} days"
                else "Never delete automatically",
                onClick = { showAutoDeleteDialog = true }
            )
        }

        // Premium Section
        if (!settings.isPremium) {
            item {
                PremiumSection(
                    onUpgradeClick = { showPremiumDialog = true }
                )
            }
        }

        // Storage Info
        item {
            StorageInfoSection(
                totalRecordings = uiState.totalRecordings,
                totalSize = uiState.totalStorageUsed,
                onCleanupClick = { viewModel.cleanupOldRecordings() }
            )
        }

        // About Section
        item {
            SettingsSection(
                title = stringResource(R.string.settings_about),
                modifier = Modifier.padding(top = 24.dp)
            )
        }

        item {
            SettingsItem(
                icon = Icons.Default.Info,
                title = stringResource(R.string.settings_version),
                subtitle = uiState.appVersion,
                onClick = { /* Show version info */ }
            )
        }

        item {
            SettingsItem(
                icon = Icons.Default.Star,
                title = stringResource(R.string.settings_rate_app),
                subtitle = "Rate us on Google Play",
                onClick = { viewModel.rateApp(context) }
            )
        }

        item {
            SettingsItem(
                icon = Icons.Default.Share,
                title = stringResource(R.string.settings_share_app),
                subtitle = "Share with friends",
                onClick = { viewModel.shareApp(context) }
            )
        }

        item {
            SettingsItem(
                icon = Icons.Default.PrivacyTip,
                title = stringResource(R.string.settings_privacy_policy),
                subtitle = "Read our privacy policy",
                onClick = { viewModel.openPrivacyPolicy(context) }
            )
        }

        item {
            SettingsItem(
                icon = Icons.Default.Email,
                title = stringResource(R.string.settings_contact),
                subtitle = "Get help or send feedback",
                onClick = { viewModel.contactUs(context) }
            )
        }

        // Bottom spacing for navigation bar
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Language Selection Dialog
    if (showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = settings.language,
            onLanguageSelected = { language ->
                viewModel.updateLanguage(language)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    // Theme Selection Dialog
    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentTheme = settings.theme,
            onThemeSelected = { theme ->
                viewModel.updateTheme(theme)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    // Audio Quality Dialog
    if (showAudioQualityDialog) {
        AudioQualitySelectionDialog(
            currentQuality = settings.audioQuality,
            onQualitySelected = { quality ->
                viewModel.updateAudioQuality(quality)
                showAudioQualityDialog = false
            },
            onDismiss = { showAudioQualityDialog = false }
        )
    }

    // Auto Delete Dialog
    if (showAutoDeleteDialog) {
        AutoDeleteSelectionDialog(
            currentDays = settings.autoDeleteAfterDays,
            onDaysSelected = { days ->
                viewModel.updateAutoDeleteDays(days)
                showAutoDeleteDialog = false
            },
            onDismiss = { showAutoDeleteDialog = false }
        )
    }

    // Premium Dialog
    if (showPremiumDialog) {
        PremiumUpgradeDialog(
            onUpgrade = {
                viewModel.purchasePremium()
                showPremiumDialog = false
            },
            onDismiss = { showPremiumDialog = false }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(vertical = 8.dp)
    )
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsItemWithSwitch(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isChecked: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = isChecked,
                onCheckedChange = onToggle
            )
        }
    }
}

@Composable
private fun SettingsItemWithSlider(
    icon: ImageVector,
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PremiumSection(
    onUpgradeClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Upgrade to Premium",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            Text(
                text = "Unlock all features for the best experience",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Premium features list
            PremiumFeatureItem("Remove all ads")
            PremiumFeatureItem("Unlimited effects")
            PremiumFeatureItem("High quality audio")
            PremiumFeatureItem("Cloud backup")

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onUpgradeClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("Upgrade Now - $2.99")
            }
        }
    }
}

@Composable
private fun PremiumFeatureItem(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = Success,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun StorageInfoSection(
    totalRecordings: Int,
    totalSize: Long,
    onCleanupClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Storage Usage",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )

                TextButton(onClick = onCleanupClick) {
                    Text("Clean Up")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$totalRecordings recordings",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = com.sdk.soundwavestudio.utils.formatFileSize(totalSize),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}