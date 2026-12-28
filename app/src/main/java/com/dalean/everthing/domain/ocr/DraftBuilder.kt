package com.dalean.everthing.domain.ocr

import com.dalean.everthing.data.model.ParsedOrderDraft

/**
 * Stage 5: Builds the final ParsedOrderDraft using calibrated confidence thresholds.
 * - NON_ORDER: never auto-fills fields.
 * - HIGH (>= 0.72f): auto-fills primary draft fields independently.
 * - MEDIUM (0.45f..0.72f): kept inside *Candidates for optional user confirmation.
 * - LOW (< 0.45f): never auto-fills.
 */
object DraftBuilder {

    const val HIGH_CONFIDENCE_THRESHOLD = 0.72f
    const val MEDIUM_CONFIDENCE_THRESHOLD = 0.45f

    fun confidenceLevel(confidence: Float): ConfidenceLevel = when {
        confidence >= HIGH_CONFIDENCE_THRESHOLD -> ConfidenceLevel.HIGH
        confidence >= MEDIUM_CONFIDENCE_THRESHOLD -> ConfidenceLevel.MEDIUM
        else -> ConfidenceLevel.LOW
    }

    fun build(
        doc: AnalyzedDocument,
        resolved: ResolvedFields,
    ): ParsedOrderDraft {
        if (doc.documentType == DocumentType.NON_ORDER) {
            return ParsedOrderDraft(
                sourceHint = doc.platformHint?.let { "${it}截图" },
                documentType = DocumentType.NON_ORDER,
                documentConfidence = doc.documentConfidence,
                productNameCandidates = resolved.nameCandidates.filter { it.confidence >= MEDIUM_CONFIDENCE_THRESHOLD },
                amountCandidates = resolved.amountCandidates.filter { it.confidence >= MEDIUM_CONFIDENCE_THRESHOLD },
                dateCandidates = resolved.dateCandidates.filter { it.confidence >= MEDIUM_CONFIDENCE_THRESHOLD },
                specificationCandidates = resolved.specCandidates.filter { it.confidence >= MEDIUM_CONFIDENCE_THRESHOLD },
            )
        }

        val topName = resolved.nameCandidates.firstOrNull()
        val autoName = topName?.takeIf { it.confidence >= HIGH_CONFIDENCE_THRESHOLD }?.value
        val rawTitle = topName?.value?.let { resolved.rawTitleByCandidate[it] }
        val entities = topName?.value?.let { resolved.entitiesByCandidate[it] }

        val topAmount = resolved.amountCandidates.firstOrNull()
        val autoPriceCents = topAmount
            ?.takeIf { it.confidence >= HIGH_CONFIDENCE_THRESHOLD }
            ?.value
            ?.movePointRight(2)
            ?.toLong()

        val topDate = resolved.dateCandidates.firstOrNull()
        val autoDateEpochDay = topDate
            ?.takeIf { it.confidence >= HIGH_CONFIDENCE_THRESHOLD }
            ?.value
            ?.toEpochDay()

        val topSpecs = resolved.specCandidates.firstOrNull()
        val autoSpecs = topSpecs
            ?.takeIf { it.confidence >= HIGH_CONFIDENCE_THRESHOLD }
            ?.value
            .orEmpty()

        val sourceHint = doc.platformHint?.let { "${it}截图" } ?: "截图"

        return ParsedOrderDraft(
            name = autoName,
            priceCents = autoPriceCents,
            purchaseDateEpochDay = autoDateEpochDay,
            specTags = autoSpecs,
            sourceHint = sourceHint,
            documentType = doc.documentType,
            documentConfidence = doc.documentConfidence,
            rawProductTitle = rawTitle,
            productEntities = entities,
            productNameCandidates = resolved.nameCandidates.filter { it.confidence >= MEDIUM_CONFIDENCE_THRESHOLD },
            amountCandidates = resolved.amountCandidates.filter { it.confidence >= MEDIUM_CONFIDENCE_THRESHOLD },
            dateCandidates = resolved.dateCandidates.filter { it.confidence >= MEDIUM_CONFIDENCE_THRESHOLD },
            specificationCandidates = resolved.specCandidates.filter { it.confidence >= MEDIUM_CONFIDENCE_THRESHOLD },
        )
    }
}
