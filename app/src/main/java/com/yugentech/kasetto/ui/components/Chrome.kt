package com.yugentech.kasetto.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Stable
import com.yugentech.theme.SheetTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.yugentech.theme.tokens.dimensions.AppAnimations.Easings.EmphasizedDecelerate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A quieter action under a dialog's main button. */
data class DialogAction(val label: String, val onClick: () -> Unit, val color: Color? = null)

/**
 * The app's dialog: a rounded paper block with the icon in a coloured circle, a big display
 * title, the message, then a full-width pill (flame, or red when [destructive]) and any quieter
 * actions as soft pills beneath.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasettoDialog(
    title: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onDismiss: () -> Unit,
    icon: ImageVector? = null,
    message: String? = null,
    destructive: Boolean = false,
    secondaryActions: List<DialogAction> = emptyList(),
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.88f),
    ) {
        Column(
            modifier =
                Modifier.clip(KasettoShapes.Block)
                    .background(colors.surfaceContainerLow)
                    .padding(Gutter.Sheet)
                    .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            icon?.let {
                IconDisc(
                    icon = it,
                    size = 56.dp,
                    container = if (destructive) colors.errorContainer else colors.primaryContainer,
                    tint = if (destructive) colors.onErrorContainer else colors.onPrimaryContainer,
                )
            }
            Text(text = title, style = KasettoType.blockTitle, color = colors.onSurface)
            message?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                )
            }
            content?.invoke(this)
            Spacer(Modifier.height(4.dp))
            PillButton(
                text = primaryLabel,
                onClick = onPrimary,
                style = if (destructive) PillStyle.Destructive else PillStyle.Primary,
                modifier = Modifier.fillMaxWidth(),
                size = ControlSize.Large,
            )
            secondaryActions.forEach { action ->
                PillButton(
                    text = action.label,
                    onClick = action.onClick,
                    style = PillStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                    size = ControlSize.Large,
                )
            }
        }
    }
}

/**
 * An empty, waiting or no-results state: an illustration ([art]) or icon in a big soft circle
 * (flame-tinted with [bloom]), settling in from slightly smaller, then a display title and a
 * message rising just behind it. Give it [art] where one fits; the art floats gently.
 */
@Composable
fun StateLayout(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    art: GameArt? = null,
    bloom: Boolean = false,
    iconSize: Dp = 64.dp,
) {
    val iconIn = remember { Animatable(0f) }
    val textIn = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val spec = tween<Float>(400, easing = EmphasizedDecelerate)
        launch { iconIn.animateTo(1f, spec) }
        delay(100)
        textIn.animateTo(1f, spec)
    }
    val textModifier = Modifier.graphicsLayer {
        alpha = textIn.value
        translationY = (1f - textIn.value) * 8.dp.toPx()
    }
    val colors = MaterialTheme.colorScheme

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize().padding(32.dp),
    ) {
        Spacer(Modifier.weight(0.3f))
        val settle =
            Modifier.graphicsLayer {
                val scale = 0.85f + 0.15f * iconIn.value
                alpha = iconIn.value
                scaleX = scale
                scaleY = scale
            }
        val disc = if (bloom) colors.primaryContainer else softFill()
        if (art != null) {
            Box(
                settle.size(iconSize * 2f).clip(CircleShape).background(disc),
                contentAlignment = Alignment.Center,
            ) {
                ArtImage(art, size = iconSize * 1.4f, float = true)
            }
        } else if (icon != null) {
            IconDisc(
                icon = icon,
                size = iconSize * 2f,
                container = disc,
                tint = if (bloom) colors.onPrimaryContainer else colors.onSurfaceVariant,
                modifier = settle,
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(text = title, style = KasettoType.blockTitle, textAlign = TextAlign.Center, modifier = textModifier)
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            minLines = 2,
            modifier = textModifier,
        )
        Spacer(Modifier.weight(0.7f))
    }
}

/** The sheet handle: a short pill with a wide touch strip around it. */
@Composable
fun SheetHandle() {
    Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(width = 40.dp, height = 5.dp)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f), CircleShape)
        )
    }
}

/**
 * Every sheet in the app: paper with the block's big rounded corners, the short handle, no
 * Material tint. Text inside sits on [Gutter.Sheet], cards on [Gutter.SheetBlock].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasettoSheet(
    onDismiss: () -> Unit,
    sheetState: SheetState,
    content: @Composable ColumnScope.() -> Unit,
) {
    SheetTheme {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            shape = KasettoShapes.Block.copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp)),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            dragHandle = { SheetHandle() },
            content = content,
        )
    }
}

/** A sheet's title and the line under it, on the sheet gutter, with the gap before its content. */
@Composable
fun SheetHeader(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(start = Gutter.Sheet, end = Gutter.Sheet, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = title, style = KasettoType.blockTitle)
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * A short message shown in the app's own style rather than a system toast: an ink card that
 * rises in at the bottom of the page and leaves on its own. Call [show] from anywhere; a newer
 * message replaces the one showing.
 */
@Stable
class NoticeState {
    internal var current by mutableStateOf<Notice?>(null)
        private set

    fun show(text: String, long: Boolean = false) {
        current = Notice(text, if (long) 5000L else 2800L)
    }

    internal fun dismiss(notice: Notice) {
        if (current === notice) current = null
    }
}

internal class Notice(val text: String, val durationMs: Long)

@Composable fun rememberNoticeState(): NoticeState = remember { NoticeState() }

/** Shows [state]'s notice; [fromTop] when it sits along the top of the screen, so it drops in. */
@Composable
fun NoticeHost(state: NoticeState, modifier: Modifier = Modifier, fromTop: Boolean = false) {
    val notice = state.current
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(notice.durationMs)
            state.dismiss(notice)
        }
    }
    // Keeps the last text while it animates away
    var shown by remember { mutableStateOf<Notice?>(null) }
    if (notice != null) shown = notice
    AnimatedVisibility(
        visible = notice != null,
        enter = fadeIn(tween(200)) + slideInVertically(tween(320, easing = EmphasizedDecelerate)) { if (fromTop) -it / 2 else it / 2 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { if (fromTop) -it / 3 else it / 3 },
        modifier = modifier,
    ) {
        val colors = MaterialTheme.colorScheme
        Text(
            text = shown?.text.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = colors.surface,
            modifier =
                Modifier.padding(horizontal = Gutter.Page)
                    .clip(KasettoShapes.Tile)
                    .background(colors.onSurface)
                    .clickable(interactionSource = null, indication = null) { shown?.let(state::dismiss) }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
        )
    }
}

private const val SKELETON_DELAY_MS = 250L

/**
 * A tab while its games load: the real title, then a pulsing block where the hero block goes and
 * a pulsing shelf. It waits a beat before showing, so a quick load goes straight to the page
 * without a flash of grey.
 */
@Composable
fun PageSkeleton(title: String, modifier: Modifier = Modifier, blockHeight: Dp = 420.dp) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SKELETON_DELAY_MS)
        visible = true
    }
    Column(modifier.fillMaxSize()) {
        TabHeader(title)
        AnimatedVisibility(visible = visible, enter = fadeIn(tween(300))) {
            Column {
                Box(
                    Modifier.padding(horizontal = Gutter.Block)
                        .fillMaxWidth()
                        .height(blockHeight)
                        .clip(KasettoShapes.Block)
                        .loadingPulse()
                )
                Spacer(Modifier.height(SectionGap + 8.dp))
                Column(Modifier.padding(horizontal = Gutter.Page)) {
                    Box(Modifier.width(160.dp).height(22.dp).clip(CircleShape).loadingPulse())
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.width(220.dp).height(14.dp).clip(CircleShape).loadingPulse())
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        repeat(3) {
                            Box(
                                Modifier.width(120.dp)
                                    .aspectRatio(COVER_ASPECT)
                                    .clip(KasettoShapes.Cover)
                                    .loadingPulse()
                            )
                        }
                    }
                }
            }
        }
    }
}
