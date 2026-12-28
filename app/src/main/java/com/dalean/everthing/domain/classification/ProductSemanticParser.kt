package com.dalean.everthing.domain.classification

enum class ProductRelation {
    NONE,
    APPLICABLE_TO,
    ACCESSORY_FOR,
    CLEANING_TOOL_FOR,
    REPLACEMENT_FOR,
}

data class ParsedProductSemantics(
    val rawName: String,
    val brand: String? = null,
    val series: String? = null,
    val model: String? = null,
    val coreProduct: String? = null,
    val productType: String? = null,
    val relation: ProductRelation = ProductRelation.NONE,
    val applicableObject: String? = null,
    val specifications: List<String> = emptyList(),
    val primaryCategoryHint: String? = null,
    val subcategoryHint: String? = null,
    val iconKeyHint: String? = null,
    val coreConfidence: Int = 0,
    val isAccessoryOrTool: Boolean = false,
)

/**
 * Lightweight, explainable Chinese head-noun & applicability parser.
 *
 * Key distinction:
 * - "保温杯盖缝隙清洗刷洗杯子神器" -> coreProduct="清洗刷", relation=CLEANING_TOOL_FOR, applicableObject="保温杯盖"
 * - "适用迪卡侬st100st120脚撑"     -> coreProduct="脚撑",   relation=APPLICABLE_TO,     applicableObject="迪卡侬st100st120"
 * - "闪迪 ultra 128G 140mb/s"        -> brand="闪迪", coreProduct="存储卡", specifications=["128GB"]
 * - "索尼相机电池 NP-FZ100"           -> brand="索尼", coreProduct="相机电池", relation=ACCESSORY_FOR, applicableObject="相机"
 */
object ProductSemanticParser {

    private data class HeadRule(
        val coreName: String,
        val keywords: List<String>,
        val relation: ProductRelation,
        val primaryCategory: String,
        val subcategory: String,
        val iconKey: String,
        val score: Int = 1050,
    )

    // Explicit modifier -> host relation prefixes (e.g. "适用迪卡侬st100st120脚撑")
    private val applicabilityPrefixRegex = Regex("""^(?:适用于?|适用于|适配|兼容|用于)(.+)$""")
    private val storageSpeedHintRegex = Regex("""(?<![A-Za-z0-9])(16|32|64|128|256|512|1024)\s*(?:TB|GB|G)(?![A-Za-z])""", RegexOption.IGNORE_CASE)
    private val specExtractRegex = Regex(
        """(?<![A-Za-z0-9])(\d{1,2})\s*(?:GB|G)?\s*[+/]\s*(\d{2,4})\s*(TB|GB|T|G)(?![A-Za-z0-9])|(?<![A-Za-z0-9+/])(\d{1,4})\s*(TB|GB)(?![A-Za-z0-9])|(?<![A-Za-z0-9+/])(16|32|64|128|256|512|1024)\s*G(?![A-Za-z])|(?<!\d)(\d{1,2}(?:\.\d)?)\s*(?:英寸|寸)""",
        RegexOption.IGNORE_CASE,
    )
    private val memoryBrandAliases = listOf("闪迪", "sandisk", "金士顿", "kingston", "雷克沙", "lexar", "铠侠", "kioxia")

    // Head nouns for accessories, cleaning tools, replacement parts & consumables.
    // These MUST beat any host object word appearing earlier in the title (e.g. 保温杯 / 迪卡侬 / 相机).
    private val accessoryAndToolRules: List<HeadRule> = listOf(
        HeadRule(
            coreName = "清洗刷",
            keywords = listOf("缝隙清洗刷", "清洗刷", "杯具刷", "杯刷", "盖刷", "刷子", "洗杯刷", "吸管刷", "清洁刷"),
            relation = ProductRelation.CLEANING_TOOL_FOR,
            primaryCategory = CategoryTaxonomy.HOME,
            subcategory = "清洁工具",
            iconKey = "ic_default_box",
            score = 1150,
        ),
        HeadRule(
            coreName = "脚撑",
            keywords = listOf("脚撑", "边撑", "停车架", "单车支架", "水壶架", "挡泥板", "货架", "铃铛", "车锁", "尾灯", "把套", "脚踏", "坐垫"),
            relation = ProductRelation.ACCESSORY_FOR,
            primaryCategory = CategoryTaxonomy.OUTDOOR,
            subcategory = "骑行配件",
            iconKey = "ic_default_box",
            score = 1150,
        ),
        HeadRule(
            coreName = "手机壳",
            keywords = listOf("手机壳", "保护壳", "保护套", "清水壳", "磁吸壳", "钢化膜", "保护膜", "贴膜", "镜头膜"),
            relation = ProductRelation.ACCESSORY_FOR,
            primaryCategory = CategoryTaxonomy.DIGITAL,
            subcategory = "数码配件",
            iconKey = "ic_default_box",
            score = 1150,
        ),
        HeadRule(
            coreName = "相机电池",
            keywords = listOf("相机电池", "备用电池", "电池手柄", "np-fz100", "lp-e6"),
            relation = ProductRelation.ACCESSORY_FOR,
            primaryCategory = CategoryTaxonomy.DIGITAL,
            subcategory = "摄影器材",
            iconKey = "ic_camera_battery",
            score = 1150,
        ),
        HeadRule(
            coreName = "替代耗材",
            keywords = listOf("替换装", "刷头", "滤芯", "尘袋", "刀头", "耳套", "耳塞套", "表带", "键帽"),
            relation = ProductRelation.REPLACEMENT_FOR,
            primaryCategory = CategoryTaxonomy.HOME,
            subcategory = "日用小件",
            iconKey = "ic_default_box",
            score = 1120,
        ),
    )

    fun parse(rawName: String): ParsedProductSemantics {
        val raw = rawName.trim()
        if (raw.isEmpty()) return ParsedProductSemantics(rawName = raw)
        val lower = raw.lowercase()
        val specs = extractInlineSpecs(raw)

        // 1. Check accessory / cleaning tool / replacement head nouns FIRST
        var matchedHead: HeadRule? = null
        var matchedHeadKw: String? = null
        var matchedHeadIdx = -1

        for (rule in accessoryAndToolRules) {
            for (kw in rule.keywords) {
                val idx = lower.indexOf(kw.lowercase())
                if (idx >= 0) {
                    val better = matchedHead == null ||
                        kw.length > (matchedHeadKw?.length ?: 0) ||
                        (kw.length == matchedHeadKw?.length && idx > matchedHeadIdx)
                    if (better) {
                        matchedHead = rule
                        matchedHeadKw = kw
                        matchedHeadIdx = idx
                    }
                }
            }
        }

        if (matchedHead != null && matchedHeadKw != null) {
            val prefix = raw.substring(0, matchedHeadIdx).trim()
            val explicitTarget = applicabilityPrefixRegex.matchEntire(prefix)?.groupValues?.get(1)?.trim()
            val applicableObj = when {
                !explicitTarget.isNullOrBlank() -> explicitTarget
                prefix.isNotBlank() -> prefix
                else -> null
            }
            val relation = if (explicitTarget != null) ProductRelation.APPLICABLE_TO else matchedHead.relation
            return ParsedProductSemantics(
                rawName = raw,
                brand = null, // Do NOT inherit the host object's brand (e.g. "迪卡侬") as the accessory brand
                series = null,
                model = null,
                coreProduct = matchedHead.coreName,
                productType = matchedHead.coreName,
                relation = relation,
                applicableObject = applicableObj,
                specifications = specs,
                primaryCategoryHint = matchedHead.primaryCategory,
                subcategoryHint = matchedHead.subcategory,
                iconKeyHint = matchedHead.iconKey,
                coreConfidence = matchedHead.score,
                isAccessoryOrTool = true,
            )
        }

        // 2. Storage card / flash memory semantics (e.g. "闪迪 ultra 128G 140mb/s")
        val hasMemoryBrand = memoryBrandAliases.any { lower.contains(it) }
        val hasSpeedHint = lower.contains("mb/s") || lower.contains("mbps") || lower.contains("sd") || lower.contains("tf")
        if (hasMemoryBrand && (storageSpeedHintRegex.containsMatchIn(raw) || hasSpeedHint)) {
            val canonicalBrand = when {
                "闪迪" in lower || "sandisk" in lower -> "闪迪"
                "金士顿" in lower || "kingston" in lower -> "金士顿"
                "雷克沙" in lower || "lexar" in lower -> "雷克沙"
                "铠侠" in lower || "kioxia" in lower -> "铠侠"
                else -> null
            }
            val series = when {
                "extreme pro" in lower -> "Extreme Pro"
                "extreme" in lower -> "Extreme"
                "ultra" in lower -> "Ultra"
                else -> null
            }
            return ParsedProductSemantics(
                rawName = raw,
                brand = canonicalBrand,
                series = series,
                model = null,
                coreProduct = "存储卡",
                productType = "存储卡",
                relation = ProductRelation.NONE,
                applicableObject = null,
                specifications = specs,
                primaryCategoryHint = CategoryTaxonomy.DIGITAL,
                subcategoryHint = "存储网络",
                iconKeyHint = "ic_sd_card",
                coreConfidence = 1080,
                isAccessoryOrTool = false,
            )
        }

        // 3. Explicit "适用<object> <head>" fallback (even if head noun wasn't in our small tool list)
        val entities = ProductEntityExtractor.extract(raw)
        val hasApplicabilityWord = raw.startsWith("适用") || raw.startsWith("适配") || raw.startsWith("兼容")
        if (hasApplicabilityWord) {
            return ParsedProductSemantics(
                rawName = raw,
                brand = null, // Host brand after "适用" is NOT the product brand
                series = null,
                model = null,
                coreProduct = null,
                productType = null,
                relation = ProductRelation.APPLICABLE_TO,
                applicableObject = raw.removePrefix("适用于").removePrefix("适用").removePrefix("适配").removePrefix("兼容").trim(),
                specifications = specs,
                coreConfidence = 0,
                isAccessoryOrTool = true,
            )
        }

        return ParsedProductSemantics(
            rawName = raw,
            brand = entities.brand,
            series = entities.series,
            model = entities.model,
            coreProduct = entities.productType ?: entities.series,
            productType = entities.productType,
            relation = ProductRelation.NONE,
            applicableObject = null,
            specifications = specs,
            iconKeyHint = entities.matchedProductIconKey ?: entities.matchedSeriesIconKey,
            coreConfidence = maxOf(entities.productTypeScore, entities.seriesScore),
            isAccessoryOrTool = false,
        )
    }

    private fun extractInlineSpecs(text: String): List<String> {
        val out = mutableListOf<String>()
        specExtractRegex.findAll(text).forEach { m ->
            val raw = m.value.trim().replace(" ", "")
            val normalized = when {
                raw.endsWith("G", ignoreCase = true) && !raw.endsWith("GB", ignoreCase = true) && !raw.contains("+") ->
                    "${raw.dropLast(1)}GB"
                else -> raw.uppercase().replace("英寸", "英寸")
            }
            if (normalized !in out) out.add(normalized)
        }
        return out
    }
}
