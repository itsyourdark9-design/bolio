package com.example.call

import android.media.AudioManager
import android.media.ToneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Plays subtle outgoing call progress tones (calling / ringback) for the caller,
 * stopping immediately when the call is answered or ended.
 */
object CallTonePlayer {

    enum class ToneMode {
        NONE,
        CALLING,
        RINGING
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var toneJob: Job? = null
    private var currentMode: ToneMode = ToneMode.NONE
    private var generator: ToneGenerator? = null

    @Synchronized
    fun setMode(mode: ToneMode) {
        if (currentMode == mode && toneJob?.isActive == true) return
        stop()
        if (mode == ToneMode.NONE) return
        currentMode = mode
        toneJob = scope.launch {
            val tg = runCatching {
                ToneGenerator(AudioManager.STREAM_VOICE_CALL, 55)
            }.getOrNull() ?: return@launch
            generator = tg
            try {
                while (isActive) {
                    if (mode == ToneMode.CALLING) {
                        runCatching { tg.startTone(ToneGenerator.TONE_SUP_CONGESTION, 180) }
                        delay(1800L)
                    } else {
                        // Classic double-pulse ringback cadence
                        runCatching { tg.startTone(ToneGenerator.TONE_SUP_RINGTONE, 900) }
                        delay(3400L)
                    }
                }
            } finally {
                runCatching { tg.stopTone() }
                runCatching { tg.release() }
                if (generator === tg) generator = null
            }
        }
    }

    @Synchronized
    fun stop() {
        currentMode = ToneMode.NONE
        toneJob?.cancel()
        toneJob = null
        runCatching { generator?.stopTone() }
        runCatching { generator?.release() }
        generator = null
    }
}
