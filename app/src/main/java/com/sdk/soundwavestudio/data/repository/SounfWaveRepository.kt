package com.sdk.soundwavestudio.data.repository

import com.sdk.soundwavestudio.data.local.dao.AudioRecordingDao
import com.sdk.soundwavestudio.data.local.dao.SoundEffectDao
import com.sdk.soundwavestudio.data.local.dao.toDomainModel
import com.sdk.soundwavestudio.data.local.dao.toEntity
import com.sdk.soundwavestudio.domain.model.*
import com.sdk.soundwavestudio.domain.repository.SoundWaveRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SoundWaveRepositoryImpl @Inject constructor(
    private val audioRecordingDao: AudioRecordingDao,
    private val soundEffectDao: SoundEffectDao
) : SoundWaveRepository {

    // Audio Recordings
    override fun getAllRecordings(): Flow<List<AudioRecording>> {
        return audioRecordingDao.getAllRecordings().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override fun getRecordingsByCategory(category: AudioCategory): Flow<List<AudioRecording>> {
        return audioRecordingDao.getRecordingsByCategory(category).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override fun getFavoriteRecordings(): Flow<List<AudioRecording>> {
        return audioRecordingDao.getFavoriteRecordings().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun getRecordingById(id: Long): AudioRecording? {
        return audioRecordingDao.getRecordingById(id)?.toDomainModel()
    }

    override fun searchRecordings(query: String, category: AudioCategory?): Flow<List<AudioRecording>> {
        return audioRecordingDao.searchRecordings(query, category).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun insertRecording(recording: AudioRecording): Long {
        return audioRecordingDao.insertRecording(recording.toEntity())
    }

    override suspend fun updateRecording(recording: AudioRecording) {
        audioRecordingDao.updateRecording(recording.toEntity())
    }

    override suspend fun deleteRecording(recording: AudioRecording) {
        audioRecordingDao.deleteRecording(recording.toEntity())
    }

    override suspend fun updateFavoriteStatus(id: Long, isFavorite: Boolean) {
        audioRecordingDao.updateFavoriteStatus(id, isFavorite)
    }

    override suspend fun getRecordingsCount(): Int {
        return audioRecordingDao.getRecordingsCount()
    }

    override suspend fun getTotalSize(): Long {
        return audioRecordingDao.getTotalSize()
    }

    override suspend fun deleteOldRecordings(cutoffDate: Long): Int {
        return audioRecordingDao.deleteOldRecordings(cutoffDate)
    }

    // Sound Effects
    override fun getAllSoundEffects(): Flow<List<SoundEffect>> {
        return soundEffectDao.getAllSoundEffects().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override fun getSoundEffectsByCategory(category: AudioCategory): Flow<List<SoundEffect>> {
        return soundEffectDao.getSoundEffectsByCategory(category).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override fun getFreeSoundEffects(): Flow<List<SoundEffect>> {
        return soundEffectDao.getFreeSoundEffects().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override fun getPremiumSoundEffects(): Flow<List<SoundEffect>> {
        return soundEffectDao.getPremiumSoundEffects().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun getSoundEffectById(id: String): SoundEffect? {
        return soundEffectDao.getSoundEffectById(id)?.toDomainModel()
    }

    override fun searchSoundEffects(query: String): Flow<List<SoundEffect>> {
        return soundEffectDao.searchSoundEffects(query).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun insertSoundEffect(soundEffect: SoundEffect) {
        soundEffectDao.insertSoundEffect(soundEffect.toEntity())
    }

    override suspend fun insertSoundEffects(soundEffects: List<SoundEffect>) {
        soundEffectDao.insertSoundEffects(soundEffects.map { it.toEntity() })
    }

    override suspend fun getAvailableCategories(): List<AudioCategory> {
        return soundEffectDao.getAvailableCategories()
    }
}