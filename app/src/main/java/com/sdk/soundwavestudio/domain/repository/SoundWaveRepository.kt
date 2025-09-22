package com.sdk.soundwavestudio.domain.repository

import com.sdk.soundwavestudio.domain.model.*
import kotlinx.coroutines.flow.Flow

interface SoundWaveRepository {

    // Audio Recordings
    fun getAllRecordings(): Flow<List<AudioRecording>>
    fun getRecordingsByCategory(category: AudioCategory): Flow<List<AudioRecording>>
    fun getFavoriteRecordings(): Flow<List<AudioRecording>>
    suspend fun getRecordingById(id: Long): AudioRecording?
    fun searchRecordings(query: String, category: AudioCategory? = null): Flow<List<AudioRecording>>
    suspend fun insertRecording(recording: AudioRecording): Long
    suspend fun updateRecording(recording: AudioRecording)
    suspend fun deleteRecording(recording: AudioRecording)
    suspend fun updateFavoriteStatus(id: Long, isFavorite: Boolean)
    suspend fun getRecordingsCount(): Int
    suspend fun getTotalSize(): Long
    suspend fun deleteOldRecordings(cutoffDate: Long): Int

    // Sound Effects
    fun getAllSoundEffects(): Flow<List<SoundEffect>>
    fun getSoundEffectsByCategory(category: AudioCategory): Flow<List<SoundEffect>>
    fun getFreeSoundEffects(): Flow<List<SoundEffect>>
    fun getPremiumSoundEffects(): Flow<List<SoundEffect>>
    suspend fun getSoundEffectById(id: String): SoundEffect?
    fun searchSoundEffects(query: String): Flow<List<SoundEffect>>
    suspend fun insertSoundEffect(soundEffect: SoundEffect)
    suspend fun insertSoundEffects(soundEffects: List<SoundEffect>)
    suspend fun getAvailableCategories(): List<AudioCategory>
}