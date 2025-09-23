package com.sdk.soundwavestudio.utils.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.C
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioPlayer @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private var exoPlayer: ExoPlayer? = null
    private var mediaPlayer: MediaPlayer? = null

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // Listener null bo‘lmasligi uchun init block’dan oldin e’lon qilamiz
    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackStateInt: Int) {
            when (playbackStateInt) {
                Player.STATE_READY -> {
                    _duration.value = exoPlayer?.duration ?: 0L
                    _playbackState.value = _playbackState.value.copy(
                        isLoading = false,
                        isReady = true
                    )
                }
                Player.STATE_BUFFERING -> {
                    _playbackState.value = _playbackState.value.copy(isLoading = true)
                }
                Player.STATE_ENDED -> {
                    _playbackState.value = _playbackState.value.copy(
                        isPlaying = false,
                        isCompleted = true
                    )
                    _currentPosition.value = 0L
                }
                Player.STATE_IDLE -> {
                    _playbackState.value = PlaybackState()
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playbackState.value = _playbackState.value.copy(isPlaying = isPlaying)
            if (isPlaying) startPositionUpdates()
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _playbackState.value = _playbackState.value.copy(
                error = error.message ?: "Playback error occurred"
            )
        }
    }

    init {
        initializeExoPlayer()
    }

    private fun initializeExoPlayer() {
        exoPlayer = ExoPlayer.Builder(context)
            .setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .build()
            .apply { addListener(playerListener) }
    }

    private fun startPositionUpdates() {
        scope.launch {
            while (_playbackState.value.isPlaying) {
                _currentPosition.value = exoPlayer?.currentPosition ?: 0L
                delay(100)
            }
        }
    }

    suspend fun play(filePath: String) {
        try {
            val mediaItem = if (filePath.startsWith("android_asset://")) {
                val assetPath = filePath.removePrefix("android_asset://")
                MediaItem.fromUri(Uri.parse("asset:///$assetPath"))
            } else {
                val file = File(filePath)
                if (!file.exists()) throw Exception("File not found: $filePath")
                MediaItem.fromUri(file.toURI().toString())
            }

            exoPlayer?.apply {
                setMediaItem(mediaItem)
                prepare()
                play()
            }

        } catch (e: Exception) {
            _playbackState.value = _playbackState.value.copy(
                error = "Failed to play audio: ${e.message}"
            )
        }
    }

    suspend fun playSoundEffect(fileName: String) {
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )

                val assetFd = context.assets.openFd(fileName)
                setDataSource(assetFd.fileDescriptor, assetFd.startOffset, assetFd.length)
                assetFd.close()

                prepareAsync()
                setOnPreparedListener { mp -> mp.start() }
                setOnCompletionListener { release() }
                setOnErrorListener { _, what, extra ->
                    _playbackState.value = _playbackState.value.copy(
                        error = "MediaPlayer error: $what, $extra"
                    )
                    true
                }
            }

        } catch (e: Exception) {
            _playbackState.value = _playbackState.value.copy(
                error = "Failed to play sound effect: ${e.message}"
            )
        }
    }

    fun pause() {
        exoPlayer?.pause()
        mediaPlayer?.pause()
    }

    fun resume() {
        exoPlayer?.play()
        mediaPlayer?.start()
    }

    fun stop() {
        exoPlayer?.stop()
        mediaPlayer?.stop()
        _currentPosition.value = 0L
        _playbackState.value = PlaybackState()
    }

    fun seekTo(positionMs: Long) {
        exoPlayer?.seekTo(positionMs)
        _currentPosition.value = positionMs
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        exoPlayer?.volume = clamped
        mediaPlayer?.setVolume(clamped, clamped)
        _playbackState.value = _playbackState.value.copy(volume = clamped)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 4.0f)
        exoPlayer?.setPlaybackSpeed(clamped)
        _playbackState.value = _playbackState.value.copy(playbackSpeed = clamped)
    }

    fun isPlaying(): Boolean = exoPlayer?.isPlaying == true || mediaPlayer?.isPlaying == true

    fun getCurrentPosition(): Long = exoPlayer?.currentPosition ?: 0L

    fun getDuration(): Long = exoPlayer?.duration ?: 0L

    fun release() {
        exoPlayer?.release()
        exoPlayer = null
        mediaPlayer?.release()
        mediaPlayer = null
        _playbackState.value = PlaybackState()
        _currentPosition.value = 0L
        _duration.value = 0L
        scope.cancel() // Coroutine scope’ni ham to‘xtatamiz
    }

    fun clearError() {
        _playbackState.value = _playbackState.value.copy(error = null)
    }
}

data class PlaybackState(
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val isReady: Boolean = false,
    val isCompleted: Boolean = false,
    val volume: Float = 1.0f,
    val playbackSpeed: Float = 1.0f,
    val error: String? = null
)
