package com.example.myapplication.alarm

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper

class AlarmPlayer {
    private val cooldownManager = AlarmCooldownManager()
    private val toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 100)
    private val handler = Handler(Looper.getMainLooper())
    private var isPlaying = false
    private val alarmRunnable = object : Runnable {
        override fun run() {
            if (!isPlaying) return
            toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, TONE_DURATION_MS)
            handler.postDelayed(this, TONE_REPEAT_DELAY_MS)
        }
    }

    fun play() {
        if (isPlaying || !cooldownManager.canPlay()) return
        isPlaying = true
        alarmRunnable.run()
    }

    fun stop() {
        isPlaying = false
        handler.removeCallbacks(alarmRunnable)
        toneGenerator.stopTone()
    }

    fun release() {
        stop()
        toneGenerator.release()
    }

    companion object {
        private const val TONE_DURATION_MS = 450
        private const val TONE_REPEAT_DELAY_MS = 650L
    }
}
