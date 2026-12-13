package com.example.core

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class ChessSoundEffect {
    MOVE,
    CAPTURE,
    CHECK,
    GAME_OVER,
    PUZZLE_SUCCESS,
    PUZZLE_ERROR
}

class SoundHapticManager(private val context: Context) {
    private var toneGenerator: ToneGenerator? = null

    private fun getToneGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = try {
                ToneGenerator(AudioManager.STREAM_MUSIC, 65)
            } catch (_: Exception) {
                null
            }
        }
        return toneGenerator
    }

    fun playFeedback(
        effect: ChessSoundEffect,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean
    ) {
        if (soundEnabled) {
            val tone = when (effect) {
                ChessSoundEffect.MOVE -> ToneGenerator.TONE_PROP_BEEP
                ChessSoundEffect.CAPTURE -> ToneGenerator.TONE_PROP_ACK
                ChessSoundEffect.CHECK -> ToneGenerator.TONE_PROP_BEEP2
                ChessSoundEffect.GAME_OVER -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD
                ChessSoundEffect.PUZZLE_SUCCESS -> ToneGenerator.TONE_PROP_ACK
                ChessSoundEffect.PUZZLE_ERROR -> ToneGenerator.TONE_PROP_NACK
            }
            val duration = when (effect) {
                ChessSoundEffect.MOVE -> 45
                ChessSoundEffect.CAPTURE -> 65
                ChessSoundEffect.CHECK -> 110
                ChessSoundEffect.GAME_OVER -> 200
                ChessSoundEffect.PUZZLE_SUCCESS -> 120
                ChessSoundEffect.PUZZLE_ERROR -> 140
            }
            try {
                getToneGenerator()?.startTone(tone, duration)
            } catch (_: Exception) {
                // Ignore audio unavailability in headless/test environments
            }
        }

        if (hapticsEnabled) {
            val ms = when (effect) {
                ChessSoundEffect.MOVE -> 18L
                ChessSoundEffect.CAPTURE -> 32L
                ChessSoundEffect.CHECK -> 55L
                ChessSoundEffect.GAME_OVER -> 80L
                ChessSoundEffect.PUZZLE_SUCCESS -> 40L
                ChessSoundEffect.PUZZLE_ERROR -> 70L
            }
            vibrate(ms)
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrate(durationMs: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator.vibrate(durationMs)
                }
            }
        } catch (_: Exception) {
            // Safe no-op on devices without vibrator
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        } finally {
            toneGenerator = null
        }
    }
}
