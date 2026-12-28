package com.dalean.everthing.domain.ocr

import com.dalean.everthing.domain.classification.ProductEntities
import java.math.BigDecimal
import java.time.LocalDate

enum class DocumentType {
    ORDER,
    POSSIBLE_ORDER,
    NON_ORDER,
}

enum class ConfidenceLevel {
    HIGH,
    MEDIUM,
    LOW,
}

enum class TextSourceZone {
    BODY_TEXT,
    THUMBNAIL_OVERLAY,
}

enum class PageRegion {
    HEADER,
    LOGISTICS,
    SHOP_HEADER,
    PRODUCT_CARD,
    PRICE_SUMMARY,
    ORDER_META,
    ACTION_BAR,
    RECOMMENDATION,
    UNKNOWN,
}

enum class AmountRole {
    FINAL_PAID,
    SUBTOTAL,
    ITEM_PRICE,
    DISCOUNT,
    SHIPPING,
    UNKNOWN,
}

enum class DateRole {
    PAID,
    COMPLETED,
    ORDERED,
    CREATED,
    SHIPPED,
    UNKNOWN,
}

data class FieldCandidate<T>(
    val value: T,
    val sourceText: String,
    val confidence: Float,
    val sourceBounds: OcrBounds?,
    val reason: String,
)

data class SpatialRow(
    val index: Int,
    val bounds: OcrBounds,
    val lines: List<OcrLineNode>,
    val bodyLines: List<OcrLineNode> = lines,
    val thumbnailLines: List<OcrLineNode> = emptyList(),
    val region: PageRegion = PageRegion.UNKNOWN,
    val productCardId: Int? = null,
) {
    val isThumbnailOnly: Boolean
        get() = bodyLines.isEmpty() && thumbnailLines.isNotEmpty()

    val bodyText: String by lazy {
        bodyLines.joinToString(" ") { it.text.trim() }.trim()
    }

    val thumbnailText: String by lazy {
        thumbnailLines.joinToString(" ") { it.text.trim() }.trim()
    }

    /**
     * Primary text view used by downstream semantic analyzers.
     * Excludes thumbnail overlay watermarks whenever body text exists on the same row.
     */
    val fullText: String by lazy {
        if (bodyLines.isNotEmpty()) bodyText
        else lines.joinToString(" ") { it.text.trim() }.trim()
    }

    val avgConfidence: Float by lazy {
        val target = if (bodyLines.isNotEmpty()) bodyLines else lines
        if (target.isEmpty()) 0f
        else target.sumOf { it.confidence.toDouble() }.toFloat() / target.size
    }
}

data class ProductCardRegion(
    val id: Int,
    val rowIndices: List<Int>,
    val bounds: OcrBounds,
    val thumbnailTexts: List<String> = emptyList(),
)

data class AnalyzedDocument(
    val documentType: DocumentType,
    val documentConfidence: Float,
    val platformHint: String?,
    val rows: List<SpatialRow>,
    val productCards: List<ProductCardRegion>,
    val recommendationStartRowIndex: Int?,
    val reasons: List<String>,
) {
    val effectiveRows: List<SpatialRow>
        get() = if (recommendationStartRowIndex != null) {
            rows.filter { it.index < recommendationStartRowIndex }
        } else {
            rows
        }
}

data class RawAmountCandidate(
    val value: BigDecimal,
    val amountCents: Long,
    val role: AmountRole,
    val sourceText: String,
    val labelText: String?,
    val sourceBounds: OcrBounds,
    val rowIndex: Int,
    val region: PageRegion,
    val ocrConfidence: Float,
    val isNegative: Boolean,
    val labelDistancePx: Double?,
    val isOcrCorrected: Boolean = false,
    val hasExplicitDecimal: Boolean = true,
)

data class RawDateCandidate(
    val value: LocalDate,
    val role: DateRole,
    val sourceText: String,
    val labelText: String?,
    val sourceBounds: OcrBounds,
    val rowIndex: Int,
    val region: PageRegion,
    val ocrConfidence: Float,
)

data class RawProductNameCandidate(
    val rawTitle: String,
    val normalizedName: String,
    val entities: ProductEntities,
    val sourceBounds: OcrBounds,
    val startRowIndex: Int,
    val endRowIndex: Int,
    val productCardId: Int?,
    val region: PageRegion,
    val ocrConfidence: Float,
    val hasShopAnchorAbove: Boolean,
    val hasInlinePrice: Boolean,
    val thumbnailTexts: List<String> = emptyList(),
)

data class RawSpecCandidate(
    val tag: String,
    val category: String,
    val sourceText: String,
    val sourceBounds: OcrBounds,
    val rowIndex: Int,
    val productCardId: Int?,
    val ocrConfidence: Float,
    val fromExplicitKv: Boolean,
    val fromTitleRow: Boolean,
)

data class ResolvedFields(
    val nameCandidates: List<FieldCandidate<String>>,
    val rawTitleByCandidate: Map<String, String>,
    val entitiesByCandidate: Map<String, ProductEntities>,
    val amountCandidates: List<FieldCandidate<BigDecimal>>,
    val dateCandidates: List<FieldCandidate<LocalDate>>,
    val dateRoleByValue: Map<LocalDate, DateRole>,
    val specCandidates: List<FieldCandidate<List<String>>>,
)
