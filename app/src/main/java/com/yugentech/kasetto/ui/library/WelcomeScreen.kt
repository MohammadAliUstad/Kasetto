package com.yugentech.kasetto.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.IconKey
import com.yugentech.kasetto.ui.components.KasettoType
import com.yugentech.kasetto.ui.components.PlayKey
import com.yugentech.kasetto.ui.components.StatusBarIcons
import com.yugentech.kasetto.ui.components.nameStyle

// The first page is ochre whatever the look, with a brown of the same colour for ink
private val Top = Color(0xFFB97C26)
private val TopLow = Color(0xFFC98A30)
private val Deck = Color(0xFFE0A44C)
private val DeckLow = Color(0xFFD59539)
private val Edge = Color(0xFFF6D090)
private val Brown = Color(0xFF231302)
private val Shell = Color(0xFF3F260B)
private val ShellLight = Color(0xFF4A2D0E)
private val ShellDark = Color(0xFF2C1905)

/**
 * What an empty library shows: a cartridge going into its slot, and one key to choose the folder
 * your games are in. Settings stays reachable, for restoring a backup.
 */
@Composable
fun WelcomeScreen(
    isBusy: Boolean,
    /** Folders added that turned out to have no games in them. */
    emptyFolders: List<String>,
    onChooseFolder: () -> Unit,
    onAddGame: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarIcons(dark = true)
    val (title, message) =
        when {
            isBusy -> "Having\na look" to "Going through the folder for games. A big one can take a minute."
            emptyFolders.isNotEmpty() ->
                "No games\nin there" to "Nothing in ${emptyFolders.joinToString(" or ")} is a game Kasetto plays. Try another folder."
            else -> "Put a\ngame in" to "Choose the folder your games are in. They'll be ready to play in a moment."
        }
    BoxWithConstraints(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Deck, DeckLow)))) {
        val slotTop = (maxHeight * 0.36f).coerceAtMost(320.dp)
        val room = maxWidth - Gutter.Page * 2
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Canvas(Modifier.fillMaxWidth().height(slotTop + 12.dp)) { drawCartridgeInSlot(slotTop.toPx()) }
            Column(Modifier.padding(horizontal = Gutter.Page).padding(top = 40.dp)) {
                Text(title, style = nameStyle(title.substringBefore('\n').ifEmpty { title }, room, max = 84f).copy(lineHeight = 0.92.em), color = Brown)
                Spacer(Modifier.height(24.dp))
                Text(message, style = MaterialTheme.typography.titleLarge.copy(fontFamily = MaterialTheme.typography.bodyLarge.fontFamily, letterSpacing = 0.em), color = Brown, modifier = Modifier.widthIn(max = 360.dp))
                // Room for the key when the page has to scroll
                Spacer(Modifier.height(170.dp))
            }
        }
        IconKey(
            Icons.Rounded.Settings,
            "Settings",
            onSettings,
            Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 9.dp, top = 4.dp),
            tint = Brown,
        )
        Row(
            Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(DeckLow)
                .navigationBarsPadding()
                .padding(start = Gutter.Page, end = Gutter.Page, bottom = 20.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Choose folder", style = KasettoType.sectionTitle, color = Brown)
                Box(
                    Modifier.height(48.dp).clickable(interactionSource = null, indication = null, role = Role.Button, enabled = !isBusy, onClick = onAddGame),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text("or add one game", style = MaterialTheme.typography.bodyLarge.copy(textDecoration = TextDecoration.Underline), color = Brown)
                }
            }
            PlayKey(
                onClick = { if (!isBusy) onChooseFolder() },
                contentDescription = "Choose folder",
                icon = Icons.Rounded.Folder,
                top = ShellLight,
                bottom = Brown,
                tint = Edge,
            )
        }
    }
}

/** A cartridge three quarters of the way into the machine, lit from above. */
private fun DrawScope.drawCartridgeInSlot(slotTop: Float) {
    drawRect(Brush.verticalGradient(listOf(Top, TopLow), endY = slotTop), size = Size(size.width, slotTop))

    val width = minOf(size.width * 0.68f, slotTop * 0.98f)
    val left = (size.width - width) / 2
    val top = slotTop * 0.24f
    val corner = CornerRadius(14.dp.toPx())
    val body = Path().apply { addRoundRect(RoundRect(Rect(left, top, left + width, slotTop + corner.y * 2), corner)) }
    clipRect(bottom = slotTop) {
        drawPath(body, Brush.horizontalGradient(0f to ShellDark, 0.1f to ShellLight, 0.88f to Shell, 1f to ShellDark, startX = left, endX = left + width))
        clipPath(body) {
            drawRect(Edge.copy(alpha = 0.45f), Offset(left, top), Size(width, 1.5.dp.toPx()))
            // Grip ridges
            val pad = width * 0.06f
            val gap = 4.dp.toPx()
            val count = 17
            val ridge = (width - pad * 2 - gap * (count - 1)) / count
            repeat(count) { i ->
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color(0xFF1C0F02), Color(0xFF543410)), startY = top + pad, endY = top + pad + 16.dp.toPx()),
                    Offset(left + pad + i * (ridge + gap), top + pad),
                    Size(ridge, 16.dp.toPx()),
                    CornerRadius(2.dp.toPx()),
                )
            }
            // The label: the tuning scale on a dark sticker
            val labelTop = top + pad + 32.dp.toPx()
            val label = Rect(left + pad, labelTop, left + width - pad, slotTop + corner.y)
            drawRoundRect(Color(0xFF12302A), label.topLeft, label.size, CornerRadius(7.dp.toPx()))
            val ticks = 33
            val floor = labelTop + (slotTop - labelTop) * 0.72f
            repeat(ticks) { i ->
                val x = label.left + label.width * (i + 0.5f) / ticks
                val tall = i % 4 == 0
                val height = (slotTop - labelTop) * if (tall) 0.34f else 0.18f
                drawRect(Color(0xFFA9CDBF).copy(alpha = if (tall) 0.9f else 0.5f), Offset(x, floor - height), Size(1.5.dp.toPx(), height))
            }
            val needle = label.left + label.width * 0.64f
            drawRect(Color(0xFFFF6B47), Offset(needle, labelTop + (slotTop - labelTop) * 0.2f), Size(3.dp.toPx(), floor - labelTop - (slotTop - labelTop) * 0.2f))
        }
    }

    // The slot's near edge
    drawRect(Edge, Offset(0f, slotTop), Size(size.width, 1.dp.toPx()))
    drawRoundRect(Color(0xFF1A0D01), Offset(left - 14.dp.toPx(), slotTop), Size(width + 28.dp.toPx(), 9.dp.toPx()), CornerRadius(4.dp.toPx()))
}
