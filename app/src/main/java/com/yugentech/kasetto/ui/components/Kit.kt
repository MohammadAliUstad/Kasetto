package com.yugentech.kasetto.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yugentech.theme.FunnelDisplay
import com.yugentech.theme.LocalPalette
import com.yugentech.theme.OnVermilion
import com.yugentech.theme.VermilionBottom
import com.yugentech.theme.VermilionTop

/*
 * Kasetto's own controls, in place of Material's. They're parts of one case: keys stand up from
 * it, wells are sunk into it, and light comes from above. Colours come from the palette in use.
 */

/** Funnel Display at the sizes the screens share. Smaller text uses MaterialTheme.typography. */
object KasettoType {
    /** A game's name, set large. [nameSize] picks the size for a given name. */
    val name = TextStyle(fontFamily = FunnelDisplay, fontWeight = FontWeight.Medium, fontSize = 74.sp, lineHeight = 0.96.em, letterSpacing = (-0.045).em)

    /** A screen's title. */
    val pageTitle = name.copy(fontSize = 48.sp)

    /** A sheet's or dialog's title, and a big number. */
    val blockTitle = name.copy(fontSize = 30.sp, lineHeight = 32.sp, letterSpacing = (-0.035).em)

    /** A section's heading. */
    val sectionTitle = name.copy(fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = (-0.03).em)

    /** A game's name in a list. */
    val rowTitle = name.copy(fontSize = 27.sp, lineHeight = 32.sp, letterSpacing = (-0.03).em)
}

// region Surfaces

/** A line of light along the top edge of something raised, or the lower lip of something sunk. */
private fun Modifier.lit(shape: Shape, color: Color): Modifier =
    innerShadow(shape, Shadow(radius = 0.dp, color = color, offset = DpOffset(0.dp, 1.dp)))

/** Raised from the case: buttons, slabs. */
@Composable
fun Modifier.raised(shape: Shape = KasettoShapes.Key): Modifier {
    val palette = LocalPalette.current
    return clip(shape)
        .background(palette.raised)
        .lit(shape, if (palette.isLight) Color.White.copy(alpha = 0.7f) else palette.pale.copy(alpha = 0.32f))
}

/** Sunk into the case: the tuner, wells, fields. */
@Composable
fun Modifier.sunk(shape: Shape = KasettoShapes.Key): Modifier {
    val palette = LocalPalette.current
    return clip(shape)
        .background(palette.sunk)
        .innerShadow(
            shape,
            Shadow(radius = 5.dp, color = Color.Black.copy(alpha = if (palette.isLight) 0.18f else 0.45f), offset = DpOffset(0.dp, 2.dp)),
        )
}

/** A hairline in the palette's pale. */
@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LocalPalette.current.pale.copy(alpha = 0.2f)))
}

// endregion

// region Keys

/**
 * The one thing to do on a screen: a round vermilion key, the same wherever it is. It plays
 * unless given another [icon].
 */
@Composable
fun PlayKey(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    icon: ImageVector = Icons.Rounded.PlayArrow,
    top: Color = VermilionTop,
    bottom: Color = VermilionBottom,
    tint: Color = OnVermilion,
) {
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(size)
            .pressScale(source, pressedScale = 0.94f)
            .dropShadow(CircleShape, Shadow(radius = 20.dp, color = Color.Black.copy(alpha = 0.28f), offset = DpOffset(0.dp, 9.dp)))
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .innerShadow(CircleShape, Shadow(radius = 0.5.dp, color = Color.White.copy(alpha = 0.5f), offset = DpOffset(0.dp, 1.5.dp)))
            .innerShadow(CircleShape, Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.22f), offset = DpOffset(0.dp, (-2).dp)))
            .clickable(interactionSource = source, indication = null, role = Role.Button) {
                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                onClick()
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.44f))
    }
}

enum class ButtonStyle {
    /** Vermilion: the one thing to do. */
    Primary,
    /** A raised slab: an action beside or under the main one. */
    Secondary,
    /** Just the label. */
    Quiet,
    /** For removing things. */
    Destructive,
}

/** The app's button: a slab with small corners, its label in the middle. */
@Composable
fun SlabButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    size: ControlSize = ControlSize.Medium,
    contentColor: Color? = null,
) {
    val colors = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val shape = KasettoShapes.Key
    val surface =
        when (style) {
            ButtonStyle.Primary ->
                Modifier.clip(shape)
                    .background(Brush.verticalGradient(listOf(VermilionTop, VermilionBottom)))
                    .lit(shape, Color.White.copy(alpha = 0.45f))
            ButtonStyle.Secondary -> Modifier.raised(shape)
            ButtonStyle.Quiet -> Modifier.clip(shape)
            ButtonStyle.Destructive -> Modifier.clip(shape).background(colors.error).lit(shape, Color.White.copy(alpha = 0.3f))
        }
    val content =
        contentColor
            ?: when (style) {
                ButtonStyle.Primary -> OnVermilion
                ButtonStyle.Destructive -> colors.onError
                else -> colors.onSurface
            }
    Row(
        modifier
            .height(size.height)
            .alpha(if (enabled) 1f else 0.45f)
            .pressScale(source)
            .then(surface)
            .clickable(enabled = enabled, interactionSource = source, indication = null, role = Role.Button) {
                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                onClick()
            }
            .padding(horizontal = if (size == ControlSize.Small) 14.dp else 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(9.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** An icon to press, with nothing round it. */
@Composable
fun IconKey(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = ControlSize.Medium.height,
    tint: Color = LocalPalette.current.ink,
    enabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.4f)
            .pressScale(source, pressedScale = 0.88f)
            .clickable(enabled = enabled, interactionSource = source, indication = null, role = Role.Button) {
                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                onClick()
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
    }
}

// endregion

// region Choosing

/** Kasetto's switch: a square-cornered slot with a key that slides across, vermilion when on. */
@Composable
fun KasettoToggle(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = LocalPalette.current
    val key by animateColorAsState(if (checked) VermilionBottom else palette.pale.copy(alpha = 0.55f), tween(160), label = "toggleKey")
    val offset by animateDpAsState(if (checked) 28.dp else 0.dp, tween(180), label = "toggleOffset")
    Box(
        modifier
            .then(
                if (onCheckedChange == null) Modifier
                else
                    Modifier.clickable(
                        enabled = enabled,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Switch,
                    ) {
                        onCheckedChange(!checked)
                    }
            )
            .size(width = 60.dp, height = 30.dp)
            .sunk(KasettoShapes.Key)
            .padding(3.dp)
    ) {
        val shape = KasettoShapes.Small
        Box(
            Modifier.offset(x = offset)
                .size(width = 26.dp, height = 24.dp)
                .clip(shape)
                .background(key)
                .lit(shape, Color.White.copy(alpha = 0.4f))
        )
    }
}

/** A few choices side by side in a well, the picked one a raised key. */
@Composable
fun <T> Segments(
    choices: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val haptic = LocalHapticFeedback.current
    Row(modifier.fillMaxWidth().height(ControlSize.Medium.height).sunk().padding(4.dp)) {
        choices.forEach { choice ->
            val isPicked = choice == selected
            Box(
                Modifier.weight(1f)
                    .fillMaxHeight()
                    .then(if (isPicked) Modifier.raised(KasettoShapes.Small) else Modifier)
                    .selectable(
                        selected = isPicked,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.RadioButton,
                    ) {
                        if (!isPicked) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(choice)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(choice),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isPicked) palette.ink else palette.pale,
                    maxLines = 1,
                )
            }
        }
    }
}

/** One of a row of words to pick from, vermilion when picked, with how many it holds beside it. */
@Composable
fun WordChoice(label: String, count: Int?, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val haptic = LocalHapticFeedback.current
    val color by animateColorAsState(if (selected) palette.accent else palette.pale, label = "wordChoice")
    Row(
        modifier
            .height(ControlSize.Medium.height)
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
        if (count != null) Text("$count", style = MaterialTheme.typography.labelSmall, color = color)
    }
}

/** A ring round a picked swatch, standing off it by a gap of the page's colour. */
fun Modifier.pickedRing(isPicked: Boolean, accent: Color, idle: Color, shape: Shape = KasettoShapes.Key): Modifier =
    border(if (isPicked) 2.dp else 1.dp, if (isPicked) accent else idle, shape).padding(if (isPicked) 4.dp else 1.dp)

// endregion

// region Facts and headings

/** Up to three facts in a row under a hairline: "22 m" over "played". */
@Composable
fun Facts(facts: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Column(modifier.fillMaxWidth()) {
        Hairline()
        Row(Modifier.padding(top = 13.dp)) {
            facts.forEach { (value, what) ->
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    Text(value, style = MaterialTheme.typography.titleMedium, color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(what, style = MaterialTheme.typography.bodySmall, color = palette.pale, maxLines = 1)
                }
            }
        }
    }
}

/** The top of a screen opened from somewhere: back, then a big title. */
@Composable
fun ScreenHeader(title: String, subtitle: String?, onBack: (() -> Unit)?, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Column(modifier.fillMaxWidth().statusBarsPadding().padding(start = Gutter.Page, end = Gutter.Page, top = 4.dp, bottom = 16.dp)) {
        if (onBack != null) {
            // The arrow lines up with the title, its touch area reaching out to the edge
            IconKey(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, Modifier.offset(x = (-11).dp))
            Spacer(Modifier.height(14.dp))
        }
        Text(title, style = KasettoType.pageTitle, color = palette.ink, modifier = Modifier.semantics { heading() })
        if (subtitle != null) {
            Spacer(Modifier.height(8.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = palette.pale)
        }
    }
}

/** A thin vermilion bar down the left of a row, for the one a controller is on. */
fun Modifier.needleMark(show: Boolean, color: Color): Modifier =
    if (!show) this
    else drawBehind { drawRect(color, topLeft = Offset.Zero, size = size.copy(width = 3.dp.toPx())) }

// endregion
