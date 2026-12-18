package com.yugentech.kasetto.game

import android.view.KeyEvent
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.LibretroDroid
import com.yugentech.kasetto.input.RetroButton

/**
 * The app's handle on the running core: pausing, resetting and feeding it input. Remembers what
 * each player is holding so everything can be let go at once (opening the menu, a controller
 * dropping out), which keeps buttons from sticking.
 */
class Emulator(private val view: GLRetroView) {

    private val held = Array(MAX_PLAYERS) { mutableSetOf<RetroButton>() }
    private val dpad = Array(MAX_PLAYERS) { 0f to 0f }

    var isPaused: Boolean = false
        private set

    fun press(port: Int, button: RetroButton, down: Boolean) {
        if (port !in 0 until MAX_PLAYERS) return
        val changed = if (down) held[port].add(button) else held[port].remove(button)
        if (!changed) return
        val action = if (down) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP
        view.sendKeyEvent(action, button.keyCode, port)
    }

    /** The D-pad as an axis pair, each -1, 0 or 1 (from a hat switch, a stick or the touch pad). */
    fun dpad(port: Int, x: Float, y: Float) {
        if (port !in 0 until MAX_PLAYERS) return
        if (dpad[port] == (x to y)) return
        dpad[port] = x to y
        view.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD, x, y, port)
    }

    // Last stick positions sent, per player: x and y for the left stick, then the right. A pad
    // reports every axis in each motion event, so most events leave a stick where it was, and
    // each send is a hop onto the emulation thread.
    private val sticks = Array(MAX_PLAYERS) { FloatArray(4) }

    fun leftStick(port: Int, x: Float, y: Float) {
        if (port !in 0 until MAX_PLAYERS || !stickMoved(port, 0, x, y)) return
        view.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_LEFT, x, y, port)
    }

    fun rightStick(port: Int, x: Float, y: Float) {
        if (port !in 0 until MAX_PLAYERS || !stickMoved(port, 2, x, y)) return
        view.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_RIGHT, x, y, port)
    }

    private fun stickMoved(port: Int, offset: Int, x: Float, y: Float): Boolean {
        val last = sticks[port]
        if (last[offset] == x && last[offset + 1] == y) return false
        last[offset] = x
        last[offset + 1] = y
        return true
    }

    fun releaseAll(port: Int) {
        if (port !in 0 until MAX_PLAYERS) return
        held[port].toList().forEach { press(port, it, down = false) }
        dpad(port, 0f, 0f)
        leftStick(port, 0f, 0f)
        rightStick(port, 0f, 0f)
    }

    fun releaseEveryone() = repeat(MAX_PLAYERS, ::releaseAll)

    /**
     * Freezes the game on its current frame, the same way LibretroDroid does when the app goes to
     * the background: stop the render loop (which is what steps the emulator) and the audio.
     */
    fun pause() {
        if (isPaused) return
        isPaused = true
        releaseEveryone()
        view.onPause()
        LibretroDroid.pause()
    }

    fun resume() {
        if (!isPaused) return
        isPaused = false
        LibretroDroid.resume()
        view.onResume()
    }

    /**
     * LibretroDroid resumes the game whenever the activity comes back to the foreground. If the
     * menu was open, put it back to sleep.
     */
    fun reapplyPauseAfterForeground() {
        // LibretroDroid's own resume observer is added later than ours (once the surface exists),
        // so it runs after this one. Posting puts the pause after it.
        view.post {
            if (!isPaused) return@post
            view.onPause()
            LibretroDroid.pause()
        }
    }

    fun reset() = view.reset()

    companion object {
        const val MAX_PLAYERS = 4
    }
}
