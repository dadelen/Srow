package com.dalean.everthing.domain.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.media.ExifInterface
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Stage 1: Pure OCR capture engine.
 *
 * Resolution policy:
 * - Preserves full native screenshot resolution (e.g. 1440x3168 = 4.56MP) within a pixel budget.
 * - Only downsamples via continuous aspect-preserving scaling if the image exceeds MAX_OCR_PIXEL_BUDGET.
 * - Uses inSampleSize only for extreme images (> MAX_DECODE_PIXEL_BUDGET) to prevent OOM.
 * - Maps all ML Kit bounding boxes back to the original (post-EXIF-rotation) image coordinate space.
 */
object OcrEngine {

    internal const val MAX_OCR_PIXEL_BUDGET = 8_000_000L     // ~32 MB ARGB_8888 (keeps 1440x3168 untouched)
    internal const val MAX_DECODE_PIXEL_BUDGET = 32_000_000L // Hard OOM guard before continuous scaling

    private data class DecodedImage(
        val bitmap: Bitmap,
        val originalWidth: Int,
        val originalHeight: Int,
        val ocrInputWidth: Int,
        val ocrInputHeight: Int,
        val rotationDegrees: Int,
    )

    suspend fun recognizeFromUri(context: Context, uri: Uri): OcrCaptureResult = withContext(Dispatchers.IO) {
        val decoded = decodeWithinBudget(context, uri)
        val image = runCatching {
            if (decoded != null) {
                InputImage.fromBitmap(decoded.bitmap, decoded.rotationDegrees)
            } else {
                InputImage.fromFilePath(context, uri)
            }
        }.getOrElse { error ->
            decoded?.bitmap?.recycle()
            return@withContext OcrCaptureResult.Failure("无法读取图片：${error.message ?: "未知错误"}", error)
        }

        val ocrW = (decoded?.ocrInputWidth ?: image.width).coerceAtLeast(1)
        val ocrH = (decoded?.ocrInputHeight ?: image.height).coerceAtLeast(1)
        val origW = decoded?.originalWidth?.coerceAtLeast(1) ?: ocrW
        val origH = decoded?.originalHeight?.coerceAtLeast(1) ?: ocrH
        val (scaleX, scaleY) = computeCoordinateScale(origW, origH, ocrW, ocrH)

        val recognizer = TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
        try {
            val recognized = suspendCancellableCoroutine { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result)
                    }
                    .addOnFailureListener { error ->
                        if (cont.isActive) cont.resumeWithException(error)
                    }
            }

            val blocks = recognized.textBlocks.mapIndexedNotNull { blockIdx, block ->
                val lineNodes = block.lines.mapNotNull { line ->
                    val rect = line.boundingBox ?: return@mapNotNull null
                    val text = line.text.trim()
                    if (text.isEmpty()) return@mapNotNull null
                    val elements = line.elements.mapNotNull { el ->
                        val elRect = el.boundingBox ?: return@mapNotNull null
                        val elText = el.text.trim()
                        if (elText.isEmpty()) return@mapNotNull null
                        OcrElement(
                            text = elText,
                            bounds = elRect.toMappedOcrBounds(scaleX, scaleY),
                            confidence = el.confidence.coerceIn(0f, 1f),
                        )
                    }
                    OcrLineNode(
                        text = text,
                        bounds = rect.toMappedOcrBounds(scaleX, scaleY),
                        confidence = line.confidence.coerceIn(0f, 1f),
                        angle = line.angle,
                        blockIndex = blockIdx,
                        elements = elements,
                    )
                }
                if (lineNodes.isEmpty()) return@mapIndexedNotNull null
                val blockBounds = block.boundingBox?.toMappedOcrBounds(scaleX, scaleY)
                    ?: OcrBounds.unionAll(lineNodes.map { it.bounds })
                    ?: return@mapIndexedNotNull null
                OcrBlockNode(
                    index = blockIdx,
                    text = block.text.trim(),
                    bounds = blockBounds,
                    lines = lineNodes,
                )
            }

            OcrCaptureResult.Success(
                OcrDocument(
                    blocks = blocks,
                    imageWidth = origW,
                    imageHeight = origH,
                    originalWidth = origW,
                    originalHeight = origH,
                    ocrInputWidth = ocrW,
                    ocrInputHeight = ocrH,
                )
            )
        } catch (error: Throwable) {
            OcrCaptureResult.Failure("OCR 识别失败：${error.message ?: "未知错误"}", error)
        } finally {
            recognizer.close()
            decoded?.bitmap?.recycle()
        }
    }

    private fun Rect.toMappedOcrBounds(scaleX: Float, scaleY: Float): OcrBounds = OcrBounds(
        left = (left * scaleX).roundToInt(),
        top = (top * scaleY).roundToInt(),
        right = (right * scaleX).roundToInt(),
        bottom = (bottom * scaleY).roundToInt(),
    )

    internal fun computeCoordinateScale(
        originalWidth: Int,
        originalHeight: Int,
        ocrInputWidth: Int,
        ocrInputHeight: Int,
    ): Pair<Float, Float> {
        val safeOcrW = ocrInputWidth.coerceAtLeast(1)
        val safeOcrH = ocrInputHeight.coerceAtLeast(1)
        val safeOrigW = originalWidth.coerceAtLeast(1)
        val safeOrigH = originalHeight.coerceAtLeast(1)
        return (safeOrigW.toFloat() / safeOcrW.toFloat()) to (safeOrigH.toFloat() / safeOcrH.toFloat())
    }

    internal fun computeTargetSize(width: Int, height: Int, maxPixels: Long = MAX_OCR_PIXEL_BUDGET): Pair<Int, Int> {
        val pixels = width.toLong() * height.toLong()
        if (pixels <= 0L || pixels <= maxPixels) return width to height
        val scale = sqrt(maxPixels.toDouble() / pixels.toDouble())
        val targetW = (width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (height * scale).roundToInt().coerceAtLeast(1)
        return targetW to targetH
    }

    private fun decodeWithinBudget(context: Context, uri: Uri): DecodedImage? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOpts)
            }
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW <= 0 || rawH <= 0) return null

            val rotation = readExifRotation(context, uri)
            val rotated = rotation == 90 || rotation == 270
            val origW = if (rotated) rawH else rawW
            val origH = if (rotated) rawW else rawH

            // Use inSampleSize ONLY when raw image exceeds hard OOM guard
            var sampleSize = 1
            while ((rawW.toLong() / sampleSize) * (rawH.toLong() / sampleSize) > MAX_DECODE_PIXEL_BUDGET) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return null

            val (targetW, targetH) = computeTargetSize(decoded.width, decoded.height, MAX_OCR_PIXEL_BUDGET)
            val finalBitmap = if (targetW < decoded.width || targetH < decoded.height) {
                val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
                if (scaled !== decoded) decoded.recycle()
                scaled
            } else {
                decoded
            }

            val inputW = if (rotated) finalBitmap.height else finalBitmap.width
            val inputH = if (rotated) finalBitmap.width else finalBitmap.height

            DecodedImage(
                bitmap = finalBitmap,
                originalWidth = origW,
                originalHeight = origH,
                ocrInputWidth = inputW,
                ocrInputHeight = inputH,
                rotationDegrees = rotation,
            )
        }.getOrNull()
    }

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        }.getOrDefault(0)
    }
}
