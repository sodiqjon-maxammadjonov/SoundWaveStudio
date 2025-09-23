package com.sdk.soundwavestudio.utils.ads


import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdView
import com.sdk.soundwavestudio.utils.ads.AdMobManager

@Composable
fun BannerAdView(
    adManager: AdMobManager,
    isPremium: Boolean,
    modifier: Modifier = Modifier
) {
    if (isPremium) return // Don't show ads for premium users

    val adState by adManager.adState.collectAsState()

    if (adState.isBannerLoaded || true) { // Always try to show banner container
        Card(
            modifier = modifier
                .fillMaxWidth()
                .height(60.dp), // Standard banner height + padding
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { context ->
                        adManager.createBannerAdView()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp) // AdMob banner height
                        .clip(RoundedCornerShape(8.dp))
                ) { adView ->
                    // AdView will handle its own loading
                }
            }
        }
    }
}

@Composable
fun SmartBannerAdView(
    adManager: AdMobManager,
    isPremium: Boolean,
    showOnScreen: String, // Track which screen is showing the ad
    modifier: Modifier = Modifier
) {
    if (isPremium) return

    LaunchedEffect(showOnScreen) {
        // Track banner ad impressions for analytics
        adManager.trackAdEvent("banner_impression", showOnScreen)
    }

    BannerAdView(
        adManager = adManager,
        isPremium = isPremium,
        modifier = modifier
    )
}

@Composable
fun AdaptiveBannerAdView(
    adManager: AdMobManager,
    isPremium: Boolean,
    modifier: Modifier = Modifier
) {
    if (isPremium) return

    val context = LocalContext.current
    val adState by adManager.adState.collectAsState()

    AnimatedVisibility(
        visible = !isPremium,
        enter = slideInVertically() + fadeIn(),
        exit = slideOutVertically() + fadeOut()
    ) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            tonalElevation = 2.dp
        ) {
            Column {
                // Small separator line
                Divider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                )

                // Banner ad container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (adState.isBannerLoaded) {
                        AndroidView(
                            factory = { adManager.createBannerAdView() },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        // Placeholder while ad loads
                        Text(
                            text = "Advertisement",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}

// For use in specific screens
@Composable
fun HomeScreenBannerAd(
    adManager: AdMobManager,
    isPremium: Boolean
) {
    SmartBannerAdView(
        adManager = adManager,
        isPremium = isPremium,
        showOnScreen = "home",
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
fun LibraryScreenBannerAd(
    adManager: AdMobManager,
    isPremium: Boolean
) {
    AdaptiveBannerAdView(
        adManager = adManager,
        isPremium = isPremium,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
fun RecordScreenBannerAd(
    adManager: AdMobManager,
    isPremium: Boolean
) {
    // Only show banner when not recording
    SmartBannerAdView(
        adManager = adManager,
        isPremium = isPremium,
        showOnScreen = "record",
        modifier = Modifier.padding(16.dp)
    )
}
