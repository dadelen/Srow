package com.dalean.everthing.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class AppearanceTransitionController {
    internal var onTrigger: ((applyChange: () -> Unit) -> Unit)? = null

    fun trigger(applyChange: () -> Unit) {
        val handler = onTrigger
        if (handler != null) {
            handler(applyChange)
        } else {
            applyChange()
        }
    }
}

val LocalAppearanceTransition = staticCompositionLocalOf<AppearanceTransitionController?> { null }

/**
 * Full-screen single-frame GPU snapshot transition host: captures the outgoing frame once,
 * switches theme/skin underneath in a single recomposition, then crossfades the old frame out
 * while the new surface breathes gently in (0.988 -> 1.0) at 120Hz.
 */
@Composable
fun AppearanceTransitionHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val controller = remember { AppearanceTransitionController() }
    val captureLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()

    var overlayBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var capturingSnapshot by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    var transitionJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(controller) {
        controller.onTrigger = { applyChange ->
            transitionJob?.cancel()
            transitionJob = scope.launch {
                val captured = try {
                    capturingSnapshot = true
                    // First frame enters the vsync where drawWithContent records captureLayer;
                    // second frame resumes strictly after that draw pass completes.
                    withFrameNanos { }
                    withFrameNanos { }
                    runCatching { captureLayer.toImageBitmap() }.getOrNull()
                } finally {
                    capturingSnapshot = false
                }
                if (captured == null) {
                    overlayBitmap = null
                    applyChange()
                    return@launch
                }
                progress.snapTo(0f)
                overlayBitmap = captured
                // Ensure the captured snapshot is composited on top before switching underneath
                withFrameNanos { }
                applyChange()
                // Wait one frame for the new theme/skin to paint behind the snapshot
                withFrameNanos { }
                try {
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = 320,
                            easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f),
                        ),
                    )
                } finally {
                    overlayBitmap = null
                }
            }
        }
        onDispose {
            transitionJob?.cancel()
            capturingSnapshot = false
            controller.onTrigger = null
        }
    }

    CompositionLocalProvider(LocalAppearanceTransition provides controller) {
        Box(modifier = modifier.fillMaxSize()) {
            val isTransitioning = overlayBitmap != null
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (isTransitioning) {
                            val scale = 0.988f + 0.012f * progress.value
                            scaleX = scale
                            scaleY = scale
                        }
                    }
                    .drawWithContent {
                        if (capturingSnapshot) {
                            captureLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(captureLayer)
                        } else {
                            drawContent()
                        }
                    },
            ) {
                content()
            }

            val bmp = overlayBitmap
            if (bmp != null) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = (1f - progress.value).coerceIn(0f, 1f)
                        },
                ) {
                    drawImage(
                        image = bmp,
                        dstSize = IntSize(
                            width = size.width.roundToInt().coerceAtLeast(1),
                            height = size.height.roundToInt().coerceAtLeast(1),
                        ),
                    )
                }
            }
        }
    }
}
