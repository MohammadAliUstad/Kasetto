package com.yugentech.kasetto.input

import android.content.Context
import android.view.KeyEvent

/**
 * Button mappings, one per physical controller (keyed by Android's stable device descriptor), each
 * a map from the key the controller sends to the RetroPad button it presses.
 */
class ControllerProfiles(context: Context) {

    private val prefs = context.getSharedPreferences("controller_profiles", Context.MODE_PRIVATE)
    private val cache = mutableMapOf<String, Map<Int, RetroButton>>()

    fun mappingFor(descriptor: String): Map<Int, RetroButton> =
        cache.getOrPut(descriptor) { prefs.getString(descriptor, null)?.let(::decode) ?: DEFAULT }

    /**
     * Makes [physicalKey] press [target]. Whatever key pressed [target] before stops doing so, so
     * each button has exactly one key (directions are never remapped).
     */
    fun remap(descriptor: String, physicalKey: Int, target: RetroButton) {
        val updated =
            mappingFor(descriptor).filterValues { it != target || it.isDirection }.toMutableMap()
        updated[physicalKey] = target
        save(descriptor, updated)
    }

    fun reset(descriptor: String) {
        cache.remove(descriptor)
        prefs.edit().remove(descriptor).apply()
    }

    /** The key that presses [button] on this controller, if any. */
    fun keyFor(descriptor: String, button: RetroButton): Int? =
        mappingFor(descriptor).entries.firstOrNull { it.value == button }?.key

    private fun save(descriptor: String, mapping: Map<Int, RetroButton>) {
        cache[descriptor] = mapping
        prefs.edit().putString(descriptor, encode(mapping)).apply()
    }

    private fun encode(mapping: Map<Int, RetroButton>): String =
        mapping.entries.joinToString(";") { "${it.key}=${it.value.name}" }

    private fun decode(value: String): Map<Int, RetroButton> =
        value
            .split(';')
            .mapNotNull { entry ->
                val (key, button) = entry.split('=').takeIf { it.size == 2 } ?: return@mapNotNull null
                val code = key.toIntOrNull() ?: return@mapNotNull null
                val retro = RetroButton.entries.firstOrNull { it.name == button }
                retro?.let { code to it }
            }
            .toMap()

    companion object {
        /**
         * By position, as LibretroDroid's own default: the bottom face button (Android's A) is the
         * RetroPad's B and the right one (Android's B) is A, matching where they sit on a Nintendo
         * pad. On the NES that puts B on the bottom-left and A on the right, as on the original.
         */
        val DEFAULT: Map<Int, RetroButton> =
            mapOf(
                KeyEvent.KEYCODE_BUTTON_A to RetroButton.B,
                KeyEvent.KEYCODE_BUTTON_B to RetroButton.A,
                KeyEvent.KEYCODE_BUTTON_X to RetroButton.Y,
                KeyEvent.KEYCODE_BUTTON_Y to RetroButton.X,
                KeyEvent.KEYCODE_BUTTON_L1 to RetroButton.L,
                KeyEvent.KEYCODE_BUTTON_R1 to RetroButton.R,
                KeyEvent.KEYCODE_BUTTON_L2 to RetroButton.L2,
                KeyEvent.KEYCODE_BUTTON_R2 to RetroButton.R2,
                KeyEvent.KEYCODE_BUTTON_THUMBL to RetroButton.L3,
                KeyEvent.KEYCODE_BUTTON_THUMBR to RetroButton.R3,
                KeyEvent.KEYCODE_BUTTON_START to RetroButton.START,
                KeyEvent.KEYCODE_BUTTON_SELECT to RetroButton.SELECT,
                KeyEvent.KEYCODE_DPAD_UP to RetroButton.UP,
                KeyEvent.KEYCODE_DPAD_DOWN to RetroButton.DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT to RetroButton.LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT to RetroButton.RIGHT,
                KeyEvent.KEYCODE_DPAD_UP_LEFT to RetroButton.UP_LEFT,
                KeyEvent.KEYCODE_DPAD_UP_RIGHT to RetroButton.UP_RIGHT,
                KeyEvent.KEYCODE_DPAD_DOWN_LEFT to RetroButton.DOWN_LEFT,
                KeyEvent.KEYCODE_DPAD_DOWN_RIGHT to RetroButton.DOWN_RIGHT,
            )
    }
}
