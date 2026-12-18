package com.yugentech.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch

/**
 * The app's press feedback in place of Material's ripple: a quiet wash of [tint] over whatever
 * is pressed, fading in quickly and out gently. No spreading circle.
 */
class SoftPressIndication(private val tint: Color) : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode =
        Node(interactionSource, tint)

    override fun equals(other: Any?): Boolean = other is SoftPressIndication && other.tint == tint

    override fun hashCode(): Int = tint.hashCode()

    private class Node(
        private val interactionSource: InteractionSource,
        private val tint: Color,
    ) : Modifier.Node(), DrawModifierNode {
        private val alpha = Animatable(0f)

        override fun onAttach() {
            coroutineScope.launch {
                var pressed = 0
                interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> pressed++
                        is PressInteraction.Release, is PressInteraction.Cancel -> pressed--
                    }
                    launch {
                        if (pressed > 0) alpha.animateTo(PRESSED_ALPHA, tween(80))
                        else alpha.animateTo(0f, tween(260))
                    }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            if (alpha.value > 0f) drawRect(tint.copy(alpha = alpha.value))
        }
    }

    private companion object {
        const val PRESSED_ALPHA = 0.07f
    }
}
