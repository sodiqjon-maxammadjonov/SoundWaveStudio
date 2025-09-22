package com.sdk.soundwavestudio.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sdk.soundwavestudio.domain.model.AudioCategory
import com.sdk.soundwavestudio.domain.model.AudioEffect
import java.util.Date

@Entity(tableName = "audio_recordings")
data class AudioRecordingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fileName: String,
    val filePath: String,
    val duration: Long,
    val fileSize: Long,
    val dateCreated: Date,
    val dateModified: Date,
    val isFavorite: Boolean = false,
    val category: AudioCategory = AudioCategory.RECORDING,
    val effects: List<AudioEffect> = emptyList(),
    val thumbnailPath: String? = null
)

@Entity(tableName = "sound_effects")
data class SoundEffectEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val category: AudioCategory,
    val fileName: String,
    val duration: Long,
    val isPreloaded: Boolean = true,
    val isPremium: Boolean = false,
    val iconRes: String? = null,
    val isDownloaded: Boolean = false,
    val downloadPath: String? = null
)
