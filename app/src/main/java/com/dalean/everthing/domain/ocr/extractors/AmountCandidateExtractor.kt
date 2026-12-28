package com.dalean.everthing.domain.ocr.extractors

import com.dalean.everthing.domain.ocr.AmountRole
import com.dalean.everthing.domain.ocr.AnalyzedDocument
import com.dalean.everthing.domain.ocr.OcrBounds
import com.dalean.everthing.domain.ocr.PageRegion
import com.dalean.everthing.domain.ocr.RawAmountCandidate
import com.dalean.everthing.domain.ocr.SpatialRow
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Stage 3a: Local label-to-amount binding extractor.
 *
 * Key guarantees:
 * - Tokenizes labels and amounts separately along each row (never propagates a row-leading
 *   "实付款" label blindly onto a discount token like "共减¥14.1").
 * - Handles multi-amount settlement rows such as:
 *     "实付款 共减¥14.1 合计¥79.9" -> ¥14.1 (DISCOUNT), ¥79.9 (FINAL_PAID)
 *     "实付款 共减¥3 | ¥0.3 明细"  -> ¥3 (DISCOUNT), ¥0.3 (FINAL_PAID)
 * - Supports bounded OCR symbol-confusion recovery (e.g. "x80.00" -> ¥80.00) ONLY when
 *   immediately paired with a settlement label and requiring two decimal digits.
 */
object AmountCandidateExtractor {

    private val priceTokenRegex = Regex("""(-|－)?\s*[¥￥]\s*(\d{1,3}(?:,\d{3})+|\d+)(?:\.(\d{1,2}))?""")
    private val confusedSymbolPriceRegex = Regex("""(?:^|[\s:：)）|｜])([xX×])\s*(\d{1,3}(?:,\d{3})+|\d+)\.(\d{2})(?=\s|$|[^\d])""")
    private val standaloneNegativeAmountRegex = Regex("""(?:^|\s)(-|－)\s*(\d{1,3}(?:,\d{3})+|\d+)\.(\d{2})(?=\s|$)""")

    private data class LabelPattern(
        val role: AmountRole,
        val regex: Regex,
        val labelName: String,
    )

    private val labelPatterns: List<LabelPattern> = listOf(
        LabelPattern(AmountRole.FINAL_PAID, Regex("""实际付款|实付款|实付金额|实付价|实付歌|实付|应付款|支付金额|已付|成交价"""), "final_paid"),
        LabelPattern(AmountRole.DISCOUNT, Regex("""共减|共滅|共灭|已减|满减|立减|优惠券|店铺优惠|平台优惠|红包抵|红包|抵扣|国家补贴|补贴|已省|优惠"""), "discount"),
        LabelPattern(AmountRole.SUBTOTAL, Regex("""商品总价|商品总额|商品金额|原价|吊牌价|划线价|官方建议零售价|合计|总计|应付"""), "subtotal"),
        LabelPattern(AmountRole.SHIPPING, Regex("""运费|配送费|邮费"""), "shipping"),
        LabelPattern(AmountRole.ITEM_PRICE, Regex("""到手价|到手|券后价|活动价|参考价"""), "item_price"),
    )

    private data class LabelSpan(
        val start: Int,
        val end: Int,
        val role: AmountRole,
        val text: String,
        var consumed: Boolean = false,
    )

    private data class AmountSpan(
        val start: Int,
        val end: Int,
        val rawMatch: String,
        val decimal: BigDecimal,
        val cents: Long,
        val isNegative: Boolean,
        val isOcrCorrected: Boolean,
        val hasExplicitDecimal: Boolean,
    )

    fun extract(doc: AnalyzedDocument): List<RawAmountCandidate> {
        val rows = doc.effectiveRows
        if (rows.isEmpty()) return emptyList()

        val candidates = mutableListOf<RawAmountCandidate>()
        for (row in rows) {
            if (row.region == PageRegion.ACTION_BAR || row.isThumbnailOnly) continue
            val text = row.bodyText
            if (text.isEmpty()) continue

            val labels = extractLabelSpans(text)
            val amounts = extractAmountSpans(text, labels).toMutableList()

            // Controlled OCR confusion recovery (e.g. "成交价(已到达卖家账戶) x80.00")
            if (amounts.isEmpty() && labels.any { it.role == AmountRole.FINAL_PAID || it.role == AmountRole.SUBTOTAL }) {
                confusedSymbolPriceRegex.findAll(text).forEach { m ->
                    val intPart = m.groupValues[2].replace(",", "")
                    val fracPart = m.groupValues[3]
                    val decimal = runCatching { BigDecimal("$intPart.$fracPart").setScale(2, RoundingMode.HALF_UP) }.getOrNull() ?: return@forEach
                    if (decimal <= BigDecimal.ZERO) return@forEach
                    amounts.add(
                        AmountSpan(
                            start = m.range.first,
                            end = m.range.last + 1,
                            rawMatch = m.value.trim(),
                            decimal = decimal,
                            cents = decimal.movePointRight(2).toLong(),
                            isNegative = false,
                            isOcrCorrected = true,
                            hasExplicitDecimal = true,
                        )
                    )
                }
            }

            // Fallback negative bill amounts without ¥ (e.g. Alipay "-1,899.00")
            if (amounts.isEmpty()) {
                standaloneNegativeAmountRegex.findAll(text).forEach { m ->
                    val intPart = m.groupValues[2].replace(",", "")
                    val fracPart = m.groupValues[3]
                    val decimal = runCatching { BigDecimal("$intPart.$fracPart").setScale(2, RoundingMode.HALF_UP) }.getOrNull() ?: return@forEach
                    amounts.add(
                        AmountSpan(
                            start = m.range.first,
                            end = m.range.last + 1,
                            rawMatch = m.value.trim(),
                            decimal = decimal.negate(),
                            cents = -decimal.movePointRight(2).toLong(),
                            isNegative = true,
                            isOcrCorrected = false,
                            hasExplicitDecimal = true,
                        )
                    )
                }
            }

            if (amounts.isEmpty()) continue

            val rowHasFinalPaidAnchor = labels.any { it.role == AmountRole.FINAL_PAID }
            for (amt in amounts.sortedBy { it.start }) {
                val (role, labelText, dist) = bindLocalRole(
                    allRows = rows,
                    row = row,
                    amt = amt,
                    rowLabels = labels,
                    rowHasFinalPaidAnchor = rowHasFinalPaidAnchor,
                )
                val lineBounds = findBoundsForToken(row, amt.rawMatch) ?: row.bounds
                candidates.add(
                    RawAmountCandidate(
                        value = amt.decimal,
                        amountCents = amt.cents,
                        role = role,
                        sourceText = text,
                        labelText = labelText,
                        sourceBounds = lineBounds,
                        rowIndex = row.index,
                        region = row.region,
                        ocrConfidence = row.avgConfidence,
                        isNegative = amt.isNegative,
                        labelDistancePx = dist,
                        isOcrCorrected = amt.isOcrCorrected,
                        hasExplicitDecimal = amt.hasExplicitDecimal,
                    )
                )
            }
        }
        return candidates
    }

    private fun extractLabelSpans(text: String): List<LabelSpan> {
        val raw = mutableListOf<LabelSpan>()
        for (pattern in labelPatterns) {
            pattern.regex.findAll(text).forEach { m ->
                raw.add(LabelSpan(m.range.first, m.range.last + 1, pattern.role, m.value))
            }
        }
        // Keep longest non-overlapping spans (e.g. "实付款" beats "实付", "商品总价" beats "总价")
        val sorted = raw.sortedWith(compareByDescending<LabelSpan> { it.end - it.start }.thenBy { it.start })
        val kept = mutableListOf<LabelSpan>()
        for (span in sorted) {
            if (kept.none { it.start < span.end && span.start < it.end }) {
                kept.add(span)
            }
        }
        return kept.sortedBy { it.start }
    }

    private fun extractAmountSpans(text: String, labels: List<LabelSpan>): List<AmountSpan> {
        val out = mutableListOf<AmountSpan>()
        val isShippingRow = labels.any { it.role == AmountRole.SHIPPING }
        priceTokenRegex.findAll(text).forEach { match ->
            val negPrefix = match.groupValues[1].isNotEmpty()
            val intPart = match.groupValues[2].replace(",", "")
            val fracPart = match.groupValues[3]
            val hasDecimal = fracPart.isNotEmpty()
            val numStr = if (hasDecimal) "$intPart.$fracPart" else intPart
            val decimal = runCatching { BigDecimal(numStr).setScale(2, RoundingMode.HALF_UP) }.getOrNull() ?: return@forEach
            if (decimal <= BigDecimal.ZERO && !isShippingRow) return@forEach
            val signed = if (negPrefix) decimal.negate() else decimal
            val cents = if (negPrefix) -decimal.movePointRight(2).toLong() else decimal.movePointRight(2).toLong()
            out.add(
                AmountSpan(
                    start = match.range.first,
                    end = match.range.last + 1,
                    rawMatch = match.value,
                    decimal = signed,
                    cents = cents,
                    isNegative = negPrefix,
                    isOcrCorrected = false,
                    hasExplicitDecimal = hasDecimal,
                )
            )
        }
        return out
    }

    private fun bindLocalRole(
        allRows: List<SpatialRow>,
        row: SpatialRow,
        amt: AmountSpan,
        rowLabels: List<LabelSpan>,
        rowHasFinalPaidAnchor: Boolean,
    ): Triple<AmountRole, String?, Double?> {
        // Explicit negative sign is always a discount/deduction unless bill screenshot
        if (amt.isNegative) {
            val discLabel = rowLabels.lastOrNull { it.end <= amt.start && it.role == AmountRole.DISCOUNT }
            return Triple(AmountRole.DISCOUNT, discLabel?.text, 0.0)
        }

        // Nearest unconsumed label strictly to the left of this amount
        val leftLabels = rowLabels.filter { it.end <= amt.start }
        val nearest = leftLabels.lastOrNull()

        if (nearest != null) {
            if (!nearest.consumed) {
                nearest.consumed = true
                // Special settlement syntax: "实付款 共减¥14.1 合计¥79.9"
                // When the row opens with FINAL_PAID, "合计" on that same row represents the final paid total.
                val effectiveRole = if (nearest.role == AmountRole.SUBTOTAL &&
                    nearest.text in setOf("合计", "总计") &&
                    rowHasFinalPaidAnchor
                ) {
                    AmountRole.FINAL_PAID
                } else {
                    nearest.role
                }
                return Triple(effectiveRole, nearest.text, 0.0)
            } else {
                // Nearest label (e.g. "共减") was already consumed by the previous amount on the same row.
                // If an unconsumed FINAL_PAID anchor sits earlier on the same row (e.g. "实付款 共减¥3 | ¥0.3"),
                // bind this second amount to FINAL_PAID!
                val unconsumedFinalPaid = leftLabels.lastOrNull { !it.consumed && it.role == AmountRole.FINAL_PAID }
                if (unconsumedFinalPaid != null) {
                    unconsumedFinalPaid.consumed = true
                    return Triple(AmountRole.FINAL_PAID, unconsumedFinalPaid.text, 0.0)
                }
            }
        }

        // Adjacent row above fallback (only when current row has no local labels)
        if (rowLabels.isEmpty()) {
            val prevRow = allRows.firstOrNull { it.index == row.index - 1 }
            if (prevRow != null &&
                prevRow.bodyText.isNotEmpty() &&
                row.bounds.verticalGapTo(prevRow.bounds) <= (prevRow.bounds.height * 2.0).coerceAtLeast(40.0)
            ) {
                val prevLabels = extractLabelSpans(prevRow.bodyText)
                prevLabels.lastOrNull()?.let { prevLabel ->
                    val dist = row.bounds.centerDistanceTo(prevRow.bounds)
                    return Triple(prevLabel.role, prevLabel.text, dist)
                }
            }
        }

        if (row.region == PageRegion.PRODUCT_CARD) {
            return Triple(AmountRole.ITEM_PRICE, null, null)
        }
        return Triple(AmountRole.UNKNOWN, null, null)
    }

    private fun findBoundsForToken(row: SpatialRow, token: String): OcrBounds? {
        val compactToken = token.replace(" ", "")
        return row.bodyLines.firstOrNull { line ->
            line.text.replace(" ", "").contains(compactToken)
        }?.bounds
    }
}
