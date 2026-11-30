package com.yugentech.kasetto.game

import android.view.InputDevice
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
}

/** A button the menu is waiting for, for remapping. */
data class Capture(
    val deviceId: Int,
    val deviceName: String,
    val button: RetroButton,
    val systemLabel: String,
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
                is Page.Buttons -> "Buttons: ${deviceName(page.deviceId)}"
            }

    fun items(): List<MenuItem> {
        // Reading the revision makes the rows recompose when it changes
        if (revision < 0) return emptyList()
        return when (val page = pages.last()) {
            Page.Main ->
                listOf(
                    MenuItem("Resume") { actions.resume() },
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
                        add(
                            MenuItem(
                                "${system.label} ${button.label}",
                                actions.keyLabel(device, button),
                            ) {
                                capture = Capture(device.id, device.name, button, system.label)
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
        }
    }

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

@Composable
fun GameMenuOverlay(menu: GameMenu) {
    if (!menu.isOpen) return

    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                // Swallow taps on the dimmed game so they don't reach anything underneath
                .clickable(interactionSource = null, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.width(420.dp).padding(16.dp),
        ) {
            val capture = menu.capture
            if (capture != null) {
                CapturePrompt(capture, onCancel = { menu.cancelCapture() })
            } else {
                MenuPage(menu)
            }
        }
    }
}

@Composable
private fun MenuPage(menu: GameMenu) {
    val rows = menu.items()
    val listState = rememberLazyListState()
    LaunchedEffect(menu.selected) {
        if (rows.isNotEmpty()) listState.animateScrollToItem(menu.selected)
    }

    Column(modifier = Modifier.padding(vertical = 20.dp)) {
        Text(
            text = menu.title,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        menu.notice?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.padding(top = 8.dp))
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(rows) { index, item ->
                val isSelected = index == menu.selected
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier.fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected && item.enabled)
                                    MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent
                            )
                            .clickable(enabled = item.enabled) { menu.select(index) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    val color =
                        when {
                            !item.enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = color,
                        modifier = Modifier.weight(1f),
                    )
                    item.detail?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = color,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }
        Text(
            text = "D-pad: move  ·  A: select  ·  B: back",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp),
        )
    }
}

@Composable
private fun CapturePrompt(capture: Capture, onCancel: () -> Unit) {
    Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Press a button", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "on ${capture.deviceName} for ${capture.systemLabel} ${capture.button.label}",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        TextButton(onClick = onCancel, modifier = Modifier.padding(top = 12.dp)) {
            Text("Cancel")
        }
    }
}
