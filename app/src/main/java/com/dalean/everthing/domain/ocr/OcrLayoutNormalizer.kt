package com.dalean.everthing.domain.ocr

import kotlin.math.abs

/**
 * Stage 1b: Adaptive 2D layout normalizer.
 * - Preserves ML Kit's Block -> Line -> Element hierarchy.
 * - Filters top status-bar noise.
 * - Detects an indented right-hand product body column (relative to page width, no hardcoded pixels)
 *   and isolates left-side thumbnail overlay / watermark lines into `thumbnailLines` so they
 *   are preserved for provenance but NEVER concatenated into the right-hand product title.
 */
object OcrLayoutNormalizer {

    private val statusBarRegex = Regex(
        """^\d{1,2}:\d{2}|^5G|^4G|^Wi-?Fi|^\d{1,3}%$""",
        RegexOption.IGNORE_CASE,
    )

    private data class ColumnAnchor(
        val bodyLeftX: Int,
        val zoneTop: Int,
        val zoneBottom: Int,
    )

    private class RowBucket(first: OcrLineNode) {
        val lines = mutableListOf(first)
        var sumY: Long = first.bounds.centerY.toLong()
        var sumH: Long = first.bounds.height.toLong()

        fun avgY(): Double = sumY.toDouble() / lines.size
        fun avgH(): Double = sumH.toDouble() / lines.size

        fun add(line: OcrLineNode) {
            lines.add(line)
            sumY += line.bounds.centerY.toLong()
            sumH += line.bounds.height.toLong()
        }
    }

    fun normalizeToRows(document: OcrDocument): List<SpatialRow> {
        val allLines = document.allLines
            .map { it.copy(text = it.text.trim()) }
            .filter { it.text.isNotEmpty() }

        if (allLines.isEmpty()) return emptyList()

        val pageWidth = if (document.imageWidth > 0) document.imageWidth else allLines.maxOf { it.bounds.right }
        val pageHeight = if (document.imageHeight > 0) document.imageHeight else allLines.maxOf { it.bounds.bottom }

        val filtered = allLines.filterNot { line ->
            pageHeight > 0 &&
                line.bounds.top < pageHeight * 0.05 &&
                statusBarRegex.containsMatchIn(line.text)
        }
        if (filtered.isEmpty()) return emptyList()

        // 1. Detect left-aligned product body column (indented next to a product thumbnail)
        val anchor = detectProductBodyColumn(filtered, pageWidth, pageHeight)

        // 2. Group horizontally aligned lines into SpatialRows
        val sorted = filtered.sortedWith(compareBy({ it.bounds.centerY }, { it.bounds.left }))
        val buckets = mutableListOf<RowBucket>()
        for (line in sorted) {
            val match = buckets.lastOrNull { bucket ->
                abs(line.bounds.centerY - bucket.avgY()) <= (bucket.avgH() * 0.55).coerceAtLeast(10.0)
            }
            if (match != null) {
                match.add(line)
            } else {
                buckets.add(RowBucket(line))
            }
        }

        // 3. Separate BODY_TEXT vs THUMBNAIL_OVERLAY per line without discarding overlay text
        return buckets.mapIndexed { idx, bucket ->
            val ordered = bucket.lines.sortedBy { it.bounds.left }
            val unionBounds = OcrBounds.unionAll(ordered.map { it.bounds }) ?: ordered.first().bounds

            if (anchor == null) {
                SpatialRow(
                    index = idx,
                    bounds = unionBounds,
                    lines = ordered,
                    bodyLines = ordered,
                    thumbnailLines = emptyList(),
                )
            } else {
                val thumbLines = mutableListOf<OcrLineNode>()
                val bodyLines = mutableListOf<OcrLineNode>()
                val maxThumbRight = anchor.bodyLeftX + (pageWidth * 0.015).toInt()
                val inAnchorVerticalBand = unionBounds.bottom >= anchor.zoneTop && unionBounds.top <= anchor.zoneBottom

                for (line in ordered) {
                    val isNarrowLeftOverlay = inAnchorVerticalBand &&
                        line.bounds.right <= maxThumbRight &&
                        line.bounds.left < anchor.bodyLeftX - (pageWidth * 0.06).toInt() &&
                        line.bounds.width <= (pageWidth * 0.30).toInt() &&
                        // If line shares a row with a body line to the right, or is strictly inside the left thumbnail box
                        !looksLikeLeftSettlementLabel(line.text)

                    if (isNarrowLeftOverlay) {
                        thumbLines.add(line)
                    } else {
                        bodyLines.add(line)
                    }
                }

                SpatialRow(
                    index = idx,
                    bounds = unionBounds,
                    lines = ordered,
                    bodyLines = bodyLines,
                    thumbnailLines = thumbLines,
                )
            }
        }
    }

    private fun looksLikeLeftSettlementLabel(text: String): Boolean {
        val trimmed = text.trim()
        return trimmed.startsWith("实付") ||
            trimmed.startsWith("商品总") ||
            trimmed.startsWith("合计") ||
            trimmed.startsWith("成交价") ||
            trimmed.startsWith("运费") ||
            trimmed.startsWith("订单") ||
            trimmed.startsWith("支付") ||
            trimmed.startsWith("下单") ||
            trimmed.startsWith("付款") ||
            trimmed.startsWith("发货") ||
            trimmed.startsWith("收货")
    }

    /**
     * Finds the strongest vertically-aligned left-edge cluster of text lines in the
     * indented product-title zone [0.23W .. 0.46W] and upper-middle page region [0.12H .. 0.62H].
     * Returns null when the screenshot has no indented thumbnail column (e.g. tight crop).
     */
    private fun detectProductBodyColumn(
        lines: List<OcrLineNode>,
        pageWidth: Int,
        pageHeight: Int,
    ): ColumnAnchor? {
        if (pageWidth <= 0 || pageHeight <= 0) return null
        val minLeft = (pageWidth * 0.23).toInt()
        val maxLeft = (pageWidth * 0.46).toInt()
        val minTop = (pageHeight * 0.12).toInt()
        val maxBottom = (pageHeight * 0.62).toInt()
        val clusterTol = (pageWidth * 0.035).toInt().coerceAtLeast(18)

        val candidates = lines.filter { line ->
            line.bounds.left in minLeft..maxLeft &&
                line.bounds.top >= minTop &&
                line.bounds.bottom <= maxBottom &&
                line.text.length >= 2 &&
                !line.text.startsWith("¥") &&
                !line.text.startsWith("￥")
        }.sortedBy { it.bounds.left }

        if (candidates.size < 2) return null

        var bestCluster: List<OcrLineNode> = emptyList()
        for (seed in candidates) {
            val cluster = candidates.filter { abs(it.bounds.left - seed.bounds.left) <= clusterTol }
            // Prefer clusters with distinct vertical rows (stacked title + SKU lines)
            val distinctRows = cluster.map { it.bounds.centerY / ((pageHeight * 0.018).toInt().coerceAtLeast(12)) }.distinct().size
            val bestDistinct = bestCluster.map { it.bounds.centerY / ((pageHeight * 0.018).toInt().coerceAtLeast(12)) }.distinct().size
            if (distinctRows > bestDistinct || (distinctRows == bestDistinct && cluster.size > bestCluster.size)) {
                bestCluster = cluster
            }
        }

        val distinctCount = bestCluster.map { it.bounds.centerY / ((pageHeight * 0.018).toInt().coerceAtLeast(12)) }.distinct().size
        if (distinctCount < 2) return null

        val avgLeft = bestCluster.sumOf { it.bounds.left } / bestCluster.size
        // Confirm there is actually at least one left-side thumbnail overlay box in the same band
        val avgH = bestCluster.sumOf { it.bounds.height } / bestCluster.size
        val zoneTop = (bestCluster.minOf { it.bounds.top } - avgH * 2).coerceAtLeast(0)
        val zoneBottom = (bestCluster.maxOf { it.bounds.bottom } + avgH * 3).coerceAtMost(pageHeight)

        val hasLeftOverlay = lines.any { line ->
            line.bounds.top >= zoneTop &&
                line.bounds.bottom <= zoneBottom &&
                line.bounds.right <= avgLeft + (pageWidth * 0.015).toInt() &&
                line.bounds.left < avgLeft - (pageWidth * 0.06).toInt() &&
                !looksLikeLeftSettlementLabel(line.text)
        }
        if (!hasLeftOverlay) return null

        return ColumnAnchor(
            bodyLeftX = avgLeft,
            zoneTop = zoneTop,
            zoneBottom = zoneBottom,
        )
    }
}
