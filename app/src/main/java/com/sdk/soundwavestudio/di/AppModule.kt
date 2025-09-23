package com.sdk.soundwavestudio.di

import android.content.Context
import androidx.annotation.OptIn
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.media3.common.util.UnstableApi
import androidx.room.Room
import com.sdk.soundwavestudio.data.local.SoundWaveDatabase
import com.sdk.soundwavestudio.data.local.dao.AudioRecordingDao
import com.sdk.soundwavestudio.data.local.dao.SoundEffectDao
import com.sdk.soundwavestudio.data.preferences.SettingsDataStore
import com.sdk.soundwavestudio.data.repository.SoundWaveRepositoryImpl
import com.sdk.soundwavestudio.domain.repository.SoundWaveRepository
import com.sdk.soundwavestudio.utils.audio.AudioPlayer
import com.sdk.soundwavestudio.utils.audio.AudioRecorder
import com.sdk.soundwavestudio.utils.audio.VoiceEffectsProcessor
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// Extension property for DataStore
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SoundWaveDatabase {
        return Room.databaseBuilder(
            context,
            SoundWaveDatabase::class.java,
            SoundWaveDatabase.DATABASE_NAME
        ).build()
    }

    @Provides
    fun provideAudioRecordingDao(database: SoundWaveDatabase): AudioRecordingDao {
        return database.audioRecordingDao()
    }

    @Provides
    fun provideSoundEffectDao(database: SoundWaveDatabase): SoundEffectDao {
        return database.soundEffectDao()
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> {
        return context.dataStore
    }

    @Provides
    @Singleton
    fun provideSettingsDataStore(dataStore: DataStore<Preferences>): SettingsDataStore {
        return SettingsDataStore(dataStore)
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindSoundWaveRepository(
        soundWaveRepositoryImpl: SoundWaveRepositoryImpl
    ): SoundWaveRepository
}

@Module
@InstallIn(SingletonComponent::class)
object AudioModule {

    @Provides
    @Singleton
    fun provideAudioPlayer(@ApplicationContext context: Context): AudioPlayer {
        return AudioPlayer(context)
    }

    @Provides
    @Singleton
    fun provideAudioRecorder(@ApplicationContext context: Context): AudioRecorder {
        return AudioRecorder(context)
    }

    @OptIn(UnstableApi::class)
    @Provides
    @Singleton
    fun provideVoiceEffectsProcessor(@ApplicationContext context: Context): VoiceEffectsProcessor {
        return VoiceEffectsProcessor(context)
    }
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideApplicationContext(@ApplicationContext context: Context): Context {
        return context
    }
}