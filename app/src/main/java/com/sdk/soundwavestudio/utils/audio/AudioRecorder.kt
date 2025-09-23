package com.sdk.soundwavestudio.utils.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import androidx.annotation.RequiresPermission
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.log10
import kotlin.math.sqrt

@Singleton
class AudioRecorder @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var mediaRecorder: MediaRecorder? = null
    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private var amplitudeJob: Job? = null

    private val _recordingState = MutableStateFlow(RecordingState())
    val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private val _amplitudes = MutableStateFlow<List<Int>>(emptyList())
    val amplitudes: StateFlow<List<Int>> = _amplitudes.asStateFlow()

    private val _currentAmplitude = MutableStateFlow(0)
    val currentAmplitude: StateFlow<Int> = _currentAmplitude.asStateFlow()

    // Audio recording parameters
    private val sampleRate = 44100
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    private val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)

    /**
     * Start recording with specified quality
     */
    @SuppressLint("MissingPermission")
    suspend fun startRecording(
        audioQuality: com.sdk.soundwavestudio.domain.model.AudioQuality =
            com.sdk.soundwavestudio.domain.model.AudioQuality.MEDIUM
    ): String? {
        return withContext(Dispatchers.IO) {
            try {
                // Create output file
                val outputFile = createOutputFile()

                // Initialize MediaRecorder
                mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }.apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioSamplingRate(audioQuality.sampleRate)
                    setAudioEncodingBitRate(audioQuality.bitRate)
                    setOutputFile(outputFile.absolutePath)

                    prepare()
                    start()
                }

                // Initialize AudioRecord for amplitude monitoring
                initializeAudioRecord()

                // Update state
                _recordingState.value = RecordingState(
                    isRecording = true,
                    startTime = System.currentTimeMillis(),
                    outputFile = outputFile.absolutePath,
                    audioQuality = audioQuality
                )

                // Start amplitude monitoring
                startAmplitudeMonitoring()

                // Start duration tracking
                startDurationTracking()

                outputFile.absolutePath

            } catch (e: Exception) {
                _recordingState.value = _recordingState.value.copy(
                    error = "Failed to start recording: ${e.message}"
                )
                null
            }
        }
    }

    private fun createOutputFile(): File {
        val recordingsDir = File(context.getExternalFilesDir(null), "recordings")
        if (!recordingsDir.exists()) {
            recordingsDir.mkdirs()
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "recording_$timestamp.m4a"

        return File(recordingsDir, fileName)
    }

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    private fun initializeAudioRecord() {
        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                throw Exception("AudioRecord initialization failed")
            }

            audioRecord?.startRecording()

        } catch (e: Exception) {
            _recordingState.value = _recordingState.value.copy(
                error = "Failed to initialize amplitude monitoring: ${e.message}"
            )
        }
    }

    private fun startAmplitudeMonitoring() {
        amplitudeJob = CoroutineScope(Dispatchers.IO).launch {
            val buffer = ShortArray(bufferSize)
            val amplitudeList = mutableListOf<Int>()

            while (_recordingState.value.isRecording && !_recordingState.value.isPaused) {
                try {
                    val bytesRead = audioRecord?.read(buffer, 0, buffer.size) ?: 0

                    if (bytesRead > 0) {
                        // Calculate RMS amplitude
                        var sum = 0.0
                        for (i in 0 until bytesRead) {
                            sum += (buffer[i] * buffer[i]).toDouble()
                        }
                        val rms = sqrt(sum / bytesRead)

                        // Convert to decibels (0-100 range)
                        val amplitude = if (rms > 0) {
                            (20 * log10(rms)).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }

                        _currentAmplitude.value = amplitude

                        // Keep last 100 amplitude values for waveform
                        amplitudeList.add(amplitude)
                        if (amplitudeList.size > 100) {
                            amplitudeList.removeAt(0)
                        }

                        _amplitudes.value = amplitudeList.toList()
                    }

                    delay(50) // Update amplitude 20 times per second

                } catch (e: Exception) {
                    // Handle error silently to avoid interrupting recording
                }
            }
        }
    }

    private fun startDurationTracking() {
        recordingJob = CoroutineScope(Dispatchers.Main).launch {
            while (_recordingState.value.isRecording) {
                val currentState = _recordingState.value
                if (!currentState.isPaused) {
                    val elapsed = System.currentTimeMillis() - currentState.startTime
                    _recordingState.value = currentState.copy(duration = elapsed)
                }
                delay(100) // Update duration 10 times per second
            }
        }
    }

    /**
     * Pause recording
     */
    fun pauseRecording() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                mediaRecorder?.pause()
            }

            audioRecord?.stop()

            _recordingState.value = _recordingState.value.copy(
                isPaused = true,
                pauseStartTime = System.currentTimeMillis()
            )

        } catch (e: Exception) {
            _recordingState.value = _recordingState.value.copy(
                error = "Failed to pause recording: ${e.message}"
            )
        }
    }

    /**
     * Resume recording
     */
    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun resumeRecording() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                mediaRecorder?.resume()
            }

            // Reinitialize AudioRecord for amplitude monitoring
            audioRecord?.release()
            initializeAudioRecord()

            val currentState = _recordingState.value
            val pauseDuration = System.currentTimeMillis() - currentState.pauseStartTime

            _recordingState.value = currentState.copy(
                isPaused = false,
                startTime = currentState.startTime + pauseDuration,
                pauseStartTime = 0L
            )

        } catch (e: Exception) {
            _recordingState.value = _recordingState.value.copy(
                error = "Failed to resume recording: ${e.message}"
            )
        }
    }

    /**
     * Stop recording and return file info
     */
    suspend fun stopRecording(): RecordingResult? {
        return withContext(Dispatchers.IO) {
            try {
                // Stop jobs
                recordingJob?.cancel()
                amplitudeJob?.cancel()

                // Stop recording
                mediaRecorder?.apply {
                    stop()
                    release()
                }
                mediaRecorder = null

                audioRecord?.apply {
                    stop()
                    release()
                }
                audioRecord = null

                val currentState = _recordingState.value
                val outputFile = File(currentState.outputFile ?: return@withContext null)

                if (!outputFile.exists()) {
                    throw Exception("Recording file was not created")
                }

                val result = RecordingResult(
                    filePath = outputFile.absolutePath,
                    fileName = outputFile.name,
                    duration = currentState.duration,
                    fileSize = outputFile.length(),
                    audioQuality = currentState.audioQuality
                )

                // Reset state
                _recordingState.value = RecordingState()
                _amplitudes.value = emptyList()
                _currentAmplitude.value = 0

                result

            } catch (e: Exception) {
                _recordingState.value = _recordingState.value.copy(
                    error = "Failed to stop recording: ${e.message}"
                )
                null
            }
        }
    }

    /**
     * Cancel recording and delete file
     */
    fun cancelRecording() {
        try {
            val outputFile = _recordingState.value.outputFile

            // Stop recording
            recordingJob?.cancel()
            amplitudeJob?.cancel()

            mediaRecorder?.apply {
                stop()
                release()
            }
            mediaRecorder = null

            audioRecord?.apply {
                stop()
                release()
            }
            audioRecord = null

            // Delete file
            outputFile?.let { filePath ->
                val file = File(filePath)
                if (file.exists()) {
                    file.delete()
                }
            }

            // Reset state
            _recordingState.value = RecordingState()
            _amplitudes.value = emptyList()
            _currentAmplitude.value = 0

        } catch (e: Exception) {
            _recordingState.value = _recordingState.value.copy(
                error = "Failed to cancel recording: ${e.message}"
            )
        }
    }

    fun clearError() {
        _recordingState.value = _recordingState.value.copy(error = null)
    }

    fun release() {
        recordingJob?.cancel()
        amplitudeJob?.cancel()

        mediaRecorder?.release()
        mediaRecorder = null

        audioRecord?.release()
        audioRecord = null
    }
}

data class RecordingState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val duration: Long = 0L,
    val startTime: Long = 0L,
    val pauseStartTime: Long = 0L,
    val outputFile: String? = null,
    val audioQuality: com.sdk.soundwavestudio.domain.model.AudioQuality =
        com.sdk.soundwavestudio.domain.model.AudioQuality.MEDIUM,
    val error: String? = null
)

data class RecordingResult(
    val filePath: String,
    val fileName: String,
    val duration: Long,
    val fileSize: Long,
    val audioQuality: com.sdk.soundwavestudio.domain.model.AudioQuality
)