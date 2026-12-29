package com.dalean.everthing.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.R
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
 * Draws the vintage double-line notched archival card background (used by IosCard in Vintage skin).
 */
fun Modifier.vintageArchivalCardSurface(
    cardColor: Color,
    outerBorderColor: Color,
    innerBorderColor: Color,
    isDark: Boolean,
    cornerRadius: Dp = 10.dp,
    notchSize: Dp = 7.dp,
): Modifier = drawWithCache {
    val outerCr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    val inset = 4.5.dp.toPx()
    val notchPx = notchSize.toPx()
    val outerStroke = Stroke(width = 1.dp.toPx())
    val innerStroke = Stroke(width = 0.75.dp.toPx())
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.28f) else Color(0x183D2E1E)
    val shadowOffsetY = 2.dp.toPx()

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
        // Paper card fill
        drawRoundRect(
            color = cardColor,
            size = size,
            cornerRadius = outerCr,
        )
        // Outer fine border
        drawRoundRect(
            color = outerBorderColor,
            size = size,
            cornerRadius = outerCr,
            style = outerStroke,
        )
        // Inner notched vintage border
        if (innerPath != null) {
            drawPath(
                path = innerPath,
                color = innerBorderColor,
                style = innerStroke,
            )
        }
    }
}

/**
 * Draws a postage-stamp perforated paper surface with cached Path (high-FPS safe in LazyVerticalGrid).
 */
fun Modifier.vintageStampPaperSurface(
    paperColor: Color,
    edgeColor: Color,
    isDark: Boolean,
    toothRadius: Dp = 3.2.dp,
    toothPitch: Dp = 10.5.dp,
): Modifier = drawWithCache {
    val stampPath = buildStampPerforationPath(
        width = size.width,
        height = size.height,
        toothRadius = toothRadius.toPx(),
        toothPitch = toothPitch.toPx(),
    )
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.34f) else Color(0x1E3D2E1E)
    val edgeStroke = Stroke(width = 0.65.dp.toPx())
    val shadowDx = 0.8.dp.toPx()
    val shadowDy = 2.dp.toPx()

    onDrawBehind {
        translate(left = shadowDx, top = shadowDy) {
            drawPath(path = stampPath, color = shadowColor)
        }
        drawPath(path = stampPath, color = paperColor)
        drawPath(path = stampPath, color = edgeColor, style = edgeStroke)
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
                onDrawBehind {
                    drawRect(
                        color = accentColor,
                        topLeft = Offset(outerInset, outerInset),
                        size = Size(this.size.width - outerInset * 2f, this.size.height - outerInset * 2f),
                        style = outerStroke,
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
                }
            }
            .padding(if (ornate) 16.dp else 13.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Draws the vintage stamp colored double inner frame with cached Paths and Strokes
 * (high-FPS safe in LazyVerticalGrid).
 */
fun Modifier.vintageStampInnerFrame(
    bandColor: Color,
    progressTextLength: Int,
    hasAttentionAlert: Boolean,
    inset: Dp = 11.dp,
    notch: Dp = 6.dp,
): Modifier = drawWithCache {
    val insetPx = inset.toPx()
    val notchPx = notch.toPx()
    val alertExtra = if (hasAttentionAlert) 10.dp.toPx() else 0f
    val topBreakWidthPx = (progressTextLength * 8.sp.toPx() + 18.dp.toPx() + alertExtra)
        .coerceAtMost(size.width * 0.56f)
    val left = insetPx
    val top = insetPx
    val right = size.width - insetPx
    val bottom = size.height - insetPx
    val outerStroke = Stroke(width = 1.25.dp.toPx())
    val innerStroke = Stroke(width = 0.7.dp.toPx())
    val innerGap = 3.2.dp.toPx()
    val outerColor = bandColor.copy(alpha = 0.85f)
    val innerColor = bandColor.copy(alpha = 0.45f)

    // Outer colored frame with top-left gap for the service-days label
    val outerPath = Path().apply {
        moveTo(left + topBreakWidthPx, top)
        lineTo(right, top)
        lineTo(right, bottom)
        lineTo(left, bottom)
        lineTo(left, top + 16.sp.toPx())
    }

    // Inner parallel fine line with subtle top-right concave notch
    val iLeft = left + innerGap
    val iTop = top + innerGap
    val iRight = right - innerGap
    val iBottom = bottom - innerGap
    val innerPath = Path().apply {
        moveTo(left + topBreakWidthPx + 2.dp.toPx(), iTop)
        lineTo(iRight - notchPx, iTop)
        arcTo(
            rect = Rect(iRight - notchPx, iTop - notchPx, iRight + notchPx, iTop + notchPx),
            startAngleDegrees = 180f,
            sweepAngleDegrees = -90f,
            forceMoveTo = false,
        )
        lineTo(iRight, iBottom)
        lineTo(iLeft, iBottom)
        lineTo(iLeft, top + 18.sp.toPx())
    }

    onDrawBehind {
        drawPath(path = outerPath, color = outerColor, style = outerStroke)
        drawPath(path = innerPath, color = innerColor, style = innerStroke)
    }
}
