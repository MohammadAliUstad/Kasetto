package com.yugentech.kasetto.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedCornerStyle
import com.yugentech.kasetto.ui.components.GlassSource
import com.yugentech.kasetto.ui.components.dockGlass
import com.yugentech.kasetto.ui.components.glassContent
import com.yugentech.kasetto.ui.components.isDarkScheme
import com.yugentech.kasetto.ui.components.pressScale
import kotlinx.coroutines.launch

/** Kasetto's tabs, in the order the dock shows them. */
enum class KasettoTab(val title: String, val icon: ImageVector) {
    Library("Home", Icons.Rounded.Home),
    Settings("Settings", Icons.Rounded.Settings),
}

/** The dock's height; pages leave this much (plus the gesture bar) clear at the bottom. */
val DockHeight = 64.dp

private val TabWidth = 58.dp

/**
 * Mynt's liquid-glass dock: a glass capsule of icon tabs with an ink lens that stretches across
 * to the picked one (its leading edge quick, its trailing edge lagging), and beside it a round
 * glass + that adds games. While games are being added or scanned a flame arc turns round it.
 */
@Composable
fun BottomBar(
    currentTab: KasettoTab,
    onTabSelected: (KasettoTab) -> Unit,
    isBusy: Boolean,
    onAddClick: () -> Unit,
    glass: GlassSource?,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tabs(
            currentTab = currentTab,
            onTabSelected = {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onTabSelected(it)
            },
            glass = glass,
        )
        AddButton(
            isBusy = isBusy,
            glass = glass,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                onAddClick()
            },
        )
    }
}

@Composable
private fun Tabs(currentTab: KasettoTab, onTabSelected: (KasettoTab) -> Unit, glass: GlassSource?) {
    val tabBounds = remember { mutableStateMapOf<KasettoTab, Rect>() }
    val left = remember { Animatable(Float.NaN) }
    val right = remember { Animatable(Float.NaN) }

    val target = tabBounds[currentTab]
    LaunchedEffect(currentTab, target) {
        val to = target ?: return@LaunchedEffect
        if (left.value.isNaN()) {
            left.snapTo(to.left)
            right.snapTo(to.right)
            return@LaunchedEffect
        }
        val movingRight = to.left > left.value
        val lead = spring<Float>(dampingRatio = 0.72f, stiffness = 900f)
        val trail = spring<Float>(dampingRatio = 0.8f, stiffness = 220f)
        launch { left.animateTo(to.left, if (movingRight) trail else lead) }
        launch { right.animateTo(to.right, if (movingRight) lead else trail) }
    }

    val lens = glassContent()
    Box(
        Modifier.height(DockHeight)
            .dockGlass(source = glass, liquidShape = Capsule(), shape = RoundedCornerShape(50))
    ) {
        Row(
            modifier =
                Modifier.fillMaxHeight()
                    .padding(6.dp)
                    .drawBehind {
                        if (left.value.isNaN()) return@drawBehind
                        val inset = 3.dp.toPx()
                        val w = (right.value - left.value - 2 * inset).coerceAtLeast(0f)
                        drawRoundRect(
                            color = lens,
                            topLeft = Offset(left.value + inset, 2.dp.toPx()),
                            size = Size(w, size.height - 4.dp.toPx()),
                            cornerRadius = CornerRadius(size.height / 2f),
                        )
                    },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KasettoTab.entries.forEach { tab ->
                TabItem(
                    tab = tab,
                    isSelected = tab == currentTab,
                    onClick = { if (tab != currentTab) onTabSelected(tab) },
                    onPlaced = { tabBounds[tab] = it },
                )
            }
        }
    }
}

@Composable
private fun TabItem(tab: KasettoTab, isSelected: Boolean, onClick: () -> Unit, onPlaced: (Rect) -> Unit) {
    val dark = isDarkScheme
    val base = glassContent()
    val tint by
        animateColorAsState(
            if (isSelected) MaterialTheme.colorScheme.let { if (dark) it.inverseOnSurface else it.surface }
            else base.copy(alpha = if (dark) 0.78f else 0.55f),
            tween(220),
            label = "dockTab",
        )
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier.width(TabWidth)
                .fillMaxHeight()
                .onGloballyPositioned { onPlaced(it.boundsInParent()) }
                .selectable(
                    selected = isSelected,
                    role = Role.Tab,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                )
                .semantics { contentDescription = tab.title },
    ) {
        Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun AddButton(isBusy: Boolean, glass: GlassSource?, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val flame = MaterialTheme.colorScheme.primary
    val spin = rememberInfiniteTransition(label = "addBusy")
    val angle by
        spin.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "addBusyAngle")
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier.size(DockHeight)
                .pressScale(source, pressedScale = 0.9f)
                .dockGlass(
                    source = glass,
                    liquidShape = Capsule(RoundedCornerStyle.Circular),
                    shape = CircleShape,
                    refractionHeight = 14.dp,
                    refractionAmount = 22.dp,
                )
                .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = if (isBusy) "Adding games" else "Add games" },
    ) {
        if (isBusy) {
            Canvas(Modifier.fillMaxSize().padding(5.dp)) {
                drawArc(
                    color = flame,
                    startAngle = angle,
                    sweepAngle = 100f,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Icon(Icons.Rounded.Add, contentDescription = null, tint = glassContent(), modifier = Modifier.size(26.dp))
    }
}
