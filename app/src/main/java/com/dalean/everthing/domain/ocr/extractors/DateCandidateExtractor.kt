package com.dalean.everthing.domain.ocr.extractors

import com.dalean.everthing.domain.ocr.AnalyzedDocument
import com.dalean.everthing.domain.ocr.DateRole
import com.dalean.everthing.domain.ocr.RawDateCandidate
import com.dalean.everthing.domain.ocr.SpatialRow
import java.time.LocalDate

/**
 * Stage 3b: Independently extracts all valid date candidates with explicit semantic roles.
 * Never conflates "创建时间" (order creation) with "付款时间" / "成交时间" / "下单时间".
 */
object DateCandidateExtractor {

    private val MIN_VALID_DATE = LocalDate.of(2010, 1, 1)
    private val dateRegex = Regex("""(20\d{2})\s*[-/.年]\s*(\d{1,2})\s*[-/.月]\s*(\d{1,2})\s*日?""")

    private val paidKeywords = listOf("付款时间", "支付时间")
    private val completedKeywords = listOf("成交时间", "确认时间", "完成时间", "签收时间")
    private val orderedKeywords = listOf("下单时间", "购买时间")
    private val createdKeywords = listOf("创建时间")
    private val shippedKeywords = listOf("发货时间", "揽收时间", "预计送达")

    fun extract(doc: AnalyzedDocument, todayEpochDay: Long): List<RawDateCandidate> {
        val maxDate = LocalDate.ofEpochDay(todayEpochDay + 1L)
        val rows = doc.effectiveRows
        val candidates = mutableListOf<RawDateCandidate>()

        for (row in rows) {
            val text = row.fullText
            dateRegex.findAll(text).forEach { match ->
                val year = match.groupValues[1].toIntOrNull() ?: return@forEach
                val month = match.groupValues[2].toIntOrNull() ?: return@forEach
                val day = match.groupValues[3].toIntOrNull() ?: return@forEach
                val date = runCatching { LocalDate.of(year, month, day) }.getOrNull() ?: return@forEach
                if (date.isBefore(MIN_VALID_DATE) || date.isAfter(maxDate)) return@forEach

                val (role, label) = inferDateRole(rows, row)
                candidates.add(
                    RawDateCandidate(
                        value = date,
                        role = role,
                        sourceText = text,
                        labelText = label,
                        sourceBounds = row.bounds,
                        rowIndex = row.index,
                        region = row.region,
                        ocrConfidence = row.avgConfidence,
                    )
                )
            }
        }
        return candidates
    }

    private fun inferDateRole(allRows: List<SpatialRow>, row: SpatialRow): Pair<DateRole, String?> {
        roleFromText(row.fullText)?.let { return it }
        val prevRow = allRows.firstOrNull { it.index == row.index - 1 }
        if (prevRow != null && row.bounds.verticalGapTo(prevRow.bounds) <= (prevRow.bounds.height * 2.0).coerceAtLeast(40.0)) {
            roleFromText(prevRow.fullText)?.let { return it }
        }
        return DateRole.UNKNOWN to null
    }

    private fun roleFromText(text: String): Pair<DateRole, String>? {
        paidKeywords.firstOrNull { text.contains(it) }?.let { return DateRole.PAID to it }
        completedKeywords.firstOrNull { text.contains(it) }?.let { return DateRole.COMPLETED to it }
        orderedKeywords.firstOrNull { text.contains(it) }?.let { return DateRole.ORDERED to it }
        createdKeywords.firstOrNull { text.contains(it) }?.let { return DateRole.CREATED to it }
        shippedKeywords.firstOrNull { text.contains(it) }?.let { return DateRole.SHIPPED to it }
        return null
    }
}
