package com.example.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class VoiceRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L

    fun start(): Boolean {
        return try {
            stopAndDiscard()
            val file = File(context.cacheDir, "bolio_rec_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(16_000)
                setAudioEncodingBitRate(24_000)
                setMaxDuration(45_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            outputFile = file
            startedAtMs = System.currentTimeMillis()
            true
        } catch (_: Exception) {
            stopAndDiscard()
            false
        }
    }

    fun stopAndEncode(): Pair<String, Long>? {
        val rec = recorder ?: return null
        val file = outputFile
        val elapsed = (System.currentTimeMillis() - startedAtMs).coerceIn(400L, 45_000L)
        return try {
            rec.stop()
            rec.release()
            recorder = null
            if (file == null || !file.exists()) return null
            val bytes = file.readBytes()
            file.delete()
            outputFile = null
            if (bytes.isEmpty() || bytes.size > 180_000) return null
            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            base64 to elapsed
        } catch (_: Exception) {
            stopAndDiscard()
            null
        }
    }

    fun stopAndDiscard() {
        try {
            recorder?.apply {
                try {
                    stop()
                } catch (_: Exception) {
                }
                release()
            }
        } catch (_: Exception) {
        }
        recorder = null
        outputFile?.delete()
        outputFile = null
    }
}

data class AudioPlaybackState(
    val playingMessageId: String? = null,
    val progress: Float = 0f
)

class VoicePlayerController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private var mediaPlayer: MediaPlayer? = null
    private var tempFile: File? = null
    private var progressJob: Job? = null

    private val _playbackState = MutableStateFlow(AudioPlaybackState())
    val playbackState: StateFlow<AudioPlaybackState> = _playbackState.asStateFlow()

    fun togglePlay(messageId: String, audioBase64: String) {
        if (_playbackState.value.playingMessageId == messageId) {
            stop()
            return
        }
        stop()
        try {
            val bytes = Base64.decode(audioBase64, Base64.DEFAULT)
            val file = File(context.cacheDir, "bolio_play_${messageId.hashCode()}.m4a")
            file.writeBytes(bytes)
            tempFile = file

            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    stop()
                }
                start()
            }
            mediaPlayer = player
            _playbackState.value = AudioPlaybackState(playingMessageId = messageId, progress = 0f)

            progressJob = scope.launch(Dispatchers.Main) {
                while (isActive && mediaPlayer != null) {
                    val mp = mediaPlayer ?: break
                    val dur = mp.duration.coerceAtLeast(1)
                    val pos = mp.currentPosition.coerceIn(0, dur)
                    _playbackState.value = AudioPlaybackState(
                        playingMessageId = messageId,
                        progress = pos.toFloat() / dur.toFloat()
                    )
                    delay(120L)
                }
            }
        } catch (_: Exception) {
            stop()
        }
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {
        }
        mediaPlayer = null
        tempFile?.delete()
        tempFile = null
        _playbackState.value = AudioPlaybackState()
    }
}

fun formatDurationMs(durationMs: Long): String {
    val totalSecs = (durationMs / 1000L).coerceAtLeast(1L)
    val mins = totalSecs / 60L
    val secs = totalSecs % 60L
    return String.format(Locale.getDefault(), "%d:%02d", mins, secs)
}
