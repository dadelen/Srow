package com.dalean.everthing.domain.ocr

import kotlin.math.abs

/**
 * Pure Kotlin geometric bounding box so the domain OCR pipeline runs cleanly
 * on JVM unit tests without android.graphics.Rect mocking issues.
 */
data class OcrBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = (right - left).coerceAtLeast(1)
    val height: Int get() = (bottom - top).coerceAtLeast(1)
    val centerX: Int get() = (left + right) / 2
    val centerY: Int get() = (top + bottom) / 2

    fun union(other: OcrBounds): OcrBounds = OcrBounds(
        left = minOf(left, other.left),
        top = minOf(top, other.top),
        right = maxOf(right, other.right),
        bottom = maxOf(bottom, other.bottom),
    )

    fun verticalOverlapRatio(other: OcrBounds): Float {
        val overlap = (minOf(bottom, other.bottom) - maxOf(top, other.top)).coerceAtLeast(0)
        val minH = minOf(height, other.height).coerceAtLeast(1)
        return overlap.toFloat() / minH.toFloat()
    }

    fun horizontalGapTo(other: OcrBounds): Int {
        return when {
            right < other.left -> other.left - right
            other.right < left -> left - other.right
            else -> 0
        }
    }

    fun verticalGapTo(other: OcrBounds): Int {
        return when {
            bottom < other.top -> other.top - bottom
            other.bottom < top -> top - other.bottom
            else -> 0
        }
    }

    fun centerDistanceTo(other: OcrBounds): Double {
        val dx = (centerX - other.centerX).toDouble()
        val dy = (centerY - other.centerY).toDouble()
        return kotlin.math.hypot(dx, dy)
    }

    fun isSameRowAs(other: OcrBounds): Boolean {
        val avgH = (height + other.height) / 2.0
        return abs(centerY - other.centerY) <= (avgH * 0.6).coerceAtLeast(10.0)
    }

    companion object {
        fun unionAll(bounds: List<OcrBounds>): OcrBounds? {
            if (bounds.isEmpty()) return null
            var acc = bounds.first()
            for (i in 1 until bounds.size) {
                acc = acc.union(bounds[i])
            }
            return acc
        }
    }
}

data class OcrElement(
    val text: String,
    val bounds: OcrBounds,
    val confidence: Float = 1f,
)

data class OcrLineNode(
    val text: String,
    val bounds: OcrBounds,
    val confidence: Float = 1f,
    val angle: Float = 0f,
    val blockIndex: Int = -1,
    val elements: List<OcrElement> = emptyList(),
)

data class OcrBlockNode(
    val index: Int,
    val text: String,
    val bounds: OcrBounds,
    val lines: List<OcrLineNode>,
)

data class OcrDocument(
    val blocks: List<OcrBlockNode>,
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
    val originalWidth: Int = imageWidth,
    val originalHeight: Int = imageHeight,
    val ocrInputWidth: Int = imageWidth,
    val ocrInputHeight: Int = imageHeight,
) {
    val allLines: List<OcrLineNode>
        get() = blocks.flatMap { it.lines }
}

sealed interface OcrCaptureResult {
    data class Success(val document: OcrDocument) : OcrCaptureResult
    data class Failure(val reason: String, val cause: Throwable? = null) : OcrCaptureResult
}
