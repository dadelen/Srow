package com.dalean.everthing.domain.ocr.extractors

import com.dalean.everthing.domain.ocr.AnalyzedDocument
import com.dalean.everthing.domain.ocr.OcrBounds
import com.dalean.everthing.domain.ocr.PageRegion
import com.dalean.everthing.domain.ocr.ProductNameNormalizer
import com.dalean.everthing.domain.ocr.RawProductNameCandidate
import com.dalean.everthing.domain.ocr.SpatialRow
import kotlin.math.abs

/**
 * Stage 3c: Extracts product title candidates strictly from non-thumbnail body text
 * inside PRODUCT_CARD regions. Supports multi-line wrapped titles while ignoring
 * thumbnail overlay watermarks, quantity/SKU lines, shop reputation blurbs, and
 * order metadata below the settlement region.
 */
object ProductNameCandidateExtractor {

    private val priceTokenRegex = Regex("""(-|－)?\s*[¥￥]\s*(\d{1,3}(?:,\d{3})+|\d+)(?:\.(\d{1,2}))?""")
    private val dealPrefixRegex = Regex("""(?:到手价|到手|券后价|参考价)\s*[¥￥]?[\d.,]*""")
    private val trailingQtyRegex = Regex("""[xX×]\s*\d+\s*$""")
    private val trailingCaretRegex = Regex("""[\s•·vV∨<>〉》]+$""")
    private val leadingQtyPrefixRegex = Regex("""^(?:数量\s*[xX×]?\s*\d+|共\s*\d+\s*件|\d+个装|单只|1件)""")
    private val pureQtyOrPriceRegex = Regex("""^[¥￥\-+xX×\d.,\s元折%件个套]+$""")
    private val phoneRegex = Regex("""1[3-9]\d{9}|1[3-9]\d\*+\d{4}""")
    private val addressAreaRegex = Regex("""(?:省|自治区|市).{1,12}(?:区|县|镇|路|街|大道)""")
    private val reputationRegex = Regex("""近?\d+天.*(?:好评|退货率)|平均\d+.*退款|退货率低于|轻松去污|有孔型使用""")
    private val skuAttrKeyDetectRegex = Regex(
        """(?:颜色分类|机身颜色|颜色|尺码|尺寸|鞋码|规格|版本|套餐类型|套餐|存储容量|内存容量|内存|容量|款式|型号|已选|分类)\s*[:：]"""
    )
    private val skuLineExcludeRegex = Regex("""[;；]| / |官方标配""")
    private val bracketSkuOnlyRegex = Regex("""^(?:黑色|白色|银色|灰色|深空灰|金色|蓝色|绿色|红色|紫色|原色|标准版|基础版|高配版|顶配版)[\(（]?""")

    private val shopTokens = listOf("旗舰店", "专营店", "官方店", "自营", "专卖店", "超市", "百货", "配件中心", "小店", "秒送")
    private val statusTokens = listOf(
        "交易成功", "已完成", "待收货", "待发货", "待确认收货", "已签收", "运输中", "派送中",
        "订单详情", "订单信息", "订单编号", "订单号", "物流信息", "收货地址", "收货信息", "收件人",
        "快递", "发票", "支付方式", "交易快照", "实付款", "实付金额", "实付价", "实付", "商品总价", "商品总额", "运费险",
        "账单详情", "当前状态", "商户单号", "收款方", "付款方式", "交易订单号", "支付宝交易号", "卖家昵称",
        "查验鉴别", "安心保障", "价格保障", "订单保障", "快速解决问题", "感谢使用闲鱼", "评价完成",
    )
    private val logisticsTokens = listOf(
        "菜鸟驿站", "驿站", "代收", "取件码", "快件", "快递员", "包裹", "揽收",
        "派送", "派件", "转运中心", "已发出", "已到达", "运输中",
        "顺丰速运", "圆通", "中通", "韵达", "申通", "极兔", "邮政", "京东物流", "京东快递",
        "街道", "小区", "大厦", "园区", "栋", "单元", "号楼",
    )
    private val serviceNoiseTokens = listOf(
        "7天无理由", "七天无理由", "退换无忧", "退货宝", "运费险", "假一赔十", "假一赔四",
        "极速退款", "先用后付", "破损包退", "公益宝贝", "正品险", "顺丰包邮", "买贵双倍赔",
        "次日达", "官方立减", "已省", "满减", "优惠券", "不支持退", "无理由退货政策",
        "下单立减", "跨店满减", "平台补贴", "现货速发", "预计送达", "保价",
        "国家补贴", "12期免息", "付款后", "2年质保", "赠耳机包", "店铺满减",
    )
    private val buttonTokens = listOf(
        "申请售后", "再次购买", "再买一单", "查看物流", "追加评价", "去评价", "评价晒单",
        "联系客服", "卖了换钱", "确认收货", "延长收货", "送朋友", "退款/售后", "使用说明",
        "删除订单", "修改地址", "加入购物车", "加购物车", "立即购买", "立即抢购", "发起拼单", "闲鱼转卖",
    )
    private val dateKeywords = listOf("下单时间", "付款时间", "成交时间", "支付时间", "创建时间", "确认时间", "发货时间")
    private val summaryKeywords = listOf("实付款", "实付金额", "实付价", "实付", "商品总价", "商品总额", "运费", "优惠", "合计", "总计")
    private val whitespaceRegex = Regex("""\s+""")

    fun extract(doc: AnalyzedDocument): List<RawProductNameCandidate> {
        val rows = doc.effectiveRows
        if (rows.isEmpty()) return emptyList()

        val candidates = mutableListOf<RawProductNameCandidate>()
        val usedRowIndices = mutableSetOf<Int>()

        val eligibleRows = rows.filter { row ->
            row.region == PageRegion.PRODUCT_CARD && !row.isThumbnailOnly
        }

        for (row in eligibleRows) {
            if (row.index in usedRowIndices) continue
            val body = row.bodyText
            val stripped = stripInlinePrice(body)
            if (!isCandidateTitleRow(stripped)) continue
            if (isShortSkuOnlyLine(stripped)) continue

            val rowIndex = row.index
            var endRowIndex = rowIndex
            var combinedTitle = stripped
            var combinedBounds: OcrBounds = row.bodyLines.map { it.bounds }.let { OcrBounds.unionAll(it) } ?: row.bounds
            var confSum = row.avgConfidence
            var confCount = 1

            // Allow up to 2 continuation lines for wrapped product titles (skip thumbnail-only lines)
            var cursorIdx = rowIndex
            repeat(2) {
                val nextRow = eligibleRows.firstOrNull { it.index > cursorIdx && it.index !in usedRowIndices } ?: return@repeat
                if (nextRow.productCardId != row.productCardId) return@repeat
                val nextBody = nextRow.bodyText
                val nextStripped = stripInlinePrice(nextBody)
                if (!shouldMergeWrappedTitle(rows.first { it.index == cursorIdx }, combinedTitle, nextRow, nextBody, nextStripped)) {
                    return@repeat
                }
                val separator = if (combinedTitle.endsWith("-") || Regex("""[\u4e00-\u9fa5]$""").containsMatchIn(combinedTitle) &&
                    Regex("""^[\u4e00-\u9fa5]""").containsMatchIn(nextStripped)
                ) "" else " "
                combinedTitle = "$combinedTitle$separator$nextStripped".replace(whitespaceRegex, " ").trim()
                val nextBounds = nextRow.bodyLines.map { it.bounds }.let { OcrBounds.unionAll(it) } ?: nextRow.bounds
                combinedBounds = combinedBounds.union(nextBounds)
                endRowIndex = nextRow.index
                confSum += nextRow.avgConfidence
                confCount++
                usedRowIndices.add(nextRow.index)
                cursorIdx = nextRow.index
            }

            usedRowIndices.add(rowIndex)

            val hasShopAbove = (1..3).any { delta ->
                val above = rows.firstOrNull { it.index == rowIndex - delta }
                above != null && above.region == PageRegion.SHOP_HEADER
            }
            val thumbTexts = doc.productCards
                .firstOrNull { it.id == row.productCardId }
                ?.thumbnailTexts
                .orEmpty()

            val normalized = ProductNameNormalizer.normalize(combinedTitle)
            candidates.add(
                RawProductNameCandidate(
                    rawTitle = combinedTitle,
                    normalizedName = normalized.normalizedName,
                    entities = normalized.entities,
                    sourceBounds = combinedBounds,
                    startRowIndex = rowIndex,
                    endRowIndex = endRowIndex,
                    productCardId = row.productCardId,
                    region = row.region,
                    ocrConfidence = confSum / confCount,
                    hasShopAnchorAbove = hasShopAbove,
                    hasInlinePrice = priceTokenRegex.containsMatchIn(body) || dealPrefixRegex.containsMatchIn(body),
                    thumbnailTexts = thumbTexts,
                )
            )
        }

        return candidates
    }

    private fun shouldMergeWrappedTitle(
        prevRow: SpatialRow,
        accumulated: String,
        nextRow: SpatialRow,
        nextBody: String,
        nextStripped: String,
    ): Boolean {
        if (!isCandidateTitleRow(nextStripped)) return false
        if (isShortSkuOnlyLine(nextStripped)) return false
        if (leadingQtyPrefixRegex.containsMatchIn(nextStripped)) return false
        // If next row has its own inline price, it's a separate product item in a multi-item order
        if (priceTokenRegex.containsMatchIn(nextBody)) return false
        if (skuAttrKeyDetectRegex.containsMatchIn(nextStripped) || skuLineExcludeRegex.containsMatchIn(nextStripped)) return false
        // Must be vertically close and left-aligned with the body column
        val gap = nextRow.bounds.top - prevRow.bounds.bottom
        if (gap > (prevRow.bounds.height * 1.45).coerceAtLeast(24.0)) return false
        val prevLeft = prevRow.bodyLines.firstOrNull()?.bounds?.left ?: prevRow.bounds.left
        val nextLeft = nextRow.bodyLines.firstOrNull()?.bounds?.left ?: nextRow.bounds.left
        if (abs(nextLeft - prevLeft) > (prevRow.bounds.height * 2.5).coerceAtLeast(60.0)) return false
        // Do not merge SKU descriptions like "迪卡依20寸折叠车专用【送工具】" into a finished title ending with "..."
        if (accumulated.contains("...") || accumulated.contains("..")) return false
        // Allow merging short/mid wrapped lines
        return nextStripped.length <= 24
    }

    private fun isShortSkuOnlyLine(text: String): Boolean {
        if (text.length <= 5 && (text.endsWith("版") || text.endsWith("款") || text.endsWith("装"))) return true
        if (text.length <= 6 && bracketSkuOnlyRegex.containsMatchIn(text)) return true
        return false
    }

    private fun stripInlinePrice(text: String): String = text
        .replace(dealPrefixRegex, "")
        .replace(priceTokenRegex, "")
        .replace(trailingQtyRegex, "")
        .replace(trailingCaretRegex, "")
        .replace(whitespaceRegex, " ")
        .trim()

    private fun isCandidateTitleRow(text: String): Boolean {
        if (text.length < 2) return false
        if (pureQtyOrPriceRegex.matches(text)) return false
        if (leadingQtyPrefixRegex.containsMatchIn(text)) return false
        if (reputationRegex.containsMatchIn(text)) return false
        if (phoneRegex.containsMatchIn(text)) return false
        if (logisticsTokens.any { text.contains(it) }) return false
        if (addressAreaRegex.containsMatchIn(text)) return false
        if (text.endsWith(">") || text.endsWith("›")) return false
        val withoutLeadingBracket = text.replace(Regex("""^[【\[][^\]】]{1,12}[】\]]\s*"""), "")
        if (shopTokens.any { withoutLeadingBracket.contains(it) && withoutLeadingBracket.length <= 24 && !withoutLeadingBracket.contains("新梦享") }) return false
        if (statusTokens.any { withoutLeadingBracket.contains(it) }) return false
        if (buttonTokens.any { withoutLeadingBracket.contains(it) }) return false
        if (serviceNoiseTokens.any { withoutLeadingBracket.contains(it) }) return false
        if (summaryKeywords.any { withoutLeadingBracket.startsWith(it) }) return false
        if (dateKeywords.any { withoutLeadingBracket.contains(it) }) return false
        if (skuAttrKeyDetectRegex.containsMatchIn(withoutLeadingBracket)) return false
        if (skuLineExcludeRegex.containsMatchIn(withoutLeadingBracket)) return false
        // Filter out obvious SKU variant lines with inline "【...】" after product name
        if (Regex("""专用\s*[【\[]""").containsMatchIn(withoutLeadingBracket)) return false
        return true
    }
}
