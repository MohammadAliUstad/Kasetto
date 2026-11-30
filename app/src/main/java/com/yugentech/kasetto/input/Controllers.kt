package com.yugentech.kasetto.input

import android.view.InputDevice

/** A physical game controller: a gamepad or joystick that isn't the phone itself. */
fun InputDevice.isGameController(): Boolean {
    if (isVirtual) return false
    val s = sources
    return s and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD ||
        s and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK
}

fun connectedControllers(): List<InputDevice> =
    InputDevice.getDeviceIds()
        .toList()
        .mapNotNull(InputDevice::getDevice)
        .filter { it.isGameController() }
        .sortedBy { it.controllerNumber.takeIf { n -> n > 0 } ?: Int.MAX_VALUE }

/**
 * Which controller is which player. Slots stay put when a controller drops out, so if player 1's
 * battery dies player 2 doesn't suddenly become player 1, and a controller that comes back (same
 * descriptor) gets its old slot again.
 */
class PlayerSlots(private val maxPlayers: Int = 4) {

    private val slots = arrayOfNulls<Int>(maxPlayers)
    private val lastSlotByDescriptor = mutableMapOf<String, Int>()

    /** The player port (0-based) for [device], seating it in a free slot if it has none yet. */
    fun portFor(device: InputDevice): Int? {
        slots.indexOf(device.id).takeIf { it >= 0 }?.let {
            return it
        }
        return seat(device)
    }

    fun seat(device: InputDevice): Int? {
        slots.indexOf(device.id).takeIf { it >= 0 }?.let {
            return it
        }
        val preferred = lastSlotByDescriptor[device.descriptor]?.takeIf { slots[it] == null }
        val slot = preferred ?: slots.indexOfFirst { it == null }.takeIf { it >= 0 } ?: return null
        slots[slot] = device.id
        lastSlotByDescriptor[device.descriptor] = slot
        return slot
    }

    /** Frees [deviceId]'s slot and returns which one it was. */
    fun remove(deviceId: Int): Int? {
        val slot = slots.indexOf(deviceId).takeIf { it >= 0 } ?: return null
        slots[slot] = null
        return slot
    }

    fun swap(first: Int, second: Int) {
        val held = slots[first]
        slots[first] = slots[second]
        slots[second] = held
        slots[first]?.let { id ->
            InputDevice.getDevice(id)?.let { lastSlotByDescriptor[it.descriptor] = first }
        }
        slots[second]?.let { id ->
            InputDevice.getDevice(id)?.let { lastSlotByDescriptor[it.descriptor] = second }
        }
    }

    /** The device seated at each player slot (null when empty). */
    fun seated(): List<InputDevice?> = slots.map { id -> id?.let(InputDevice::getDevice) }
}
