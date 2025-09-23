package com.sdk.soundwavestudio.utils.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardItem
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdMobManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "AdMobManager"

        // Test Ad Unit IDs - Replace with real ones in production
        private const val BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
        private const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
        private const val REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

        // Minimum time between interstitial ads (5 minutes)
        private const val MIN_INTERSTITIAL_INTERVAL = 5 * 60 * 1000L
    }

    // Ad instances
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null

    // Ad state
    private val _adState = MutableStateFlow(AdState())
    val adState: StateFlow<AdState> = _adState.asStateFlow()

    // Last ad shown times
    private var lastInterstitialShown = 0L

    init {
        // Load initial ads
        loadInterstitialAd()
        loadRewardedAd()
    }

    /**
     * Create banner ad view
     */
    fun createBannerAdView(): AdView {
        return AdView(context).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = BANNER_AD_UNIT_ID

            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    super.onAdLoaded()
                    Log.d(TAG, "Banner ad loaded")
                    _adState.value = _adState.value.copy(isBannerLoaded = true)
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    super.onAdFailedToLoad(adError)
                    Log.e(TAG, "Banner ad failed to load: ${adError.message}")
                    _adState.value = _adState.value.copy(isBannerLoaded = false)
                }

                override fun onAdOpened() {
                    super.onAdOpened()
                    Log.d(TAG, "Banner ad opened")
                }

                override fun onAdClosed() {
                    super.onAdClosed()
                    Log.d(TAG, "Banner ad closed")
                }
            }

            // Load the banner ad
            loadAd(AdRequest.Builder().build())
        }
    }

    /**
     * Load interstitial ad
     */
    private fun loadInterstitialAd() {
        val adRequest = AdRequest.Builder().build()

        InterstitialAd.load(
            context,
            INTERSTITIAL_AD_UNIT_ID,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Log.e(TAG, "Interstitial ad failed to load: ${adError.message}")
                    interstitialAd = null
                    _adState.value = _adState.value.copy(isInterstitialLoaded = false)
                }

                override fun onAdLoaded(ad: InterstitialAd) {
                    Log.d(TAG, "Interstitial ad loaded")
                    interstitialAd = ad
                    _adState.value = _adState.value.copy(isInterstitialLoaded = true)

                    // Set ad callbacks
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            Log.d(TAG, "Interstitial ad dismissed")
                            interstitialAd = null
                            _adState.value = _adState.value.copy(isInterstitialLoaded = false)

                            // Load next interstitial ad
                            loadInterstitialAd()
                        }

                        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                            Log.e(TAG, "Interstitial ad failed to show: ${adError.message}")
                            interstitialAd = null
                            _adState.value = _adState.value.copy(isInterstitialLoaded = false)
                        }

                        override fun onAdShowedFullScreenContent() {
                            Log.d(TAG, "Interstitial ad showed")
                            lastInterstitialShown = System.currentTimeMillis()
                        }
                    }
                }
            }
        )
    }

    /**
     * Show interstitial ad if available and enough time has passed
     */
    fun showInterstitialAd(
        activity: Activity,
        onAdShown: (() -> Unit)? = null,
        onAdFailedToShow: (() -> Unit)? = null
    ) {
        val currentTime = System.currentTimeMillis()
        val timeSinceLastAd = currentTime - lastInterstitialShown

        if (timeSinceLastAd < MIN_INTERSTITIAL_INTERVAL) {
            Log.d(TAG, "Interstitial ad cooldown active")
            onAdFailedToShow?.invoke()
            return
        }

        val ad = interstitialAd
        if (ad != null) {
            ad.show(activity)
            onAdShown?.invoke()
        } else {
            Log.d(TAG, "Interstitial ad not ready")
            onAdFailedToShow?.invoke()
            // Try to load a new one
            loadInterstitialAd()
        }
    }

    /**
     * Check if interstitial ad can be shown
     */
    fun canShowInterstitialAd(): Boolean {
        val currentTime = System.currentTimeMillis()
        val timeSinceLastAd = currentTime - lastInterstitialShown

        return interstitialAd != null && timeSinceLastAd >= MIN_INTERSTITIAL_INTERVAL
    }

    /**
     * Load rewarded ad
     */
    private fun loadRewardedAd() {
        val adRequest = AdRequest.Builder().build()

        RewardedAd.load(
            context,
            REWARDED_AD_UNIT_ID,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Log.e(TAG, "Rewarded ad failed to load: ${adError.message}")
                    rewardedAd = null
                    _adState.value = _adState.value.copy(isRewardedLoaded = false)
                }

                override fun onAdLoaded(ad: RewardedAd) {
                    Log.d(TAG, "Rewarded ad loaded")
                    rewardedAd = ad
                    _adState.value = _adState.value.copy(isRewardedLoaded = true)

                    // Set ad callbacks
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            Log.d(TAG, "Rewarded ad dismissed")
                            rewardedAd = null
                            _adState.value = _adState.value.copy(isRewardedLoaded = false)

                            // Load next rewarded ad
                            loadRewardedAd()
                        }

                        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                            Log.e(TAG, "Rewarded ad failed to show: ${adError.message}")
                            rewardedAd = null
                            _adState.value = _adState.value.copy(isRewardedLoaded = false)
                        }

                        override fun onAdShowedFullScreenContent() {
                            Log.d(TAG, "Rewarded ad showed")
                        }
                    }
                }
            }
        )
    }

    /**
     * Show rewarded ad
     */
    fun showRewardedAd(
        activity: Activity,
        onRewarded: (RewardItem) -> Unit,
        onAdFailedToShow: (() -> Unit)? = null
    ) {
        val ad = rewardedAd
        if (ad != null) {
            ad.show(activity) { rewardItem ->
                Log.d(TAG, "User earned reward: ${rewardItem.type} - ${rewardItem.amount}")
                onRewarded(rewardItem)
            }
        } else {
            Log.d(TAG, "Rewarded ad not ready")
            onAdFailedToShow?.invoke()
            // Try to load a new one
            loadRewardedAd()
        }
    }

    /**
     * Check if rewarded ad is available
     */
    fun isRewardedAdAvailable(): Boolean {
        return rewardedAd != null
    }

    /**
     * Track ad-related events for analytics
     */
    fun trackAdEvent(eventName: String, adType: String) {
        // TODO: Implement analytics tracking
        // FirebaseAnalytics.getInstance(context).logEvent(eventName) {
        //     param("ad_type", adType)
        // }
        Log.d(TAG, "Ad event: $eventName, type: $adType")
    }

    /**
     * Check if user should see ads (not premium)
     */
    fun shouldShowAds(isPremium: Boolean): Boolean {
        return !isPremium
    }

    /**
     * Get ad frequency based on user behavior
     */
    fun getAdFrequency(sessionDuration: Long, actionsCount: Int): Int {
        // Show ad every 3-5 actions or every 2-3 minutes
        return when {
            sessionDuration > 180_000 -> 3 // 3 minutes - show ads more frequently
            actionsCount > 10 -> 4 // After many actions
            else -> 5 // Default frequency
        }
    }
}

data class AdState(
    val isBannerLoaded: Boolean = false,
    val isInterstitialLoaded: Boolean = false,
    val isRewardedLoaded: Boolean = false,
    val lastInterstitialShown: Long = 0L
)

// Extension function for easy integration
fun Activity.showInterstitialIfAvailable(
    adManager: AdMobManager,
    isPremium: Boolean = false,
    onAdShown: (() -> Unit)? = null
) {
    if (adManager.shouldShowAds(isPremium) && adManager.canShowInterstitialAd()) {
        adManager.showInterstitialAd(
            activity = this,
            onAdShown = {
                adManager.trackAdEvent("interstitial_shown", "automatic")
                onAdShown?.invoke()
            },
            onAdFailedToShow = {
                Log.d("AdMobManager", "Failed to show interstitial ad")
            }
        )
    }
}