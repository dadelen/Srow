package com.dalean.everthing.domain.ocr

import com.dalean.everthing.data.model.ParsedOrderDraft
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.domain.ocr.extractors.AmountCandidateExtractor
import com.dalean.everthing.domain.ocr.extractors.DateCandidateExtractor
import com.dalean.everthing.domain.ocr.extractors.ProductNameCandidateExtractor
import com.dalean.everthing.domain.ocr.extractors.SpecificationCandidateExtractor

/**
 * Pure Kotlin orchestrator chaining Stage 2 -> Stage 3 -> Stage 4 -> Stage 5.
 * Completely independent of Android Bitmap / ML Kit APIs for deterministic testing.
 */
object OrderOcrPipeline {

    fun parse(
        document: OcrDocument,
        todayEpochDay: Long = CostCalculator.todayEpochDay(),
    ): ParsedOrderDraft {
        val rows = OcrLayoutNormalizer.normalizeToRows(document)
        val analyzed = DocumentAnalyzer.analyze(rows)

        if (analyzed.documentType == DocumentType.NON_ORDER) {
            return DraftBuilder.build(
                doc = analyzed,
                resolved = ResolvedFields(
                    nameCandidates = emptyList(),
                    rawTitleByCandidate = emptyMap(),
                    entitiesByCandidate = emptyMap(),
                    amountCandidates = emptyList(),
                    dateCandidates = emptyList(),
                    dateRoleByValue = emptyMap(),
                    specCandidates = emptyList(),
                ),
            )
        }

        // Stage 3: Independent field candidate extraction (failures do not cascade)
        val rawNames = ProductNameCandidateExtractor.extract(analyzed)
        val rawAmounts = AmountCandidateExtractor.extract(analyzed)
        val rawDates = DateCandidateExtractor.extract(analyzed, todayEpochDay)
        val rawSpecs = SpecificationCandidateExtractor.extract(analyzed)

        // Stage 4: Semantic scoring & conflict resolution
        val resolved = SemanticResolver.resolve(
            doc = analyzed,
            rawNames = rawNames,
            rawAmounts = rawAmounts,
            rawDates = rawDates,
            rawSpecs = rawSpecs,
        )

        // Stage 5: Confidence-gated draft building
        return DraftBuilder.build(analyzed, resolved)
    }
}
