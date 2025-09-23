package com.sdk.soundwavestudio.utils


import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Format duration from milliseconds to readable string
 */
@SuppressLint("DefaultLocale")
fun formatDuration(milliseconds: Long): String {
    val hours = TimeUnit.MILLISECONDS.toHours(milliseconds)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(milliseconds) % 60
    val seconds = TimeUnit.MILLISECONDS.toSeconds(milliseconds) % 60

    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

/**
 * Format file size to human readable format
 */
fun formatFileSize(sizeInBytes: Long): String {
    return when {
        sizeInBytes < 1024 -> "$sizeInBytes B"
        sizeInBytes < 1024 * 1024 -> "%.1f KB".format(sizeInBytes / 1024.0)
        sizeInBytes < 1024 * 1024 * 1024 -> "%.1f MB".format(sizeInBytes / (1024.0 * 1024.0))
        else -> "%.1f GB".format(sizeInBytes / (1024.0 * 1024.0 * 1024.0))
    }
}

/**
 * Format date to readable string
 */
fun formatDate(date: Date, pattern: String = "MMM dd, yyyy HH:mm"): String {
    return SimpleDateFormat(pattern, Locale.getDefault()).format(date)
}

/**
 * Get file extension from file path
 */
fun String.getFileExtension(): String {
    return substringAfterLast('.', "")
}

/**
 * Get file name without extension
 */
fun String.getFileNameWithoutExtension(): String {
    return File(this).nameWithoutExtension
}

/**
 * Check if string is a valid file name
 */
fun String.isValidFileName(): Boolean {
    if (this.isBlank()) return false

    val invalidChars = charArrayOf('/', '\\', '?', '%', '*', ':', '|', '"', '<', '>', '.')
    return !this.any { it in invalidChars }
}

/**
 * Share audio file
 */
fun Context.shareAudioFile(file: File, title: String = "Share Audio") {
    try {
        val uri = FileProvider.getUriForFile(
            this,
            "${packageName}.fileprovider",
            file
        )

        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        startActivity(Intent.createChooser(shareIntent, title))

    } catch (e: Exception) {
        e.printStackTrace()
    }
}

/**
 * Get MIME type for audio file
 */
fun File.getMimeType(): String {
    return when (extension.lowercase()) {
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "m4a" -> "audio/mp4"
        "aac" -> "audio/aac"
        "flac" -> "audio/flac"
        "ogg" -> "audio/ogg"
        else -> "audio/*"
    }
}

/**
 * Create unique file name with timestamp
 */
fun createUniqueFileName(prefix: String = "recording", extension: String = "m4a"): String {
    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    return "${prefix}_$timestamp.$extension"
}

/**
 * Get recordings directory
 */
fun Context.getRecordingsDirectory(): File {
    val recordingsDir = File(getExternalFilesDir(null), "recordings")
    if (!recordingsDir.exists()) {
        recordingsDir.mkdirs()
    }
    return recordingsDir
}

/**
 * Get cache directory for temporary files
 */
fun Context.getTempDirectory(): File {
    val tempDir = File(cacheDir, "temp")
    if (!tempDir.exists()) {
        tempDir.mkdirs()
    }
    return tempDir
}

/**
 * Clean old temporary files
 */
fun Context.cleanTempFiles(olderThanHours: Int = 24) {
    val tempDir = getTempDirectory()
    val cutoffTime = System.currentTimeMillis() - (olderThanHours * 60 * 60 * 1000)

    tempDir.listFiles()?.forEach { file ->
        if (file.lastModified() < cutoffTime) {
            file.delete()
        }
    }
}

/**
 * Calculate audio file duration from file size (rough estimate)
 */
fun estimateAudioDuration(fileSizeBytes: Long, bitRate: Int): Long {
    // Rough calculation: duration = (file_size_bits) / (bit_rate)
    val fileSizeBits = fileSizeBytes * 8
    val durationSeconds = fileSizeBits / bitRate
    return durationSeconds * 1000 // Convert to milliseconds
}

/**
 * Validate audio quality settings
 */
fun validateAudioQuality(
    sampleRate: Int,
    bitRate: Int
): Pair<Int, Int> {
    val validSampleRate = when {
        sampleRate < 22050 -> 22050
        sampleRate > 48000 -> 48000
        else -> sampleRate
    }

    val validBitRate = when {
        bitRate < 64000 -> 64000
        bitRate > 320000 -> 320000
        else -> bitRate
    }

    return Pair(validSampleRate, validBitRate)
}

/**
 * Convert milliseconds to minutes and seconds
 */
fun Long.toMinutesAndSeconds(): Pair<Int, Int> {
    val totalSeconds = (this / 1000).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return Pair(minutes, seconds)
}

/**
 * Generate waveform data from amplitude values
 */
fun List<Int>.toWaveformData(maxBars: Int = 50): List<Float> {
    if (this.isEmpty()) return emptyList()

    val step = if (this.size <= maxBars) 1 else this.size / maxBars

    return this.chunked(step) { chunk ->
        chunk.average().toFloat() / 100f // Normalize to 0-1 range
    }
}

/**
 * Check if file exists and is readable
 */
fun File.isReadableFile(): Boolean {
    return exists() && isFile && canRead() && length() > 0
}

/**
 * Safe file deletion
 */
fun File.safeDelete(): Boolean {
    return try {
        if (exists()) {
            delete()
        } else {
            true
        }
    } catch (e: Exception) {
        false
    }
}

/**
 * Get file creation date (approximate)
 */
fun File.getCreationDate(): Date {
    return Date(lastModified())
}

/**
 * Check if device has sufficient storage space
 */
fun Context.hasStorageSpace(requiredBytes: Long): Boolean {
    val recordingsDir = getRecordingsDirectory()
    return recordingsDir.freeSpace >= requiredBytes
}

/**
 * Get available storage space in MB
 */
fun Context.getAvailableStorageMB(): Long {
    val recordingsDir = getRecordingsDirectory()
    return recordingsDir.freeSpace / (1024 * 1024)
}

/**
 * Create backup file name
 */
fun String.createBackupFileName(): String {
    val file = File(this)
    val nameWithoutExt = file.nameWithoutExtension
    val extension = file.extension
    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())

    return "${nameWithoutExt}_backup_$timestamp.$extension"
}

/**
 * Sanitize file name for safe storage
 */
fun String.sanitizeFileName(): String {
    val invalidChars = Regex("[/\\\\?%*:|\"<>.]")
    return this.replace(invalidChars, "_")
        .trim()
        .take(255) // Max file name length on most systems
}

/**
 * Check if two audio files have similar duration
 */
fun areDurationsSimilar(duration1: Long, duration2: Long, thresholdMs: Long = 1000): Boolean {
    return kotlin.math.abs(duration1 - duration2) <= thresholdMs
}

/**
 * Get audio format from file extension
 */
fun String.getAudioFormat(): String {
    return when (getFileExtension().lowercase()) {
        "mp3" -> "MP3"
        "wav" -> "WAV"
        "m4a" -> "M4A"
        "aac" -> "AAC"
        "flac" -> "FLAC"
        "ogg" -> "OGG"
        else -> "Unknown"
    }
}