package com.dalean.everthing.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.dalean.everthing.R
import com.dalean.everthing.data.model.ThemeMode
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

internal object VintageWidgetRenderer {

    fun isDarkForWidget(context: Context, themeMode: ThemeMode): Boolean = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> {
            val mask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            mask == Configuration.UI_MODE_NIGHT_YES
        }
    }

    /**
     * Renders a Binder-safe vintage archival card background (warm paper grain +
     * outer/inner notched-corner double frame + optional subtle postmark watermark).
     */
    fun renderCardBackground(
        context: Context,
        widthDp: Float,
        heightDp: Float,
        isDark: Boolean,
        showPostmark: Boolean,
    ): Bitmap {
        val safeWdp = widthDp.coerceIn(110f, 440f)
        val safeHdp = heightDp.coerceIn(64f, 320f)

        // Cap longest edge at 560px so Bitmap stays compact (< ~350KB) for RemoteViews Binder limits
        val targetScale = (560f / max(safeWdp, safeHdp)).coerceIn(1.5f, 2.5f)
        val w = (safeWdp * targetScale).roundToInt().coerceAtLeast(160)
        val h = (safeHdp * targetScale).roundToInt().coerceAtLeast(96)
        val dp = targetScale

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = if (isDark) 0xFF241F1B.toInt() else 0xFFFAF6EC.toInt()
        val outerBorderColor = if (isDark) 0x52D6C4AC.toInt() else 0x618A7966.toInt()
        val innerBorderColor = if (isDark) 0x33D6C4AC.toInt() else 0x3B8A7966.toInt()
        val postmarkColor = if (isDark) 0x38D6C4AC.toInt() else 0x386D5C4B.toInt()

        // 1. Base paper fill
        canvas.drawColor(bgColor)

        // 2. Seamless tiled paper grain
        val tile = BitmapFactory.decodeResource(context.resources, R.drawable.vintage_paper_tile)
        if (tile != null) {
            val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                alpha = if (isDark) 60 else 195
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), grainPaint)
        }

        // 3. Outer subtle border inset slightly so launcher corner rounding doesn't clip it
        val outerInset = 5f * dp
        val outerRect = RectF(outerInset, outerInset, w - outerInset, h - outerInset)
        val outerRadius = 14f * dp
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f * dp
            color = outerBorderColor
        }
        canvas.drawRoundRect(outerRect, outerRadius, outerRadius, outerPaint)

        // 4. Inner vintage notched-corner archival frame
        val innerInset = 9.5f * dp
        val notch = (6.5f * dp).coerceAtMost(minOf(w, h) * 0.14f)
        if (w > innerInset * 4f && h > innerInset * 4f) {
            val innerPath = buildNotchedRectPath(
                left = innerInset,
                top = innerInset,
                right = w - innerInset,
                bottom = h - innerInset,
                notch = notch,
            )
            val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.8f * dp
                color = innerBorderColor
            }
            canvas.drawPath(innerPath, innerPaint)
        }

        // 5. Optional decorative postmark watermark on the right side
        if (showPostmark) {
            drawPostmarkWatermark(
                canvas = canvas,
                centerX = w - 38f * dp,
                centerY = h * 0.44f,
                radius = 20f * dp,
                dp = dp,
                color = postmarkColor,
            )
        }

        return bitmap
    }

    /**
     * Renders a cinnabar red seal circular button (#A74738 fill, subtle ink grain,
     * inset warm-ivory fine ring #F7F1E5 with red outer rim).
     */
    fun renderDoubleRingButton(
        context: Context,
        sizeDp: Float,
    ): Bitmap {
        val scale = 2.5f
        val sizePx = (sizeDp * scale).roundToInt().coerceAtLeast(80)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val r = sizePx / 2f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0xFFA74738.toInt()
        }
        canvas.drawCircle(cx, cy, r - 0.5f * scale, fillPaint)

        val tile = BitmapFactory.decodeResource(context.resources, R.drawable.vintage_paper_tile)
        if (tile != null) {
            val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                alpha = 62
            }
            canvas.drawCircle(cx, cy, r - 0.5f * scale, grainPaint)
        }

        val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.05f * scale
            color = 0xD9F7F1E5.toInt()
        }
        canvas.drawCircle(cx, cy, r - 3.6f * scale, innerRingPaint)

        return bitmap
    }

    private fun buildNotchedRectPath(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        notch: Float,
    ): Path {
        return Path().apply {
            moveTo(left + notch, top)
            lineTo(right - notch, top)
            arcTo(RectF(right - notch, top - notch, right + notch, top + notch), 180f, -90f, false)
            lineTo(right, bottom - notch)
            arcTo(RectF(right - notch, bottom - notch, right + notch, bottom + notch), 270f, -90f, false)
            lineTo(left + notch, bottom)
            arcTo(RectF(left - notch, bottom - notch, left + notch, bottom + notch), 0f, -90f, false)
            lineTo(left, top + notch)
            arcTo(RectF(left - notch, top - notch, left + notch, top + notch), 90f, -90f, false)
            close()
        }
    }

    private fun drawPostmarkWatermark(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        dp: Float,
        color: Int,
    ) {
        canvas.save()
        canvas.rotate(-5f, centerX, centerY)

        val outerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.15f * dp
            this.color = color
        }
        canvas.drawCircle(centerX, centerY, radius, outerRing)

        val innerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f * dp
            this.color = color
            pathEffect = DashPathEffect(floatArrayOf(4f * dp, 2.5f * dp), 0f)
        }
        canvas.drawCircle(centerX, centerY, radius * 0.82f, innerRing)

        val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.85f * dp
            strokeCap = Paint.Cap.ROUND
            this.color = color
        }
        val waveSpanY = radius * 0.86f
        val startY = centerY - waveSpanY / 2f
        val gapY = waveSpanY / 3f
        val waveEndX = centerX - radius * 0.55f
        val waveStartX = waveEndX - 38f * dp
        val amp = 1.6f * dp

        for (i in 0 until 4) {
            val yBase = startY + i * gapY
            val path = Path()
            val steps = 16
            for (s in 0..steps) {
                val t = s.toFloat() / steps
                val x = waveStartX + t * (waveEndX - waveStartX)
                val y = yBase + sin(t * 2.4 * PI).toFloat() * amp
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, wavePaint)
        }

        canvas.restore()
    }
}
