package com.dalean.everthing.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset

/**
 * Unified physics & timing tokens for the entire app.
 * - Spatial properties (translation, scale, height) use near-critical damped springs for
 *   interruptibility and physical continuity without cheap wobble.
 * - Effects properties (alpha, color) use short ease-out tweens with zero overshoot.
 */
object EverthingMotion {
    // Authentic iOS non-linear ease-out curves: responsive start with long, silky deceleration
    val IosEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val PageEase = CubicBezierEasing(0.19f, 1f, 0.22f, 1f)
    val FastOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    const val DURATION_MICRO = 200
    const val DURATION_FAST = 260
    const val DURATION_STANDARD = 340
    const val DURATION_PAGE = 440
    const val DURATION_PAGE_ENTER = 480
    const val DURATION_PAGE_EXIT = 400
    const val DURATION_MODAL_ENTER = 460
    const val DURATION_MODAL_EXIT = 360

    fun <T> spatialSpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.94f,
        stiffness = 280f,
        visibilityThreshold = visibilityThreshold,
    )

    fun <T> snappySpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.88f,
        stiffness = 360f,
        visibilityThreshold = visibilityThreshold,
    )

    fun <T> sheetSpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.96f,
        stiffness = 260f,
        visibilityThreshold = visibilityThreshold,
    )

    fun <T> pageSpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.98f,
        stiffness = 260f,
        visibilityThreshold = visibilityThreshold,
    )

    fun <T> effectsTween(durationMillis: Int = DURATION_FAST): TweenSpec<T> =
        tween(durationMillis = durationMillis, easing = FastOut)

    fun <T> microTween(): TweenSpec<T> =
        tween(durationMillis = DURATION_MICRO, easing = FastOut)

    fun expandVertical(): EnterTransition =
        expandVertically(
            animationSpec = tween(DURATION_STANDARD, easing = IosEase),
            expandFrom = Alignment.Top,
        ) + fadeIn(tween(280, easing = FastOut))

    fun shrinkVertical(): ExitTransition =
        shrinkVertically(
            animationSpec = tween(300, easing = IosEase),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(tween(220, easing = FastOut))

    fun sheetStepTransition(forward: Boolean): ContentTransform {
        val slide = tween<IntOffset>(DURATION_STANDARD, easing = IosEase)
        return if (forward) {
            ContentTransform(
                targetContentEnter = slideInHorizontally(slide) { (it * 0.18f).toInt() } + fadeIn(tween(DURATION_FAST, easing = FastOut)),
                initialContentExit = slideOutHorizontally(slide) { -(it * 0.14f).toInt() } + fadeOut(tween(180, easing = FastOut)),
                sizeTransform = SizeTransform(clip = false) { _, _ -> spatialSpring() },
            )
        } else {
            ContentTransform(
                targetContentEnter = slideInHorizontally(slide) { -(it * 0.18f).toInt() } + fadeIn(tween(DURATION_FAST, easing = FastOut)),
                initialContentExit = slideOutHorizontally(slide) { (it * 0.14f).toInt() } + fadeOut(tween(180, easing = FastOut)),
                sizeTransform = SizeTransform(clip = false) { _, _ -> spatialSpring() },
            )
        }
    }
}

@Composable
fun Modifier.iosPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.94f,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = EverthingMotion.snappySpring(),
        label = "iosPressScale",
    )
    return this.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}
