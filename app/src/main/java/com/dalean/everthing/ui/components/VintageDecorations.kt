package com.dalean.everthing.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.R
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.EverthingPalette
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

private val VintageLightImageFilter: ColorFilter = run {
    val sat = ColorMatrix().apply { setToSaturation(0.84f) }
    val warm = ColorMatrix(
        floatArrayOf(
            1.00f, 0f, 0f, 0f, 4f,
            0f, 0.975f, 0f, 0f, 2f,
            0f, 0f, 0.915f, 0f, -2f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    warm.timesAssign(sat)
    ColorFilter.colorMatrix(warm)
}

private val VintageDarkImageFilter: ColorFilter = run {
    val sat = ColorMatrix().apply { setToSaturation(0.84f) }
    val warm = ColorMatrix(
        floatArrayOf(
            0.95f, 0f, 0f, 0f, 3f,
            0f, 0.92f, 0f, 0f, 1f,
            0f, 0f, 0.86f, 0f, -1f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    warm.timesAssign(sat)
    ColorFilter.colorMatrix(warm)
}

/**
 * Subtle warm archival print filter for item icons & photos in Vintage Stamp skin;
 * returns null in Default skin for zero impact.
 */
fun vintageImageColorFilter(palette: EverthingPalette): ColorFilter? {
    if (!palette.isVintage) return null
    return if (palette.isDark) VintageDarkImageFilter else VintageLightImageFilter
}

private object VintagePaperBrushCache {
    @Volatile
    private var cachedBrush: ShaderBrush? = null

    @Volatile
    private var initialized: Boolean = false

    fun get(context: Context): ShaderBrush? {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    val bmp = BitmapFactory.decodeResource(
                        context.applicationContext.resources,
                        R.drawable.vintage_paper_tile,
                    )
                    cachedBrush = bmp?.let {
                        ShaderBrush(ImageShader(it.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
                    }
                    initialized = true
                }
            }
        }
        return cachedBrush
    }
}

/**
 * Tiled warm parchment paper background when Vintage Stamp skin is active;
 * falls back to solid palette.background for default skin.
 */
fun Modifier.vintagePaperBackground(): Modifier = composed {
    val palette = LocalEverthingPalette.current
    if (!palette.isVintage) {
        this.background(palette.background)
    } else {
        val context = LocalContext.current
        val paperBrush = remember(context) { VintagePaperBrushCache.get(context) }
        val baseColor = palette.background
        val grainAlpha = if (palette.isDark) 0.25f else 0.85f
        this.drawBehind {
            drawRect(color = baseColor)
            if (paperBrush != null) {
                drawRect(brush = paperBrush, alpha = grainAlpha)
            }
        }
    }
}

/**
 * Builds a rectangle path with inward concave quarter-circle corner notches
 * (classic archival/vintage ticket & letter card inner border).
 */
internal fun buildVintageNotchedRectPath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    notch: Float,
): Path {
    val r = notch.coerceAtMost(((right - left).coerceAtMost(bottom - top)) * 0.22f).coerceAtLeast(1f)
    return Path().apply {
        moveTo(left + r, top)
        lineTo(right - r, top)
        // Top-right inward concave arc (center at top-right corner)
        arcTo(
            rect = Rect(right - r, top - r, right + r, top + r),
            startAngleDegrees = 180f,
            sweepAngleDegrees = -90f,
            forceMoveTo = false,
        )
        lineTo(right, bottom - r)
        // Bottom-right inward concave arc
        arcTo(
            rect = Rect(right - r, bottom - r, right + r, bottom + r),
            startAngleDegrees = 270f,
            sweepAngleDegrees = -90f,
            forceMoveTo = false,
        )
        lineTo(left + r, bottom)
        // Bottom-left inward concave arc
        arcTo(
            rect = Rect(left - r, bottom - r, left + r, bottom + r),
            startAngleDegrees = 0f,
            sweepAngleDegrees = -90f,
            forceMoveTo = false,
        )
        lineTo(left, top + r)
        // Top-left inward concave arc
        arcTo(
            rect = Rect(left - r, top - r, left + r, top + r),
            startAngleDegrees = 90f,
            sweepAngleDegrees = -90f,
            forceMoveTo = false,
        )
        close()
    }
}

/**
 * Builds a postage-stamp perforated edge contour with semicircular scallops along all 4 sides.
 */
internal fun buildStampPerforationPath(
    width: Float,
    height: Float,
    toothRadius: Float,
    toothPitch: Float,
): Path {
    val path = Path()
    val r = toothRadius
    val margin = r * 1.15f

    val usableW = (width - margin * 2f).coerceAtLeast(toothPitch)
    val usableH = (height - margin * 2f).coerceAtLeast(toothPitch)
    val countX = max(3, floor(usableW / toothPitch).toInt())
    val countY = max(3, floor(usableH / toothPitch).toInt())
    val stepX = usableW / countX
    val stepY = usableH / countY

    // Start at top-left corner
    path.moveTo(0f, 0f)

    // Top edge (left to right): inward semicircular notches
    for (i in 0 until countX) {
        val cx = margin + (i + 0.5f) * stepX
        path.lineTo(cx - r, 0f)
        path.arcTo(
            rect = Rect(cx - r, -r, cx + r, r),
            startAngleDegrees = 180f,
            sweepAngleDegrees = -180f,
            forceMoveTo = false,
        )
    }
    path.lineTo(width, 0f)

    // Right edge (top to bottom)
    for (i in 0 until countY) {
        val cy = margin + (i + 0.5f) * stepY
        path.lineTo(width, cy - r)
        path.arcTo(
            rect = Rect(width - r, cy - r, width + r, cy + r),
            startAngleDegrees = 270f,
            sweepAngleDegrees = -180f,
            forceMoveTo = false,
        )
    }
    path.lineTo(width, height)

    // Bottom edge (right to left)
    for (i in (countX - 1) downTo 0) {
        val cx = margin + (i + 0.5f) * stepX
        path.lineTo(cx + r, height)
        path.arcTo(
            rect = Rect(cx - r, height - r, cx + r, height + r),
            startAngleDegrees = 0f,
            sweepAngleDegrees = -180f,
            forceMoveTo = false,
        )
    }
    path.lineTo(0f, height)

    // Left edge (bottom to top)
    for (i in (countY - 1) downTo 0) {
        val cy = margin + (i + 0.5f) * stepY
        path.lineTo(0f, cy + r)
        path.arcTo(
            rect = Rect(0f - r, cy - r, r, cy + r),
            startAngleDegrees = 90f,
            sweepAngleDegrees = -180f,
            forceMoveTo = false,
        )
    }
    path.close()
    return path
}

/**
 * Draws the vintage double-line notched archival card background (used by IosCard globally
 * in Vintage Stamp skin) with subtle cotton-paper grain and letterpress ink micro-breaks.
 */
fun Modifier.vintageArchivalCardSurface(
    cardColor: Color,
    outerBorderColor: Color,
    innerBorderColor: Color,
    isDark: Boolean,
    cornerRadius: Dp = 10.dp,
    notchSize: Dp = 7.dp,
): Modifier = composed {
    val context = LocalContext.current
    val paperBrush = remember(context) { VintagePaperBrushCache.get(context) }
    drawWithCache {
        val crPx = cornerRadius.toPx()
        val outerCr = CornerRadius(crPx, crPx)
        val inset = 4.5.dp.toPx()
        val notchPx = notchSize.toPx()
        val outerStroke = Stroke(width = 1.15.dp.toPx())
        val innerStroke = Stroke(width = 0.72.dp.toPx())
        val letterpressBreakOuter = Stroke(
            width = 0.85.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(1.0.dp.toPx(), 14.dp.toPx(), 0.8.dp.toPx(), 23.dp.toPx(), 1.2.dp.toPx(), 19.dp.toPx()),
                2.5.dp.toPx(),
            ),
        )
        val letterpressBreakInner = Stroke(
            width = 0.65.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(0.9.dp.toPx(), 13.dp.toPx(), 1.0.dp.toPx(), 21.dp.toPx()),
                5.dp.toPx(),
            ),
        )
        val grainBreakColor = cardColor.copy(alpha = 0.28f)
        val paperGrainAlpha = if (isDark) 0.10f else 0.28f
        val shadowColor = if (isDark) Color.Black.copy(alpha = 0.28f) else Color(0x1A3D2E1E)
        val shadowOffsetY = 2.dp.toPx()
        val clipRoundPath = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    cornerRadius = outerCr,
                )
            )
        }

        val innerPath = if (size.width > inset * 4f && size.height > inset * 4f) {
            buildVintageNotchedRectPath(
                left = inset,
                top = inset,
                right = size.width - inset,
                bottom = size.height - inset,
                notch = notchPx,
            )
        } else {
            null
        }

        onDrawBehind {
            // Soft paper elevation
            drawRoundRect(
                color = shadowColor,
                topLeft = Offset(0f, shadowOffsetY),
                size = size,
                cornerRadius = outerCr,
            )
            // Paper card fill + subtle cotton-paper fiber texture
            drawRoundRect(
                color = cardColor,
                size = size,
                cornerRadius = outerCr,
            )
            if (paperBrush != null) {
                clipPath(clipRoundPath) {
                    drawRect(brush = paperBrush, alpha = paperGrainAlpha)
                }
            }
            // Outer press-printed border
            drawRoundRect(
                color = outerBorderColor,
                size = size,
                cornerRadius = outerCr,
                style = outerStroke,
            )
            drawRoundRect(
                color = grainBreakColor,
                size = size,
                cornerRadius = outerCr,
                style = letterpressBreakOuter,
            )
            // Inner notched vintage press border
            if (innerPath != null) {
                drawPath(
                    path = innerPath,
                    color = innerBorderColor,
                    style = innerStroke,
                )
                drawPath(
                    path = innerPath,
                    color = grainBreakColor,
                    style = letterpressBreakInner,
                )
            }
        }
    }
}

/**
 * Draws a postage-stamp perforated paper surface with cached Path, cotton-paper fiber texture,
 * and subtle aged edge vignette (high-FPS safe in LazyVerticalGrid).
 */
fun Modifier.vintageStampPaperSurface(
    paperColor: Color,
    edgeColor: Color,
    isDark: Boolean,
    toothRadius: Dp = 3.2.dp,
    toothPitch: Dp = 10.5.dp,
): Modifier = composed {
    val context = LocalContext.current
    val paperBrush = remember(context) { VintagePaperBrushCache.get(context) }
    drawWithCache {
        val stampPath = buildStampPerforationPath(
            width = size.width,
            height = size.height,
            toothRadius = toothRadius.toPx(),
            toothPitch = toothPitch.toPx(),
        )
        val shadowColor = if (isDark) Color.Black.copy(alpha = 0.36f) else Color(0x223D2E1E)
        val edgeStroke = Stroke(width = 0.65.dp.toPx())
        val shadowDx = 0.8.dp.toPx()
        val shadowDy = 2.dp.toPx()
        val grainAlpha = if (isDark) 0.14f else 0.42f
        val vignetteBrush = Brush.radialGradient(
            colors = if (isDark) {
                listOf(Color.Transparent, Color.Black.copy(alpha = 0.16f))
            } else {
                listOf(Color.Transparent, Color(0x145E4831))
            },
            center = Offset(size.width * 0.5f, size.height * 0.46f),
            radius = (size.maxDimension * 0.72f).coerceAtLeast(1f),
        )

        onDrawBehind {
            translate(left = shadowDx, top = shadowDy) {
                drawPath(path = stampPath, color = shadowColor)
            }
            drawPath(path = stampPath, color = paperColor)
            clipPath(stampPath) {
                if (paperBrush != null) {
                    drawRect(brush = paperBrush, alpha = grainAlpha)
                }
                drawRect(brush = vignetteBrush)
            }
            drawPath(path = stampPath, color = edgeColor, style = edgeStroke)
        }
    }
}

/**
 * Draws the decorative circular postmark + wavy cancellation lines watermark.
 * Used on Hero summary card and Item Detail showcase.
 */
@Composable
fun VintagePostmarkWatermark(
    modifier: Modifier = Modifier,
    color: Color = LocalEverthingPalette.current.stampPostmark,
    stampText: String? = null,
    waveOnLeft: Boolean = true,
    rotationDegrees: Float = -6f,
) {
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier.graphicsLayer { rotationZ = rotationDegrees },
    ) {
        val circleDiameter = (minOf(maxWidth, maxHeight) * 0.84f).coerceAtLeast(24.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val circleRadius = (size.minDimension * 0.42f).coerceAtLeast(12.dp.toPx())
                    val circleCenter = if (waveOnLeft) {
                        Offset(size.width - circleRadius - 2.dp.toPx(), size.height * 0.5f)
                    } else {
                        Offset(circleRadius + 2.dp.toPx(), size.height * 0.5f)
                    }
                    val outerStroke = Stroke(width = 1.2.dp.toPx())
                    val innerStroke = Stroke(
                        width = 0.85.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 3f), 0f),
                    )
                    val innerRingColor = color.copy(alpha = color.alpha * 0.72f)
                    val waveColor = color.copy(alpha = color.alpha * 0.82f)
                    val waveStroke = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round)

                    val waveCount = 4
                    val waveSpanY = circleRadius * 0.88f
                    val startY = circleCenter.y - waveSpanY / 2f
                    val gapY = waveSpanY / (waveCount - 1)
                    val waveStartX = if (waveOnLeft) 0f else circleCenter.x + circleRadius * 0.55f
                    val waveEndX = if (waveOnLeft) circleCenter.x - circleRadius * 0.55f else size.width
                    val waveLen = (waveEndX - waveStartX).coerceAtLeast(0f)
                    val wavePaths = if (waveLen > 6.dp.toPx()) {
                        val amp = 1.8.dp.toPx()
                        List(waveCount) { i ->
                            val yBase = startY + i * gapY
                            Path().apply {
                                val steps = 18
                                for (s in 0..steps) {
                                    val t = s.toFloat() / steps
                                    val x = waveStartX + t * waveLen
                                    val y = yBase + sin(t * 2.5 * PI).toFloat() * amp
                                    if (s == 0) moveTo(x, y) else lineTo(x, y)
                                }
                            }
                        }
                    } else {
                        emptyList()
                    }

                    onDrawBehind {
                        drawCircle(
                            color = color,
                            radius = circleRadius,
                            center = circleCenter,
                            style = outerStroke,
                        )
                        drawCircle(
                            color = innerRingColor,
                            radius = circleRadius * 0.84f,
                            center = circleCenter,
                            style = innerStroke,
                        )
                        wavePaths.forEach { wavePath ->
                            drawPath(path = wavePath, color = waveColor, style = waveStroke)
                        }
                    }
                },
        )
        if (!stampText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(if (waveOnLeft) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(
                        start = if (waveOnLeft) 0.dp else 2.dp,
                        end = if (waveOnLeft) 2.dp else 0.dp,
                    )
                    .size(circleDiameter),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stampText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = color.copy(alpha = (color.alpha * 1.75f).coerceAtMost(0.88f)),
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Vintage postage stamp showcase frame (used for AddEdit icon box, ItemDetail hero thumbnail, Wishlist empty state).
 */
@Composable
fun VintageStampShowcaseFrame(
    modifier: Modifier = Modifier,
    size: Dp = 116.dp,
    ornate: Boolean = false,
    accentColor: Color = LocalEverthingPalette.current.frameBorderOuter,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalEverthingPalette.current
    Box(
        modifier = modifier
            .size(size)
            .vintageStampPaperSurface(
                paperColor = palette.card,
                edgeColor = palette.frameBorderInner,
                isDark = palette.isDark,
                toothRadius = 2.6.dp,
                toothPitch = 9.dp,
            )
            .drawWithCache {
                val outerInset = 8.dp.toPx()
                val innerInset = 11.5.dp.toPx()
                val outerStroke = Stroke(width = if (ornate) 1.4.dp.toPx() else 0.9.dp.toPx())
                val innerStroke = Stroke(width = 0.75.dp.toPx())
                val dashStroke = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.5.dp.toPx()), 0f),
                )
                val innerPath = buildVintageNotchedRectPath(
                    left = innerInset,
                    top = innerInset,
                    right = this.size.width - innerInset,
                    bottom = this.size.height - innerInset,
                    notch = 6.dp.toPx(),
                )
                val cornerDotRadius = 1.8.dp.toPx()
                val cornerInset = 9.5.dp.toPx()
                val pressBreakStroke = Stroke(
                    width = 0.8.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(1.0.dp.toPx(), 11.dp.toPx(), 0.8.dp.toPx(), 17.dp.toPx()),
                        2.dp.toPx(),
                    ),
                )
                val grainBreakColor = palette.card.copy(alpha = 0.30f)
                onDrawBehind {
                    drawRect(
                        color = accentColor,
                        topLeft = Offset(outerInset, outerInset),
                        size = Size(this.size.width - outerInset * 2f, this.size.height - outerInset * 2f),
                        style = outerStroke,
                    )
                    drawRect(
                        color = grainBreakColor,
                        topLeft = Offset(outerInset, outerInset),
                        size = Size(this.size.width - outerInset * 2f, this.size.height - outerInset * 2f),
                        style = pressBreakStroke,
                    )
                    if (ornate) {
                        // Filigree dotted inner accent border
                        val midInset = (outerInset + innerInset) * 0.5f
                        drawRect(
                            color = accentColor.copy(alpha = 0.55f),
                            topLeft = Offset(midInset, midInset),
                            size = Size(this.size.width - midInset * 2f, this.size.height - midInset * 2f),
                            style = dashStroke,
                        )
                        // Subtle corner ornaments
                        val corners = listOf(
                            Offset(cornerInset, cornerInset),
                            Offset(this.size.width - cornerInset, cornerInset),
                            Offset(cornerInset, this.size.height - cornerInset),
                            Offset(this.size.width - cornerInset, this.size.height - cornerInset),
                        )
                        corners.forEach { pt ->
                            drawCircle(color = accentColor.copy(alpha = 0.7f), radius = cornerDotRadius, center = pt)
                        }
                    }
                    drawPath(
                        path = innerPath,
                        color = accentColor.copy(alpha = 0.65f),
                        style = innerStroke,
                    )
                    drawPath(
                        path = innerPath,
                        color = grainBreakColor,
                        style = pressBreakStroke,
                    )
                }
            }
            .padding(if (ornate) 16.dp else 13.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Draws a realistic letterpress-printed double hairline frame inside a postage stamp card:
 * - Outer bold ink border + inner fine border with slight print-texture ink micro-breaks
 *   so lines look press-printed on textured paper rather than sterile digital vectors.
 * - Bottom border leaves clean room for the straddling serrated ticket price ribbon.
 */
fun Modifier.vintageStampInnerFrame(
    inkColor: Color,
    paperColor: Color,
    inset: Dp = 10.dp,
    bottomInset: Dp = 20.dp,
    seed: Int = 0,
): Modifier = drawWithCache {
    val insetPx = inset.toPx()
    val bottomInsetPx = bottomInset.toPx()
    val left = insetPx
    val top = insetPx
    val right = (size.width - insetPx).coerceAtLeast(left + 8f)
    val bottom = (size.height - bottomInsetPx).coerceAtLeast(top + 8f)
    val innerGap = 2.8.dp.toPx()

    val outerStroke = Stroke(width = 1.35.dp.toPx())
    val innerStroke = Stroke(width = 0.72.dp.toPx())

    // Subtle press-ink grain breaks overlaid in paperColor to mimic letterpress ink absorption
    val phaseA = ((seed and 0x7) * 3.1f).dp.toPx()
    val phaseB = (((seed ushr 3) and 0x7) * 4.3f).dp.toPx()
    val letterpressBreakOuter = Stroke(
        width = 0.9.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(
            floatArrayOf(1.1.dp.toPx(), 13.dp.toPx(), 0.8.dp.toPx(), 21.dp.toPx(), 1.3.dp.toPx(), 17.dp.toPx()),
            phaseA,
        ),
    )
    val letterpressBreakInner = Stroke(
        width = 0.65.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(
            floatArrayOf(0.9.dp.toPx(), 11.dp.toPx(), 1.1.dp.toPx(), 19.dp.toPx()),
            phaseB,
        ),
    )

    val outerRectSize = Size(right - left, bottom - top)
    val iLeft = left + innerGap
    val iTop = top + innerGap
    val innerRectSize = Size(
        (right - innerGap - iLeft).coerceAtLeast(2f),
        (bottom - innerGap - iTop).coerceAtLeast(2f),
    )
    val outerColor = inkColor.copy(alpha = 0.78f)
    val innerColor = inkColor.copy(alpha = 0.48f)
    val grainBreakColor = paperColor.copy(alpha = 0.30f)

    onDrawBehind {
        // Outer press border + subtle ink micro-grain
        drawRect(
            color = outerColor,
            topLeft = Offset(left, top),
            size = outerRectSize,
            style = outerStroke,
        )
        drawRect(
            color = grainBreakColor,
            topLeft = Offset(left, top),
            size = outerRectSize,
            style = letterpressBreakOuter,
        )
        // Inner parallel fine border
        drawRect(
            color = innerColor,
            topLeft = Offset(iLeft, iTop),
            size = innerRectSize,
            style = innerStroke,
        )
        drawRect(
            color = grainBreakColor,
            topLeft = Offset(iLeft, iTop),
            size = innerRectSize,
            style = letterpressBreakInner,
        )
    }
}

/**
 * Top-left circular ink postmark stamp displaying service days or usage count, complete with
 * concentric double rings, horizontal date-band lines, subtle top/bottom ornament dots,
 * and 4 wavy cancellation lines extending to the right (inspired by real postal handstamps).
 */
@Composable
fun VintageDaysPostmarkBadge(
    text: String,
    animateCount: Int? = null,
    inkColor: Color,
    paperColor: Color,
    hasAttentionAlert: Boolean = false,
    alertColor: Color = LocalEverthingPalette.current.amber,
    modifier: Modifier = Modifier,
) {
    val diameter = 46.dp
    val waveExtend = 34.dp
    Box(
        modifier = modifier
            .width(diameter + waveExtend)
            .height(diameter)
            .graphicsLayer { rotationZ = -7f },
    ) {
        // Vector postmark rings + wavy cancellation lines drawn strictly in cached draw phase
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val r = (diameter.toPx() * 0.5f) - 1.dp.toPx()
                    val cx = diameter.toPx() * 0.5f
                    val cy = size.height * 0.5f
                    val innerR = r - 3.dp.toPx()
                    val outerStroke = Stroke(width = 1.3.dp.toPx())
                    val innerStroke = Stroke(width = 0.72.dp.toPx())
                    val inkBreakStroke = Stroke(
                        width = 0.9.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(1.1.dp.toPx(), 8.5.dp.toPx(), 0.8.dp.toPx(), 13.dp.toPx()),
                            1.5.dp.toPx(),
                        ),
                    )
                    val bandHalfH = r * 0.37f
                    val bandChordHalfW = kotlin.math.sqrt((innerR * innerR - bandHalfH * bandHalfH).coerceAtLeast(1f))

                    // 4 wavy cancellation lines flowing smoothly out of the right side of the ring
                    val waveCount = 4
                    val waveStartX = cx + r * 0.82f
                    val waveLen = waveExtend.toPx() + r * 0.14f
                    val waveAmp = 1.55.dp.toPx()
                    val waveSpacing = 4.6.dp.toPx()
                    val wavePaths = List(waveCount) { idx ->
                        val baseY = cy + (idx - (waveCount - 1) / 2f) * waveSpacing
                        Path().apply {
                            val steps = 20
                            for (s in 0..steps) {
                                val t = s.toFloat() / steps.toFloat()
                                val x = waveStartX + t * waveLen
                                val y = baseY + sin(t * 2.15 * PI).toFloat() * waveAmp
                                if (s == 0) moveTo(x, y) else lineTo(x, y)
                            }
                        }
                    }
                    val waveStroke = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round)
                    val lineInk = inkColor.copy(alpha = 0.84f)
                    val softInk = inkColor.copy(alpha = 0.56f)
                    val waveInk = inkColor.copy(alpha = 0.44f)
                    val paperBreak = paperColor.copy(alpha = 0.34f)
                    val dotYOffset = bandHalfH + (innerR - bandHalfH) * 0.50f
                    val dotSideDx = 4.2.dp.toPx()

                    onDrawBehind {
                        // Subtle translucent paper halo inside circle so postmark text stays crisp over corner border
                        drawCircle(
                            color = paperColor.copy(alpha = 0.82f),
                            radius = r,
                            center = Offset(cx, cy),
                        )
                        // Wavy cancellation lines
                        wavePaths.forEach { wp ->
                            drawPath(path = wp, color = waveInk, style = waveStroke)
                        }
                        // Concentric double postmark rings
                        drawCircle(color = lineInk, radius = r, center = Offset(cx, cy), style = outerStroke)
                        drawCircle(color = paperBreak, radius = r, center = Offset(cx, cy), style = inkBreakStroke)
                        drawCircle(color = softInk, radius = innerR, center = Offset(cx, cy), style = innerStroke)

                        // Horizontal top & bottom date-band framing lines
                        drawLine(
                            color = softInk,
                            start = Offset(cx - bandChordHalfW, cy - bandHalfH),
                            end = Offset(cx + bandChordHalfW, cy - bandHalfH),
                            strokeWidth = 0.72.dp.toPx(),
                        )
                        drawLine(
                            color = softInk,
                            start = Offset(cx - bandChordHalfW, cy + bandHalfH),
                            end = Offset(cx + bandChordHalfW, cy + bandHalfH),
                            strokeWidth = 0.72.dp.toPx(),
                        )

                        // Subtle archival ornament dots in top & bottom arcs (crisp even on small grid cards)
                        listOf(-1f, 1f).forEach { dir ->
                            val y = cy + dir * dotYOffset
                            drawCircle(color = softInk, radius = 1.05.dp.toPx(), center = Offset(cx, y))
                            drawCircle(color = softInk.copy(alpha = 0.65f), radius = 0.75.dp.toPx(), center = Offset(cx - dotSideDx, y + dir * -0.5.dp.toPx()))
                            drawCircle(color = softInk.copy(alpha = 0.65f), radius = 0.75.dp.toPx(), center = Offset(cx + dotSideDx, y + dir * -0.5.dp.toPx()))
                        }
                    }
                },
        )

        // Centered days/count text inside the circular postmark
        Box(
            modifier = Modifier
                .size(diameter)
                .padding(horizontal = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (animateCount != null) {
                AnimatedContent(
                    targetState = animateCount,
                    transitionSpec = {
                        (slideInVertically(EverthingMotion.effectsTween(160)) { it / 2 } + fadeIn(EverthingMotion.effectsTween(140))) togetherWith
                            (slideOutVertically(EverthingMotion.effectsTween(120)) { -it / 2 } + fadeOut(EverthingMotion.microTween()))
                    },
                    label = "postmarkCountTick",
                ) { c ->
                    AutoFitText(
                        text = "${c}次",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkColor,
                        minScale = 0.68f,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                AutoFitText(
                    text = text,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = inkColor,
                    minScale = 0.68f,
                    textAlign = TextAlign.Center,
                )
            }

            if (hasAttentionAlert) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 2.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(alertColor),
                )
            }
        }
    }
}

/**
 * Vintage serrated ticket-stub price plaque (notched semicircular scallops on left & right edges,
 * crisp recessed cream hairline inside) straddling the bottom border of a Vintage stamp card.
 */
@Composable
fun VintageTicketPriceRibbon(
    ticketColor: Color,
    innerLineColor: Color = Color(0x66FAF6EC),
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .drawWithCache {
                val w = size.width
                val h = size.height
                val notchCount = 3
                val r = (h / (notchCount * 2f + 2.6f)).coerceIn(1.6.dp.toPx(), 2.8.dp.toPx())
                val pitch = h / (notchCount + 0.6f)
                val startY = (h - pitch * (notchCount - 1)) * 0.5f

                val ticketPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    // Right edge inward semicircular notches
                    for (i in 0 until notchCount) {
                        val cy = startY + i * pitch
                        lineTo(w, (cy - r).coerceAtLeast(0f))
                        arcTo(
                            rect = Rect(w - r, cy - r, w + r, cy + r),
                            startAngleDegrees = 270f,
                            sweepAngleDegrees = -180f,
                            forceMoveTo = false,
                        )
                    }
                    lineTo(w, h)
                    lineTo(0f, h)
                    // Left edge inward semicircular notches
                    for (i in (notchCount - 1) downTo 0) {
                        val cy = startY + i * pitch
                        lineTo(0f, (cy + r).coerceAtMost(h))
                        arcTo(
                            rect = Rect(-r, cy - r, r, cy + r),
                            startAngleDegrees = 90f,
                            sweepAngleDegrees = -180f,
                            forceMoveTo = false,
                        )
                    }
                    close()
                }
                val insetX = r + 2.4.dp.toPx()
                val insetY = 2.4.dp.toPx()
                val innerStroke = Stroke(width = 0.65.dp.toPx())
                val shadowColor = Color.Black.copy(alpha = 0.14f)

                onDrawBehind {
                    translate(left = 0f, top = 1.dp.toPx()) {
                        drawPath(path = ticketPath, color = shadowColor)
                    }
                    drawPath(path = ticketPath, color = ticketColor)
                    if (w > insetX * 2f + 4f && h > insetY * 2f + 2f) {
                        drawRect(
                            color = innerLineColor,
                            topLeft = Offset(insetX, insetY),
                            size = Size(w - insetX * 2f, h - insetY * 2f),
                            style = innerStroke,
                        )
                    }
                }
            }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
