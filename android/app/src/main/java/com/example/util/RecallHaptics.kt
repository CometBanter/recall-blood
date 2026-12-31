package com.example.util

import android.content.Context
import android.os.Build
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Reliable hardware haptic feedback helper for Recall using Android's Vibrator /
 * VibratorManager APIs (with View.performHapticFeedback backup), working across
 * devices even when Compose's TextHandleMove is suppressed by OEM settings.
 */
object RecallHaptics {

    @Suppress("DEPRECATION")
    private fun getVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun vibrateEffect(context: Context, effect: VibrationEffect?, fallbackMs: Long) {
        val vib = getVibrator(context) ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && effect != null) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                if (manager != null) {
                    manager.vibrate(CombinedVibration.createParallel(effect))
                    return
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && effect != null) {
                vib.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(fallbackMs)
            }
        } catch (_: Exception) {
            // Device may disallow vibration in strict battery saver / emulator environments
        }
    }

    /** Crisp light tap for selecting an answer, tab, flag, or toggle. */
    fun lightTap(context: Context, view: View? = null, enabled: Boolean = true) {
        if (!enabled) return
        view?.performHapticFeedback(
            HapticFeedbackConstants.CLOCK_TICK,
            HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING,
        )
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            VibrationEffect.createOneShot(22L, 190)
        } else {
            null
        }
        vibrateEffect(context, effect, fallbackMs = 22L)
    }

    /** Quick positive double-tick for a correct answer or saved exam. */
    fun success(context: Context, view: View? = null, enabled: Boolean = true) {
        if (!enabled) return
        view?.performHapticFeedback(
            HapticFeedbackConstants.CONFIRM,
            HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING,
        )
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            VibrationEffect.createWaveform(
                longArrayOf(0L, 28L, 50L, 38L),
                intArrayOf(0, 170, 0, 230),
                -1,
            )
        } else {
            null
        }
        vibrateEffect(context, effect, fallbackMs = 55L)
    }

    /** Distinct longer double-buzz for a wrong answer or "I don't know". */
    fun errorBuzz(context: Context, view: View? = null, enabled: Boolean = true) {
        if (!enabled) return
        view?.performHapticFeedback(
            HapticFeedbackConstants.REJECT,
            HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING,
        )
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            VibrationEffect.createWaveform(
                longArrayOf(0L, 95L, 55L, 130L),
                intArrayOf(0, 255, 0, 255),
                -1,
            )
        } else {
            null
        }
        vibrateEffect(context, effect, fallbackMs = 180L)
    }
}
