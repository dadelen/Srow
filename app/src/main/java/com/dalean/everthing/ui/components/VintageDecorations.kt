package com.dalean.everthing.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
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
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalean.everthing.R
import com.dalean.everthing.ui.theme.EverthingMotion
import com.dalean.everthing.ui.theme.EverthingPalette
import com.dalean.everthing.ui.theme.LocalEverthingPalette
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private val VintageLightImageFilter: ColorFilter = run {
    val sat = ColorMatrix().apply { setToSaturation(0.88f) }
    val warm = ColorMatrix(
        floatArrayOf(
            1.00f, 0f, 0f, 0f, 2f,
            0f, 0.99f, 0f, 0f, 1f,
            0f, 0f, 0.95f, 0f, -1f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    warm.timesAssign(sat)
    ColorFilter.colorMatrix(warm)
}

private val VintageDarkImageFilter: ColorFilter = run {
    val sat = ColorMatrix().apply { setToSaturation(0.88f) }
    val warm = ColorMatrix(
        floatArrayOf(
            0.96f, 0f, 0f, 0f, 2f,
            0f, 0.94f, 0f, 0f, 1f,
            0f, 0f, 0.90f, 0f, -1f,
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

internal object VintagePaperBrushCache {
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
 * Bounded pixel-exact raster cache for static vintage letterpress & perforated stamp surfaces.
 * Turns expensive per-frame non-convex stencil clipPath + ImageShader + multi-circle loops
 * into a single 1:1 native-pixel GPU texture blit with zero visual difference.
 */
internal object VintageRasterCache {
    private const val MAX_CACHE_KB = 12 * 1024 // 12 MB cap across all static vintage surfaces
    private val cache = object : LruCache<Any, ImageBitmap>(MAX_CACHE_KB) {
        override fun sizeOf(key: Any, value: ImageBitmap): Int {
            return ((value.width.toLong() * value.height.toLong() * 4L) / 1024L)
                .toInt()
                .coerceAtLeast(1)
        }
    }

    fun getOrBake(
        key: Any,
        widthPx: Int,
        heightPx: Int,
        padPx: Int,
        density: Density,
        layoutDirection: LayoutDirection,
        draw: DrawScope.() -> Unit,
    ): ImageBitmap? {
        if (widthPx <= 0 || heightPx <= 0) return null
        cache.get(key)?.let { return it }
        val totalW = widthPx + padPx * 2
        val totalH = heightPx + padPx * 2
        val estimatedKb = (totalW.toLong() * totalH.toLong() * 4L) / 1024L
        if (totalW > 4096 || totalH > 4096 || estimatedKb > 4096L) return null
        val bitmap = runCatching {
            ImageBitmap(totalW, totalH, ImageBitmapConfig.Argb8888)
        }.getOrNull() ?: return null
        val canvas = Canvas(bitmap)
        CanvasDrawScope().draw(
            density = density,
            layoutDirection = layoutDirection,
            canvas = canvas,
            size = Size(totalW.toFloat(), totalH.toFloat()),
        ) {
            translate(left = padPx.toFloat(), top = padPx.toFloat()) {
                draw()
            }
        }
        cache.put(key, bitmap)
        return bitmap
    }
}

internal data class BatchedGrainPaths(
    val lowPath: Path,
    val midPath: Path,
    val highPath: Path,
    val hasLow: Boolean,
    val hasMid: Boolean,
    val hasHigh: Boolean,
)

/**
 * Batches dozens of tiny letterpress ink-bleed circles into at most 3 Paths by alpha tier,
 * eliminating per-frame drawCircle loops & Color.copy() allocations.
 */
internal fun batchLetterpressGrains(grains: List<LetterpressGrain>): BatchedGrainPaths {
    val low = Path()
    val mid = Path()
    val high = Path()
    var hasLow = false
    var hasMid = false
    var hasHigh = false
    for (g in grains) {
        val r = g.radius
        val rect = Rect(g.center.x - r, g.center.y - r, g.center.x + r, g.center.y + r)
        when {
            g.alphaScale < 0.34f -> {
                low.addOval(rect)
                hasLow = true
            }
            g.alphaScale < 0.46f -> {
                mid.addOval(rect)
                hasMid = true
            }
            else -> {
                high.addOval(rect)
                hasHigh = true
            }
        }
    }
    return BatchedGrainPaths(low, mid, high, hasLow, hasMid, hasHigh)
}

internal fun DrawScope.drawBatchedGrains(
    batched: BatchedGrainPaths,
    baseColor: Color,
    alphaMultiplier: Float = 1f,
) {
    val a = baseColor.alpha * alphaMultiplier
    if (batched.hasLow) {
        drawPath(batched.lowPath, color = baseColor.copy(alpha = (a * 0.28f).coerceIn(0f, 1f)))
    }
    if (batched.hasMid) {
        drawPath(batched.midPath, color = baseColor.copy(alpha = (a * 0.40f).coerceIn(0f, 1f)))
    }
    if (batched.hasHigh) {
        drawPath(batched.highPath, color = baseColor.copy(alpha = (a * 0.52f).coerceIn(0f, 1f)))
    }
}

private data class StampPaperCacheKey(
    val wPx: Int,
    val hPx: Int,
    val paperArgb: ULong,
    val edgeArgb: ULong,
    val isDark: Boolean,
    val toothRadiusBits: Int,
    val toothPitchBits: Int,
    val hasPaperBrush: Boolean,
)

private data class PostmarkCacheKey(
    val wPx: Int,
    val hPx: Int,
    val inkArgb: ULong,
    val paperArgb: ULong,
    val seed: Int,
)

private data class TicketCacheKey(
    val wPx: Int,
    val hPx: Int,
    val ticketArgb: ULong,
    val hasPaperBrush: Boolean,
)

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
        val grainAlpha = if (palette.isDark) 0.22f else 0.50f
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
 * Deterministic fast hash in [0f, 1f) for reproducible letterpress ink micro-jitter & gaps
 * (zero allocation during draw, zero flicker across recompositions or scrolls).
 */
private fun lpHash01(seed: Int, idx: Int): Float {
    var x = seed * 374761393 + idx * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0x7FFFFFFF).toFloat() / 2147483648f
}

private fun lpSigned(seed: Int, idx: Int): Float = lpHash01(seed, idx) * 2f - 1f

internal data class LetterpressGrain(
    val center: Offset,
    val radius: Float,
    val alphaScale: Float,
)

/**
 * Generates deterministic fine ink-bleed grains clinging closely along a line segment
 * (simulates letterpress ink settling into rough cotton-paper fibers along the stroke edge).
 */
internal fun appendSegmentEdgeGrains(
    out: MutableList<LetterpressGrain>,
    startX: Float,
    startY: Float,
    endX: Float,
    endY: Float,
    spacingPx: Float,
    spreadPx: Float,
    minRadiusPx: Float,
    maxRadiusPx: Float,
    densityChance: Float,
    seed: Int,
) {
    val dx = endX - startX
    val dy = endY - startY
    val len = hypot(dx, dy)
    if (len < 2f) return
    val count = (len / spacingPx).toInt().coerceAtLeast(1)
    val nx = -dy / len
    val ny = dx / len
    for (i in 0 until count) {
        if (lpHash01(seed xor 0x6B1D, i) > densityChance) continue
        val t = (i.toFloat() + lpHash01(seed xor 0x1A2F, i)) / count.toFloat()
        // Cling tightly to either side of the ink edge
        val side = if (lpHash01(seed xor 0x4C91, i) > 0.5f) 1f else -1f
        val dist = (0.35f + lpHash01(seed xor 0x7E3B, i) * 0.65f) * spreadPx * side
        val radius = minRadiusPx + lpHash01(seed xor 0x3D85, i) * (maxRadiusPx - minRadiusPx)
        val alphaScale = 0.22f + lpHash01(seed xor 0x55C7, i) * 0.34f
        out.add(
            LetterpressGrain(
                center = Offset(startX + dx * t + nx * dist, startY + dy * t + ny * dist),
                radius = radius,
                alphaScale = alphaScale,
            )
        )
    }
}

internal fun buildRectEdgeGrains(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    spacingPx: Float,
    spreadPx: Float,
    minRadiusPx: Float,
    maxRadiusPx: Float,
    densityChance: Float,
    seed: Int,
): List<LetterpressGrain> = buildList {
    appendSegmentEdgeGrains(this, left, top, right, top, spacingPx, spreadPx, minRadiusPx, maxRadiusPx, densityChance, seed * 31 + 1)
    appendSegmentEdgeGrains(this, right, top, right, bottom, spacingPx, spreadPx, minRadiusPx, maxRadiusPx, densityChance, seed * 31 + 2)
    appendSegmentEdgeGrains(this, right, bottom, left, bottom, spacingPx, spreadPx, minRadiusPx, maxRadiusPx, densityChance, seed * 31 + 3)
    appendSegmentEdgeGrains(this, left, bottom, left, top, spacingPx, spreadPx, minRadiusPx, maxRadiusPx, densityChance, seed * 31 + 4)
}

internal fun buildCircleEdgeGrains(
    cx: Float,
    cy: Float,
    radius: Float,
    spreadPx: Float,
    minRadiusPx: Float,
    maxRadiusPx: Float,
    count: Int,
    seed: Int,
): List<LetterpressGrain> = buildList(count) {
    for (i in 0 until count) {
        val angle = ((i.toFloat() + lpHash01(seed xor 0x2A11, i)) / count.toFloat() * 2.0 * PI).toFloat()
        val side = if (lpHash01(seed xor 0x5F23, i) > 0.5f) 1f else -1f
        val dist = (0.35f + lpHash01(seed xor 0x8D41, i) * 0.65f) * spreadPx * side
        val r = radius + dist
        val grainR = minRadiusPx + lpHash01(seed xor 0x41B9, i) * (maxRadiusPx - minRadiusPx)
        val alphaScale = 0.24f + lpHash01(seed xor 0x77A3, i) * 0.34f
        add(
            LetterpressGrain(
                center = Offset(cx + cos(angle) * r, cy + sin(angle) * r),
                radius = grainR,
                alphaScale = alphaScale,
            )
        )
    }
}

/**
 * Appends an organic letterpress-printed line segment into [path]:
 * - Subdivides into tiny steps with subtle perpendicular micro-jitter (cotton paper tooth)
 * - Introduces real irregular dry-ink micro-gaps (actual breaks exposing paper underneath)
 */
internal fun appendLetterpressSegment(
    path: Path,
    startX: Float,
    startY: Float,
    endX: Float,
    endY: Float,
    stepPx: Float,
    jitterPx: Float,
    gapChance: Float,
    seed: Int,
) {
    val dx = endX - startX
    val dy = endY - startY
    val len = hypot(dx, dy)
    if (len < 1f) return
    val steps = (len / stepPx).toInt().coerceAtLeast(2)
    // Unit normal vector for perpendicular rough-paper displacement
    val nx = -dy / len
    val ny = dx / len
    var penDown = false
    for (i in 0..steps) {
        val t = i.toFloat() / steps.toFloat()
        // Keep exact start/end corners anchored so borders still meet cleanly
        val edgeDamp = if (i == 0 || i == steps) 0f else 1f
        val j = lpSigned(seed, i * 3 + 1) * jitterPx * edgeDamp
        val x = startX + dx * t + nx * j
        val y = startY + dy * t + ny * j

        val isGap = i in 1 until steps && lpHash01(seed xor 0x5A17, i) < gapChance
        if (isGap) {
            penDown = false
        } else {
            if (!penDown) {
                path.moveTo(x, y)
                penDown = true
            } else {
                path.lineTo(x, y)
            }
        }
    }
}

/**
 * Builds a single organic letterpress line path between two points.
 */
internal fun buildLetterpressLinePath(
    startX: Float,
    startY: Float,
    endX: Float,
    endY: Float,
    stepPx: Float,
    jitterPx: Float,
    gapChance: Float,
    seed: Int,
): Path = Path().apply {
    appendLetterpressSegment(this, startX, startY, endX, endY, stepPx, jitterPx, gapChance, seed)
}

/**
 * Builds a rough letterpress-printed rectangle path with real irregular micro-gaps and paper-tooth jitter.
 */
internal fun buildLetterpressRectPath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    stepPx: Float,
    jitterPx: Float,
    gapChance: Float,
    seed: Int,
): Path = Path().apply {
    appendLetterpressSegment(this, left, top, right, top, stepPx, jitterPx, gapChance, seed * 31 + 1)
    appendLetterpressSegment(this, right, top, right, bottom, stepPx, jitterPx, gapChance, seed * 31 + 2)
    appendLetterpressSegment(this, right, bottom, left, bottom, stepPx, jitterPx, gapChance, seed * 31 + 3)
    appendLetterpressSegment(this, left, bottom, left, top, stepPx, jitterPx, gapChance, seed * 31 + 4)
}

/**
 * Builds a rough letterpress-printed rounded rectangle path (straight sides jittered & broken,
 * corners softly curved with micro-jitter).
 */
internal fun buildLetterpressRoundRectPath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    cornerRadius: Float,
    stepPx: Float,
    jitterPx: Float,
    gapChance: Float,
    seed: Int,
): Path = Path().apply {
    val r = cornerRadius.coerceAtMost(((right - left).coerceAtMost(bottom - top)) * 0.45f).coerceAtLeast(0f)
    if (r < 1f) {
        return buildLetterpressRectPath(left, top, right, bottom, stepPx, jitterPx, gapChance, seed)
    }
    appendLetterpressSegment(this, left + r, top, right - r, top, stepPx, jitterPx, gapChance, seed * 37 + 1)
    appendLetterpressArc(this, right - r, top + r, r, -90f, 90f, jitterPx * 0.7f, gapChance * 0.5f, seed * 37 + 2)
    appendLetterpressSegment(this, right, top + r, right, bottom - r, stepPx, jitterPx, gapChance, seed * 37 + 3)
    appendLetterpressArc(this, right - r, bottom - r, r, 0f, 90f, jitterPx * 0.7f, gapChance * 0.5f, seed * 37 + 4)
    appendLetterpressSegment(this, right - r, bottom, left + r, bottom, stepPx, jitterPx, gapChance, seed * 37 + 5)
    appendLetterpressArc(this, left + r, bottom - r, r, 90f, 90f, jitterPx * 0.7f, gapChance * 0.5f, seed * 37 + 6)
    appendLetterpressSegment(this, left, bottom - r, left, top + r, stepPx, jitterPx, gapChance, seed * 37 + 7)
    appendLetterpressArc(this, left + r, top + r, r, 180f, 90f, jitterPx * 0.7f, gapChance * 0.5f, seed * 37 + 8)
}

/**
 * Builds a rough letterpress-printed notched archival inner rectangle (concave quarter-circle corners
 * connected by rough broken ink straight edges).
 */
internal fun buildLetterpressNotchedRectPath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    notch: Float,
    stepPx: Float,
    jitterPx: Float,
    gapChance: Float,
    seed: Int,
): Path = Path().apply {
    val r = notch.coerceAtMost(((right - left).coerceAtMost(bottom - top)) * 0.22f).coerceAtLeast(1f)
    appendLetterpressSegment(this, left + r, top, right - r, top, stepPx, jitterPx, gapChance, seed * 41 + 1)
    appendLetterpressArc(this, right, top, r, 180f, -90f, jitterPx * 0.6f, gapChance * 0.4f, seed * 41 + 2)
    appendLetterpressSegment(this, right, top + r, right, bottom - r, stepPx, jitterPx, gapChance, seed * 41 + 3)
    appendLetterpressArc(this, right, bottom, r, 270f, -90f, jitterPx * 0.6f, gapChance * 0.4f, seed * 41 + 4)
    appendLetterpressSegment(this, right - r, bottom, left + r, bottom, stepPx, jitterPx, gapChance, seed * 41 + 5)
    appendLetterpressArc(this, left, bottom, r, 0f, -90f, jitterPx * 0.6f, gapChance * 0.4f, seed * 41 + 6)
    appendLetterpressSegment(this, left, bottom - r, left, top + r, stepPx, jitterPx, gapChance, seed * 41 + 7)
    appendLetterpressArc(this, left, top, r, 90f, -90f, jitterPx * 0.6f, gapChance * 0.4f, seed * 41 + 8)
}

private fun appendLetterpressArc(
    path: Path,
    cx: Float,
    cy: Float,
    radius: Float,
    startDeg: Float,
    sweepDeg: Float,
    jitterPx: Float,
    gapChance: Float,
    seed: Int,
) {
    val steps = (kotlin.math.abs(sweepDeg) / 14f).toInt().coerceAtLeast(4)
    var penDown = false
    for (i in 0..steps) {
        val t = i.toFloat() / steps.toFloat()
        val rad = ((startDeg + sweepDeg * t) * PI / 180.0).toFloat()
        val edgeDamp = if (i == 0 || i == steps) 0f else 1f
        val r = radius + lpSigned(seed, i * 2 + 1) * jitterPx * edgeDamp
        val x = cx + cos(rad) * r
        val y = cy + sin(rad) * r
        val isGap = i in 1 until steps && lpHash01(seed xor 0x3C71, i) < gapChance
        if (isGap) {
            penDown = false
        } else {
            if (!penDown) {
                path.moveTo(x, y)
                penDown = true
            } else {
                path.lineTo(x, y)
            }
        }
    }
}

/**
 * Builds a rough hand-stamped circular ink ring path with real irregular micro-gaps and subtle radial roughness.
 */
internal fun buildLetterpressCirclePath(
    cx: Float,
    cy: Float,
    radius: Float,
    jitterPx: Float,
    gapChance: Float,
    seed: Int,
): Path = Path().apply {
    val steps = 54
    var penDown = false
    for (i in 0..steps) {
        val rad = (i.toFloat() / steps.toFloat() * 2.0 * PI).toFloat()
        val r = radius + lpSigned(seed, i * 3 + 1) * jitterPx
        val x = cx + cos(rad) * r
        val y = cy + sin(rad) * r
        val isGap = i in 1 until steps && lpHash01(seed xor 0x2B93, i) < gapChance
        if (isGap) {
            penDown = false
        } else {
            if (!penDown) {
                moveTo(x, y)
                penDown = true
            } else {
                lineTo(x, y)
            }
        }
    }
}

/**
 * Builds a rough wavy postmark cancellation line with real irregular dry-ink micro-gaps.
 */
internal fun buildLetterpressWavePath(
    startX: Float,
    baseY: Float,
    waveLen: Float,
    waveAmp: Float,
    jitterPx: Float,
    gapChance: Float,
    seed: Int,
): Path = Path().apply {
    val steps = 24
    var penDown = false
    for (s in 0..steps) {
        val t = s.toFloat() / steps.toFloat()
        val x = startX + t * waveLen
        val y = baseY + sin(t * 2.15 * PI).toFloat() * waveAmp + lpSigned(seed, s * 2 + 1) * jitterPx
        val isGap = s in 1 until steps && lpHash01(seed xor 0x71E3, s) < gapChance
        if (isGap) {
            penDown = false
        } else {
            if (!penDown) {
                moveTo(x, y)
                penDown = true
            } else {
                lineTo(x, y)
            }
        }
    }
}

/**
 * Lightweight single-border paper container for Vintage Stamp grouped forms, settings, and
 * standard list cards — keeps warm paper texture without competing with hero archival cards
 * or postage stamp grid tiles.
 */
fun Modifier.vintageGroupedCardSurface(
    cardColor: Color,
    borderColor: Color,
    isDark: Boolean,
    cornerRadius: Dp = 10.dp,
): Modifier = composed {
    val context = LocalContext.current
    val paperBrush = remember(context) { VintagePaperBrushCache.get(context) }
    drawWithCache {
        val crPx = cornerRadius.toPx()
        val outerCr = CornerRadius(crPx, crPx)
        val stroke = Stroke(width = 0.85.dp.toPx())
        val paperGrainAlpha = if (isDark) 0.06f else 0.16f
        val strokeColor = borderColor.copy(alpha = borderColor.alpha * 0.72f)
        val half = 0.45.dp.toPx()
        val insetSize = Size(
            width = (size.width - half * 2f).coerceAtLeast(1f),
            height = (size.height - half * 2f).coerceAtLeast(1f),
        )

        onDrawBehind {
            drawRoundRect(
                color = cardColor,
                size = size,
                cornerRadius = outerCr,
            )
            if (paperBrush != null) {
                drawRoundRect(
                    brush = paperBrush,
                    size = size,
                    cornerRadius = outerCr,
                    alpha = paperGrainAlpha,
                )
            }
            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(half, half),
                size = insetSize,
                cornerRadius = outerCr,
                style = stroke,
            )
        }
    }
}

/**
 * Draws the vintage double-line notched archival card background (used by Hero/Overlay IosCard
 * in Vintage Stamp skin) with subtle cotton-paper grain and real irregular letterpress strokes.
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
        val stepPx = 4.2.dp.toPx()
        val jitterPx = 0.28.dp.toPx()
        val cardSeed = (size.width.toInt() * 31) xor (size.height.toInt() * 17) xor 0x1F3D

        val outerStroke = Stroke(width = 1.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val outerRoughStroke = Stroke(width = 0.55.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val innerStroke = Stroke(width = 0.65.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        val outerPathMain = buildLetterpressRoundRectPath(
            left = 0.5.dp.toPx(),
            top = 0.5.dp.toPx(),
            right = (size.width - 0.5.dp.toPx()).coerceAtLeast(2f),
            bottom = (size.height - 0.5.dp.toPx()).coerceAtLeast(2f),
            cornerRadius = crPx,
            stepPx = stepPx,
            jitterPx = jitterPx,
            gapChance = 0.025f,
            seed = cardSeed,
        )
        val outerPathRough = buildLetterpressRoundRectPath(
            left = 0.7.dp.toPx(),
            top = 0.7.dp.toPx(),
            right = (size.width - 0.7.dp.toPx()).coerceAtLeast(2f),
            bottom = (size.height - 0.7.dp.toPx()).coerceAtLeast(2f),
            cornerRadius = crPx,
            stepPx = stepPx * 1.15f,
            jitterPx = jitterPx * 1.25f,
            gapChance = 0.14f,
            seed = cardSeed xor 0x9E37,
        )
        val batchedOuterGrains = batchLetterpressGrains(
            buildRectEdgeGrains(
                left = crPx * 0.55f,
                top = 0.6.dp.toPx(),
                right = (size.width - crPx * 0.55f).coerceAtLeast(crPx * 0.55f + 2f),
                bottom = (size.height - 0.6.dp.toPx()).coerceAtLeast(2f),
                spacingPx = 5.5.dp.toPx(),
                spreadPx = 1.15.dp.toPx(),
                minRadiusPx = 0.30.dp.toPx(),
                maxRadiusPx = 0.62.dp.toPx(),
                densityChance = 0.62f,
                seed = cardSeed xor 0x22B5,
            )
        )

        val innerPathMain = if (size.width > inset * 4f && size.height > inset * 4f) {
            buildLetterpressNotchedRectPath(
                left = inset,
                top = inset,
                right = size.width - inset,
                bottom = size.height - inset,
                notch = notchPx,
                stepPx = stepPx,
                jitterPx = jitterPx * 0.9f,
                gapChance = 0.035f,
                seed = cardSeed xor 0x4A2B,
            )
        } else {
            null
        }

        val paperGrainAlpha = if (isDark) 0.10f else 0.28f
        val shadowColor = if (isDark) Color.Black.copy(alpha = 0.28f) else Color(0x1A3D2E1E)
        val shadowOffsetY = 2.dp.toPx()
        val outerColor = outerBorderColor.copy(alpha = outerBorderColor.alpha * 0.85f)
        val outerRoughColor = outerBorderColor.copy(alpha = outerBorderColor.alpha * 0.40f)
        val innerColor = innerBorderColor.copy(alpha = innerBorderColor.alpha * 0.85f)

        onDrawBehind {
            drawRoundRect(
                color = shadowColor,
                topLeft = Offset(0f, shadowOffsetY),
                size = size,
                cornerRadius = outerCr,
            )
            drawRoundRect(
                color = cardColor,
                size = size,
                cornerRadius = outerCr,
            )
            if (paperBrush != null) {
                drawRoundRect(
                    brush = paperBrush,
                    size = size,
                    cornerRadius = outerCr,
                    alpha = paperGrainAlpha,
                )
            }
            // Dual-pass rough letterpress outer border + batched clinging ink edge grains
            drawPath(path = outerPathMain, color = outerColor, style = outerStroke)
            drawPath(path = outerPathRough, color = outerRoughColor, style = outerRoughStroke)
            drawBatchedGrains(batchedOuterGrains, outerColor)
            // Rough letterpress notched inner border
            if (innerPathMain != null) {
                drawPath(path = innerPathMain, color = innerColor, style = innerStroke)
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
        val cardW = size.width
        val cardH = size.height
        val wPx = cardW.roundToInt()
        val hPx = cardH.roundToInt()
        val toothRadiusPx = toothRadius.toPx()
        val toothPitchPx = toothPitch.toPx()
        val shadowDx = 0.8.dp.toPx()
        val shadowDy = 2.dp.toPx()
        val padPx = ceil(maxOf(shadowDx, shadowDy, 2.dp.toPx())).toInt()

        val cacheKey = StampPaperCacheKey(
            wPx = wPx,
            hPx = hPx,
            paperArgb = paperColor.value,
            edgeArgb = edgeColor.value,
            isDark = isDark,
            toothRadiusBits = toothRadiusPx.toBits(),
            toothPitchBits = toothPitchPx.toBits(),
            hasPaperBrush = paperBrush != null,
        )

        val baked = VintageRasterCache.getOrBake(
            key = cacheKey,
            widthPx = wPx,
            heightPx = hPx,
            padPx = padPx,
            density = this,
            layoutDirection = layoutDirection,
        ) {
            val stampPath = buildStampPerforationPath(
                width = cardW,
                height = cardH,
                toothRadius = toothRadiusPx,
                toothPitch = toothPitchPx,
            )
            val shadowColor = if (isDark) Color.Black.copy(alpha = 0.36f) else Color(0x223D2E1E)
            val edgeStroke = Stroke(width = 0.65.dp.toPx())
            val grainAlpha = if (isDark) 0.08f else 0.24f
            val cardSize = Size(cardW, cardH)
            val vignetteBrush = Brush.radialGradient(
                colors = if (isDark) {
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.10f))
                } else {
                    listOf(Color.Transparent, Color(0x0A5E4831))
                },
                center = Offset(cardW * 0.5f, cardH * 0.46f),
                radius = (maxOf(cardW, cardH) * 0.72f).coerceAtLeast(1f),
            )

            translate(left = shadowDx, top = shadowDy) {
                drawPath(path = stampPath, color = shadowColor)
            }
            drawPath(path = stampPath, color = paperColor)
            clipPath(stampPath) {
                if (paperBrush != null) {
                    drawRect(brush = paperBrush, size = cardSize, alpha = grainAlpha)
                }
                drawRect(brush = vignetteBrush, size = cardSize)
            }
            drawPath(path = stampPath, color = edgeColor, style = edgeStroke)
        }

        if (baked != null) {
            val drawOffset = Offset(-padPx.toFloat(), -padPx.toFloat())
            onDrawBehind {
                drawImage(image = baked, topLeft = drawOffset)
            }
        } else {
            val stampPath = buildStampPerforationPath(
                width = cardW,
                height = cardH,
                toothRadius = toothRadiusPx,
                toothPitch = toothPitchPx,
            )
            val shadowColor = if (isDark) Color.Black.copy(alpha = 0.36f) else Color(0x223D2E1E)
            val edgeStroke = Stroke(width = 0.65.dp.toPx())
            val grainAlpha = if (isDark) 0.14f else 0.42f
            val vignetteBrush = Brush.radialGradient(
                colors = if (isDark) {
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.16f))
                } else {
                    listOf(Color.Transparent, Color(0x145E4831))
                },
                center = Offset(cardW * 0.5f, cardH * 0.46f),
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
                val stepPx = 3.8.dp.toPx()
                val jitterPx = 0.28.dp.toPx()
                val outerStroke = Stroke(width = if (ornate) 1.2.dp.toPx() else 0.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val innerStroke = Stroke(width = 0.68.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val dashStroke = Stroke(
                    width = 0.9.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.5.dp.toPx()), 0f),
                )
                val frameSeed = (this.size.width.toInt() * 19) xor 0x35B1
                val outerPath = buildLetterpressRectPath(
                    left = outerInset,
                    top = outerInset,
                    right = this.size.width - outerInset,
                    bottom = this.size.height - outerInset,
                    stepPx = stepPx,
                    jitterPx = jitterPx,
                    gapChance = 0.03f,
                    seed = frameSeed,
                )
                val innerPath = buildLetterpressNotchedRectPath(
                    left = innerInset,
                    top = innerInset,
                    right = this.size.width - innerInset,
                    bottom = this.size.height - innerInset,
                    notch = 6.dp.toPx(),
                    stepPx = stepPx,
                    jitterPx = jitterPx * 0.9f,
                    gapChance = 0.04f,
                    seed = frameSeed xor 0x62C9,
                )
                val batchedEdgeGrains = batchLetterpressGrains(
                    buildRectEdgeGrains(
                        left = outerInset,
                        top = outerInset,
                        right = this.size.width - outerInset,
                        bottom = this.size.height - outerInset,
                        spacingPx = 4.2.dp.toPx(),
                        spreadPx = 1.15.dp.toPx(),
                        minRadiusPx = 0.30.dp.toPx(),
                        maxRadiusPx = 0.65.dp.toPx(),
                        densityChance = 0.72f,
                        seed = frameSeed xor 0x44C1,
                    )
                )
                val cornerDotRadius = 1.7.dp.toPx()
                val cornerInset = 9.5.dp.toPx()
                val midInset = (outerInset + innerInset) * 0.5f
                val corners = if (ornate) {
                    listOf(
                        Offset(cornerInset, cornerInset),
                        Offset(this.size.width - cornerInset, cornerInset),
                        Offset(cornerInset, this.size.height - cornerInset),
                        Offset(this.size.width - cornerInset, this.size.height - cornerInset),
                    )
                } else {
                    emptyList()
                }
                val midRectSize = Size(this.size.width - midInset * 2f, this.size.height - midInset * 2f)
                val midRectTopLeft = Offset(midInset, midInset)
                val dashColor = accentColor.copy(alpha = 0.48f)
                val cornerDotColor = accentColor.copy(alpha = 0.65f)
                val innerLineColor = accentColor.copy(alpha = 0.62f)
                onDrawBehind {
                    drawPath(path = outerPath, color = accentColor, style = outerStroke)
                    drawBatchedGrains(batchedEdgeGrains, accentColor)
                    if (ornate) {
                        drawRect(
                            color = dashColor,
                            topLeft = midRectTopLeft,
                            size = midRectSize,
                            style = dashStroke,
                        )
                        corners.forEach { pt ->
                            drawCircle(color = cornerDotColor, radius = cornerDotRadius, center = pt)
                        }
                    }
                    drawPath(
                        path = innerPath,
                        color = innerLineColor,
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
 * Draws a realistic letterpress-printed double hairline frame inside a postage stamp card:
 * - Outer bold ink border + inner fine border with slight print-texture ink micro-breaks
 *   so lines look press-printed on textured paper rather than sterile digital vectors.
 * - Bottom border leaves clean room for the straddling serrated ticket price ribbon.
 */
fun Modifier.vintageStampInnerFrame(
    inkColor: Color,
    @Suppress("UNUSED_PARAMETER") paperColor: Color,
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

    val stepPx = 3.6.dp.toPx()
    val jitterPx = 0.34.dp.toPx()
    val outerStroke = Stroke(width = 1.05.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val outerRoughStroke = Stroke(width = 0.60.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val innerStroke = Stroke(width = 0.65.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

    val outerMainPath = buildLetterpressRectPath(
        left = left,
        top = top,
        right = right,
        bottom = bottom,
        stepPx = stepPx,
        jitterPx = jitterPx,
        gapChance = 0.03f,
        seed = seed * 17 + 11,
    )
    // Secondary slightly offset rougher pass creates authentic inked letterpress fuzzy edges
    val outerRoughPath = buildLetterpressRectPath(
        left = left + 0.25.dp.toPx(),
        top = top + 0.22.dp.toPx(),
        right = right - 0.25.dp.toPx(),
        bottom = bottom - 0.22.dp.toPx(),
        stepPx = stepPx * 1.1f,
        jitterPx = jitterPx * 1.35f,
        gapChance = 0.16f,
        seed = seed * 29 + 53,
    )

    val iLeft = left + innerGap
    val iTop = top + innerGap
    val iRight = (right - innerGap).coerceAtLeast(iLeft + 2f)
    val iBottom = (bottom - innerGap).coerceAtLeast(iTop + 2f)
    val innerMainPath = buildLetterpressRectPath(
        left = iLeft,
        top = iTop,
        right = iRight,
        bottom = iBottom,
        stepPx = stepPx,
        jitterPx = jitterPx * 0.9f,
        gapChance = 0.045f,
        seed = seed * 43 + 71,
    )

    // Fine ink-bleed edge grains batched into <= 3 Paths
    val batchedOuterGrains = batchLetterpressGrains(
        buildRectEdgeGrains(
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            spacingPx = 6.0.dp.toPx(),
            spreadPx = 0.80.dp.toPx(),
            minRadiusPx = 0.22.dp.toPx(),
            maxRadiusPx = 0.44.dp.toPx(),
            densityChance = 0.34f,
            seed = seed * 73 + 301,
        )
    )

    val outerColor = inkColor.copy(alpha = inkColor.alpha * 0.28f)
    val outerRoughColor = inkColor.copy(alpha = inkColor.alpha * 0.09f)
    val innerColor = inkColor.copy(alpha = inkColor.alpha * 0.10f)

    onDrawBehind {
        drawPath(path = outerMainPath, color = outerColor, style = outerStroke)
        drawPath(path = outerRoughPath, color = outerRoughColor, style = outerRoughStroke)
        drawBatchedGrains(batchedOuterGrains, outerColor, alphaMultiplier = 0.65f)
        drawPath(path = innerMainPath, color = innerColor, style = innerStroke)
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
    val diameter = 37.dp
    val waveExtend = 21.dp
    Box(
        modifier = modifier
            .width(diameter + waveExtend)
            .height(diameter)
            .graphicsLayer { rotationZ = -7f },
    ) {
        // Vector postmark rings + wavy cancellation lines baked once into bounded native-pixel cache
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val wPx = size.width.roundToInt()
                    val hPx = size.height.roundToInt()
                    val badgeH = size.height
                    val stampSeed = text.hashCode() xor 0x2F6B
                    val padPx = ceil(2.dp.toPx()).toInt()
                    val cacheKey = PostmarkCacheKey(
                        wPx = wPx,
                        hPx = hPx,
                        inkArgb = inkColor.value,
                        paperArgb = paperColor.value,
                        seed = stampSeed,
                    )

                    val baked = VintageRasterCache.getOrBake(
                        key = cacheKey,
                        widthPx = wPx,
                        heightPx = hPx,
                        padPx = padPx,
                        density = this,
                        layoutDirection = layoutDirection,
                    ) {
                        val r = (diameter.toPx() * 0.5f) - 1.dp.toPx()
                        val cx = diameter.toPx() * 0.5f
                        val cy = badgeH * 0.5f
                        val innerR = r - 2.3.dp.toPx()
                        val jitterPx = 0.24.dp.toPx()

                        val outerStroke = Stroke(width = 0.90.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val outerRoughStroke = Stroke(width = 0.46.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val innerStroke = Stroke(width = 0.52.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

                        val outerRingPath = buildLetterpressCirclePath(cx, cy, r, jitterPx, 0.04f, stampSeed + 1)
                        val outerRingRoughPath = buildLetterpressCirclePath(cx + 0.18.dp.toPx(), cy + 0.14.dp.toPx(), r - 0.12.dp.toPx(), jitterPx * 1.2f, 0.18f, stampSeed + 7)
                        val innerRingPath = buildLetterpressCirclePath(cx, cy, innerR, jitterPx * 0.8f, 0.05f, stampSeed + 13)
                        val ringGrains = buildCircleEdgeGrains(
                            cx = cx,
                            cy = cy,
                            radius = r,
                            spreadPx = 0.85.dp.toPx(),
                            minRadiusPx = 0.22.dp.toPx(),
                            maxRadiusPx = 0.46.dp.toPx(),
                            count = 20,
                            seed = stampSeed + 17,
                        )

                        val bandHalfH = r * 0.37f
                        val bandChordHalfW = kotlin.math.sqrt((innerR * innerR - bandHalfH * bandHalfH).coerceAtLeast(1f))
                        val stepPx = 2.8.dp.toPx()
                        val topBandPath = buildLetterpressLinePath(
                            cx - bandChordHalfW, cy - bandHalfH,
                            cx + bandChordHalfW, cy - bandHalfH,
                            stepPx, jitterPx * 0.7f, 0.04f, stampSeed + 21,
                        )
                        val bottomBandPath = buildLetterpressLinePath(
                            cx - bandChordHalfW, cy + bandHalfH,
                            cx + bandChordHalfW, cy + bandHalfH,
                            stepPx, jitterPx * 0.7f, 0.04f, stampSeed + 29,
                        )

                        val waveCount = 4
                        val waveStartX = cx + r * 0.84f
                        val waveLen = waveExtend.toPx() + r * 0.10f
                        val waveAmp = 1.1.dp.toPx()
                        val waveSpacing = 3.5.dp.toPx()
                        val wavePaths = List(waveCount) { idx ->
                            val baseY = cy + (idx - (waveCount - 1) / 2f) * waveSpacing
                            buildLetterpressWavePath(
                                startX = waveStartX,
                                baseY = baseY,
                                waveLen = waveLen,
                                waveAmp = waveAmp,
                                jitterPx = jitterPx * 0.85f,
                                gapChance = 0.04f,
                                seed = stampSeed + 41 + idx * 13,
                            )
                        }
                        val waveStroke = Stroke(width = 0.55.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val lineInk = inkColor.copy(alpha = inkColor.alpha * 0.48f)
                        val roughLineInk = inkColor.copy(alpha = inkColor.alpha * 0.18f)
                        val softInk = inkColor.copy(alpha = inkColor.alpha * 0.26f)
                        val waveInk = inkColor.copy(alpha = inkColor.alpha * 0.12f)
                        val dotYOffset = bandHalfH + (innerR - bandHalfH) * 0.50f
                        val dotSideDx = 3.1.dp.toPx()
                        val centerDotR = 0.80.dp.toPx()
                        val sideDotR = 0.56.dp.toPx()
                        val sideDotDy = 0.38.dp.toPx()
                        val softSideInk = softInk.copy(alpha = softInk.alpha * 0.65f)

                        drawCircle(
                            color = paperColor.copy(alpha = 0.82f),
                            radius = r,
                            center = Offset(cx, cy),
                        )
                        wavePaths.forEach { wp ->
                            drawPath(path = wp, color = waveInk, style = waveStroke)
                        }
                        drawPath(path = outerRingPath, color = lineInk, style = outerStroke)
                        drawPath(path = outerRingRoughPath, color = roughLineInk, style = outerRoughStroke)
                        ringGrains.forEach { g ->
                            drawCircle(
                                color = lineInk.copy(alpha = lineInk.alpha * g.alphaScale),
                                radius = g.radius,
                                center = g.center,
                            )
                        }
                        drawPath(path = innerRingPath, color = softInk, style = innerStroke)
                        drawPath(path = topBandPath, color = softInk, style = innerStroke)
                        drawPath(path = bottomBandPath, color = softInk, style = innerStroke)

                        drawCircle(color = softInk, radius = centerDotR, center = Offset(cx, cy - dotYOffset))
                        drawCircle(color = softSideInk, radius = sideDotR, center = Offset(cx - dotSideDx, cy - dotYOffset + sideDotDy))
                        drawCircle(color = softSideInk, radius = sideDotR, center = Offset(cx + dotSideDx, cy - dotYOffset + sideDotDy))
                        drawCircle(color = softInk, radius = centerDotR, center = Offset(cx, cy + dotYOffset))
                        drawCircle(color = softSideInk, radius = sideDotR, center = Offset(cx - dotSideDx, cy + dotYOffset - sideDotDy))
                        drawCircle(color = softSideInk, radius = sideDotR, center = Offset(cx + dotSideDx, cy + dotYOffset - sideDotDy))
                    }

                    val drawOffset = Offset(-padPx.toFloat(), -padPx.toFloat())
                    onDrawBehind {
                        if (baked != null) {
                            drawImage(image = baked, topLeft = drawOffset)
                        }
                    }
                },
        )

        // Centered days/count text inside the circular postmark (deepened for quick readability)
        val palette = LocalEverthingPalette.current
        val textInkColor = if (palette.isDark) {
            palette.textPrimary.copy(alpha = (inkColor.alpha * 1.05f).coerceAtMost(0.95f))
        } else {
            Color(0xFF473728).copy(alpha = (inkColor.alpha * 1.12f).coerceAtMost(0.96f))
        }
        val baseTextSize = if (text.length >= 5) 9.4.sp else 10.4.sp
        Box(
            modifier = Modifier
                .size(diameter)
                .padding(horizontal = 4.dp),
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
                    val countLabel = "${c}次"
                    AutoFitText(
                        text = countLabel,
                        fontSize = if (countLabel.length >= 5) 9.4.sp else 10.4.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textInkColor,
                        minScale = 0.65f,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                AutoFitText(
                    text = text,
                    fontSize = baseTextSize,
                    fontWeight = FontWeight.SemiBold,
                    color = textInkColor,
                    minScale = 0.65f,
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
 * letterpress cream hairline & subtle ink-bleed edge grains) straddling the bottom border
 * of a Vintage stamp card.
 */
@Composable
fun VintageTicketPriceRibbon(
    ticketColor: Color,
    innerLineColor: Color = Color(0x66FAF6EC),
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val paperBrush = remember(context) { VintagePaperBrushCache.get(context) }
    Box(
        modifier = modifier
            .drawWithCache {
                val w = size.width
                val h = size.height
                val wPx = w.roundToInt()
                val hPx = h.roundToInt()
                val padPx = ceil(2.dp.toPx()).toInt()
                val cacheKey = TicketCacheKey(
                    wPx = wPx,
                    hPx = hPx,
                    ticketArgb = ticketColor.value,
                    hasPaperBrush = paperBrush != null,
                )

                val baked = VintageRasterCache.getOrBake(
                    key = cacheKey,
                    widthPx = wPx,
                    heightPx = hPx,
                    padPx = padPx,
                    density = this,
                    layoutDirection = layoutDirection,
                ) {
                    val notchCount = 3
                    val r = (h / (notchCount * 2f + 2.6f)).coerceIn(1.6.dp.toPx(), 2.8.dp.toPx())
                    val pitch = h / (notchCount + 0.6f)
                    val startY = (h - pitch * (notchCount - 1)) * 0.5f

                    val ticketPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w, 0f)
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
                    val ticketSeed = (w.toInt() * 23) xor (h.toInt() * 37) xor ticketColor.hashCode()
                    val shadowColor = Color.Black.copy(alpha = 0.14f)
                    val outerGrains = buildList {
                        appendSegmentEdgeGrains(
                            out = this,
                            startX = 1.dp.toPx(),
                            startY = 0f,
                            endX = (w - 1.dp.toPx()).coerceAtLeast(2f),
                            endY = 0f,
                            spacingPx = 5.4.dp.toPx(),
                            spreadPx = 0.65.dp.toPx(),
                            minRadiusPx = 0.22.dp.toPx(),
                            maxRadiusPx = 0.42.dp.toPx(),
                            densityChance = 0.38f,
                            seed = ticketSeed + 11,
                        )
                        appendSegmentEdgeGrains(
                            out = this,
                            startX = 1.dp.toPx(),
                            startY = h,
                            endX = (w - 1.dp.toPx()).coerceAtLeast(2f),
                            endY = h,
                            spacingPx = 5.4.dp.toPx(),
                            spreadPx = 0.65.dp.toPx(),
                            minRadiusPx = 0.22.dp.toPx(),
                            maxRadiusPx = 0.42.dp.toPx(),
                            densityChance = 0.38f,
                            seed = ticketSeed + 23,
                        )
                        appendSegmentEdgeGrains(
                            out = this,
                            startX = 0f,
                            startY = 1.dp.toPx(),
                            endX = 0f,
                            endY = (h - 1.dp.toPx()).coerceAtLeast(2f),
                            spacingPx = 5.0.dp.toPx(),
                            spreadPx = 0.55.dp.toPx(),
                            minRadiusPx = 0.20.dp.toPx(),
                            maxRadiusPx = 0.38.dp.toPx(),
                            densityChance = 0.34f,
                            seed = ticketSeed + 37,
                        )
                        appendSegmentEdgeGrains(
                            out = this,
                            startX = w,
                            startY = 1.dp.toPx(),
                            endX = w,
                            endY = (h - 1.dp.toPx()).coerceAtLeast(2f),
                            spacingPx = 5.0.dp.toPx(),
                            spreadPx = 0.55.dp.toPx(),
                            minRadiusPx = 0.20.dp.toPx(),
                            maxRadiusPx = 0.38.dp.toPx(),
                            densityChance = 0.34f,
                            seed = ticketSeed + 51,
                        )
                    }
                    val ticketSize = Size(w, h)

                    translate(left = 0f, top = 1.dp.toPx()) {
                        drawPath(path = ticketPath, color = shadowColor)
                    }
                    drawPath(path = ticketPath, color = ticketColor)
                    if (paperBrush != null) {
                        clipPath(ticketPath) {
                            drawRect(brush = paperBrush, size = ticketSize, alpha = 0.16f)
                        }
                    }
                    outerGrains.forEach { g ->
                        drawCircle(
                            color = ticketColor.copy(alpha = (ticketColor.alpha * g.alphaScale * 1.15f).coerceIn(0f, 1f)),
                            radius = g.radius,
                            center = g.center,
                        )
                    }
                }

                val drawOffset = Offset(-padPx.toFloat(), -padPx.toFloat())
                onDrawBehind {
                    if (baked != null) {
                        drawImage(image = baked, topLeft = drawOffset)
                    }
                }
            }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
