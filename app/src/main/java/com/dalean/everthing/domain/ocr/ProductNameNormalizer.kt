package com.dalean.everthing.domain.ocr

import com.dalean.everthing.domain.classification.ProductEntities
import com.dalean.everthing.domain.classification.ProductEntityExtractor

/**
 * Gentle, entity-aware product name normalizer.
 *
 * Replaces the monolithic regex-cutoff `refineProductName`:
 * - Keeps the raw OCR title intact (handled by caller).
 * - Removes bounded promo prefix tags and bilingual slash duplicates (e.g. `Apple/苹果`).
 * - Removes trailing pure-service/shipping phrases without blindly wiping out model tokens.
 * - Uses shared ProductEntityExtractor for canonical brand/series/model preservation.
 */
object ProductNameNormalizer {

    private val promoPrefixRegex = Regex(
        """^(?:[【\[](?:百亿补贴|国补|国家补贴|官方正品|顺丰包邮|包邮|现货|新品|热销|自营|京东自营|天猫超市|限时立减|拍立减|旗舰店|官方直营)[】\]]\s*)+"""
    )
    private val bracketTagRegex = Regex("""[【\[][^\]】]{1,12}[】\]]""")
    private val bilingualBrandSlashRegex = Regex(
        """([A-Za-z][A-Za-z0-9\-]*)\s*/\s*([\u4e00-\u9fa5]{2,5})|([\u4e00-\u9fa5]{2,5})\s*/\s*([A-Za-z][A-Za-z0-9\-]*)"""
    )
    private val storageNoiseRegex = Regex(
        """(?<![A-Za-z0-9])(\d{1,2})\s*(?:GB|G)?\s*[+/]\s*(\d{2,4})\s*(?:TB|GB|T|G)(?![A-Za-z0-9])|(?<![A-Za-z0-9+/])(\d{1,4})\s*(?:TB|GB)(?![A-Za-z0-9])|(?<![A-Za-z0-9+/])(?:16|32|64|128|256|512|1024)\s*G(?![A-Za-z0-9])""",
        RegexOption.IGNORE_CASE,
    )
    private val screenSizeNoiseRegex = Regex("""(?<!\d)\d{1,2}(?:\.\d)?\s*(?:英寸|寸)""")
    private val trailingServicePhraseRegex = Regex(
        """(?:\s+(?:适用|兼容|赠送|附赠|送收纳包|官方正品|顺丰包邮|正品保障|全国联保|全网通|双卡双待|分期免息|国家补贴|百亿补贴|礼盒装|男女同款|男女款|高颜值保暖|高颜值|99新箱说全|99新|95新|箱说全|徕卡影像).*$)"""
    )
    private val multiCharColorRegex = Regex(
        """深空灰|深空黑|星光色|午夜色|远峰蓝|沙漠钛金属|原色钛金属|白色钛金属|黑色钛金属|钛金属|钛灰色|暗夜紫|暗夜绿|松岭绿|苍岭绿|曜石黑|星耀白|冰川银|月光银|珍珠白|樱花粉|石墨色|藏青色|卡其色|米白色|奶白色|浅灰色|深灰色|深蓝色|浅蓝色|咖啡色"""
    )
    private val marketingAdjectivesRegex = Regex(
        """(?<![A-Za-z0-9])(?:5G|4G|202[3-9]年?新款?|新款|升级款|升级版|旗舰款|旗舰版|联名款|国行|港版|现货|包邮|顺丰|正品|官方|全新|原封|未拆封|便携|家用|商用|专业|高清|无线蓝牙|蓝牙无线|主动降噪|头戴式|入耳式|半入耳式|真无线|运动|手持防抖|灵眸口袋云台相机|口袋云台相机|智能手机|笔记本电脑|平板电脑|苹果手机|头戴式降噪耳机|降噪耳机|无线耳机|微单相机|单反相机|徕卡影像|日版|国行版)(?![A-Za-z0-9])""",
        RegexOption.IGNORE_CASE,
    )
    private val whitespaceRegex = Regex("""\s+""")
    private val leadingPunctRegex = Regex("""^[•·\-—:：,，、。!！?\s]+""")
    private val trailingPunctRegex = Regex("""[•·\-—:：,，、。!！?\s]+$""")

    data class NormalizedTitle(
        val rawTitle: String,
        val normalizedName: String,
        val entities: ProductEntities,
    )

    fun normalize(rawTitle: String, extractedSpecs: List<String> = emptyList()): NormalizedTitle {
        val original = rawTitle.trim()
        var text = original
            .replace(promoPrefixRegex, " ")
            .replace(bracketTagRegex, " ")
            .replace(bilingualBrandSlashRegex) { m ->
                m.groupValues[1].ifEmpty { m.groupValues[4] }
            }
            .replace(trailingServicePhraseRegex, " ")

        for (spec in extractedSpecs) {
            if (spec.length >= 2) {
                text = text.replace(spec, " ", ignoreCase = true)
            }
        }

        text = text
            .replace(storageNoiseRegex, " ")
            .replace(screenSizeNoiseRegex, " ")
            .replace(multiCharColorRegex, " ")
            .replace(marketingAdjectivesRegex, " ")
            .replace(leadingPunctRegex, "")
            .replace(trailingPunctRegex, "")
            .replace(whitespaceRegex, " ")
            .trim()

        val entities = ProductEntityExtractor.extract(text)
            .let { if (it.isEmpty) ProductEntityExtractor.extract(original) else it }
        val normalized = assembleNormalizedName(text, entities)
            .ifBlank { original.replace(promoPrefixRegex, "").trim().take(28) }

        return NormalizedTitle(
            rawTitle = original,
            normalizedName = normalized,
            entities = entities,
        )
    }

    private fun assembleNormalizedName(cleanedText: String, entities: ProductEntities): String {
        val series = entities.series
        val model = entities.model
        val brand = entities.brand

        if (series != null) {
            val needBrandPrefix = when {
                brand == null -> false
                series.startsWith(brand, ignoreCase = true) -> false
                series.equals("iPhone", ignoreCase = true) -> false
                series.equals("iPad", ignoreCase = true) -> false
                series.equals("MacBook", ignoreCase = true) -> false
                series.equals("Mac mini", ignoreCase = true) -> false
                series.equals("Mac Studio", ignoreCase = true) -> false
                series.equals("iMac", ignoreCase = true) -> false
                series.equals("AirPods", ignoreCase = true) -> false
                series.equals("AirPods Max", ignoreCase = true) -> false
                series.equals("AirTag", ignoreCase = true) -> false
                series.equals("HomePod", ignoreCase = true) -> false
                series.equals("Switch", ignoreCase = true) -> false
                series.equals("PS5", ignoreCase = true) -> false
                series.equals("Xbox", ignoreCase = true) -> false
                series.equals("Kindle", ignoreCase = true) -> false
                series.equals("ThinkPad", ignoreCase = true) -> false
                series.equals("Studio Display", ignoreCase = true) -> false
                series.equals("Magic Keyboard", ignoreCase = true) -> false
                series.equals("Osmo Pocket", ignoreCase = true) -> true
                series.equals("Osmo Action", ignoreCase = true) -> true
                series.equals("Dunk", ignoreCase = true) -> true
                else -> brand in setOf("索尼", "大疆", "罗技", "富士", "佳能", "尼康", "理光", "戴森", "任天堂")
            }
            val prefix = if (needBrandPrefix) {
                if (brand == "大疆" && cleanedText.contains("DJI", ignoreCase = true)) "DJI" else brand
            } else {
                null
            }
            val seriesDisplay = if (series == "WH-1000XM") {
                Regex("""\bWH-?1000XM\d?\b""", RegexOption.IGNORE_CASE).find(cleanedText)?.value ?: series
            } else {
                series
            }
            val safeModel = model?.takeIf { !seriesDisplay.contains(it, ignoreCase = true) }
            val assembled = listOfNotNull(prefix, seriesDisplay, safeModel)
                .joinToString(" ")
                .replace(whitespaceRegex, " ")
                .trim()
            if (assembled.length >= 2) return assembled.take(32)
        }

        if (brand != null && model != null) {
            val cleanModel = model
                .split(whitespaceRegex)
                .filter { it.isNotBlank() && it != "手机" && it != "相机" && it != "耳机" }
                .joinToString(" ")
                .trim()
            if (cleanModel.isNotEmpty()) {
                return "$brand $cleanModel".replace(whitespaceRegex, " ").trim().take(28)
            }
        }

        return takeConcisePhrase(cleanedText, maxLen = 24)
    }

    private fun takeConcisePhrase(text: String, maxLen: Int): String {
        val cleaned = text
            .replace(leadingPunctRegex, "")
            .replace(trailingPunctRegex, "")
            .replace(whitespaceRegex, " ")
            .trim()
        if (cleaned.length <= maxLen) return cleaned
        val tokens = cleaned.split(whitespaceRegex)
        val sb = StringBuilder()
        for (t in tokens) {
            if (sb.isEmpty()) {
                sb.append(t.take(maxLen))
            } else if (sb.length + 1 + t.length <= maxLen) {
                sb.append(' ').append(t)
            } else {
                break
            }
        }
        return sb.toString().trim()
    }
}
