package com.yugentech.kasetto.game

import android.graphics.Bitmap
import android.text.format.DateUtils
import android.view.InputDevice
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ControlCamera
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.input.RetroButton
import com.yugentech.kasetto.library.Cheat
import java.io.File

/** When the on-screen controls show. */
enum class TouchMode(val label: String) {
    AUTO("Auto"),
    ALWAYS("Always"),
    OFF("Off");

    fun next(): TouchMode = entries[(ordinal + 1) % entries.size]
}

/** What the menu needs from the game screen. */
interface GameMenuActions {
    /** The game's name and how long it's been played in all, for the top of the menu. */
    val gameTitle: String

    val playedText: String

    /** The game as it looked when it was paused, or null until it's been copied. */
    val pausedPicture: Bitmap?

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

    /** A picture of the game when the slot was saved. */
    fun slotPicture(slot: Int): File?

    /** The on-screen controls' size and strength, the screen's direction and rumble. */
    val playOptions: PlayOptions

    fun updatePlayOptions(change: (PlayOptions) -> PlayOptions)

    val cheats: List<Cheat>

    fun toggleCheat(index: Int)

    /** How loud the game is, in percent; 0 is off. */
    val volume: Int

    fun changeVolume(percent: Int)

    /** Times normal speed, 1 to [GameSession.MAX_SPEED]. */
    val speed: Int

    fun changeSpeed(to: Int)

    val filterLabel: String

    fun cycleFilter()

    /** E.g. "1 frame". */
    val runAheadLabel: String

    fun cycleRunAhead()

    val rewindEnabled: Boolean

    fun toggleRewind()
}

const val STATE_SLOTS = 4

/** How far one stop of the sound scale turns it, in percent. */
private const val VOLUME_STEP = 5

/** A button the menu is waiting for, for remapping. */
data class Capture(
    val deviceId: Int,
    val deviceName: String,
    val button: RetroButton,
    /** E.g. "Genesis C". */
    val buttonName: String,
)

/** How an item in the menu is drawn, and how a controller moves through it. */
enum class ItemKind {
    /** The play key: carries on with the game. */
    RESUME,
    /** A scale: left and right move it. */
    DIAL,
    /** A big square, two to a line. */
    CELL,
    /** A save state's picture, two to a line. */
    SLOT,
    ROW,
}

/** A [ItemKind.DIAL]'s scale: where it stands among its stops, and what's written under them. */
data class Dial(
    val stop: Int,
    val stops: Int,
    val marks: List<String> = emptyList(),
    val filled: Boolean = false,
    val onChange: (Int) -> Unit,
)

/**
 * Something in the menu to pick. [icon] leads it; [destructive] rows (leaving without saving) show
 * in the error colour; a row that's on or off has [checked].
 */
data class MenuItem(
    val label: String,
    val detail: String? = null,
    val enabled: Boolean = true,
    val icon: ImageVector? = null,
    val destructive: Boolean = false,
    val kind: ItemKind = ItemKind.ROW,
    val checked: Boolean? = null,
    val dial: Dial? = null,
    /** A save state's screenshot. */
    val picture: File? = null,
    val onSelect: () -> Unit = {},
)

/**
 * The items as they sit on the page: cells and slots pair up, everything else has a line to
 * itself. Each line is the places of its items in [items].
 */
internal fun menuLines(items: List<MenuItem>): List<List<Int>> {
    val lines = mutableListOf<List<Int>>()
    var index = 0
    while (index < items.size) {
        val kind = items[index].kind
        val pairs = kind == ItemKind.CELL || kind == ItemKind.SLOT
        lines += if (pairs && items.getOrNull(index + 1)?.kind == kind) listOf(index, index + 1) else listOf(index)
        index += lines.last().size
    }
    return lines
}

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

        data object Cheats : Page
    }

    var isOpen by mutableStateOf(false)
        private set

    var notice by mutableStateOf<String?>(null)
        private set

    var capture by mutableStateOf<Capture?>(null)
        private set

    var selected by mutableIntStateOf(0)
        private set

    /** True while a controller is moving through the menu, which is when the selection shows. */
    var byController by mutableStateOf(false)

    /** Whether this is the first page, under the picture of the game. */
    val isMain: Boolean
        get() = pages.last() == Page.Main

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

    /** Up (-1) or down (1) a line, staying in the same column of a pair, round past the ends. */
    fun move(delta: Int) {
        val rows = items()
        val lines = menuLines(rows)
        if (lines.isEmpty()) return
        val from = lines.indexOfFirst { selected in it }.coerceAtLeast(0)
        val column = lines[from].indexOf(selected).coerceAtLeast(0)
        var line = from
        repeat(lines.size) {
            line = (line + delta).mod(lines.size)
            val places = lines[line]
            val next = places.getOrNull(column)?.takeIf { rows[it].enabled } ?: places.firstOrNull { rows[it].enabled }
            if (next != null) {
                selected = next
                return
            }
        }
    }

    /** Left (-1) or right (1): along a scale, or across a pair. */
    fun nudge(delta: Int) {
        val rows = items()
        val dial = rows.getOrNull(selected)?.dial
        if (dial != null) {
            val stop = (dial.stop + delta).coerceIn(0, dial.stops - 1)
            if (stop != dial.stop) dial.onChange(stop)
            return
        }
        val line = menuLines(rows).firstOrNull { selected in it } ?: return
        line.getOrNull(line.indexOf(selected) + delta)?.takeIf { rows[it].enabled }?.let { selected = it }
    }

    fun confirm() {
        items().getOrNull(selected)?.takeIf { it.enabled }?.onSelect?.invoke()
    }

    /** A tap on the item at [index]. */
    fun select(index: Int) {
        byController = false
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
                Page.SaveState -> "Save"
                Page.LoadState -> "Load"
                Page.Discs -> "Change disc"
                Page.Cheats -> "Cheats"
                is Page.Buttons -> deviceName(page.deviceId)
            }

    fun items(): List<MenuItem> {
        // Reading the revision makes the rows recompose when it changes
        if (revision < 0) return emptyList()
        return when (val page = pages.last()) {
            Page.Main ->
                buildList {
                    add(MenuItem("Keep playing", icon = Icons.Rounded.PlayArrow, kind = ItemKind.RESUME) { actions.resume() })
                    add(
                        MenuItem(
                            "Speed",
                            "${actions.speed}x",
                            kind = ItemKind.DIAL,
                            dial =
                                Dial(actions.speed - 1, GameSession.MAX_SPEED, marks = (1..GameSession.MAX_SPEED).map { "${it}x" }) {
                                    actions.changeSpeed(it + 1)
                                    revision++
                                },
                        )
                    )
                    add(
                        MenuItem(
                            "Sound",
                            if (actions.volume == 0) "Off" else "${actions.volume}%",
                            kind = ItemKind.DIAL,
                            dial =
                                Dial(actions.volume / VOLUME_STEP, 100 / VOLUME_STEP + 1, filled = true) {
                                    actions.changeVolume(it * VOLUME_STEP)
                                    revision++
                                },
                        )
                    )

                    val saved = (1..STATE_SLOTS).mapNotNull { slot -> actions.slotSavedAt(slot)?.let { slot to it } }
                    add(
                        MenuItem(
                            "Save",
                            if (saved.size < STATE_SLOTS) "${STATE_SLOTS - saved.size} of $STATE_SLOTS slots free" else "All slots used",
                            icon = Icons.Rounded.Save,
                            kind = ItemKind.CELL,
                        ) {
                            push(Page.SaveState)
                        }
                    )
                    add(
                        MenuItem(
                            "Load",
                            saved.maxByOrNull { it.second }?.let { slotDetail(it.first) } ?: "Nothing saved",
                            enabled = saved.isNotEmpty(),
                            icon = Icons.Rounded.Restore,
                            kind = ItemKind.CELL,
                        ) {
                            push(Page.LoadState)
                        }
                    )
                    val cheatsOn = actions.cheats.count { it.enabled }
                    add(
                        MenuItem(
                            "Cheats",
                            when {
                                cheatsOn > 0 -> "$cheatsOn on"
                                actions.cheats.isEmpty() -> "None added"
                                else -> "All off"
                            },
                            icon = Icons.Rounded.AutoFixHigh,
                            kind = ItemKind.CELL,
                        ) {
                            push(Page.Cheats)
                        }
                    )
                    add(
                        MenuItem("Picture", actions.filterLabel, icon = Icons.Rounded.Tv, kind = ItemKind.CELL) {
                            actions.cycleFilter()
                            revision++
                        }
                    )

                    add(MenuItem("Save and leave", icon = Icons.AutoMirrored.Rounded.ExitToApp) { actions.saveAndExit() })
                    // Only for games on more than one disc
                    if (actions.discCount > 1) {
                        add(
                            MenuItem("Change disc", "${actions.currentDisc + 1} of ${actions.discCount}", icon = Icons.Rounded.Album) {
                                push(Page.Discs)
                            }
                        )
                    }
                    add(MenuItem("Controls", icon = Icons.Rounded.Gamepad) { push(Page.Controls) })
                    add(MenuItem("Players", icon = Icons.Rounded.Group) { push(Page.Players) })
                    add(
                        MenuItem("Hold the phone", actions.playOptions.screen.label, icon = Icons.Rounded.ScreenRotation) {
                            actions.updatePlayOptions { it.copy(screen = it.screen.next()) }
                        }
                    )
                    // On PlayStation L2 is the game's own, so rewind is Select + L2 there
                    add(
                        MenuItem(
                            "Rewind",
                            if (system.usesL2R2) "Select + L2 on a controller" else "L2 on a controller",
                            icon = Icons.Rounded.FastRewind,
                            checked = actions.rewindEnabled,
                        ) {
                            actions.toggleRewind()
                            revision++
                        }
                    )
                    add(
                        MenuItem("Quicker buttons (run-ahead)", actions.runAheadLabel, icon = Icons.Rounded.Bolt) {
                            actions.cycleRunAhead()
                            revision++
                        }
                    )
                    add(MenuItem("Restart the game", icon = Icons.Rounded.RestartAlt) { actions.reset() })
                    add(MenuItem("Leave without saving", icon = Icons.Rounded.Close, destructive = true) { actions.quit() })
                }

            Page.Controls -> {
                val controllers = actions.controllers()
                buildList {
                    add(
                        MenuItem("Touch controls", actions.touchMode.label, icon = Icons.Rounded.TouchApp) {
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
                    val options = actions.playOptions
                    add(
                        MenuItem(
                            "Button size",
                            options.size.label,
                            kind = ItemKind.DIAL,
                            dial =
                                Dial(options.size.ordinal, ControlsSize.entries.size) { stop ->
                                    actions.updatePlayOptions { it.copy(size = ControlsSize.entries[stop]) }
                                },
                        )
                    )
                    add(
                        MenuItem(
                            "Button strength",
                            "${options.strength}%",
                            kind = ItemKind.DIAL,
                            dial =
                                Dial((options.strength - MIN_STRENGTH) / 5, (100 - MIN_STRENGTH) / 5 + 1, filled = true) { stop ->
                                    actions.updatePlayOptions { it.copy(strength = MIN_STRENGTH + stop * 5) }
                                },
                        )
                    )
                    // Only the PlayStation's pad has sticks
                    if (system.hasSticks) {
                        add(
                            MenuItem(
                                "Left pad",
                                if (options.touchStick) "Analog stick" else "D-pad",
                                icon = Icons.Rounded.ControlCamera,
                            ) {
                                actions.updatePlayOptions { it.copy(touchStick = !it.touchStick) }
                            }
                        )
                    }
                    add(
                        MenuItem("Rumble", icon = Icons.Rounded.Vibration, checked = options.rumble) {
                            actions.updatePlayOptions { it.copy(rumble = !it.rumble) }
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
                    MenuItem("Slot $slot", slotDetail(slot), kind = ItemKind.SLOT, picture = actions.slotPicture(slot)) {
                        actions.saveState(slot)
                    }
                }

            Page.LoadState ->
                (1..STATE_SLOTS).map { slot ->
                    MenuItem(
                        "Slot $slot",
                        slotDetail(slot),
                        enabled = actions.slotSavedAt(slot) != null,
                        kind = ItemKind.SLOT,
                        picture = actions.slotPicture(slot),
                    ) {
                        actions.loadState(slot)
                    }
                }

            Page.Cheats ->
                actions.cheats
                    .mapIndexed { index, cheat ->
                        MenuItem(cheat.name, icon = Icons.Rounded.AutoFixHigh, checked = cheat.enabled) {
                            actions.toggleCheat(index)
                            revision++
                        }
                    }
                    .ifEmpty {
                        listOf(
                            MenuItem(
                                "Add them on the game's page",
                                enabled = false,
                                icon = Icons.Rounded.AutoFixHigh,
                            )
                        )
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

    private fun slotDetail(slot: Int): String =
        actions.slotSavedAt(slot)?.let {
            if (System.currentTimeMillis() - it < DateUtils.MINUTE_IN_MILLIS) "Just now"
            else DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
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
