package com.dalean.everthing.domain.ocr

import com.dalean.everthing.domain.classification.ProductEntities
import com.dalean.everthing.domain.ocr.extractors.SpecificationCandidateExtractor
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/**
 * Stage 4: Explainable semantic scoring and multi-candidate conflict resolution.
 *
 * Key guarantees:
 * - ML Kit OCR confidence only indicates character legibility, so it carries a small weight (<= 0.12).
 * - Multi-item conflict requires >= 2 genuinely independent product entities with separate titles
 *   and inline item prices — never triggered merely by a deal price + strikethrough price.
 * - Cross-validates 10x missing-decimal OCR errors (e.g. "合计¥799" vs "到手¥79.9").
 */
object SemanticResolver {

    fun resolve(
        doc: AnalyzedDocument,
        rawNames: List<RawProductNameCandidate>,
        rawAmounts: List<RawAmountCandidate>,
        rawDates: List<RawDateCandidate>,
        rawSpecs: List<RawSpecCandidate>,
    ): ResolvedFields {
        val resolvedAmounts = resolveAmounts(rawAmounts)
        val (resolvedDates, dateRoleMap) = resolveDates(rawDates)
        val (resolvedNames, rawTitleMap, entitiesMap) = resolveNames(doc, rawNames)
        val resolvedSpecs = resolveSpecs(rawSpecs)

        return ResolvedFields(
            nameCandidates = resolvedNames,
            rawTitleByCandidate = rawTitleMap,
            entitiesByCandidate = entitiesMap,
            amountCandidates = resolvedAmounts,
            dateCandidates = resolvedDates,
            dateRoleByValue = dateRoleMap,
            specCandidates = resolvedSpecs,
        )
    }

    private fun resolveAmounts(rawAmounts: List<RawAmountCandidate>): List<FieldCandidate<BigDecimal>> {
        if (rawAmounts.isEmpty()) return emptyList()

        val itemPrices = rawAmounts
            .filter { !it.isNegative && it.role == AmountRole.ITEM_PRICE && it.amountCents > 0L }
            .map { it.value }

        val scored = rawAmounts.mapNotNull { cand ->
            if (cand.isNegative || cand.amountCents <= 0L) return@mapNotNull null

            val reasons = mutableListOf<String>()
            var effectiveValue = cand.value
            var score = when (cand.role) {
                AmountRole.FINAL_PAID -> {
                    reasons.add("role=final_paid(${cand.labelText ?: ""})")
                    0.78f
                }
                AmountRole.SUBTOTAL -> {
                    reasons.add("role=subtotal(${cand.labelText ?: ""})")
                    0.46f
                }
                AmountRole.ITEM_PRICE -> {
                    reasons.add("role=item_price")
                    0.38f
                }
                AmountRole.SHIPPING -> {
                    reasons.add("role=shipping")
                    0.10f
                }
                AmountRole.DISCOUNT -> {
                    reasons.add("role=discount(${cand.labelText ?: ""})")
                    0.04f
                }
                AmountRole.UNKNOWN -> {
                    reasons.add("role=unknown")
                    0.30f
                }
            }

            // Cross-validate 10x missing-decimal OCR error (e.g. "¥799" when item card clearly shows "到手¥79.90")
            if (cand.role == AmountRole.FINAL_PAID && !cand.hasExplicitDecimal) {
                val div10 = cand.value.divide(BigDecimal.TEN, 2, RoundingMode.HALF_UP)
                if (itemPrices.any { it.compareTo(div10) == 0 }) {
                    effectiveValue = div10
                    reasons.add("decimal_cross_checked(${cand.value}->${div10})")
                }
            }

            if (cand.isOcrCorrected) {
                score -= 0.04f
                reasons.add("ocr_symbol_confusion")
            }
            if (cand.region == PageRegion.PRICE_SUMMARY) {
                score += 0.08f
                reasons.add("in_price_summary")
            }
            if (cand.labelDistancePx == 0.0) {
                score += 0.08f
                reasons.add("same_row_label")
            } else if (cand.labelDistancePx != null && cand.labelDistancePx <= 180.0) {
                score += 0.04f
                reasons.add("nearby_label")
            }
            score += (cand.ocrConfidence.coerceIn(0f, 1f) - 0.5f) * 0.12f

            val tieBreaker = cand.rowIndex * 0.001f
            val finalConf = (score + tieBreaker).coerceIn(0f, 0.99f)

            Triple(
                cand,
                finalConf,
                FieldCandidate(
                    value = effectiveValue,
                    sourceText = cand.sourceText,
                    confidence = finalConf,
                    sourceBounds = cand.sourceBounds,
                    reason = reasons.joinToString(", "),
                ),
            )
        }.sortedByDescending { it.second }

        val deduped = mutableListOf<FieldCandidate<BigDecimal>>()
        val seen = mutableSetOf<BigDecimal>()
        for ((_, _, fc) in scored) {
            if (seen.add(fc.value)) {
                deduped.add(fc)
            }
        }

        if (deduped.size >= 2) {
            val top = deduped[0]
            val second = deduped[1]
            if (top.confidence < 0.72f && (top.confidence - second.confidence) < 0.12f) {
                val penalized = (top.confidence - 0.15f).coerceAtLeast(0.1f)
                deduped[0] = top.copy(confidence = penalized, reason = "${top.reason}, ambiguous_conflict")
            }
        }

        return deduped
    }

    private fun resolveDates(rawDates: List<RawDateCandidate>): Pair<List<FieldCandidate<LocalDate>>, Map<LocalDate, DateRole>> {
        if (rawDates.isEmpty()) return emptyList<FieldCandidate<LocalDate>>() to emptyMap()

        val roleMap = mutableMapOf<LocalDate, DateRole>()
        val scored = rawDates.map { cand ->
            val reasons = mutableListOf<String>()
            var score = when (cand.role) {
                DateRole.PAID -> {
                    reasons.add("role=paid")
                    0.86f
                }
                DateRole.COMPLETED -> {
                    reasons.add("role=completed")
                    0.82f
                }
                DateRole.ORDERED -> {
                    reasons.add("role=ordered")
                    0.78f
                }
                DateRole.CREATED -> {
                    reasons.add("role=created_only")
                    0.56f
                }
                DateRole.SHIPPED -> {
                    reasons.add("role=shipped")
                    0.25f
                }
                DateRole.UNKNOWN -> {
                    reasons.add("role=unknown")
                    0.42f
                }
            }
            if (cand.region == PageRegion.ORDER_META) {
                score += 0.05f
                reasons.add("in_order_meta")
            }
            score += (cand.ocrConfidence.coerceIn(0f, 1f) - 0.5f) * 0.10f

            val existingRole = roleMap[cand.value]
            if (existingRole == null || rolePriority(cand.role) > rolePriority(existingRole)) {
                roleMap[cand.value] = cand.role
            }

            FieldCandidate(
                value = cand.value,
                sourceText = cand.sourceText,
                confidence = score.coerceIn(0f, 0.99f),
                sourceBounds = cand.sourceBounds,
                reason = reasons.joinToString(", "),
            )
        }.sortedByDescending { it.confidence }

        val deduped = mutableListOf<FieldCandidate<LocalDate>>()
        val seen = mutableSetOf<LocalDate>()
        for (fc in scored) {
            if (seen.add(fc.value)) {
                deduped.add(fc)
            }
        }
        return deduped to roleMap
    }

    private fun rolePriority(role: DateRole): Int = when (role) {
        DateRole.PAID -> 5
        DateRole.COMPLETED -> 4
        DateRole.ORDERED -> 3
        DateRole.CREATED -> 2
        DateRole.UNKNOWN -> 1
        DateRole.SHIPPED -> 0
    }

    private fun resolveNames(
        doc: AnalyzedDocument,
        rawNames: List<RawProductNameCandidate>,
    ): Triple<List<FieldCandidate<String>>, Map<String, String>, Map<String, ProductEntities>> {
        if (rawNames.isEmpty()) return Triple(emptyList(), emptyMap(), emptyMap())

        val rawTitleMap = mutableMapOf<String, String>()
        val entitiesMap = mutableMapOf<String, ProductEntities>()

        val scored = rawNames.map { cand ->
            val reasons = mutableListOf<String>()
            var score = 0.44f

            if (cand.region == PageRegion.PRODUCT_CARD) {
                score += 0.18f
                reasons.add("in_product_card")
            }
            if (cand.hasShopAnchorAbove) {
                score += 0.16f
                reasons.add("below_shop_header")
            }
            if (cand.hasInlinePrice) {
                score += 0.14f
                reasons.add("inline_price")
            }
            if (!cand.entities.isEmpty) {
                score += 0.08f
                reasons.add("has_entities")
            }
            if (cand.normalizedName.any { it in '\u4e00'..'\u9fa5' }) {
                score += 0.04f
            }
            // Small OCR legibility weight (never dominates semantic & spatial anchors)
            score += (cand.ocrConfidence.coerceIn(0f, 1f) - 0.5f) * 0.10f
            if (cand.ocrConfidence < 0.45f) {
                score -= 0.18f
                reasons.add("low_ocr_conf")
            }

            rawTitleMap[cand.normalizedName] = cand.rawTitle
            entitiesMap[cand.normalizedName] = cand.entities

            Triple(cand, score.coerceIn(0f, 0.99f), reasons)
        }.sortedByDescending { it.second }

        // Multi-item conflict requires >= 2 genuinely independent product titles
        // (distinct normalized names, each carrying its own inline price and substantive length).
        val independentPricedItems = scored
            .map { it.first }
            .filter { cand ->
                cand.hasInlinePrice &&
                    cand.normalizedName.length >= 4 &&
                    !cand.rawTitle.startsWith("数量") &&
                    !cand.rawTitle.contains("送工具")
            }
            .distinctBy { it.normalizedName }

        val isMultiItemConflict = independentPricedItems.size >= 2

        val candidates = scored.map { (cand, baseScore, reasons) ->
            val adjusted = if (isMultiItemConflict) {
                reasons.add("multi_item_conflict(${independentPricedItems.size})")
                baseScore.coerceAtMost(0.66f)
            } else {
                baseScore
            }
            FieldCandidate(
                value = cand.normalizedName,
                sourceText = cand.rawTitle,
                confidence = adjusted.coerceIn(0f, 0.99f),
                sourceBounds = cand.sourceBounds,
                reason = reasons.joinToString(", "),
            )
        }

        val deduped = mutableListOf<FieldCandidate<String>>()
        val seen = mutableSetOf<String>()
        for (fc in candidates) {
            if (seen.add(fc.value)) {
                deduped.add(fc)
            }
        }
        return Triple(deduped, rawTitleMap, entitiesMap)
    }

    private fun resolveSpecs(rawSpecs: List<RawSpecCandidate>): List<FieldCandidate<List<String>>> {
        if (rawSpecs.isEmpty()) return emptyList()

        val tags = SpecificationCandidateExtractor.deduplicateAndNormalize(rawSpecs, maxTags = 6)
        if (tags.isEmpty()) return emptyList()

        val avgOcrConf = rawSpecs.sumOf { it.ocrConfidence.toDouble() }.toFloat() / rawSpecs.size
        val hasExplicitKv = rawSpecs.any { it.fromExplicitKv }
        val conf = ((if (hasExplicitKv) 0.84f else 0.76f) + (avgOcrConf - 0.5f) * 0.10f).coerceIn(0f, 0.99f)
        val bounds = OcrBounds.unionAll(rawSpecs.map { it.sourceBounds })
        val sourceText = rawSpecs.map { it.sourceText }.distinct().joinToString(" | ").take(120)

        return listOf(
            FieldCandidate(
                value = tags,
                sourceText = sourceText,
                confidence = conf,
                sourceBounds = bounds,
                reason = if (hasExplicitKv) "explicit_kv_and_whitelist" else "whitelist_specs",
            )
        )
    }
}
