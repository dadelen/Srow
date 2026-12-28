package com.dalean.everthing

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dalean.everthing.domain.classification.ProductClassifier
import com.dalean.everthing.domain.classification.ProductSemanticParser
import com.dalean.everthing.domain.ocr.DocumentAnalyzer
import com.dalean.everthing.domain.ocr.OcrCaptureResult
import com.dalean.everthing.domain.ocr.OcrEngine
import com.dalean.everthing.domain.ocr.OcrLayoutNormalizer
import com.dalean.everthing.domain.ocr.OrderOcrPipeline
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class OcrDeviceEvalTest {

    @Test
    fun evaluateRealScreenshots() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val inputDir = File(context.getExternalFilesDir(null), "ocr_test")
        val files = inputDir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase(Locale.US) in setOf("jpg", "jpeg", "png", "webp") }
            ?.sortedBy { it.name }
            .orEmpty()

        assertTrue("No test images found in ${inputDir.absolutePath}", files.isNotEmpty())

        val report = StringBuilder()
        report.appendLine("=== REAL DEVICE ML KIT OCR EVAL AFTER FIX (${files.size} images) ===")
        report.appendLine()

        for (file in files) {
            report.appendLine("--------------------------------------------------")
            report.appendLine("FILE: ${file.name}")

            val startNs = System.nanoTime()
            when (val capture = OcrEngine.recognizeFromUri(context, Uri.fromFile(file))) {
                is OcrCaptureResult.Failure -> {
                    report.appendLine("OCR_FAILED: ${capture.reason}")
                }
                is OcrCaptureResult.Success -> {
                    val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                    val doc = capture.document
                    val rows = OcrLayoutNormalizer.normalizeToRows(doc)
                    val analyzed = DocumentAnalyzer.analyze(rows)
                    val draft = OrderOcrPipeline.parse(doc)
                    val semTarget = draft.name ?: draft.rawProductTitle
                    val semantics = semTarget?.let { ProductSemanticParser.parse(it) }
                    val classification = semTarget?.let { ProductClassifier.classify(it) }

                    report.appendLine(
                        "IMAGE: orig=${doc.originalWidth}x${doc.originalHeight}, ocrInput=${doc.ocrInputWidth}x${doc.ocrInputHeight}, " +
                            "blocks=${doc.blocks.size}, rows=${rows.size}, elapsed=${elapsedMs}ms"
                    )
                    report.appendLine(
                        "DOC: type=${analyzed.documentType}, conf=${String.format(Locale.US, "%.2f", analyzed.documentConfidence)}, " +
                            "platform=${analyzed.platformHint}, recStart=${analyzed.recommendationStartRowIndex}, reasons=${analyzed.reasons}"
                    )
                    report.appendLine("AUTO_NAME: ${draft.name}")
                    report.appendLine("RAW_TITLE: ${draft.rawProductTitle}")
                    report.appendLine("AUTO_PRICE_CENTS: ${draft.priceCents}")
                    report.appendLine("AUTO_DATE: ${draft.purchaseDateEpochDay?.let { LocalDate.ofEpochDay(it) }}")
                    report.appendLine("AUTO_SPECS: ${draft.specTags}")
                    if (semantics != null) {
                        report.appendLine(
                            "SEMANTICS: brand=${semantics.brand}, series=${semantics.series}, model=${semantics.model}, " +
                                "core=${semantics.coreProduct}, type=${semantics.productType}, relation=${semantics.relation}, " +
                                "applicableTo=${semantics.applicableObject}, specs=${semantics.specifications}"
                        )
                    }
                    if (classification != null) {
                        report.appendLine(
                            "CLASSIFY: auto=${classification.shouldAutoClassify}, ambiguous=${classification.isAmbiguous}, " +
                                "cat=${classification.best?.primaryCategory}, sub=${classification.best?.subcategory}, " +
                                "icon=${classification.best?.iconKey}, margin=${classification.margin}, reason=${classification.reason}"
                        )
                    } else {
                        report.appendLine("CLASSIFY: null")
                    }

                    report.appendLine("NAME_CANDIDATES (${draft.productNameCandidates.size}):")
                    draft.productNameCandidates.forEach {
                        report.appendLine("  - [${String.format(Locale.US, "%.2f", it.confidence)}] \"${it.value}\" | raw=\"${it.sourceText}\" | ${it.reason}")
                    }
                    report.appendLine("AMOUNT_CANDIDATES (${draft.amountCandidates.size}):")
                    draft.amountCandidates.forEach {
                        report.appendLine("  - [${String.format(Locale.US, "%.2f", it.confidence)}] ¥${it.value} | src=\"${it.sourceText}\" | ${it.reason}")
                    }
                    report.appendLine("DATE_CANDIDATES (${draft.dateCandidates.size}):")
                    draft.dateCandidates.forEach {
                        report.appendLine("  - [${String.format(Locale.US, "%.2f", it.confidence)}] ${it.value} | src=\"${it.sourceText}\" | ${it.reason}")
                    }
                    report.appendLine("SPEC_CANDIDATES (${draft.specificationCandidates.size}):")
                    draft.specificationCandidates.forEach {
                        report.appendLine("  - [${String.format(Locale.US, "%.2f", it.confidence)}] ${it.value} | src=\"${it.sourceText}\" | ${it.reason}")
                    }
                    report.appendLine("SPATIAL_ROWS:")
                    analyzed.rows.forEach { r ->
                        val thumbInfo = if (r.thumbnailText.isNotEmpty()) " | THUMB=\"${r.thumbnailText}\"" else ""
                        report.appendLine("  [R${r.index}][${r.region}][c=${String.format(Locale.US, "%.2f", r.avgConfidence)}][thumbOnly=${r.isThumbnailOnly}] ${r.bodyText}$thumbInfo")
                    }
                }
            }
            report.appendLine()
        }

        val outFile = File(context.getExternalFilesDir(null), "ocr_eval_report_after.txt")
        outFile.writeText(report.toString(), Charsets.UTF_8)
        assertTrue(outFile.exists() && outFile.length() > 0L)
    }
}
