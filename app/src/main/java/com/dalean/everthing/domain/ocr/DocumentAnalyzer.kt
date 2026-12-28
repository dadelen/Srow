package com.dalean.everthing.domain.ocr

/**
 * Stage 2: Document analyzer with three decoupled responsibilities:
 * 1. Platform detection (ignores order-page action buttons like "闲鱼转卖").
 * 2. Order classification (ORDER / POSSIBLE_ORDER / NON_ORDER; shared buttons like
 *    "加入购物车" are NOT treated as strong PDP negatives).
 * 3. Stateful region partitioning with explicit UNKNOWN fallback so settlement/meta rows
 *    never leak back into PRODUCT_CARD, and trailing ">" alone never marks SHOP_HEADER.
 */
object DocumentAnalyzer {

    private val recommendationHeaderRegex = Regex(
        """^(?:[—\-·\s]*(?:猜你喜欢|为你推荐|看了又看|相关推荐|热门商品|更多推荐|店铺推荐)[—\-·\s]*)$"""
    )
    private val recommendationPrefixRegex = Regex("""^(?:猜你喜欢|为你推荐|看了又看)\s+""")
    private val bracketPromoTitleRegex = Regex("""^[【\[][^\]】]{1,12}[】\]]""")
    private val priceRegex = Regex("""[¥￥]\s*(\d{1,3}(?:,\d{3})+|\d+)(?:\.(\d{1,2}))?""")
    private val phoneRegex = Regex("""1[3-9]\d{9}|1[3-9]\d\*+\d{4}""")
    private val addressAreaRegex = Regex("""(?:省|自治区|市).{1,12}(?:区|县|镇|路|街|大道)|(?:栋|号楼|单元|室)""")
    private val reputationRegex = Regex("""近?\d+天.*(?:好评|退货率)|平均\d+.*退款|退货率低于""")
    private val countdownRegex = Regex("""还剩\d+小时|自动确认""")

    private val orderHeaderTokens = listOf(
        "订单详情", "订单信息", "订单编号", "订单号", "交易成功", "交易快照",
        "已完成", "完成", "待收货", "待发货", "待确认收货", "已签收", "订单已签收", "查验鉴别已通过",
    )
    private val transactionMetaTokens = listOf(
        "订单编号", "订单号", "订单信息", "支付宝交易号", "交易快照", "交易订单号",
        "下单时间", "付款时间", "成交时间", "支付时间", "创建时间", "确认时间", "发货时间",
        "支付方式", "配送方式", "期望配送时间", "收货方式", "收货信息", "收货地址",
        "卖家昵称", "电子普通发票", "发票", "全部订单信息", "全部汀单信息",
        "安心保障", "价格保障", "订单保障", "快速解决问题", "7天价保", "30天价保",
        "PLUS会员", "京东客服", "买贵双倍赔", "无理由退货政策", "支持7天无理由",
        "7天无理由退货", "极速退款", "退换无忧", "退货宝", "运费险",
    )
    private val orderActionTokens = listOf(
        "确认收货", "申请售后", "再次购买", "再买一单", "查看物流", "卖了换钱", "延长收货",
        "追加评价", "去评价", "评价晒单", "删除订单", "送朋友", "退款/售后",
        "使用说明", "查看钱款", "查看评价", "联系卖家", "闲鱼转卖", "收起",
    )
    private val settlementLabelTokens = listOf("实付款", "实际付款", "实付金额", "实付价", "实付", "应付款", "成交价")
    private val subtotalLabelTokens = listOf("商品总价", "商品总额", "商品金额", "店铺优惠", "平台优惠", "店铺满减", "优惠券", "优惠解析", "运费", "国家补贴")
    private val shopSemanticTokens = listOf("旗舰店", "专营店", "官方店", "自营", "专卖店", "超市", "百货", "配件中心", "小店", "秒送")
    private val shopActionOnlyRegex = Regex("""^(?:进店逛逛|进店)\s*[>›]?$""")
    private val logisticsTokens = listOf(
        "菜鸟驿站", "驿站", "代收", "取件码", "快件", "快递员", "转运中心",
        "顺丰速运", "圆通", "中通", "韵达", "申通", "极兔", "邮政", "京东快递", "京东物流",
        "已准时送达", "已签收",
    )

    // Exclusive PDP signals (rarely appear on real order detail pages)
    private val pdpExclusiveTokens = listOf(
        "立即购买", "立即抢购", "发起拼单", "去拼单", "宝贝评价",
        "领券立减", "已售 ", "月销 ", "已拼 ",
    )
    // Shared buttons that ALSO appear on real Taobao/JD order detail pages (weak/no PDP penalty)
    private val sharedCartOrShopButtons = listOf("加入购物车", "加购物车", "进店逛逛")

    // Payment / Wallet Bill negative signals
    private val paymentBillTokens = listOf(
        "账单详情", "收款方全称", "收款方", "商户单号", "当前状态",
        "交易订单号", "付款方式", "花呗", "储蓄卡", "信用卡", "零钱",
    )
    private val nonOrderAppTokens = listOf("系统设置", "WLAN 与互联网", "显示与亮度")

    private enum class ScanPhase {
        TOP,
        IN_PRODUCT,
        IN_SETTLEMENT,
        IN_META,
    }

    fun analyze(rows: List<SpatialRow>): AnalyzedDocument {
        if (rows.isEmpty()) {
            return AnalyzedDocument(
                documentType = DocumentType.NON_ORDER,
                documentConfidence = 0f,
                platformHint = null,
                rows = emptyList(),
                productCards = emptyList(),
                recommendationStartRowIndex = null,
                reasons = listOf("empty_ocr"),
            )
        }

        val recIdx = rows.firstOrNull { row ->
            val t = row.fullText.trim()
            recommendationHeaderRegex.matches(t) || recommendationPrefixRegex.containsMatchIn(t)
        }?.index

        val activeRows = if (recIdx != null) rows.filter { it.index < recIdx } else rows
        val joined = activeRows.joinToString("\n") { it.fullText }

        // 1. Decoupled platform detection (strips button words like "闲鱼转卖")
        val platformHint = detectPlatform(joined)

        // 2. Decoupled stateful region partitioning
        val partitioned = partitionRows(rows, recIdx)
        val productCards = buildProductCards(partitioned)

        // 3. Decoupled document classification
        val (docType, confidence, reasons) = classifyDocument(joined, platformHint, productCards.isNotEmpty())

        return AnalyzedDocument(
            documentType = docType,
            documentConfidence = confidence,
            platformHint = platformHint,
            rows = partitioned,
            productCards = productCards,
            recommendationStartRowIndex = recIdx,
            reasons = reasons,
        )
    }

    internal fun detectPlatform(text: String): String? {
        // Strip action buttons that reference another platform (e.g. Taobao's "闲鱼转卖" button)
        val sanitized = text
            .replace("闲鱼转卖", "")
            .replace("去闲鱼卖", "")

        return when {
            "感谢使用闲鱼" in sanitized || "goofish" in sanitized || "闲鱼" in sanitized -> "闲鱼"
            "京东" in sanitized || "jd.com" in sanitized || "3.cn" in sanitized || "京豆" in sanitized || "PLUS会员" in sanitized -> "京东"
            "拼多多" in sanitized || "yangkeduo" in sanitized || "pinduoduo" in sanitized -> "拼多多"
            "天猫" in sanitized -> "天猫"
            "淘宝" in sanitized || "taobao" in sanitized || "tb.cn" in sanitized ||
                ("闲鱼转卖" in text && "支付宝交易号" in text) -> "淘宝"
            "小红书" in sanitized || "xiaohongshu" in sanitized || "xhslink" in sanitized -> "小红书"
            "得物" in sanitized || "poizon" in sanitized -> "得物"
            else -> null
        }
    }

    private fun classifyDocument(
        joined: String,
        platformHint: String?,
        hasProductCard: Boolean,
    ): Triple<DocumentType, Float, List<String>> {
        val reasons = mutableListOf<String>()
        var score = 0f

        val hasFinalPaid = settlementLabelTokens.any { joined.contains(it) }
        val hasPrice = priceRegex.containsMatchIn(joined) ||
            Regex("""(?:成交价|实付款|实付价)[^\n]{0,16}[xX×¥￥]?\d+\.\d{2}""").containsMatchIn(joined)
        val headerHits = orderHeaderTokens.count { joined.contains(it) && it != "完成" }
        val metaHits = transactionMetaTokens.count { joined.contains(it) }
        val actionHits = orderActionTokens.count { joined.contains(it) }
        val subtotalHits = subtotalLabelTokens.count { joined.contains(it) }
        val hasShop = shopSemanticTokens.any { joined.contains(it) }

        val strongOrderEvidence = (hasFinalPaid && hasPrice) ||
            (joined.contains("订单编号") || joined.contains("订单信息") || joined.contains("支付宝交易号"))

        if (hasFinalPaid && hasPrice) {
            score += 0.44f
            reasons.add("final_paid_with_price")
        } else if (hasPrice && hasProductCard && subtotalHits >= 1) {
            score += 0.25f
            reasons.add("price_and_subtotal_structure")
        }
        if (headerHits >= 1) {
            score += 0.24f + (headerHits - 1).coerceAtMost(2) * 0.08f
            reasons.add("order_header($headerHits)")
        }
        if (metaHits >= 1) {
            score += 0.14f + (metaHits - 1).coerceAtMost(2) * 0.06f
            reasons.add("order_meta($metaHits)")
        }
        if (actionHits >= 1) {
            score += 0.16f
            reasons.add("order_actions($actionHits)")
        }
        if (hasShop) {
            score += 0.08f
            reasons.add("shop_header")
        }
        if (platformHint != null) {
            score += 0.10f
            reasons.add("platform($platformHint)")
        }
        if (hasProductCard && hasPrice) {
            score += 0.12f
            reasons.add("product_card_with_price")
        }

        // Negative evidence: PDP exclusive signals (only strong when real order settlement is absent)
        val pdpHits = pdpExclusiveTokens.count { joined.contains(it) }
        if (pdpHits >= 1) {
            val penalty = when {
                strongOrderEvidence -> 0.15f
                pdpHits >= 2 -> 0.72f
                else -> 0.45f
            }
            score -= penalty
            reasons.add("pdp_negative($pdpHits)")
        }

        // Shared buttons like "加入购物车" never penalize an order that has settlement/meta evidence
        val sharedBtnHits = sharedCartOrShopButtons.count { joined.contains(it) }
        if (sharedBtnHits >= 1 && !strongOrderEvidence && headerHits == 0 && metaHits == 0) {
            score -= 0.15f
            reasons.add("shared_btn_weak_negative($sharedBtnHits)")
        }

        // Negative evidence: pure payment/wallet bill screenshot
        val billHits = paymentBillTokens.count { joined.contains(it) }
        if (billHits >= 2 && !hasFinalPaid && !hasShop) {
            score -= 0.75f
            reasons.add("payment_bill_negative($billHits)")
        } else if (billHits >= 3) {
            score -= 0.55f
            reasons.add("payment_bill_strong($billHits)")
        }

        if (nonOrderAppTokens.count { joined.contains(it) } >= 2) {
            score -= 0.60f
            reasons.add("system_ui_negative")
        }

        if (!hasPrice) {
            score = (score - 0.50f).coerceAtMost(0.25f)
            reasons.add("missing_price")
        } else if (!hasFinalPaid && headerHits == 0 && metaHits == 0 && actionHits == 0 && subtotalHits == 0) {
            score = score.coerceAtMost(0.30f)
            reasons.add("price_only_no_order_semantics")
        }

        val clamped = score.coerceIn(0f, 1f)
        val docType = when {
            clamped >= 0.55f -> DocumentType.ORDER
            clamped >= 0.38f -> DocumentType.POSSIBLE_ORDER
            else -> DocumentType.NON_ORDER
        }
        return Triple(docType, clamped, reasons)
    }

    private fun isShopHeaderLine(text: String, phase: ScanPhase): Boolean {
        if (phase == ScanPhase.IN_SETTLEMENT || phase == ScanPhase.IN_META) return false
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.contains("订单") || trimmed.contains("交易快照") || trimmed.contains("支付") ||
            trimmed.contains("价保") || trimmed.contains("会员") || trimmed.contains("物流") ||
            trimmed.contains("退货") || trimmed.contains("好评") || trimmed.contains("退款")
        ) {
            return false
        }
        if (shopActionOnlyRegex.matches(trimmed)) return true
        // Shop header rows are short and contain explicit shop/store semantics
        if (trimmed.length <= 28 && shopSemanticTokens.any { trimmed.contains(it) }) return true
        return false
    }

    private fun isMetaLine(text: String): Boolean {
        return transactionMetaTokens.any { text.contains(it) }
    }

    private fun isSettlementLine(text: String): Boolean {
        if (bracketPromoTitleRegex.containsMatchIn(text)) return false
        if (settlementLabelTokens.any { text.contains(it) }) return true
        return subtotalLabelTokens.any { text.startsWith(it) }
    }

    private fun isActionLine(text: String): Boolean {
        if (orderActionTokens.any { text.contains(it) }) return true
        if (pdpExclusiveTokens.any { text.contains(it) }) return true
        if (sharedCartOrShopButtons.any { text.contains(it) }) return true
        return false
    }

    private fun isTopHeaderOrNoticeLine(text: String): Boolean {
        if (countdownRegex.containsMatchIn(text)) return true
        if (reputationRegex.containsMatchIn(text)) return true
        if (text.contains("感谢使用闲鱼") || text.contains("评价完成")) return true
        if (text.contains("共减") && !settlementLabelTokens.any { text.contains(it) }) return true
        return false
    }

    private fun partitionRows(rows: List<SpatialRow>, recStartIdx: Int?): List<SpatialRow> {
        var phase = ScanPhase.TOP
        var currentCardId = 0
        var lastWasProductRow = false
        var lastProductBottom = 0

        return rows.map { row ->
            val t = row.fullText
            val isThumbOnly = row.isThumbnailOnly

            val region = when {
                recStartIdx != null && row.index >= recStartIdx -> {
                    PageRegion.RECOMMENDATION
                }
                isThumbOnly -> {
                    // Preserve thumbnail-only rows inside current product card if active, else UNKNOWN
                    if (phase == ScanPhase.IN_PRODUCT) PageRegion.PRODUCT_CARD else PageRegion.UNKNOWN
                }
                isShopHeaderLine(t, phase) -> {
                    phase = ScanPhase.IN_PRODUCT
                    PageRegion.SHOP_HEADER
                }
                isSettlementLine(t) -> {
                    phase = ScanPhase.IN_SETTLEMENT
                    PageRegion.PRICE_SUMMARY
                }
                isMetaLine(t) -> {
                    phase = if (phase == ScanPhase.IN_SETTLEMENT || phase == ScanPhase.IN_META ||
                        t.startsWith("订单编号") || t.startsWith("订单信息") || t.startsWith("支付宝交易号") ||
                        t.startsWith("卖家昵称") || t.startsWith("安心保障") || t.startsWith("快速解决问题")
                    ) {
                        ScanPhase.IN_META
                    } else {
                        phase
                    }
                    PageRegion.ORDER_META
                }
                isActionLine(t) -> {
                    PageRegion.ACTION_BAR
                }
                logisticsTokens.any { t.contains(it) } ||
                    (phoneRegex.containsMatchIn(t) && addressAreaRegex.containsMatchIn(t)) ||
                    (phase == ScanPhase.TOP && phoneRegex.containsMatchIn(t)) -> {
                    PageRegion.LOGISTICS
                }
                orderHeaderTokens.any { t.contains(it) } && (row.index <= 2 || phase == ScanPhase.TOP) -> {
                    PageRegion.HEADER
                }
                isTopHeaderOrNoticeLine(t) -> {
                    PageRegion.UNKNOWN
                }
                phase == ScanPhase.IN_SETTLEMENT || phase == ScanPhase.IN_META -> {
                    // CRITICAL: Never fall back to PRODUCT_CARD after entering settlement/meta region!
                    if (priceRegex.matches(t.replace(" ", "")) || t.startsWith("-¥") || t.startsWith("¥")) {
                        PageRegion.PRICE_SUMMARY
                    } else {
                        PageRegion.UNKNOWN
                    }
                }
                else -> {
                    // In TOP or IN_PRODUCT: allow candidate product card rows
                    if (t.length >= 2 && !t.startsWith("1.07元券") && !t.contains("元券")) {
                        phase = ScanPhase.IN_PRODUCT
                        PageRegion.PRODUCT_CARD
                    } else {
                        PageRegion.UNKNOWN
                    }
                }
            }

            val cardId = if (region == PageRegion.PRODUCT_CARD) {
                val gap = if (lastWasProductRow) row.bounds.top - lastProductBottom else 0
                if (!lastWasProductRow || gap > (row.bounds.height * 3.0).coerceAtLeast(100.0)) {
                    currentCardId++
                }
                lastWasProductRow = true
                lastProductBottom = row.bounds.bottom
                currentCardId
            } else {
                lastWasProductRow = false
                null
            }

            row.copy(region = region, productCardId = cardId)
        }
    }

    private fun buildProductCards(rows: List<SpatialRow>): List<ProductCardRegion> {
        return rows
            .filter { it.region == PageRegion.PRODUCT_CARD && it.productCardId != null }
            .groupBy { it.productCardId!! }
            .mapNotNull { (id, cardRows) ->
                val bounds = OcrBounds.unionAll(cardRows.map { it.bounds }) ?: return@mapNotNull null
                val thumbTexts = cardRows
                    .map { it.thumbnailText }
                    .filter { it.isNotBlank() }
                ProductCardRegion(
                    id = id,
                    rowIndices = cardRows.map { it.index },
                    bounds = bounds,
                    thumbnailTexts = thumbTexts,
                )
            }
            .sortedBy { it.id }
    }
}
