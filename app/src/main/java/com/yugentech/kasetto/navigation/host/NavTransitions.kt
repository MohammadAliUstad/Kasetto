package com.yugentech.kasetto.navigation.host

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import com.yugentech.theme.tokens.dimensions.AppAnimations.Easings.Emphasized

/*
 * Material 3 motion for screen changes, as Quill's NavTransitions (from Sessions).
 *
 * Shared axis X, for opening a screen and going back, and for switching tabs: both screens move
 * 30 dp along the x axis while the old one fades out quickly and the new one fades in after it.
 * Fade through, for content that replaces unrelated content in place.
 */

private const val DURATION_MS = 300

/** The share of the duration in which the outgoing screen fades out (Material: 90 of 300 ms). */
private const val FADE_OUT_SHARE = 0.3f

/** The app's one [NavTransitions], for the nav host and for screens that animate their content. */
@Composable
fun rememberNavTransitions(): NavTransitions {
    val slideDistancePx = with(LocalDensity.current) { 30.dp.roundToPx() }
    return remember(slideDistancePx) { NavTransitions(slideDistancePx) }
}

class NavTransitions(private val slideDistancePx: Int) {

    /** Switching tabs: [forward] when the new tab is to the right, so they move as the dock reads. */
    fun tabSwitch(forward: Boolean): ContentTransform =
        sharedAxisIn(forward) togetherWith sharedAxisOut(forward)

    fun fadeThrough(): ContentTransform =
        (fadeIn(fadeInSpec()) +
            scaleIn(
                tween(DURATION_MS - fadeOutMs(), delayMillis = fadeOutMs(), easing = Emphasized),
                initialScale = 0.92f,
            )) togetherWith fadeOut(fadeOutSpec())

    @Suppress("UNUSED_PARAMETER")
    fun enter(scope: AnimatedContentTransitionScope<NavBackStackEntry>): EnterTransition =
        sharedAxisIn(forward = true)

    @Suppress("UNUSED_PARAMETER")
    fun exit(scope: AnimatedContentTransitionScope<NavBackStackEntry>): ExitTransition =
        sharedAxisOut(forward = true)

    @Suppress("UNUSED_PARAMETER")
    fun popEnter(scope: AnimatedContentTransitionScope<NavBackStackEntry>): EnterTransition =
        sharedAxisIn(forward = false)

    @Suppress("UNUSED_PARAMETER")
    fun popExit(scope: AnimatedContentTransitionScope<NavBackStackEntry>): ExitTransition =
        sharedAxisOut(forward = false)

    /** Forward: comes in from the right. Back: from the left. */
    private fun sharedAxisIn(forward: Boolean): EnterTransition =
        slideInHorizontally(tween(DURATION_MS, easing = Emphasized)) {
            if (forward) slideDistancePx else -slideDistancePx
        } + fadeIn(fadeInSpec())

    /** Forward: leaves to the left. Back: to the right. */
    private fun sharedAxisOut(forward: Boolean): ExitTransition =
        slideOutHorizontally(tween(DURATION_MS, easing = Emphasized)) {
            if (forward) -slideDistancePx else slideDistancePx
        } + fadeOut(fadeOutSpec())
}

private fun fadeOutMs() = (DURATION_MS * FADE_OUT_SHARE).toInt()

private fun fadeInSpec() =
    tween<Float>(DURATION_MS - fadeOutMs(), delayMillis = fadeOutMs(), easing = LinearOutSlowInEasing)

private fun fadeOutSpec() = tween<Float>(fadeOutMs(), easing = FastOutLinearInEasing)
