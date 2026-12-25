package com.yugentech.kasetto.ui.components

import android.graphics.drawable.Animatable
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/*
 * Rows for settings and lists, divided by hairlines. They sit on the page gutter; give them
 * Modifier.padding(horizontal = Gutter.Page).
 */

/** A group's heading, in the display face. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = KasettoType.sectionTitle,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth().padding(top = 36.dp, bottom = 8.dp).semantics { heading() },
    )
}

/** How fast a row fades back when it's turned off, and in again. */
@Composable
private fun rowAlpha(enabled: Boolean): Float {
    val alpha by
        animateFloatAsState(
            targetValue = if (enabled) 1f else 0.45f,
            animationSpec = tween(400, easing = FastOutSlowInEasing),
            label = "rowAlpha",
        )
    return alpha
}

/**
 * A row that opens something: an optional icon, title, subtitle and a [value] or chevron, with a hairline
 * above all but the first ([index] 0). Disabled, the whole row fades back.
 */
@Composable
fun SettingsListItem(
    title: String,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    /** How it stands now, shown at the end in place of the chevron: "2", "Ready". */
    value: String? = null,
) {
    val haptic = LocalHapticFeedback.current
    val alpha = rowAlpha(enabled)
    Column(modifier.fillMaxWidth().graphicsLayer { this.alpha = alpha }) {
        if (index > 0) Hairline()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier.fillMaxWidth()
                    .clickable(enabled = enabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                        onClick()
                    }
                    .heightIn(min = 60.dp).padding(vertical = 12.dp),
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(16.dp))
            }
            RowText(title, subtitle, Modifier.weight(1f).padding(end = 12.dp))
            if (value != null) {
                Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }
    }
}

/** A row with a toggle, a hairline above all but the first; disabled, the whole row fades back. */
@Composable
fun SettingsSwitchItem(
    title: String,
    checked: Boolean,
    index: Int,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val alpha = rowAlpha(enabled)
    val toggle = { on: Boolean ->
        haptic.performHapticFeedback(
            if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
        )
        onCheckedChange(on)
    }
    Column(modifier.fillMaxWidth().graphicsLayer { this.alpha = alpha }) {
        if (index > 0) Hairline()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier.fillMaxWidth()
                    .clickable(enabled = enabled) { toggle(!checked) }
                    .heightIn(min = 60.dp).padding(vertical = 12.dp),
        ) {
            RowText(title, subtitle, Modifier.weight(1f).padding(end = 12.dp))
            KasettoToggle(checked = checked, onCheckedChange = null, enabled = enabled)
        }
    }
}

@Composable
private fun RowText(title: String, subtitle: String?, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Stands in for a store button until an app is out. */
@Composable
fun ComingSoonLabel(modifier: Modifier = Modifier) {
    Text("Coming soon", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

/**
 * An animated vector icon that rests on its last frame and plays through again each time
 * [isAnimating] turns true, as the app icons on Quill's About and More from us screens do.
 */
@Composable
fun AnimatedVectorIcon(@DrawableRes res: Int, isAnimating: Boolean, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(res)
            }
        },
        update = { view ->
            if (isAnimating) {
                (view.drawable as? Animatable)?.let {
                    it.stop()
                    it.start()
                }
            }
        },
    )
}

/**
 * The frame every screen opened from Settings shares: back, then a big title with its
 * subtitle, over the page.
 */
@Composable
fun SubScreenScaffold(
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ScreenHeader(
                title = title,
                subtitle = subtitle,
                onBack = onBack,
                modifier = Modifier.background(MaterialTheme.colorScheme.background),
            )
        },
        content = content,
    )
}
