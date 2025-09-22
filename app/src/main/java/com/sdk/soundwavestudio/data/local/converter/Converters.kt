package com.sdk.soundwavestudio.data.local.converter

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sdk.soundwavestudio.domain.model.AudioCategory
import com.sdk.soundwavestudio.domain.model.AudioEffect
import java.util.Date

class Converters {

    private val gson = Gson()

    @TypeConverter
    fun fromTimestamp(value: Long?): Date? {
        return value?.let { Date(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? {
        return date?.time
    }

    @TypeConverter
    fun fromAudioCategory(category: AudioCategory): String {
        return category.name
    }

    @TypeConverter
    fun toAudioCategory(categoryName: String): AudioCategory {
        return AudioCategory.valueOf(categoryName)
    }

    @TypeConverter
    fun fromAudioEffectsList(effects: List<AudioEffect>): String {
        return gson.toJson(effects)
    }

    @TypeConverter
    fun toAudioEffectsList(effectsJson: String): List<AudioEffect> {
        val listType = object : TypeToken<List<AudioEffect>>() {}.type
        return gson.fromJson(effectsJson, listType) ?: emptyList()
    }
}