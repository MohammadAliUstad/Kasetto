package com.yugentech.kasetto.game

import android.text.format.DateUtils
import android.view.InputDevice
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.input.RetroButton

/** When the on-screen controls show. */
enum class TouchMode(val label: String) {
    AUTO("Auto (hidden with a controller)"),
    ALWAYS("Always"),
    OFF("Off");

    fun next(): TouchMode = entries[(ordinal + 1) % entries.size]
}

/** What the menu needs from the game screen. */
interface GameMenuActions {
    fun resume()

    fun reset()

    /** Leaves without saving a pick-up point. */
    fun quit()

    /** Saves a point the game picks up from next time, then leaves. */
    fun saveAndExit()

    /** How many discs the game has (0 or 1 for most games). */
    val discCount: Int

    /** The disc in the drive, 0-based. */
    val currentDisc: Int

    /** Swaps to disc [index] (0-based) and carries on playing. */
    fun changeDisc(index: Int)

    fun controllers(): List<InputDevice>

    fun seatedPlayers(): List<InputDevice?>

    fun swapPlayers()

    fun keyLabel(device: InputDevice, button: RetroButton): String

    fun resetButtons(device: InputDevice)

    val touchMode: TouchMode

    fun cycleTouchMode()

    /** The on-screen controls' look, e.g. "Glass". */
    val controlsThemeLabel: String

    fun cycleControlsTheme()

    /** Save-state slots are numbered 1 to [STATE_SLOTS]. Both call [GameMenu.showNotice] when done. */
    fun saveState(slot: Int)

    fun loadState(slot: Int)

    /** When the slot was saved (epoch ms), or null when it's empty. */
    fun slotSavedAt(slot: Int): Long?

    /** E.g. "2x". */
    val speedLabel: String

    fun cycleSpeed()

    val filterLabel: String

    fun cycleFilter()

    /** E.g. "1 frame". */
    val runAheadLabel: String

    fun cycleRunAhead()

    val rewindEnabled: Boolean

    fun toggleRewind()
}

const val STATE_SLOTS = 4

/** A button the menu is waiting for, for remapping. */
data class Capture(
    val deviceId: Int,
    val deviceName: String,
    val button: RetroButton,
    /** E.g. "Genesis C". */
    val buttonName: String,
)

/**
 * A row of the menu. [icon] leads it; [destructive] rows (leaving without saving) show in the
 * error colour. A [header] row is a section's label: never picked, the d-pad skips it.
 */
data class MenuItem(
    val label: String,
    val detail: String? = null,
    val enabled: Boolean = true,
    val icon: ImageVector? = null,
    val destructive: Boolean = false,
    val header: Boolean = false,
    val onSelect: () -> Unit = {},
)

private fun header(label: String) = MenuItem(label, enabled = false, header = true)

/**
 * The pause menu's state: which page is showing and which row is highlighted. Controllers move it
 * with [move], [confirm] and [back]; touch selects rows directly.
 */
class GameMenu(private val actions: GameMenuActions, private val system: GameSystem) {

    private sealed interface Page {
        data object Main : Page

        data object Controls : Page

        data class Buttons(val deviceId: Int) : Page

        data object Players : Page

        data object SaveState : Page

        data object LoadState : Page

        data object Discs : Page
    }

    var isOpen by mutableStateOf(false)
        private set

    var notice by mutableStateOf<String?>(null)
        private set

    var capture by mutableStateOf<Capture?>(null)
        private set

    var selected by mutableIntStateOf(0)
        private set

    private var pages by mutableStateOf(listOf<Page>(Page.Main))

    // The row picked on each page under the current one, so Back lands where you left
    private var returnRows = listOf<Int>()

    // Bumped when something the rows show changes outside the menu (mappings, controllers)
    private var revision by mutableIntStateOf(0)

    fun open(notice: String? = null) {
        this.notice = notice
        pages = listOf(Page.Main)
        returnRows = emptyList()
        selected = 0
        isOpen = true
    }

    fun close() {
        isOpen = false
        capture = null
        notice = null
    }

    fun refresh() {
        revision++
        val page = pages.last()
        if (page is Page.Buttons && actions.controllers().none { it.id == page.deviceId }) {
            pages = pages.dropLast(1)
        }
        selected = selected.coerceIn(0, (items().size - 1).coerceAtLeast(0))
    }

    fun move(delta: Int) {
        val rows = items()
        if (rows.isEmpty()) return
        var index = selected
        repeat(rows.size) {
            index = (index + delta).mod(rows.size)
            if (rows[index].enabled) {
                selected = index
                return
            }
        }
    }

    fun confirm() {
        items().getOrNull(selected)?.takeIf { it.enabled }?.onSelect?.invoke()
    }

    fun select(index: Int) {
        selected = index
        confirm()
    }

    /** Back out one page, or close the menu (and resume) from the first page. */
    fun back() {
        when {
            capture != null -> capture = null
            pages.size > 1 -> {
                pages = pages.dropLast(1)
                selected = returnRows.lastOrNull() ?: 0
                returnRows = returnRows.dropLast(1)
                notice = null
                // The row may have gone (a controller unplugged), or been turned off
                selected = selected.coerceIn(0, (items().size - 1).coerceAtLeast(0))
                if (items().getOrNull(selected)?.enabled == false) move(1)
            }
            else -> actions.resume()
        }
    }

    /** A line under the title, e.g. "Saved to slot 2". */
    fun showNotice(text: String?) {
        notice = text
        revision++
    }

    fun cancelCapture(message: String? = null) {
        capture = null
        notice = message
    }

    fun finishCapture() {
        capture = null
        notice = null
        revision++
    }

    val title: String
        get() =
            when (val page = pages.last()) {
                Page.Main -> "Paused"
                Page.Controls -> "Controls"
                Page.Players -> "Players"
                Page.SaveState -> "Save state"
                Page.LoadState -> "Load state"
                Page.Discs -> "Change disc"
                is Page.Buttons -> "Buttons: ${deviceName(page.deviceId)}"
            }

    fun items(): List<MenuItem> {
        // Reading the revision makes the rows recompose when it changes
        if (revision < 0) return emptyList()
        return when (val page = pages.last()) {
            Page.Main ->
                buildList {
                    add(MenuItem("Resume", icon = Icons.Rounded.PlayArrow) { actions.resume() })
                    // Only for games on more than one disc
                    if (actions.discCount > 1) {
                        add(
                            MenuItem(
                                "Change disc",
                                "Disc ${actions.currentDisc + 1} of ${actions.discCount}",
                                icon = Icons.Rounded.Album,
                            ) {
                                push(Page.Discs)
                            }
                        )
                    }

                    add(header("Saves"))
                    add(MenuItem("Save state", icon = Icons.Rounded.Save) { push(Page.SaveState) })
                    add(
                        MenuItem("Load state", enabled = anySlotSaved(), icon = Icons.Rounded.Restore) {
                            push(Page.LoadState)
                        }
                    )

                    add(header("Play"))
                    add(
                        MenuItem("Speed", actions.speedLabel, icon = Icons.Rounded.FastForward) {
                            actions.cycleSpeed()
                            revision++
                        }
                    )
                    add(
                        MenuItem("Run-ahead (less input lag)", actions.runAheadLabel, icon = Icons.Rounded.Bolt) {
                            actions.cycleRunAhead()
                            revision++
                        }
                    )
                    add(
                        MenuItem("Screen filter", actions.filterLabel, icon = Icons.Rounded.Tv) {
                            actions.cycleFilter()
                            revision++
                        }
                    )
                    // On PlayStation L2 is the game's own, so rewind is Select + L2 there
                    add(
                        MenuItem(
                            if (system.usesL2R2) "Rewind (Select + L2)" else "Rewind (hold L2)",
                            if (actions.rewindEnabled) "On" else "Off",
                            icon = Icons.Rounded.FastRewind,
                        ) {
                            actions.toggleRewind()
                            revision++
                        }
                    )
                    add(MenuItem("Reset game", icon = Icons.Rounded.RestartAlt) { actions.reset() })

                    add(header("Setup"))
                    add(MenuItem("Controls", icon = Icons.Rounded.Gamepad) { push(Page.Controls) })
                    add(MenuItem("Players", icon = Icons.Rounded.Group) { push(Page.Players) })

                    add(header("Leave"))
                    add(
                        MenuItem("Save and exit", "Pick up here next time", icon = Icons.AutoMirrored.Rounded.ExitToApp) {
                            actions.saveAndExit()
                        }
                    )
                    add(
                        MenuItem("Exit without saving", icon = Icons.Rounded.Close, destructive = true) {
                            actions.quit()
                        }
                    )
                }

            Page.Controls -> {
                val controllers = actions.controllers()
                buildList {
                    add(
                        MenuItem("On-screen controls", actions.touchMode.label, icon = Icons.Rounded.TouchApp) {
                            actions.cycleTouchMode()
                            revision++
                        }
                    )
                    add(
                        MenuItem("Button style", actions.controlsThemeLabel, icon = Icons.Rounded.Palette) {
                            actions.cycleControlsTheme()
                            revision++
                        }
                    )
                    if (controllers.isEmpty()) {
                        add(MenuItem("No controller connected", enabled = false, icon = Icons.Rounded.SportsEsports))
                    }
                    controllers.forEach { device ->
                        add(
                            MenuItem("Buttons: ${device.name}", "Remap", icon = Icons.Rounded.Gamepad) {
                                push(Page.Buttons(device.id))
                            }
                        )
                    }
                }
            }

            is Page.Buttons -> {
                val device =
                    actions.controllers().firstOrNull { it.id == page.deviceId }
                        ?: return emptyList()
                buildList {
                    system.buttons.forEach { button ->
                        val name = "${system.label} ${button.label}"
                        add(
                            MenuItem(name, actions.keyLabel(device, button.retro), icon = Icons.Rounded.RadioButtonChecked) {
                                capture = Capture(device.id, device.name, button.retro, name)
                                notice = null
                            }
                        )
                    }
                    add(
                        MenuItem("Reset to default", icon = Icons.Rounded.RestartAlt) {
                            actions.resetButtons(device)
                            notice = "Buttons reset"
                            revision++
                        }
                    )
                }
            }

            Page.Players -> {
                val seated = actions.seatedPlayers()
                buildList {
                    seated.forEachIndexed { index, device ->
                        add(
                            MenuItem(
                                "Player ${index + 1}",
                                device?.name ?: "Empty",
                                enabled = false,
                                icon = Icons.Rounded.Person,
                            )
                        )
                    }
                    add(
                        MenuItem("Swap players 1 and 2", icon = Icons.Rounded.SwapHoriz) {
                            actions.swapPlayers()
                            revision++
                        }
                    )
                }
            }

            Page.SaveState ->
                (1..STATE_SLOTS).map { slot ->
                    MenuItem("Slot $slot", slotDetail(slot), icon = Icons.Rounded.Inventory2) { actions.saveState(slot) }
                }

            Page.LoadState ->
                (1..STATE_SLOTS).map { slot ->
                    MenuItem(
                        "Slot $slot",
                        slotDetail(slot),
                        enabled = actions.slotSavedAt(slot) != null,
                        icon = Icons.Rounded.Inventory2,
                    ) {
                        actions.loadState(slot)
                    }
                }

            Page.Discs ->
                (0 until actions.discCount).map { index ->
                    val inDrive = index == actions.currentDisc
                    MenuItem(
                        "Disc ${index + 1}",
                        if (inDrive) "In the drive" else null,
                        enabled = !inDrive,
                        icon = Icons.Rounded.Album,
                    ) {
                        actions.changeDisc(index)
                    }
                }
        }
    }

    private fun anySlotSaved() = (1..STATE_SLOTS).any { actions.slotSavedAt(it) != null }

    private fun slotDetail(slot: Int): String =
        actions.slotSavedAt(slot)?.let {
            DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
                .toString()
        } ?: "Empty"

    private fun push(page: Page) {
        returnRows = returnRows + selected
        pages = pages + page
        selected = 0
        notice = null
        // Start on the first row that can be picked
        if (items().firstOrNull()?.enabled == false) move(1)
    }

    private fun deviceName(id: Int): String =
        actions.controllers().firstOrNull { it.id == id }?.name ?: "Controller"
}

