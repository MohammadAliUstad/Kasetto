package com.yugentech.kasetto.game

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.InputDevice
import kotlin.math.roundToInt

/** Plays a game's rumble on the player's controller, or on the phone when it has no motors. */
class Rumbler(context: Context) {

    private val phone: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }
    private val running = mutableSetOf<Vibrator>()

    /** Strengths are 0 to 1 and last until the next call. [usePhone]: fall back to the phone. */
    fun play(device: InputDevice?, weak: Float, strong: Float, usePhone: Boolean) {
        val vibrator =
            device?.let(::vibratorOf)?.takeIf { it.hasVibrator() }
                ?: phone?.takeIf { usePhone && it.hasVibrator() }
                ?: return
        val amplitude = (maxOf(weak * WEAK_SHARE, strong) * 255).roundToInt().coerceIn(0, 255)
        if (amplitude == 0) {
            vibrator.cancel()
            running -= vibrator
        } else {
            // Repeats until stopped, as the game only says when the strength changes
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(1000), intArrayOf(amplitude), 0))
            running += vibrator
        }
    }

    fun stop() {
        running.forEach { it.cancel() }
        running.clear()
    }

    @Suppress("DEPRECATION")
    private fun vibratorOf(device: InputDevice): Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) device.vibratorManager.defaultVibrator else device.vibrator

    private companion object {
        /** The small motor buzzes rather than shakes. */
        const val WEAK_SHARE = 0.6f
    }
}
