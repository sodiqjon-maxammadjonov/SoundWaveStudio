package com.sdk.soundwavestudio.data.local

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sdk.soundwavestudio.data.local.dao.AudioRecordingDao
import com.sdk.soundwavestudio.data.local.dao.SoundEffectDao
import com.sdk.soundwavestudio.data.local.entity.AudioRecordingEntity
import com.sdk.soundwavestudio.data.local.entity.SoundEffectEntity
import com.sdk.soundwavestudio.data.local.converter.Converters

@Database(
    entities = [
        AudioRecordingEntity::class,
        SoundEffectEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class SoundWaveDatabase : RoomDatabase() {

    abstract fun audioRecordingDao(): AudioRecordingDao
    abstract fun soundEffectDao(): SoundEffectDao

    companion object {
        const val DATABASE_NAME = "soundwave_database"

        // Migration example for future updates
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add migration logic here when needed
                // database.execSQL("ALTER TABLE audio_recordings ADD COLUMN new_column TEXT")
            }
        }
    }
}
