package com.dalean.everthing.domain

import android.content.Context
import android.net.Uri
import com.dalean.everthing.data.model.ParsedOrderDraft
import com.dalean.everthing.domain.ocr.OcrBlockNode
import com.dalean.everthing.domain.ocr.OcrBounds
import com.dalean.everthing.domain.ocr.OcrCaptureResult
import com.dalean.everthing.domain.ocr.OcrDocument
import com.dalean.everthing.domain.ocr.OcrEngine
import com.dalean.everthing.domain.ocr.OcrLineNode
import com.dalean.everthing.domain.ocr.OrderOcrPipeline
import com.dalean.everthing.domain.ocr.ProductNameNormalizer

data class OcrLine(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val confidence: Float = 1f,
) {
    val centerY: Int get() = (top + bottom) / 2
    val height: Int get() = (bottom - top).coerceAtLeast(1)
}

/**
 * Compatibility facade delegating to the 5-stage offline OCR pipeline:
 * Stage 1: OcrEngine
 * Stage 2: DocumentAnalyzer
 * Stage 3: Field Extractors (Amount / Date / ProductName / Specification)
 * Stage 4: SemanticResolver
 * Stage 5: DraftBuilder
 */
object OrderScreenshotParser {

    fun parseDocument(
        document: OcrDocument,
        todayEpochDay: Long = CostCalculator.todayEpochDay(),
    ): ParsedOrderDraft = OrderOcrPipeline.parse(document, todayEpochDay)

    fun parseLines(
        lines: List<OcrLine>,
        imageHeight: Int = 0,
        todayEpochDay: Long = CostCalculator.todayEpochDay(),
    ): ParsedOrderDraft {
        val nodes = lines.mapIndexed { idx, line ->
            OcrLineNode(
                text = line.text,
                bounds = OcrBounds(line.left, line.top, line.right, line.bottom),
                confidence = line.confidence.coerceIn(0f, 1f),
                blockIndex = idx,
            )
        }
        val docBounds = OcrBounds.unionAll(nodes.map { it.bounds })
        val blocks = if (nodes.isNotEmpty() && docBounds != null) {
            listOf(
                OcrBlockNode(
                    index = 0,
                    text = nodes.joinToString("\n") { it.text },
                    bounds = docBounds,
                    lines = nodes,
                )
            )
        } else {
            emptyList()
        }
        return OrderOcrPipeline.parse(
            document = OcrDocument(
                blocks = blocks,
                imageWidth = docBounds?.right ?: 0,
                imageHeight = imageHeight,
            ),
            todayEpochDay = todayEpochDay,
        )
    }

    internal fun refineProductName(rawTitle: String, extractedSpecs: List<String> = emptyList()): String? {
        return ProductNameNormalizer.normalize(rawTitle, extractedSpecs).normalizedName.takeIf { it.length >= 2 }
    }

    suspend fun recognizeFromUri(context: Context, uri: Uri): Result<ParsedOrderDraft> {
        return when (val capture = OcrEngine.recognizeFromUri(context, uri)) {
            is OcrCaptureResult.Success -> Result.success(OrderOcrPipeline.parse(capture.document))
            is OcrCaptureResult.Failure -> Result.success(
                ParsedOrderDraft(
                    ocrFailed = true,
                    ocrFailureReason = capture.reason,
                )
            )
        }
    }
}
