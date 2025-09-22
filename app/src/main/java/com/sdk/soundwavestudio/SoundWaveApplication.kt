package com.sdk.soundwavestudio

import android.app.Application
import android.util.Log
import dagger.hilt.android.HiltAndroidApp
import com.google.android.gms.ads.MobileAds
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics

@HiltAndroidApp
class SoundWaveApplication : Application() {

    companion object {
        private const val TAG = "SoundWaveApp"
    }

    override fun onCreate() {
        super.onCreate()

        Log.d(TAG, "Application starting...")

        // Initialize Firebase
        initializeFirebase()

        // Initialize AdMob
        initializeAdMob()

        // Initialize Crashlytics
        initializeCrashlytics()

        Log.d(TAG, "Application initialized successfully")
    }

    private fun initializeFirebase() {
        try {
            FirebaseApp.initializeApp(this)
            Log.d(TAG, "Firebase initialized")
        } catch (e: Exception) {
            Log.e(TAG, "Firebase initialization failed", e)
        }
    }

    private fun initializeAdMob() {
        try {
            MobileAds.initialize(this) { initializationStatus ->
                val statusMap = initializationStatus.adapterStatusMap
                for (adapterClass in statusMap.keys) {
                    val status = statusMap[adapterClass]
                    Log.d(TAG, "AdMob Adapter: $adapterClass, Status: ${status?.initializationState}")
                }
            }
            Log.d(TAG, "AdMob initialized")
        } catch (e: Exception) {
            Log.e(TAG, "AdMob initialization failed", e)
        }
    }

    private fun initializeCrashlytics() {
        try {
            FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(true)
            Log.d(TAG, "Crashlytics initialized")
        } catch (e: Exception) {
            Log.e(TAG, "Crashlytics initialization failed", e)
        }
    }
}