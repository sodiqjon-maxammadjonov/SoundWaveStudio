package com.sdk.soundwavestudio.data.local.dao

import androidx.room.*
import com.sdk.soundwavestudio.data.local.entity.*
import com.sdk.soundwavestudio.domain.model.AudioCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface AudioRecordingDao {

    @Query("SELECT * FROM audio_recordings ORDER BY dateCreated DESC")
    fun getAllRecordings(): Flow<List<AudioRecordingEntity>>

    @Query("SELECT * FROM audio_recordings WHERE category = :category ORDER BY dateCreated DESC")
    fun getRecordingsByCategory(category: AudioCategory): Flow<List<AudioRecordingEntity>>

    @Query("SELECT * FROM audio_recordings WHERE isFavorite = 1 ORDER BY dateCreated DESC")
    fun getFavoriteRecordings(): Flow<List<AudioRecordingEntity>>

    @Query("SELECT * FROM audio_recordings WHERE id = :id")
    suspend fun getRecordingById(id: Long): AudioRecordingEntity?

    @Query("SELECT * FROM audio_recordings WHERE fileName LIKE '%' || :query || '%' OR category = :category")
    fun searchRecordings(query: String, category: AudioCategory?): Flow<List<AudioRecordingEntity>>

    @Query("SELECT COUNT(*) FROM audio_recordings")
    suspend fun getRecordingsCount(): Int

    @Query("SELECT SUM(fileSize) FROM audio_recordings")
    suspend fun getTotalSize(): Long

    @Query("DELETE FROM audio_recordings WHERE dateCreated < :cutoffDate AND isFavorite = 0")
    suspend fun deleteOldRecordings(cutoffDate: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(recording: AudioRecordingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecordings(recordings: List<AudioRecordingEntity>)

    @Update
    suspend fun updateRecording(recording: AudioRecordingEntity)

    @Query("UPDATE audio_recordings SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavoriteStatus(id: Long, isFavorite: Boolean)

    @Delete
    suspend fun deleteRecording(recording: AudioRecordingEntity)

    @Query("DELETE FROM audio_recordings WHERE id = :id")
    suspend fun deleteRecordingById(id: Long)

    @Query("DELETE FROM audio_recordings")
    suspend fun deleteAllRecordings()
}

@Dao
interface SoundEffectDao {

    @Query("SELECT * FROM sound_effects ORDER BY name ASC")
    fun getAllSoundEffects(): Flow<List<SoundEffectEntity>>

    @Query("SELECT * FROM sound_effects WHERE category = :category ORDER BY name ASC")
    fun getSoundEffectsByCategory(category: AudioCategory): Flow<List<SoundEffectEntity>>

    @Query("SELECT * FROM sound_effects WHERE isPremium = 0 ORDER BY name ASC")
    fun getFreeSoundEffects(): Flow<List<SoundEffectEntity>>

    @Query("SELECT * FROM sound_effects WHERE isPremium = 1 ORDER BY name ASC")
    fun getPremiumSoundEffects(): Flow<List<SoundEffectEntity>>

    @Query("SELECT * FROM sound_effects WHERE id = :id")
    suspend fun getSoundEffectById(id: String): SoundEffectEntity?

    @Query("SELECT * FROM sound_effects WHERE name LIKE '%' || :query || '%'")
    fun searchSoundEffects(query: String): Flow<List<SoundEffectEntity>>

    @Query("SELECT DISTINCT category FROM sound_effects ORDER BY category ASC")
    suspend fun getAvailableCategories(): List<AudioCategory>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSoundEffect(soundEffect: SoundEffectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSoundEffects(soundEffects: List<SoundEffectEntity>)

    @Update
    suspend fun updateSoundEffect(soundEffect: SoundEffectEntity)

    @Query("UPDATE sound_effects SET isDownloaded = :isDownloaded, downloadPath = :downloadPath WHERE id = :id")
    suspend fun updateDownloadStatus(id: String, isDownloaded: Boolean, downloadPath: String?)

    @Delete
    suspend fun deleteSoundEffect(soundEffect: SoundEffectEntity)

    @Query("DELETE FROM sound_effects WHERE id = :id")
    suspend fun deleteSoundEffectById(id: String)

    @Query("DELETE FROM sound_effects WHERE isPreloaded = 0")
    suspend fun deleteDownloadedSoundEffects()
}

// Extension functions for easier mapping
fun AudioRecordingEntity.toDomainModel(): com.sdk.soundwavestudio.domain.model.AudioRecording {
    return com.sdk.soundwavestudio.domain.model.AudioRecording(
        id = id,
        fileName = fileName,
        filePath = filePath,
        duration = duration,
        fileSize = fileSize,
        dateCreated = dateCreated,
        dateModified = dateModified,
        isFavorite = isFavorite,
        category = category,
        effects = effects,
        thumbnailPath = thumbnailPath
    )
}

fun com.sdk.soundwavestudio.domain.model.AudioRecording.toEntity(): AudioRecordingEntity {
    return AudioRecordingEntity(
        id = id,
        fileName = fileName,
        filePath = filePath,
        duration = duration,
        fileSize = fileSize,
        dateCreated = dateCreated,
        dateModified = dateModified,
        isFavorite = isFavorite,
        category = category,
        effects = effects,
        thumbnailPath = thumbnailPath
    )
}

fun SoundEffectEntity.toDomainModel(): com.sdk.soundwavestudio.domain.model.SoundEffect {
    return com.sdk.soundwavestudio.domain.model.SoundEffect(
        id = id,
        name = name,
        category = category,
        fileName = fileName,
        duration = duration,
        isPreloaded = isPreloaded,
        isPremium = isPremium,
        iconRes = iconRes
    )
}

fun com.sdk.soundwavestudio.domain.model.SoundEffect.toEntity(): SoundEffectEntity {
    return SoundEffectEntity(
        id = id,
        name = name,
        category = category,
        fileName = fileName,
        duration = duration,
        isPreloaded = isPreloaded,
        isPremium = isPremium,
        iconRes = iconRes,
        isDownloaded = isPreloaded, // preloaded = already downloaded
        downloadPath = if (isPreloaded) fileName else null
    )
}