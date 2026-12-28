package com.dalean.everthing.domain.ocr.extractors

import com.dalean.everthing.domain.ocr.AnalyzedDocument
import com.dalean.everthing.domain.ocr.PageRegion
import com.dalean.everthing.domain.ocr.RawSpecCandidate

/**
 * Stage 3d: Scans the entire detected product region (no fixed 2-row cap below title).
 * Combines explicit key-value extraction, structured hardware/size/edition whitelists,
 * semantic blacklisting (shipping/promo/warranty/qty), and normalization/deduplication.
 */
object SpecificationCandidateExtractor {

    private val priceTokenRegex = Regex("""(-|－)?\s*[¥￥]\s*(\d{1,3}(?:,\d{3})+|\d+)(?:\.(\d{1,2}))?""")
    private val bracketNoiseRegex = Regex("""[\(（\[【][^\)）\]】]{0,24}[\)）\]】]""")
    private val skuAttrPairRegex = Regex(
        """(?:颜色分类|机身颜色|颜色|尺码|尺寸|鞋码|存储容量|内存容量|内存|容量|款式|规格|版本)\s*[:：]\s*([^;；,，/|、\n]{1,12})"""
    )
    private val skuAttrKeyPrefixRegex = Regex(
        """^(?:颜色分类|机身颜色|颜色|尺码|尺寸|鞋码|规格|版本|套餐类型|套餐|存储容量|内存容量|内存|容量|款式|型号|已选|分类)\s*[:：]\s*"""
    )
    private val skuDelimiterRegex = Regex("""[;；,，/|、]""")
    private val trailingQtyRegex = Regex("""[xX×]\s*\d+\s*$""")
    private val trailingCountUnitRegex = Regex("""\s*\d+\s*(?:件|个装|支装|盒装)$""")
    private val pureQtyOrPriceRegex = Regex("""^[¥￥\-+xX×\d.,\s元折%件个套]+$""")
    private val whitespaceRegex = Regex("""\s+""")
    private val leadingPunctRegex = Regex("""^[•·\-—:：,，、。!！?\s]+""")
    private val trailingPunctRegex = Regex("""[•·\-—:：,，、。!！?\s]+$""")

    private val skuBlacklist = setOf(
        "官方标配", "标准配置", "标配", "默认", "默认规格", "裸机", "现货",
        "正品", "包邮", "极速发货", "单件", "单个装", "1件", "全新",
        "国行正品", "顺丰", "默认款", "通用款", "官方正品", "全国联保",
        "现货秒发", "顺丰速运", "顺丰发货", "原封未拆", "未拆封",
        "黑白", "黑白熊猫", "标准版", "基础版", "高配版", "顶配版",
    )
    private val promoOrLogisticsKeywords = listOf(
        "发货", "送达", "包邮", "免息", "分期", "补贴", "国补", "价保", "质保",
        "保修", "延保", "赠品", "赠送", "以旧换新", "发票", "售后", "退货",
        "退款", "换货", "运费", "优惠", "满减", "立减", "标配", "现货",
        "正品", "直营", "自营", "旗舰", "顺丰", "快递", "物流", "下单",
        "先用后付", "先享后付", "假一赔", "无理由", "服务", "保险", "保障",
        "查验", "鉴别", "99新", "95新", "箱说全", "已开具", "耳机包",
    )
    private val rowNoiseKeywords = listOf(
        "交易成功", "已完成", "待收货", "待发货", "已签收", "运输中", "派送中",
        "订单详情", "订单信息", "订单编号", "订单号", "物流信息", "收货地址",
        "实付款", "实付金额", "实付", "商品总价", "商品总额", "下单时间", "付款时间",
        "成交时间", "支付时间", "创建时间", "账单详情", "商户单号", "收款方",
        "菜鸟驿站", "取件码", "旗舰店", "专营店",
    )

    // Structured whitelist regexes
    private val comboMemoryRegex = Regex(
        """(?<![A-Za-z0-9])(\d{1,2})\s*(?:GB|G)?\s*[+/]\s*(\d{2,4})\s*(TB|GB|T|G)(?![A-Za-z0-9])""",
        RegexOption.IGNORE_CASE,
    )
    private val storageExplicitRegex = Regex(
        """(?<![A-Za-z0-9+/])(\d{1,4})\s*(TB|GB)(?![A-Za-z0-9])""",
        RegexOption.IGNORE_CASE,
    )
    private val storageShortGRegex = Regex(
        """(?<![A-Za-z0-9+/])(16|32|64|128|256|512|1024)\s*G(?![A-Za-z])""",
        RegexOption.IGNORE_CASE,
    )
    private val screenSizeRegex = Regex("""(?<!\d)(\d{1,2}(?:\.\d)?)\s*(?:英寸|寸)""")
    private val focalOrMmRegex = Regex("""(?<![A-Za-z0-9])(\d{2,3}(?:-\d{2,3})?)\s*mm(?![A-Za-z0-9])""", RegexOption.IGNORE_CASE)
    private val powerOrUnitRegex = Regex("""(?<![A-Za-z0-9])(\d{2,4})\s*(W|mAh|Hz|ml|mL|L)(?![A-Za-z0-9])""")
    private val shoeSizeRegex = Regex("""(?<!\d)((?:3[5-9]|4[0-7])(?:\.5)?)\s*码""")
    private val clothingSizeRegex = Regex("""(?<![A-Za-z0-9])(XXS|XS|XXL|XXXL|2XL|3XL|XL)(?![A-Za-z0-9])""", RegexOption.IGNORE_CASE)
    private val explicitShortSizeRegex = Regex("""(?<![A-Za-z0-9])([SML])\s*码""")
    private val interfaceOrEditionRegex = Regex("""USB-C|Type-C|Wi-?Fi版|蜂窝版|蓝牙版|有线版|无线版""", RegexOption.IGNORE_CASE)
    private val multiCharColorRegex = Regex(
        """深空灰|深空黑|星光色|午夜色|远峰蓝|沙漠钛金属|原色钛金属|白色钛金属|黑色钛金属|钛金属|钛灰色|暗夜紫|暗夜绿|松岭绿|苍岭绿|曜石黑|星耀白|冰川银|月光银|珍珠白|樱花粉|石墨色|藏青色|卡其色|米白色|奶白色|浅灰色|深灰色|深蓝色|浅蓝色|咖啡色"""
    )
    private val standaloneSkuColorSet = setOf(
        "黑色", "白色", "银色", "灰色", "金色", "蓝色", "绿色", "粉色", "紫色",
        "红色", "橙色", "黄色", "米色", "棕色", "咖色", "杏色", "驼色", "青色",
        "深蓝", "浅蓝", "深灰", "浅灰", "奶白", "米白", "藏青", "卡其", "原色",
        "暗夜黑", "极夜黑", "月岩灰", "星河银", "极光蓝", "雾霾蓝",
    )

    fun extract(doc: AnalyzedDocument): List<RawSpecCandidate> {
        val rows = doc.effectiveRows.filter {
            (it.region == PageRegion.PRODUCT_CARD || it.region == PageRegion.UNKNOWN) && !it.isThumbnailOnly
        }
        if (rows.isEmpty()) return emptyList()

        val found = mutableListOf<RawSpecCandidate>()
        for (row in rows) {
            val raw = row.bodyText.replace(priceTokenRegex, "").trim()
            if (raw.isEmpty()) continue
            if (rowNoiseKeywords.any { raw.contains(it) }) continue
            // If the entire row is promo/shipping noise and contains no explicit KV pair, skip it
            val hasExplicitKv = skuAttrPairRegex.containsMatchIn(raw)
            if (!hasExplicitKv && promoOrLogisticsKeywords.count { raw.contains(it) } >= 2) continue

            val withoutBrackets = raw.replace(bracketNoiseRegex, " ")

            // A. Explicit KV pairs (highest trust)
            skuAttrPairRegex.findAll(withoutBrackets).forEach { match ->
                val rawVal = match.groupValues[1]
                    .replace(trailingQtyRegex, "")
                    .replace(trailingCountUnitRegex, "")
                    .replace(leadingPunctRegex, "")
                    .replace(trailingPunctRegex, "")
                    .trim()
                if (isCleanExplicitAttrValue(rawVal)) {
                    // Check if the KV value itself contains a structured whitelist spec + color (e.g. "白色 64GB")
                    val hardInside = extractHardSpecs(rawVal)
                    val colorInside = rawVal.split(whitespaceRegex).filter { it in standaloneSkuColorSet }
                    if (hardInside.isNotEmpty() || colorInside.isNotEmpty()) {
                        hardInside.forEach { (tag, cat) ->
                            found.add(RawSpecCandidate(tag, cat, match.value, row.bounds, row.index, row.productCardId, row.avgConfidence, true, false))
                        }
                        colorInside.forEach { c ->
                            found.add(RawSpecCandidate(c, "color", match.value, row.bounds, row.index, row.productCardId, row.avgConfidence, true, false))
                        }
                    } else {
                        val normalized = normalizeToken(rawVal)
                        if (normalized.isNotEmpty()) {
                            found.add(
                                RawSpecCandidate(
                                    tag = normalized,
                                    category = "explicit_kv",
                                    sourceText = match.value,
                                    sourceBounds = row.bounds,
                                    rowIndex = row.index,
                                    productCardId = row.productCardId,
                                    ocrConfidence = row.avgConfidence,
                                    fromExplicitKv = true,
                                    fromTitleRow = false,
                                )
                            )
                        }
                    }
                }
            }

            // B. Structured whitelist parameters across the product region
            val isLikelyTitle = !hasExplicitKv && !skuDelimiterRegex.containsMatchIn(raw) && raw.length >= 10
            val titleHardSpecs = extractHardSpecs(withoutBrackets)
            titleHardSpecs.forEach { (tag, cat) ->
                // Do not treat wattage/focal length inside a product title as an ambiguous spec unless it's storage/screen/edition/focal/color
                if (isLikelyTitle && cat == "unit") return@forEach
                // Avoid dumping color keywords from sneaker nicknames or phone titles when a SKU row is expected
                if (isLikelyTitle && cat == "color") return@forEach
                found.add(
                    RawSpecCandidate(
                        tag = tag,
                        category = cat,
                        sourceText = raw,
                        sourceBounds = row.bounds,
                        rowIndex = row.index,
                        productCardId = row.productCardId,
                        ocrConfidence = row.avgConfidence,
                        fromExplicitKv = false,
                        fromTitleRow = isLikelyTitle,
                    )
                )
            }

            // C. Standalone basic color tokens ONLY in delimited SKU rows (not inside long product titles)
            if (!isLikelyTitle) {
                val segments = withoutBrackets
                    .split(skuDelimiterRegex)
                    .flatMap { it.split(whitespaceRegex) }
                for (seg in segments) {
                    val cleaned = seg
                        .replace(skuAttrKeyPrefixRegex, "")
                        .replace(trailingQtyRegex, "")
                        .replace(trailingCountUnitRegex, "")
                        .replace(leadingPunctRegex, "")
                        .replace(trailingPunctRegex, "")
                        .trim()
                    if (cleaned in standaloneSkuColorSet) {
                        found.add(
                            RawSpecCandidate(
                                tag = cleaned,
                                category = "color",
                                sourceText = raw,
                                sourceBounds = row.bounds,
                                rowIndex = row.index,
                                productCardId = row.productCardId,
                                ocrConfidence = row.avgConfidence,
                                fromExplicitKv = false,
                                fromTitleRow = false,
                            )
                        )
                    }
                }
            }
        }

        return found
    }

    private fun isCleanExplicitAttrValue(value: String): Boolean {
        if (value.isEmpty() || value.length > 10) return false
        if (pureQtyOrPriceRegex.matches(value)) return false
        if (value in skuBlacklist) return false
        if (promoOrLogisticsKeywords.any { value.contains(it) }) return false
        return true
    }

    private fun extractHardSpecs(text: String): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        comboMemoryRegex.findAll(text).forEach { m ->
            out.add("${m.groupValues[1]}+${m.groupValues[2]}${normalizeUnit(m.groupValues[3])}" to "combo_memory")
        }
        storageExplicitRegex.findAll(text).forEach { m ->
            out.add("${m.groupValues[1]}${m.groupValues[2].uppercase()}" to "storage")
        }
        storageShortGRegex.findAll(text).forEach { m ->
            out.add("${m.groupValues[1]}GB" to "storage")
        }
        screenSizeRegex.findAll(text).forEach { m ->
            out.add("${m.groupValues[1]}英寸" to "screen")
        }
        focalOrMmRegex.findAll(text).forEach { m ->
            out.add("${m.groupValues[1]}mm" to "focal")
        }
        powerOrUnitRegex.findAll(text).forEach { m ->
            val unit = if (m.groupValues[2].equals("ml", ignoreCase = true)) "mL" else m.groupValues[2]
            out.add("${m.groupValues[1]}$unit" to "unit")
        }
        shoeSizeRegex.findAll(text).forEach { m ->
            out.add("${m.groupValues[1]}码" to "size")
        }
        clothingSizeRegex.findAll(text).forEach { m ->
            out.add(m.groupValues[1].uppercase() to "size")
        }
        explicitShortSizeRegex.findAll(text).forEach { m ->
            out.add("${m.groupValues[1].uppercase()}码" to "size")
        }
        interfaceOrEditionRegex.findAll(text).forEach { m ->
            val normalized = when {
                m.value.equals("usb-c", ignoreCase = true) -> "USB-C"
                m.value.equals("type-c", ignoreCase = true) -> "Type-C"
                m.value.startsWith("wi", ignoreCase = true) -> "Wi-Fi版"
                else -> m.value
            }
            out.add(normalized to "edition")
        }
        multiCharColorRegex.findAll(text).forEach { m ->
            out.add(m.value to "color")
        }
        return out
    }

    private fun normalizeUnit(raw: String): String = when (raw.uppercase()) {
        "T", "TB" -> "TB"
        else -> "GB"
    }

    fun normalizeToken(raw: String): String {
        val trimmed = raw.trim().replace(whitespaceRegex, "")
        comboMemoryRegex.matchEntire(trimmed)?.let { m ->
            return "${m.groupValues[1]}+${m.groupValues[2]}${normalizeUnit(m.groupValues[3])}"
        }
        storageShortGRegex.matchEntire(trimmed)?.let { m ->
            return "${m.groupValues[1]}GB"
        }
        storageExplicitRegex.matchEntire(trimmed)?.let { m ->
            return "${m.groupValues[1]}${m.groupValues[2].uppercase()}"
        }
        clothingSizeRegex.matchEntire(trimmed)?.let { m ->
            return m.groupValues[1].uppercase()
        }
        return trimmed
    }

    fun deduplicateAndNormalize(rawSpecs: List<RawSpecCandidate>, maxTags: Int = 6): List<String> {
        // Prioritize explicit KV > SKU row > title row
        val prioritized = rawSpecs.sortedWith(
            compareByDescending<RawSpecCandidate> { it.fromExplicitKv }
                .thenBy { it.fromTitleRow }
                .thenBy { it.rowIndex }
        )
        val comboParts = mutableSetOf<String>()
        prioritized.forEach { cand ->
            comboMemoryRegex.matchEntire(cand.tag)?.let { m ->
                val unit = normalizeUnit(m.groupValues[3])
                comboParts.add("${m.groupValues[1]}GB".lowercase())
                comboParts.add("${m.groupValues[2]}$unit".lowercase())
            }
        }

        val result = mutableListOf<String>()
        val seenLower = mutableSetOf<String>()
        for (cand in prioritized) {
            if (result.size >= maxTags) break
            val token = normalizeToken(cand.tag)
            if (token.isEmpty()) continue
            val lower = token.lowercase()
            if (lower in seenLower || lower in comboParts) continue
            if (result.any { it.length > token.length && it.contains(token, ignoreCase = true) }) continue
            seenLower.add(lower)
            result.add(token)
        }
        return result
    }
}
