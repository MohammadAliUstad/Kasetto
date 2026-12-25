package com.yugentech.kasetto.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.yugentech.theme.LocalPalette
import com.yugentech.theme.tokens.dimensions.AppAnimations.Easings.EmphasizedDecelerate
import kotlinx.coroutines.delay

/** A quieter action beside a dialog's main button. */
data class DialogAction(val label: String, val onClick: () -> Unit)

/** The app's dialog: a title, the message, then the actions, the main one last and at the end. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasettoDialog(
    title: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onDismiss: () -> Unit,
    message: String? = null,
    destructive: Boolean = false,
    secondaryActions: List<DialogAction> = emptyList(),
) {
    val palette = LocalPalette.current
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(0.9f),
    ) {
        Column(Modifier.raised(KasettoShapes.Sheet).padding(Gutter.Sheet).fillMaxWidth()) {
            Text(text = title, style = KasettoType.blockTitle, color = palette.ink)
            message?.let {
                Spacer(Modifier.height(12.dp))
                Text(text = it, style = MaterialTheme.typography.bodyLarge, color = palette.pale)
            }
            Spacer(Modifier.height(26.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                secondaryActions.forEach { action ->
                    SlabButton(text = action.label, onClick = action.onClick, style = ButtonStyle.Quiet)
                }
                SlabButton(
                    text = primaryLabel,
                    onClick = onPrimary,
                    style = if (destructive) ButtonStyle.Destructive else ButtonStyle.Primary,
                )
            }
        }
    }
}

/** An empty or no-results state: a line in the display face and what to do about it. */
@Composable
fun StateLayout(title: String, message: String, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Column(modifier.fillMaxWidth().padding(horizontal = Gutter.Page, vertical = 32.dp)) {
        Text(text = title, style = KasettoType.blockTitle, color = palette.ink)
        Spacer(Modifier.height(10.dp))
        Text(text = message, style = MaterialTheme.typography.bodyLarge, color = palette.pale)
    }
}

/** Every sheet in the app: the page's own colour, a little raised, with a short handle. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasettoSheet(
    onDismiss: () -> Unit,
    sheetState: SheetState,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = KasettoShapes.Sheet.copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp)),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = palette.ink,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 20.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 36.dp, height = 4.dp).background(palette.pale.copy(alpha = 0.4f), CircleShape))
            }
        },
        content = content,
    )
}

/** A sheet's title and the line under it, on the sheet gutter, with the gap before its content. */
@Composable
fun SheetHeader(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Column(modifier.fillMaxWidth().padding(start = Gutter.Sheet, end = Gutter.Sheet, bottom = 18.dp)) {
        Text(text = title, style = KasettoType.blockTitle, color = palette.ink)
        if (subtitle != null) {
            Spacer(Modifier.height(6.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.pale)
        }
    }
}

/**
 * A short message shown in the app's own style rather than a system toast: an ink slab that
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
                    .clip(KasettoShapes.Key)
                    .background(colors.onSurface)
                    .clickable(interactionSource = null, indication = null) { shown?.let(state::dismiss) }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
        )
    }
}
