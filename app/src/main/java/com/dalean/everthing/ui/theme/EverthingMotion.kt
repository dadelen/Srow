package com.dalean.everthing.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Unified physics & timing tokens for the entire app (authentic iOS weight + 120Hz fluidity).
 * - Spatial properties (page push, modal sheet, grid reorder, expand/collapse) use near-critical
 *   damped springs with realistic mass/stiffness so large surfaces keep iOS's long silky tail.
 * - Effects properties (alpha, color) use smooth ease-out tweens with zero overshoot.
 * - Vintage Stamp skin tightens damping slightly (less bounce, firmer paper feel) without
 *   rushing durations.
 */
object EverthingMotion {
    // Authentic iOS non-linear ease-out curves: responsive launch with a long, silky deceleration tail
    val IosEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val PageEase = CubicBezierEasing(0.19f, 1f, 0.22f, 1f)
    val FastOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val GentleEase = CubicBezierEasing(0.22f, 0.72f, 0.32f, 1f)

    const val DURATION_MICRO = 180
    const val DURATION_FAST = 240
    const val DURATION_STANDARD = 320
    const val DURATION_PAGE = 400
    const val DURATION_PAGE_ENTER = 420
    const val DURATION_PAGE_EXIT = 360
    const val DURATION_MODAL_ENTER = 420
    const val DURATION_MODAL_EXIT = 340

    fun <T> spatialSpring(
        isVintage: Boolean = false,
        visibilityThreshold: T? = null,
    ): SpringSpec<T> = spring(
        dampingRatio = if (isVintage) 0.96f else 0.92f,
        stiffness = if (isVintage) 350f else 320f,
        visibilityThreshold = visibilityThreshold,
    )

    fun <T> snappySpring(
        isVintage: Boolean = false,
        visibilityThreshold: T? = null,
    ): SpringSpec<T> = spring(
        dampingRatio = if (isVintage) 0.92f else 0.86f,
        stiffness = if (isVintage) 430f else 380f,
        visibilityThreshold = visibilityThreshold,
    )

    fun <T> sheetSpring(
        isVintage: Boolean = false,
        visibilityThreshold: T? = null,
    ): SpringSpec<T> = spring(
        dampingRatio = if (isVintage) 0.98f else 0.96f,
        stiffness = if (isVintage) 300f else 270f,
        visibilityThreshold = visibilityThreshold,
    )

    fun <T> pageSpring(
        isVintage: Boolean = false,
        visibilityThreshold: T? = null,
    ): SpringSpec<T> = spring(
        dampingRatio = if (isVintage) 1.0f else 0.98f,
        stiffness = if (isVintage) 310f else 280f,
        visibilityThreshold = visibilityThreshold,
    )

    fun dockSpring(isVintage: Boolean = false): SpringSpec<Float> = spring(
        dampingRatio = if (isVintage) 0.92f else 0.84f,
        stiffness = if (isVintage) 380f else 340f,
        visibilityThreshold = 0.001f,
    )

    fun segmentSpring(isVintage: Boolean = false): SpringSpec<Float> = spring(
        dampingRatio = if (isVintage) 0.94f else 0.88f,
        stiffness = if (isVintage) 380f else 340f,
        visibilityThreshold = 0.001f,
    )

    fun gridPlacementSpring(isVintage: Boolean = false): SpringSpec<IntOffset> = spring(
        dampingRatio = if (isVintage) 0.96f else 0.92f,
        stiffness = if (isVintage) 330f else 300f,
        visibilityThreshold = IntOffset.VisibilityThreshold,
    )

    fun gridFadeInTween(isVintage: Boolean = false): TweenSpec<Float> =
        tween(durationMillis = if (isVintage) 240 else 260, easing = FastOut)

    fun gridFadeOutTween(isVintage: Boolean = false): TweenSpec<Float> =
        tween(durationMillis = if (isVintage) 150 else 160, easing = FastOut)

    fun chartGrowthTween(isVintage: Boolean = false): TweenSpec<Float> =
        tween(durationMillis = if (isVintage) 360 else 400, easing = IosEase)

    /**
     * Weighted spring vertical rolling transition for individual digits (NumberFlow-inspired),
     * calibrated to match Stow's silky iOS deceleration tail (~440ms settle) without rushing.
     * Increasing values roll upward (old exits top, new enters bottom);
     * decreasing values roll downward (old exits bottom, new enters top).
     */
    fun digitRollTransition(
        increasing: Boolean,
        isVintage: Boolean = false,
    ): ContentTransform {
        val rollSpring = spring(
            dampingRatio = if (isVintage) 0.98f else 0.93f,
            stiffness = if (isVintage) 240f else 220f,
            visibilityThreshold = IntOffset.VisibilityThreshold,
        )
        val travelFraction = if (isVintage) 0.85f else 0.95f
        val enterSlide = slideInVertically(animationSpec = rollSpring) { fullHeight ->
            val offset = (fullHeight * travelFraction).toInt().coerceAtLeast(1)
            if (increasing) offset else -offset
        }
        val exitSlide = slideOutVertically(animationSpec = rollSpring) { fullHeight ->
            val offset = (fullHeight * travelFraction).toInt().coerceAtLeast(1)
            if (increasing) -offset else offset
        }
        return ContentTransform(
            targetContentEnter = enterSlide + fadeIn(
                tween(durationMillis = 280, delayMillis = 40, easing = FastOut),
            ),
            initialContentExit = exitSlide + fadeOut(
                tween(durationMillis = 220, easing = FastOut),
            ),
            sizeTransform = SizeTransform(clip = true) { _, _ ->
                spatialSpring(isVintage = isVintage, visibilityThreshold = IntSize.VisibilityThreshold)
            },
        )
    }

    fun <T> effectsTween(durationMillis: Int = DURATION_FAST): TweenSpec<T> =
        tween(durationMillis = durationMillis, easing = FastOut)

    fun <T> microTween(): TweenSpec<T> =
        tween(durationMillis = DURATION_MICRO, easing = FastOut)

    /**
     * Directional micro-slide + gentle scale cross-dissolve for segmented filter content
     * (Things 3 / iOS segmented view pattern). Stays in lockstep with [segmentSpring] (~320ms)
     * so pill movement and content transition read as one unified motion across overlapping,
     * disjoint, and empty states.
     */
    fun filterContentTransition(
        forward: Boolean,
        isVintage: Boolean = false,
    ): ContentTransform {
        val enterDuration = if (isVintage) 300 else 330
        val exitDuration = if (isVintage) 150 else 170
        val slideEnterSpec = tween<IntOffset>(durationMillis = enterDuration, easing = PageEase)
        val slideExitSpec = tween<IntOffset>(durationMillis = exitDuration, easing = FastOut)
        val fadeEnterSpec = tween<Float>(
            durationMillis = enterDuration - 40,
            delayMillis = 35,
            easing = FastOut,
        )
        val fadeExitSpec = tween<Float>(durationMillis = exitDuration, easing = FastOut)
        val scaleEnterSpec = tween<Float>(durationMillis = enterDuration, easing = PageEase)
        val scaleExitSpec = tween<Float>(durationMillis = exitDuration, easing = FastOut)

        val enterSlide = slideInHorizontally(slideEnterSpec) { fullWidth ->
            val offset = (fullWidth * 0.065f).toInt().coerceIn(24, 72)
            if (forward) offset else -offset
        }
        val exitSlide = slideOutHorizontally(slideExitSpec) { fullWidth ->
            val offset = (fullWidth * 0.045f).toInt().coerceIn(16, 48)
            if (forward) -offset else offset
        }

        return ContentTransform(
            targetContentEnter = enterSlide +
                fadeIn(fadeEnterSpec) +
                scaleIn(initialScale = 0.985f, animationSpec = scaleEnterSpec),
            initialContentExit = exitSlide +
                fadeOut(fadeExitSpec) +
                scaleOut(targetScale = 0.985f, animationSpec = scaleExitSpec),
            sizeTransform = null,
        )
    }

    fun expandVertical(isVintage: Boolean = false): EnterTransition =
        expandVertically(
            animationSpec = spatialSpring(
                isVintage = isVintage,
                visibilityThreshold = IntSize.VisibilityThreshold,
            ),
            expandFrom = Alignment.Top,
        ) + fadeIn(tween(if (isVintage) 220 else 240, easing = FastOut))

    fun shrinkVertical(isVintage: Boolean = false): ExitTransition =
        shrinkVertically(
            animationSpec = spatialSpring(
                isVintage = isVintage,
                visibilityThreshold = IntSize.VisibilityThreshold,
            ),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(tween(if (isVintage) 160 else 180, easing = FastOut))

    fun sheetStepTransition(forward: Boolean, isVintage: Boolean = false): ContentTransform {
        val slide = tween<IntOffset>(if (isVintage) 290 else DURATION_STANDARD, easing = IosEase)
        return if (forward) {
            ContentTransform(
                targetContentEnter = slideInHorizontally(slide) { (it * 0.14f).toInt() } +
                    fadeIn(tween(DURATION_FAST, easing = FastOut)),
                initialContentExit = slideOutHorizontally(slide) { -(it * 0.10f).toInt() } +
                    fadeOut(tween(DURATION_MICRO, easing = FastOut)),
                sizeTransform = SizeTransform(clip = false) { _, _ ->
                    spatialSpring(isVintage = isVintage, visibilityThreshold = IntSize.VisibilityThreshold)
                },
            )
        } else {
            ContentTransform(
                targetContentEnter = slideInHorizontally(slide) { -(it * 0.14f).toInt() } +
                    fadeIn(tween(DURATION_FAST, easing = FastOut)),
                initialContentExit = slideOutHorizontally(slide) { (it * 0.10f).toInt() } +
                    fadeOut(tween(DURATION_MICRO, easing = FastOut)),
                sizeTransform = SizeTransform(clip = false) { _, _ ->
                    spatialSpring(isVintage = isVintage, visibilityThreshold = IntSize.VisibilityThreshold)
                },
            )
        }
    }
}

@Composable
fun Modifier.iosPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.94f,
): Modifier {
    val isVintage = LocalEverthingPalette.current.isVintage
    // Tighten scale amplitude slightly in Vintage Stamp skin for firmer archival paper feel
    val effectiveScale = if (isVintage) 1f - (1f - pressedScale) * 0.65f else pressedScale
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed) effectiveScale else 1f,
        animationSpec = EverthingMotion.snappySpring(isVintage = isVintage),
        label = "iosPressScale",
    )
    return this.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}
