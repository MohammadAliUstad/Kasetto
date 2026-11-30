package com.yugentech.kasetto.game

import android.text.format.DateUtils
import android.view.InputDevice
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

    fun quit()

    fun controllers(): List<InputDevice>

    fun seatedPlayers(): List<InputDevice?>

    fun swapPlayers()

    fun keyLabel(device: InputDevice, button: RetroButton): String

    fun resetButtons(device: InputDevice)

    val touchMode: TouchMode

    fun cycleTouchMode()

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

data class MenuItem(
    val label: String,
    val detail: String? = null,
    val enabled: Boolean = true,
    val onSelect: () -> Unit = {},
)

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

    // Bumped when something the rows show changes outside the menu (mappings, controllers)
    private var revision by mutableIntStateOf(0)

    fun open(notice: String? = null) {
        this.notice = notice
        pages = listOf(Page.Main)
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
                selected = 0
                notice = null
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
                is Page.Buttons -> "Buttons: ${deviceName(page.deviceId)}"
            }

    fun items(): List<MenuItem> {
        // Reading the revision makes the rows recompose when it changes
        if (revision < 0) return emptyList()
        return when (val page = pages.last()) {
            Page.Main ->
                listOf(
                    MenuItem("Resume") { actions.resume() },
                    MenuItem("Save state") { push(Page.SaveState) },
                    MenuItem("Load state", enabled = anySlotSaved()) { push(Page.LoadState) },
                    MenuItem("Speed", actions.speedLabel) {
                        actions.cycleSpeed()
                        revision++
                    },
                    MenuItem("Screen filter", actions.filterLabel) {
                        actions.cycleFilter()
                        revision++
                    },
                    MenuItem("Rewind (hold L2)", if (actions.rewindEnabled) "On" else "Off") {
                        actions.toggleRewind()
                        revision++
                    },
                    MenuItem("Reset game") { actions.reset() },
                    MenuItem("Controls") { push(Page.Controls) },
                    MenuItem("Players") { push(Page.Players) },
                    MenuItem("Quit to library") { actions.quit() },
                )

            Page.Controls -> {
                val controllers = actions.controllers()
                buildList {
                    add(
                        MenuItem("On-screen controls", actions.touchMode.label) {
                            actions.cycleTouchMode()
                            revision++
                        }
                    )
                    if (controllers.isEmpty()) {
                        add(MenuItem("No controller connected", enabled = false))
                    }
                    controllers.forEach { device ->
                        add(
                            MenuItem("Buttons: ${device.name}", "Remap") {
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
                            MenuItem(name, actions.keyLabel(device, button.retro)) {
                                capture = Capture(device.id, device.name, button.retro, name)
                                notice = null
                            }
                        )
                    }
                    add(
                        MenuItem("Reset to default") {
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
                            )
                        )
                    }
                    add(
                        MenuItem("Swap players 1 and 2") {
                            actions.swapPlayers()
                            revision++
                        }
                    )
                }
            }

            Page.SaveState ->
                (1..STATE_SLOTS).map { slot ->
                    MenuItem("Slot $slot", slotDetail(slot)) { actions.saveState(slot) }
                }

            Page.LoadState ->
                (1..STATE_SLOTS).map { slot ->
                    MenuItem("Slot $slot", slotDetail(slot), enabled = actions.slotSavedAt(slot) != null) {
                        actions.loadState(slot)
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
        pages = pages + page
        selected = 0
        notice = null
        // Start on the first row that can be picked
        if (items().firstOrNull()?.enabled == false) move(1)
    }

    private fun deviceName(id: Int): String =
        actions.controllers().firstOrNull { it.id == id }?.name ?: "Controller"
}

