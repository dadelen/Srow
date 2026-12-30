package com.dalean.everthing.domain

import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.LineageChain
import com.dalean.everthing.data.model.LineageSuggestion
import com.dalean.everthing.domain.classification.CategoryTaxonomy
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object LineageCalculator {

    // Layer 1: Subcategory single-primary replacement propensity
    private val strongSinglePrimarySubs = setOf(
        "手机", "电脑", "平板", "显示器", "游戏机",
        "汽车", "两轮电摩", "清洁家电", "个护电器",
    )
    private val moderateSinglePrimarySubs = setOf(
        "音频耳机", "摄影器材", "存储网络", "大家电", "环境家电",
        "腕表", "眼镜", "行李箱", "自行车",
    )

    // Layer 2: Mutually-exclusive form-factor keyword pairs within the same subcategory
    private val formFactorConflictPairs: List<Pair<Set<String>, Set<String>>> = listOf(
        setOf("头戴", "大耳", "耳罩") to setOf("入耳", "半入耳", "耳塞", "降噪豆", "耳夹", "airpods", "buds", "freebuds"),
        setOf("有线") to setOf("无线", "蓝牙", "tws"),
        setOf("便携", "迷你", "mini", "手持", "桌面", "小风扇") to setOf("落地", "立式", "挂式", "塔扇", "壁挂"),
        setOf("笔记本", "轻薄本", "游戏本", "macbook", "thinkpad") to setOf("台式", "主机", "一体机", "mac mini", "imac"),
        setOf("机身", "相机", "微单", "单反", "卡片机") to setOf("镜头", "三脚架", "滤镜", "闪光灯", "稳定器", "云台", "存储卡"),
        setOf("音箱", "音响", "回音壁") to setOf("耳机", "耳塞", "降噪豆", "airpods"),
    )

    private val versionTokenRegex = Regex("""(?:gen\s*|第|s|m|xm|mark\s*|mk|pro\s*|max\s*|ultra\s*|air\s*)?(\d{1,4})(?:\s*代)?""", RegexOption.IGNORE_CASE)
    private val wordTokenRegex = Regex("""[a-z0-9]+|[\u4e00-\u9fa5]{2,}""")
    private val noiseWords = setOf(
        "国行", "官方", "正品", "全新", "二手", "黑色", "白色", "银色", "金色", "灰色",
        "蓝色", "绿色", "红色", "粉色", "紫色", "标准版", "套装", "礼盒", "限定", "款",
    )

    private const val MIN_PAIR_DAYS = 45L
    private const val MIN_BOTH_ACTIVE_DAYS = 180L
    private const val MAX_PRICE_RATIO = 4.0
    private const val SUGGESTION_SCORE_THRESHOLD = 65

    fun buildChains(
        allItems: List<ItemWithDetails>,
        todayEpochDay: Long = CostCalculator.todayEpochDay(),
    ): List<LineageChain> {
        if (allItems.size < 2) return emptyList()

        val byId = allItems.associateBy { it.item.id }
        val childrenByParent = mutableMapOf<Long, MutableList<ItemWithDetails>>()
        for (detail in allItems) {
            val parentId = detail.item.replacedItemId ?: continue
            if (parentId != detail.item.id && parentId in byId) {
                childrenByParent.getOrPut(parentId) { mutableListOf() }.add(detail)
            }
        }
        val chronComparator = compareBy<ItemWithDetails>({ it.item.purchaseDate }, { it.item.id })
        childrenByParent.values.forEach { it.sortWith(chronComparator) }

        val globallyVisited = mutableSetOf<Long>()
        val rawChains = mutableListOf<List<ItemWithDetails>>()

        fun traverseFrom(start: ItemWithDetails) {
            if (!globallyVisited.add(start.item.id)) return
            val mainChain = mutableListOf(start)
            val branchStarts = mutableListOf<ItemWithDetails>()
            var current = start
            while (true) {
                val children = childrenByParent[current.item.id].orEmpty()
                    .filter { it.item.id !in globallyVisited }
                if (children.isEmpty()) break
                val next = children.first()
                if (!globallyVisited.add(next.item.id)) break
                mainChain.add(next)
                if (children.size > 1) {
                    branchStarts.addAll(children.drop(1))
                }
                current = next
            }
            if (mainChain.size >= 2) {
                rawChains.add(mainChain)
            }
            for (branch in branchStarts) {
                traverseFrom(branch)
            }
        }

        // 1. Start from true roots (no valid predecessor)
        val roots = allItems
            .filter { detail ->
                val p = detail.item.replacedItemId
                p == null || p == detail.item.id || p !in byId
            }
            .sortedWith(chronComparator)
        for (root in roots) {
            traverseFrom(root)
        }

        // 2. Break any isolated cycles (dirty/corrupted backup data)
        val remaining = allItems
            .filter { it.item.id !in globallyVisited }
            .sortedWith(chronComparator)
        for (node in remaining) {
            traverseFrom(node)
        }

        return rawChains.map { chainItems ->
            val totalPurchase = chainItems.sumOf { it.item.purchasePrice }
            val totalMaintenance = chainItems.sumOf { it.breakdown.maintenanceTotalCents }
            val totalResale = chainItems
                .filter { it.status == ItemStatus.SOLD }
                .sumOf { it.item.resalePrice }
            val totalNetCost = chainItems.sumOf { it.breakdown.netCostCents }

            val earliestPurchase = chainItems.minOf { it.item.purchaseDate }
            val latest = chainItems.last()
            val latestEnd = if (latest.status == ItemStatus.ACTIVE) {
                todayEpochDay
            } else {
                latest.item.endDate ?: todayEpochDay
            }
            val totalSpanDays = (latestEnd - earliestPurchase + 1L).coerceAtLeast(1L)
            val annualCostCents = totalNetCost.toDouble() * 365.0 / totalSpanDays.toDouble()
            val completedGens = if (latest.status == ItemStatus.ACTIVE) chainItems.dropLast(1) else chainItems
            val effectiveDaysList = completedGens.mapIndexed { idx, node ->
                if (node.status == ItemStatus.ACTIVE && idx < chainItems.lastIndex) {
                    CostCalculator.calculateServiceDays(
                        purchaseDate = node.item.purchaseDate,
                        endDate = chainItems[idx + 1].item.purchaseDate,
                        todayEpochDay = todayEpochDay,
                    )
                } else {
                    node.breakdown.serviceDays
                }
            }
            val avgDaysPerGen = (effectiveDaysList.sum() / completedGens.size.toLong())
                .coerceAtLeast(1L)

            LineageChain(
                rootId = chainItems.first().item.id,
                items = chainItems,
                totalPurchaseCents = totalPurchase,
                totalMaintenanceCents = totalMaintenance,
                totalResaleCents = totalResale,
                totalNetCostCents = totalNetCost,
                totalSpanDays = totalSpanDays,
                annualCostCents = annualCostCents,
                avgDaysPerGen = avgDaysPerGen,
            )
        }.sortedByDescending { it.totalNetCostCents }
    }

    fun findChainForItem(itemId: Long, chains: List<LineageChain>): LineageChain? {
        return chains.firstOrNull { chain -> chain.items.any { it.item.id == itemId } }
    }

    fun availablePredecessors(
        allItems: List<ItemWithDetails>,
        editingItemId: Long?,
        preferredCategoryId: Long?,
        preferredSubcategory: String? = null,
        preferredCategoryName: String? = null,
    ): List<ItemWithDetails> {
        val currentReplacedId = editingItemId?.let { id ->
            allItems.firstOrNull { it.item.id == id }?.item?.replacedItemId
        }

        // Collect all descendants of editingItemId to prevent cycles
        val descendantIds = mutableSetOf<Long>()
        if (editingItemId != null && editingItemId != 0L) {
            val childrenMap = allItems
                .filter { it.item.replacedItemId != null }
                .groupBy { it.item.replacedItemId!! }
            val stack = ArrayDeque<Long>()
            stack.add(editingItemId)
            while (stack.isNotEmpty()) {
                val cur = stack.removeFirst()
                childrenMap[cur].orEmpty().forEach { child ->
                    if (descendantIds.add(child.item.id)) {
                        stack.add(child.item.id)
                    }
                }
            }
        }

        // Exclude items already claimed as a predecessor by another item
        val claimedPredecessorIds = allItems
            .filter { it.item.id != editingItemId }
            .mapNotNull { it.item.replacedItemId }
            .toSet()

        val targetSub = preferredSubcategory?.trim()?.takeIf { it.isNotEmpty() && it != CategoryTaxonomy.OTHER }
        val targetIsOtherPrimary = preferredCategoryName != null &&
            CategoryTaxonomy.canonicalPrimaryName(preferredCategoryName) == CategoryTaxonomy.OTHER
        val targetHasExplicitPrimary = preferredCategoryId != null && preferredCategoryId != 0L && !targetIsOtherPrimary

        return allItems
            .filter { candidate ->
                val id = candidate.item.id
                when {
                    editingItemId != null && id == editingItemId -> false
                    id in descendantIds -> false
                    id == currentReplacedId -> true
                    id in claimedPredecessorIds -> false
                    else -> true
                }
            }
            .sortedWith(
                compareByDescending<ItemWithDetails> { it.item.id == currentReplacedId }
                    .thenByDescending {
                        val candSub = it.item.subcategory?.trim()?.takeIf { s -> s.isNotEmpty() && s != CategoryTaxonomy.OTHER }
                        targetSub != null && candSub == targetSub
                    }
                    .thenByDescending {
                        targetHasExplicitPrimary && it.item.categoryId == preferredCategoryId
                    }
                    .thenByDescending { it.status == ItemStatus.ACTIVE }
                    .thenByDescending { it.item.purchaseDate }
                    .thenByDescending { it.item.id }
            )
    }

    /**
     * Finds the best active, unclaimed predecessor candidate in the same subcategory
     * to power proactive auto-suggestion when creating a new asset.
     */
    fun findActiveAutoSuggestion(
        allItems: List<ItemWithDetails>,
        editingItemId: Long?,
        subcategory: String?,
    ): ItemWithDetails? {
        val targetSub = subcategory?.trim()?.takeIf { it.isNotEmpty() && it != CategoryTaxonomy.OTHER }
            ?: return null
        val claimedPredecessorIds = allItems
            .filter { it.item.id != editingItemId }
            .mapNotNull { it.item.replacedItemId }
            .toSet()

        return allItems
            .filter { candidate ->
                val id = candidate.item.id
                val candSub = candidate.item.subcategory?.trim()
                (editingItemId == null || id != editingItemId) &&
                    candidate.status == ItemStatus.ACTIVE &&
                    id !in claimedPredecessorIds &&
                    candSub == targetSub
            }
            .sortedWith(
                compareByDescending<ItemWithDetails> { it.item.purchaseDate }
                    .thenByDescending { it.item.id }
            )
            .firstOrNull()
    }

    /**
     * 5-layer offline lineage suggestion engine:
     * 1. Subcategory single-primary propensity (filters out naturally multi-held categories like shoes/clothes)
     * 2. Form-factor conflict rejection (e.g., over-ear vs in-ear, camera body vs lens)
     * 3. Chronological gap (>= 45d; >= 180d when both active) & price-tier guard (<= 4x ratio)
     * 4. Multi-signal confidence scoring: status handoff + category + gap + name/generation progression
     * 5. High-confidence chain assembly with explainable reason & persistent dismiss-key filtering
     */
    fun findSuggestedLineages(
        allItems: List<ItemWithDetails>,
        existingChains: List<LineageChain>,
        dismissedKeys: Set<String> = emptySet(),
    ): List<LineageSuggestion> {
        if (allItems.size < 2) return emptyList()
        val chainedIds = existingChains
            .flatMap { chain -> chain.items.map { it.item.id } }
            .toSet()
        val chronComparator = compareBy<ItemWithDetails>({ it.item.purchaseDate }, { it.item.id })

        val grouped = allItems
            .filter { detail ->
                detail.item.id !in chainedIds &&
                    detail.item.replacedItemId == null &&
                    !detail.item.subcategory.isNullOrBlank() &&
                    detail.item.subcategory.trim() != CategoryTaxonomy.OTHER
            }
            .groupBy { it.item.subcategory!!.trim() }

        val suggestions = mutableListOf<LineageSuggestion>()

        for ((sub, rawGroup) in grouped) {
            if (rawGroup.size < 2) continue
            val ordered = rawGroup.sortedWith(chronComparator)
            val usedIds = mutableSetOf<Long>()

            // Greedily build high-confidence chronological chains inside the subcategory
            for (i in ordered.indices) {
                val start = ordered[i]
                if (start.item.id in usedIds) continue

                val chain = mutableListOf(start)
                val pairScores = mutableListOf<PairEval>()
                var current = start

                while (true) {
                    var bestNext: ItemWithDetails? = null
                    var bestEval: PairEval? = null
                    for (j in ordered.indices) {
                        val candidate = ordered[j]
                        if (candidate.item.id in usedIds || candidate.item.id == current.item.id) continue
                        if (candidate.item.purchaseDate < current.item.purchaseDate) continue
                        if (chain.any { it.item.id == candidate.item.id }) continue
                        val eval = evaluateUpgradePair(sub, current, candidate) ?: continue
                        if (bestEval == null || eval.score > bestEval.score) {
                            bestEval = eval
                            bestNext = candidate
                        }
                    }
                    if (bestNext == null || bestEval == null) break
                    chain.add(bestNext)
                    pairScores.add(bestEval)
                    current = bestNext
                }

                if (chain.size >= 2) {
                    chain.forEach { usedIds.add(it.item.id) }
                    val fingerprint = suggestionFingerprint(sub, chain.map { it.item.id })
                    if (fingerprint in dismissedKeys) continue
                    val avgScore = pairScores.map { it.score }.average().toInt()
                    val bestReason = pairScores.maxByOrNull { it.score }?.reason.orEmpty()
                    suggestions.add(
                        LineageSuggestion(
                            key = fingerprint,
                            displayTitle = sub,
                            items = chain,
                            reason = bestReason,
                            confidenceScore = avgScore,
                        )
                    )
                }
            }
        }

        return suggestions.sortedWith(
            compareByDescending<LineageSuggestion> { it.confidenceScore }
                .thenByDescending { it.items.size }
                .thenByDescending { it.items.last().item.purchaseDate }
                .thenBy { it.displayTitle }
        )
    }

    private data class PairEval(
        val score: Int,
        val reason: String,
    )

    private fun evaluateUpgradePair(
        subcategory: String,
        older: ItemWithDetails,
        newer: ItemWithDetails,
    ): PairEval? {
        val gapDays = newer.item.purchaseDate - older.item.purchaseDate
        if (gapDays < MIN_PAIR_DAYS) return null

        // Price-tier sanity guard (avoid pairing a 50 CNY accessory with a 2000 CNY flagship)
        val p1 = older.item.purchasePrice
        val p2 = newer.item.purchasePrice
        val priceRatio = if (p1 > 0L && p2 > 0L) {
            max(p1, p2).toDouble() / min(p1, p2).toDouble()
        } else {
            1.0
        }
        if (priceRatio > MAX_PRICE_RATIO) return null

        // Form-factor conflict rejection
        if (hasFormFactorConflict(older.item.name, newer.item.name)) return null

        val isStrongSingle = subcategory in strongSinglePrimarySubs
        val isModerateSingle = subcategory in moderateSinglePrimarySubs
        val olderEnded = older.status == ItemStatus.SOLD || older.status == ItemStatus.RETIRED
        val bothActive = older.status == ItemStatus.ACTIVE && newer.status == ItemStatus.ACTIVE

        // Multi-held categories (shoes, clothes, books, cups, etc.) are never suggested when both are still ACTIVE
        if (bothActive && !isStrongSingle && !isModerateSingle) return null
        if (bothActive && gapDays < MIN_BOTH_ACTIVE_DAYS) return null

        var score = 0
        val reasonParts = mutableListOf<String>()

        // 1. Category single-primary score
        score += when {
            isStrongSingle -> 25
            isModerateSingle -> 15
            else -> 0
        }

        // 2. Status handoff signal
        if (olderEnded) {
            score += 35
            val endDay = older.item.endDate
            if (endDay != null && abs(newer.item.purchaseDate - endDay) <= 90L) {
                score += 15
            }
            reasonParts.add(if (older.status == ItemStatus.SOLD) "旧物已售" else "旧物已退役")
        }

        // 3. Name progression & brand/series similarity
        val nameSignal = evaluateNameProgression(older.item.name, newer.item.name)
        when (nameSignal) {
            NameSignal.SERIES_INCREMENT -> {
                score += 35
                reasonParts.add(0, "同系列迭代")
            }
            NameSignal.BRAND_OR_MODEL_MATCH -> {
                score += 18
                if (reasonParts.isEmpty()) reasonParts.add("同名系换新")
            }
            NameSignal.NONE -> Unit
        }

        // 4. Time gap score
        score += when {
            gapDays >= 365L -> 18
            gapDays >= 180L -> 14
            gapDays >= 90L -> 8
            else -> 3
        }

        // 5. Similar price tier bonus
        if (p1 > 0L && p2 > 0L && priceRatio <= 1.8) {
            score += 8
        }

        if (score < SUGGESTION_SCORE_THRESHOLD) return null

        val gapLabel = formatGapLabel(gapDays)
        if (reasonParts.isEmpty()) {
            reasonParts.add("同类换新")
        }
        reasonParts.add("间隔 $gapLabel")
        return PairEval(
            score = score.coerceAtMost(100),
            reason = reasonParts.take(2).joinToString(" · "),
        )
    }

    private fun hasFormFactorConflict(nameA: String, nameB: String): Boolean {
        val a = nameA.lowercase()
        val b = nameB.lowercase()
        return formFactorConflictPairs.any { (left, right) ->
            val aLeft = left.any { it in a }
            val aRight = right.any { it in a }
            val bLeft = left.any { it in b }
            val bRight = right.any { it in b }
            (aLeft && !aRight && bRight && !bLeft) || (aRight && !aLeft && bLeft && !bRight)
        }
    }

    private enum class NameSignal {
        SERIES_INCREMENT,
        BRAND_OR_MODEL_MATCH,
        NONE,
    }

    private fun evaluateNameProgression(olderName: String, newerName: String): NameSignal {
        val aTokens = extractMeaningfulTokens(olderName)
        val bTokens = extractMeaningfulTokens(newerName)
        if (aTokens.isEmpty() || bTokens.isEmpty()) return NameSignal.NONE

        val aAlpha = aTokens.filter { it.any { ch -> !ch.isDigit() } }.toSet()
        val bAlpha = bTokens.filter { it.any { ch -> !ch.isDigit() } }.toSet()
        val sharedAlpha = aAlpha.intersect(bAlpha)

        val aVer = extractPrimaryVersionNumber(olderName)
        val bVer = extractPrimaryVersionNumber(newerName)

        // Same series prefix + strictly increasing version number (e.g., iPhone 13 -> iPhone 15 Pro, XM4 -> XM5)
        if (sharedAlpha.isNotEmpty() && aVer != null && bVer != null && bVer > aVer && bVer - aVer <= 10) {
            return NameSignal.SERIES_INCREMENT
        }
        // Same base name with "2" / "Pro" / "Ultra" / "Plus" progression
        val aNorm = olderName.lowercase().replace(Regex("\\s+"), "")
        val bNorm = newerName.lowercase().replace(Regex("\\s+"), "")
        if (aNorm.length >= 3 && bNorm.startsWith(aNorm) && bNorm.length > aNorm.length) {
            return NameSignal.SERIES_INCREMENT
        }
        if (sharedAlpha.isNotEmpty()) {
            val unionSize = (aAlpha + bAlpha).size.coerceAtLeast(1)
            val overlap = sharedAlpha.size.toDouble() / unionSize.toDouble()
            if (overlap >= 0.34 || sharedAlpha.size >= 2) {
                return NameSignal.BRAND_OR_MODEL_MATCH
            }
        }
        return NameSignal.NONE
    }

    private fun extractMeaningfulTokens(name: String): List<String> {
        return wordTokenRegex.findAll(name.lowercase())
            .map { it.value }
            .filter { it.length >= 2 && it !in noiseWords }
            .toList()
    }

    private fun extractPrimaryVersionNumber(name: String): Int? {
        // Ignore storage sizes like 128G/256GB/1TB/512G and screen/power specs like 65W/120Hz
        val cleaned = name.replace(Regex("""\b\d+\s*(gb|tb|mb|g|w|hz|mah|mm|cm|ml|寸)\b""", RegexOption.IGNORE_CASE), " ")
        val nums = versionTokenRegex.findAll(cleaned)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .filter { it in 1..2035 && (it <= 50 || it in 2015..2035) }
            .toList()
        return nums.firstOrNull()
    }

    fun suggestionFingerprint(subcategory: String, itemIds: List<Long>): String =
        "${subcategory.trim()}:${itemIds.sorted().joinToString(",")}"

    private fun formatGapLabel(gapDays: Long): String = when {
        gapDays >= 365L -> String.format(Locale.US, "%.1f 年", gapDays / 365.0)
        gapDays >= 30L -> "${(gapDays / 30L).coerceAtLeast(1L)} 个月"
        else -> "$gapDays 天"
    }
}
