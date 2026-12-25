package com.yugentech.kasetto.game

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.yugentech.kasetto.ui.components.BuiltInScreen
import com.yugentech.kasetto.ui.components.ButtonStyle
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.Hairline
import com.yugentech.kasetto.ui.components.IconKey
import com.yugentech.kasetto.ui.components.KasettoToggle
import com.yugentech.kasetto.ui.components.PlayKey
import com.yugentech.kasetto.ui.components.ScaleSetting
import com.yugentech.kasetto.ui.components.SlabButton
import com.yugentech.kasetto.ui.components.nameStyle
import com.yugentech.kasetto.ui.components.needleMark
import com.yugentech.kasetto.ui.components.sunk
import com.yugentech.theme.LocalPalette

/**
 * The pause menu, over the whole screen in the game's colour: the game as you left it fading into
 * the page, the key to carry on, scales for speed and sound, the four things you're most likely
 * here for in a well, and the rest as rows. On its side, the top half sits on the left. A
 * controller moves through it too, which is when the picked item is marked and the footer says
 * what the buttons do. Everything it shows comes from [GameMenu].
 */
@Composable
fun GameMenuOverlay(menu: GameMenu, actions: GameMenuActions) {
    AnimatedVisibility(visible = menu.isOpen, enter = fadeIn(tween(150)), exit = fadeOut(tween(150))) {
        val palette = LocalPalette.current
        CompositionLocalProvider(LocalContentColor provides palette.ink) {
            BoxWithConstraints(
                Modifier.fillMaxSize()
                    .background(palette.base)
                    // Taps never reach the controls underneath
                    .clickable(interactionSource = null, indication = null) {}
                    .pointerInput(menu) {
                        // A finger anywhere puts the controller's marks away
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            menu.byController = false
                        }
                    }
            ) {
                val capture = menu.capture
                when {
                    capture != null -> CapturePrompt(capture, maxWidth, onCancel = { menu.cancelCapture() })
                    maxWidth > maxHeight -> WideMenu(menu, actions, maxWidth)
                    else -> UprightMenu(menu, actions, maxWidth)
                }
            }
        }
    }
}

private val cutoutSides = WindowInsetsSides.Horizontal

@Composable
private fun UprightMenu(menu: GameMenu, actions: GameMenuActions, width: Dp) {
    val scroll = key(menu.title) { rememberScrollState() }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(scroll)) {
            if (menu.isMain) {
                Box(Modifier.fillMaxWidth().height(290.dp)) {
                    PausedPicture(actions.pausedPicture, Modifier.fillMaxWidth().height(232.dp))
                    PausedHeading(menu, actions, width, Modifier.align(Alignment.BottomStart).padding(horizontal = Gutter.Page))
                }
                Spacer(Modifier.height(24.dp))
            } else {
                PageHeading(menu, width, Modifier.windowInsetsPadding(WindowInsets.displayCutout).padding(horizontal = Gutter.Page).padding(top = 8.dp, bottom = 16.dp))
            }
            MenuItems(menu)
            Spacer(Modifier.height(40.dp))
        }
        ControllerHints(menu)
    }
}

@Composable
private fun WideMenu(menu: GameMenu, actions: GameMenuActions, width: Dp) {
    val left = width * 0.42f
    val scroll = key(menu.title) { rememberScrollState() }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.width(left).fillMaxHeight()) {
            if (menu.isMain) {
                PausedPicture(actions.pausedPicture, Modifier.fillMaxWidth().fillMaxHeight(0.78f))
                PausedHeading(
                    menu,
                    actions,
                    left,
                    Modifier.align(Alignment.BottomStart)
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Start))
                        .padding(start = Gutter.Page, end = 4.dp, bottom = 26.dp),
                )
            } else {
                PageHeading(
                    menu,
                    left,
                    Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Start)).padding(start = Gutter.Page, end = 4.dp, top = 14.dp),
                )
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight().windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End))) {
            Column(Modifier.weight(1f).verticalScroll(scroll).padding(top = 24.dp, bottom = 24.dp)) { MenuItems(menu) }
            ControllerHints(menu)
        }
    }
}

/** The game as it was paused, fading down into the page. */
@Composable
private fun PausedPicture(picture: Bitmap?, modifier: Modifier) {
    val palette = LocalPalette.current
    Box(modifier) {
        if (picture != null) {
            val image = remember(picture) { picture.asImageBitmap() }
            Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(0f to palette.base.copy(alpha = 0.35f), 0.62f to palette.base.copy(alpha = 0.92f), 1f to palette.base))
        )
    }
}

/** "Paused", the game and how long you've played it (or what just happened), and the key back in. */
@Composable
private fun PausedHeading(menu: GameMenu, actions: GameMenuActions, width: Dp, modifier: Modifier) {
    val palette = LocalPalette.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text("Paused", style = nameStyle("Paused", width - 150.dp, max = 66f), color = palette.ink, maxLines = 1, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(10.dp))
            val notice = menu.notice
            Text(
                notice ?: "${actions.gameTitle}, ${actions.playedText}",
                style = MaterialTheme.typography.bodyLarge,
                color = if (notice != null) palette.accent else palette.pale,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val isPicked = menu.byController && menu.selected == 0
        Box(
            if (isPicked) Modifier.background(palette.ink, CircleShape).padding(4.dp) else Modifier.padding(4.dp)
        ) {
            PlayKey(onClick = { menu.select(0) }, contentDescription = "Keep playing")
        }
    }
}

/** The top of a page under the first: the way back, its name, and what just happened. */
@Composable
private fun PageHeading(menu: GameMenu, width: Dp, modifier: Modifier) {
    val palette = LocalPalette.current
    Column(modifier.fillMaxWidth()) {
        IconKey(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onClick = menu::back, modifier = Modifier.offset(x = (-11).dp))
        Spacer(Modifier.height(10.dp))
        Text(
            menu.title,
            style = nameStyle(menu.title, width - 40.dp, max = 48f),
            color = palette.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        menu.notice?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = MaterialTheme.typography.bodyLarge, color = palette.accent)
        }
    }
}

/** Everything on the page after the heading, line by line. */
@Composable
private fun MenuItems(menu: GameMenu) {
    val items = menu.items()
    val lines = menuLines(items)
    val page = Modifier.padding(horizontal = Gutter.Page)
    lines.forEachIndexed { index, line ->
        val before = lines.getOrNull(index - 1)?.let { items[it.first()] }
        val item = items[line.first()]
        when (item.kind) {
            // In the heading
            ItemKind.RESUME -> Unit
            ItemKind.DIAL -> {
                Selectable(menu, line.first()) { isPicked, bring ->
                    ScaleSetting(
                        label = item.label,
                        valueText = item.detail.orEmpty(),
                        stop = item.dial!!.stop,
                        stops = item.dial.stops,
                        onChange = item.dial.onChange,
                        filled = item.dial.filled,
                        marks = item.dial.marks,
                        modifier = bring.needleMark(isPicked, LocalPalette.current.accent).then(page).padding(vertical = 10.dp),
                    )
                }
                // Room before the well or the rows start
                if (lines.getOrNull(index + 1)?.let { items[it.first()].kind } != ItemKind.DIAL) Spacer(Modifier.height(14.dp))
            }
            ItemKind.CELL ->
                Column(Modifier.fillMaxWidth()) {
                    CellLine(menu, items, line, isFirst = before?.kind != ItemKind.CELL)
                    if (lines.getOrNull(index + 1)?.let { items[it.first()].kind } != ItemKind.CELL) Spacer(Modifier.height(8.dp))
                }
            ItemKind.SLOT ->
                Row(page.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    line.forEach { place -> Slot(menu, items[place], place, Modifier.weight(1f)) }
                    if (line.size == 1) Spacer(Modifier.weight(1f))
                }
            ItemKind.ROW ->
                Selectable(menu, line.first()) { isPicked, bring ->
                    MenuRow(item, isPicked, showLine = before?.kind == ItemKind.ROW, onClick = { menu.select(line.first()) }, modifier = bring)
                }
        }
    }
}

/** Tells an item whether a controller is on it, and scrolls it into view when one gets there. */
@Composable
private fun Selectable(menu: GameMenu, index: Int, content: @Composable (Boolean, Modifier) -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    val isPicked = menu.byController && menu.selected == index
    LaunchedEffect(isPicked) { if (isPicked) requester.bringIntoView() }
    content(isPicked, Modifier.bringIntoViewRequester(requester))
}

/** Two big squares of the well, a hairline between them. */
@Composable
private fun CellLine(menu: GameMenu, items: List<MenuItem>, line: List<Int>, isFirst: Boolean) {
    val palette = LocalPalette.current
    val line1 = palette.pale.copy(alpha = 0.2f)
    Column(Modifier.fillMaxWidth().then(if (isFirst) Modifier.sunk(RectangleShape) else Modifier.background(palette.sunk))) {
        if (!isFirst) Hairline()
        Row(Modifier.fillMaxWidth().height(92.dp)) {
            line.forEachIndexed { column, place ->
                val item = items[place]
                if (column > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(line1))
                Selectable(menu, place) { isPicked, bring ->
                    Column(
                        bring
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (isPicked) palette.raised else Color.Transparent)
                            .needleMark(isPicked, palette.accent)
                            .clickable(enabled = item.enabled, role = Role.Button) { menu.select(place) }
                            .alpha(if (item.enabled) 1f else 0.5f)
                            .padding(horizontal = Gutter.Page, vertical = 14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.label, style = MaterialTheme.typography.titleMedium, color = palette.ink, modifier = Modifier.weight(1f), maxLines = 1)
                            item.icon?.let { Icon(it, contentDescription = null, tint = palette.pale, modifier = Modifier.size(22.dp)) }
                        }
                        Text(item.detail.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = palette.pale, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** A save slot: a small set with the picture of the moment, or dark and empty. */
@Composable
private fun Slot(menu: GameMenu, item: MenuItem, place: Int, modifier: Modifier) {
    val palette = LocalPalette.current
    Selectable(menu, place) { isPicked, bring ->
        Column(
            modifier
                .then(bring)
                .alpha(if (item.enabled) 1f else 0.5f)
                .clickable(enabled = item.enabled, interactionSource = null, indication = null, role = Role.Button) { menu.select(place) }
        ) {
            BuiltInScreen(Modifier.fillMaxWidth().aspectRatio(1.2f), corner = 14.dp, surround = 7.dp) {
                if (item.picture != null) {
                    AsyncImage(
                        // The file's written again when the slot is, so its time tells the pictures apart
                        model =
                            coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                                .data(item.picture)
                                .memoryCacheKey("${item.picture.path}@${item.picture.lastModified()}")
                                .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(item.label, style = MaterialTheme.typography.titleSmall, color = if (isPicked) palette.accent else palette.ink)
            Text(item.detail.orEmpty(), style = MaterialTheme.typography.bodySmall, color = palette.pale, maxLines = 1)
        }
    }
}

@Composable
private fun MenuRow(item: MenuItem, isPicked: Boolean, showLine: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val palette = LocalPalette.current
    val color = if (item.destructive) MaterialTheme.colorScheme.error else palette.ink
    Column(
        modifier
            .fillMaxWidth()
            .background(if (isPicked) palette.raised else Color.Transparent)
            .needleMark(isPicked, palette.accent)
            .clickable(enabled = item.enabled, role = if (item.checked != null) Role.Switch else Role.Button, onClick = onClick)
            .padding(horizontal = Gutter.Page)
    ) {
        if (showLine) Hairline()
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).alpha(if (item.enabled) 1f else 0.6f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item.icon?.let {
                Icon(it, contentDescription = null, tint = if (item.destructive) color else palette.pale, modifier = Modifier.size(22.dp))
            }
            if (item.checked != null) {
                Column(Modifier.weight(1f)) {
                    Text(item.label, style = MaterialTheme.typography.titleMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    item.detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.pale, maxLines = 1) }
                }
                KasettoToggle(checked = item.checked, onCheckedChange = null)
            } else {
                Text(
                    item.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                item.detail?.let {
                    Text(it, style = MaterialTheme.typography.bodyLarge, color = palette.pale, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 180.dp))
                }
            }
        }
    }
}

/** What the pad's buttons do here, while one's being used. */
@Composable
private fun ControllerHints(menu: GameMenu) {
    val palette = LocalPalette.current
    AnimatedVisibility(menu.byController) {
        Column(Modifier.fillMaxWidth().background(palette.base)) {
            Hairline()
            Row(Modifier.padding(horizontal = Gutter.Page, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                listOf("A" to "Pick", "B" to "Back", "D-pad" to "Move").forEach { (button, does) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(button, style = MaterialTheme.typography.labelLarge, color = palette.ink)
                        Text(does, style = MaterialTheme.typography.bodyMedium, color = palette.pale)
                    }
                }
            }
        }
    }
}

@Composable
private fun CapturePrompt(capture: Capture, width: Dp, onCancel: () -> Unit) {
    val palette = LocalPalette.current
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout.only(cutoutSides)).padding(Gutter.Page),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Press a button", style = nameStyle("Press a", minOf(width - 40.dp, 420.dp), max = 66f), color = palette.ink)
        Spacer(Modifier.height(14.dp))
        Text("It'll be ${capture.buttonName} on ${capture.deviceName}.", style = MaterialTheme.typography.bodyLarge, color = palette.pale)
        Spacer(Modifier.height(28.dp))
        SlabButton("Cancel", onCancel, style = ButtonStyle.Secondary)
    }
}
