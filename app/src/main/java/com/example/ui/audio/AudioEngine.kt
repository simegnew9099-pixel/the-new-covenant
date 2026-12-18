package com.example.ui.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class AudioPlayerState(
    val activeAudioId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val speed: Float = 1.0f
)

class CovenantAudioPlayer(private val scope: CoroutineScope) {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    fun playOrToggle(audioId: String, filePath: String, onFinished: () -> Unit = {}) {
        val current = _state.value
        if (current.activeAudioId == audioId && mediaPlayer != null) {
            if (current.isPlaying) {
                mediaPlayer?.pause()
                _state.value = current.copy(isPlaying = false)
            } else {
                mediaPlayer?.start()
                applySpeed(current.speed)
                _state.value = current.copy(isPlaying = true)
                startProgressLoop()
            }
            return
        }

        stop()
        val file = File(filePath)
        if (!file.exists()) return
        try {
            val mp = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setOnCompletionListener {
                    _state.value = _state.value.copy(isPlaying = false, positionMs = duration)
                    progressJob?.cancel()
                    onFinished()
                }
                start()
            }
            mediaPlayer = mp
            val spd = _state.value.speed
            applySpeed(spd)
            _state.value = AudioPlayerState(
                activeAudioId = audioId,
                isPlaying = true,
                positionMs = 0,
                durationMs = mp.duration.coerceAtLeast(1),
                speed = spd
            )
            startProgressLoop()
        } catch (_: Exception) {
            stop()
        }
    }

    fun seekTo(positionMs: Int) {
        mediaPlayer?.let { mp ->
            val clamped = positionMs.coerceIn(0, mp.duration)
            mp.seekTo(clamped)
            _state.value = _state.value.copy(positionMs = clamped)
        }
    }

    fun setSpeed(speed: Float) {
        _state.value = _state.value.copy(speed = speed)
        applySpeed(speed)
    }

    private fun applySpeed(speed: Float) {
        val mp = mediaPlayer ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                if (mp.isPlaying) {
                    mp.playbackParams = PlaybackParams().setSpeed(speed)
                }
            } catch (_: Exception) { }
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val mp = mediaPlayer ?: break
                if (mp.isPlaying) {
                    _state.value = _state.value.copy(
                        positionMs = mp.currentPosition,
                        durationMs = mp.duration.coerceAtLeast(1)
                    )
                }
                delay(250L)
            }
        }
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) { }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) { }
        mediaPlayer = null
        _state.value = AudioPlayerState(speed = _state.value.speed)
    }
}

class CovenantVoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startedAtMs: Long = 0L

    fun startRecording(): File? {
        stopRecording()
        val dir = File(context.filesDir, "teachings").apply { mkdirs() }
        val file = File(dir, "rec_${UUID.randomUUID().toString().take(8)}.m4a")
        return try {
            @Suppress("DEPRECATION")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96000)
                setAudioSamplingRate(44100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            currentFile = file
            startedAtMs = System.currentTimeMillis()
            file
        } catch (_: Exception) {
            currentFile = null
            null
        }
    }

    fun maxAmplitude(): Int {
        return try {
            recorder?.maxAmplitude ?: 0
        } catch (_: Exception) {
            0
        }
    }

    fun stopRecording(): Pair<File, Int>? {
        val file = currentFile ?: return null
        val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
        try {
            recorder?.stop()
        } catch (_: Exception) { }
        try {
            recorder?.release()
        } catch (_: Exception) { }
        recorder = null
        currentFile = null
        return if (file.exists() && file.length() > 0) file to elapsedSec else null
    }
}

fun getAudioDurationSeconds(context: Context, uri: Uri): Int {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 60_000L
        (ms / 1000L).toInt().coerceAtLeast(1)
    } catch (_: Exception) {
        60
    } finally {
        try { retriever.release() } catch (_: Exception) {}
    }
}

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return "%d:%02d".format(m, s)
}
