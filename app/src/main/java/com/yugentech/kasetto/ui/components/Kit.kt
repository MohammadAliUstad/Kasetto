package com.yugentech.kasetto.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.theme.AppColorSchemes
import com.yugentech.theme.BowlbyOne
import com.yugentech.theme.Bricolage
import com.yugentech.theme.LocalThemeReveal
import com.yugentech.theme.SLOW_FADE_MS
import com.yugentech.theme.models.ThemeConfiguration
import com.yugentech.theme.models.ThemeMode

/*
 * Kasetto's own controls, in place of Material's: pill buttons, round icon buttons, tags, a
 * toggle, page titles and hairlines. Flat colour, full-round shapes, a little squash when pressed.
 * Sizes and shapes come from Tokens.kt.
 */

/**
 * The design language's type. Bowlby One for game names set like posters, Bricolage for
 * headlines and titles, the app font for everything smaller. Screens use these and
 * MaterialTheme.typography, never a TextStyle of their own.
 */
object KasettoType {
    /** A game's name as a poster, huge and chunky, uppercase at the call site. */
    val poster = TextStyle(fontFamily = BowlbyOne, fontSize = 48.sp, lineHeight = 44.sp, letterSpacing = (-1).sp)

    /** Big light headlines: "You played 6 h this week". */
    val headline = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.Light, fontSize = 40.sp, lineHeight = 41.sp, letterSpacing = (-1).sp)

    /** A tab's or screen's title. */
    val pageTitle = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.SemiBold, fontSize = 38.sp, lineHeight = 40.sp, letterSpacing = (-1).sp)

    /** A block's, sheet's or dialog's title, and a big number in a block. */
    val blockTitle = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 30.sp, letterSpacing = (-0.5).sp)

    /** A section's or shelf's heading. */
    val sectionTitle = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 26.sp)

    /** The name on a card or tile. */
    val cardTitle = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp)

    /** A small label over a block's content, uppercase at the call site: "YOUR SHELF". */
    val eyebrow = TextStyle(fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 1.sp)

    /** A button's label. */
    val button = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp)
}

/** The language's blocks: big rounded slabs of brand colour, each with its own ink. */
enum class BlockColor(val fill: Color, val ink: Color, val accent: Color) {
    /** Deep green with lime, from the game of the day. */
    Forest(AppColorSchemes.Forest, AppColorSchemes.Cream, AppColorSchemes.Lime),
    /** Smoky red with flame, from the week. */
    Ember(Color(0xFF3A0F0C), Color(0xFFFFF1EE), Color(0xFFFF6A1A)),
    /** Blossom pink with ink, from the welcome. */
    Blossom(Color(0xFFE89BF0), AppColorSchemes.Ink, AppColorSchemes.Ink),
    /** Lime with ink. */
    Lime(AppColorSchemes.Lime, AppColorSchemes.Ink, AppColorSchemes.Forest),
    /** Flame with white. */
    Flame(AppColorSchemes.Flame, Color.White, Color.White),
}

/** A colour block: a rounded slab of [color], the same in light and dark. */
@Composable
fun ColorBlock(
    color: BlockColor,
    modifier: Modifier = Modifier,
    contentPadding: Dp = BlockPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.clip(KasettoShapes.Block).background(color.fill).padding(contentPadding),
        content = content,
    )
}

/**
 * A number and what it counts, as blocks show them: "12 / Played", with [art] beside it when
 * the number has one (a flame for a streak). [artDimmed] greys the art out, for a streak of 0.
 */
@Composable
fun BlockStat(
    value: String,
    label: String,
    ink: Color,
    modifier: Modifier = Modifier,
    art: GameArt? = null,
    artDimmed: Boolean = false,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (art != null) {
            ArtImage(art, size = 40.dp, modifier = Modifier.alpha(if (artDimmed) 0.35f else 1f))
            Spacer(Modifier.width(10.dp))
        }
        Column {
            Text(value, style = KasettoType.blockTitle, color = ink)
            Text(label, style = MaterialTheme.typography.labelLarge, color = ink.copy(alpha = 0.75f))
        }
    }
}

/** A soft fill for quiet controls: the text colour, barely there. */
@Composable
fun softFill(): Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)

enum class PillStyle {
    /** Flame: the one thing to do. */
    Primary,
    /** A soft fill: an action beside or under the main one. */
    Secondary,
    /** Just the label. */
    Quiet,
    /** A ring in the label's colour, for a second action on a colour block. */
    Outline,
    /** Red, for removing things. */
    Destructive,
}

/**
 * The app's button: a full-round pill. [container] and [contentColor] override the style's
 * colours, for a pill on a colour block (lime on the forest block, say).
 */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PillStyle = PillStyle.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    size: ControlSize = ControlSize.Medium,
    container: Color? = null,
    contentColor: Color? = null,
) {
    val colors = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val (styleContainer, styleContent) =
        when (style) {
            PillStyle.Primary -> colors.primary to colors.onPrimary
            PillStyle.Secondary -> softFill() to colors.onSurface
            PillStyle.Quiet, PillStyle.Outline -> Color.Transparent to colors.onSurface
            PillStyle.Destructive -> colors.error to colors.onError
        }
    val fill = container ?: styleContainer
    val content = contentColor ?: styleContent
    val small = size == ControlSize.Small
    Row(
        modifier =
            modifier
                .height(size.height)
                .alpha(if (enabled) 1f else 0.45f)
                .pressScale(source)
                .clip(CircleShape)
                .background(fill)
                .then(
                    if (style == PillStyle.Outline) Modifier.border(1.5.dp, content.copy(alpha = 0.6f), CircleShape)
                    else Modifier
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = source,
                    indication = null,
                    role = Role.Button,
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    onClick()
                }
                .padding(horizontal = if (small) 16.dp else 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(if (small) 18.dp else 20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            style = if (small) KasettoType.button.copy(fontSize = 14.sp) else KasettoType.button,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A round icon button on a soft fill (or [container]). Sizes are usually a [ControlSize]. Give it
 * [art] to show an illustration in place of [icon], for a playful action (the die that deals
 * another pick).
 */
@Composable
fun RoundButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = ControlSize.Medium.height,
    container: Color = softFill(),
    tint: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    art: GameArt? = null,
) {
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    Box(
        modifier =
            modifier
                .size(size)
                .alpha(if (enabled) 1f else 0.4f)
                .pressScale(source, pressedScale = 0.9f)
                .clip(CircleShape)
                .background(container)
                .clickable(enabled = enabled, interactionSource = source, indication = null, role = Role.Button) {
                    haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    onClick()
                }
                .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        if (art != null) ArtImage(art, size = size * 0.62f)
        else Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** An icon in a filled circle, the way rows, cards and dialogs lead with one. */
@Composable
fun IconDisc(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    container: Color = softFill(),
    tint: Color = MaterialTheme.colorScheme.onSurface,
    contentDescription: String? = null,
) {
    Box(modifier.size(size).clip(CircleShape).background(container), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

enum class TagSize {
    /** On box art: a console's badge. */
    Small,
    /** Beside a row's label: "Disc 1 of 2". */
    Medium,
    /** On its own: "Coming soon", "Today's pick", a notice. */
    Large,
}

/**
 * A little label in a pill: a console's badge, a row's value, a notice. [dot] puts a coloured
 * dot before the text (a console's colour), [icon] an icon.
 */
@Composable
fun Tag(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = softFill(),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    size: TagSize = TagSize.Medium,
    dot: Color? = null,
    icon: ImageVector? = null,
) {
    val typography = MaterialTheme.typography
    val (style, padH, padV) =
        when (size) {
            TagSize.Small -> Triple(typography.labelSmall.copy(fontWeight = FontWeight.Bold), 8.dp, 3.dp)
            TagSize.Medium -> Triple(typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), 10.dp, 4.dp)
            TagSize.Large -> Triple(typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), 14.dp, 8.dp)
        }
    Row(
        modifier.clip(CircleShape).background(container).padding(horizontal = padH, vertical = padV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) {
            Box(Modifier.size(if (size == TagSize.Small) 6.dp else 8.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(if (size == TagSize.Small) 5.dp else 6.dp))
        }
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(if (size == TagSize.Large) 18.dp else 14.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = style, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Kasetto's toggle: a pill track that fills flame when on, its thumb springing across. */
@Composable
fun KasettoToggle(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val track by animateColorAsState(if (checked) colors.primary else colors.onSurface.copy(alpha = 0.14f), label = "toggleTrack")
    val thumb by animateColorAsState(if (checked) colors.onPrimary else colors.surface, label = "toggleThumb")
    val offset by
        animateDpAsState(
            if (checked) 22.dp else 0.dp,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            label = "toggleThumbOffset",
        )
    val toggleModifier =
        if (onCheckedChange != null) {
            Modifier.clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
            ) { onCheckedChange(!checked) }
        } else {
            Modifier
        }
    Box(
        modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(CircleShape)
            .background(track)
            .then(toggleModifier)
            .padding(3.dp)
    ) {
        Box(Modifier.offset(x = offset).size(24.dp).clip(CircleShape).background(thumb))
    }
}

/** A thin rule between rows of an open list. */
@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    )
}

/** A tab's big title, in the display face. */
@Composable
fun PageTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = KasettoType.pageTitle, color = MaterialTheme.colorScheme.onSurface, modifier = modifier)
}

/**
 * The top of a tab: its big title on the page gutter, with one round button at the end (Add,
 * Search). Every tab starts the same distance below the status bar and leaves the same gap under.
 */
@Composable
fun TabHeader(title: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Gutter.Page, end = Gutter.Page, top = 16.dp, bottom = SectionGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PageTitle(title, Modifier.weight(1f))
        action?.invoke()
    }
}

/** The top of a screen opened from somewhere: a round back button, then a big title. */
@Composable
fun ScreenHeader(
    title: String,
    subtitle: String?,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Gutter.Page, end = Gutter.Page, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (onBack != null) {
            RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PageTitle(title)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A choice in a row of choices: a soft pill, filled ink when picked. */
@Composable
fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(if (selected) colors.onSurface else softFill(), label = "choiceFill")
    val content by animateColorAsState(if (selected) colors.surface else colors.onSurface, label = "choiceText")
    val haptic = LocalHapticFeedback.current
    Row(
        modifier
            .height(ControlSize.Small.height)
            .clip(CircleShape)
            .background(container)
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = content)
    }
}

/** The four looks on offer. AMOLED is dark mode in true black. */
private enum class Look(val label: String) {
    System("System"),
    Light("Light"),
    Dark("Dark"),
    Amoled("AMOLED"),
}

private fun ThemeConfiguration.look(): Look =
    when {
        themeMode == ThemeMode.DARK && isAmoledMode -> Look.Amoled
        themeMode == ThemeMode.DARK -> Look.Dark
        themeMode == ThemeMode.LIGHT -> Look.Light
        else -> Look.System
    }

private fun Look.toConfiguration(): ThemeConfiguration =
    when (this) {
        Look.System -> ThemeConfiguration(ThemeMode.SYSTEM, isAmoledMode = false)
        Look.Light -> ThemeConfiguration(ThemeMode.LIGHT, isAmoledMode = false)
        Look.Dark -> ThemeConfiguration(ThemeMode.DARK, isAmoledMode = false)
        Look.Amoled -> ThemeConfiguration(ThemeMode.DARK, isAmoledMode = true)
    }

/**
 * System, Light, Dark and AMOLED as four tiles, each a little swatch of how it looks, the picked
 * one ringed in flame. A change fades across the whole app.
 */
@Composable
fun ThemePicker(configuration: ThemeConfiguration, onChange: (ThemeConfiguration) -> Unit, modifier: Modifier = Modifier) {
    val reveal = LocalThemeReveal.current
    val haptic = LocalHapticFeedback.current
    val current = configuration.look()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Look.entries.forEach { look ->
            val selected = look == current
            val ring by
                animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                    label = "lookRing",
                )
            Column(
                Modifier.weight(1f)
                    .selectable(
                        selected = selected,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.RadioButton,
                    ) {
                        if (!selected) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            val apply = { onChange(look.toConfiguration()) }
                            reveal?.fade(apply, SLOW_FADE_MS) ?: apply()
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LookSwatch(
                    look,
                    Modifier.fillMaxWidth()
                        .height(76.dp)
                        .clip(KasettoShapes.Tile)
                        .border(if (selected) 2.5.dp else 1.dp, ring, KasettoShapes.Tile),
                )
                Text(
                    look.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A tiny page in the look: its background, a line of "text" and a flame dot. */
@Composable
private fun LookSwatch(look: Look, modifier: Modifier) {
    val light = AppColorSchemes.KasettoLightColorScheme
    val dark = AppColorSchemes.KasettoDarkColorScheme
    Canvas(modifier) {
        fun page(bg: Color, ink: Color, dot: Color, left: Float, width: Float) {
            drawRect(bg, Offset(left, 0f), Size(width, size.height))
            val pad = 12.dp.toPx()
            val bar = 6.dp.toPx()
            drawRoundRect(
                ink.copy(alpha = 0.8f),
                Offset(pad, pad),
                Size(size.width * 0.45f, bar),
                androidx.compose.ui.geometry.CornerRadius(bar / 2),
            )
            drawRoundRect(
                ink.copy(alpha = 0.35f),
                Offset(pad, pad + bar * 2),
                Size(size.width * 0.3f, bar),
                androidx.compose.ui.geometry.CornerRadius(bar / 2),
            )
            drawCircle(dot, radius = 9.dp.toPx(), center = Offset(size.width - pad - 9.dp.toPx(), size.height - pad - 9.dp.toPx()))
        }
        when (look) {
            Look.Light -> page(light.background, light.onSurface, light.primary, 0f, size.width)
            Look.Dark -> page(dark.background, dark.onSurface, dark.primary, 0f, size.width)
            Look.Amoled -> page(Color.Black, dark.onSurface, dark.primary, 0f, size.width)
            Look.System -> {
                page(light.background, light.onSurface, light.primary, 0f, size.width)
                // The right half in dark, the system's two sides
                clipRect(left = size.width / 2) {
                    drawRect(dark.background)
                    drawCircle(dark.primary, radius = 9.dp.toPx(), center = Offset(size.width - 12.dp.toPx() - 9.dp.toPx(), size.height - 12.dp.toPx() - 9.dp.toPx()))
                }
            }
        }
    }
}
