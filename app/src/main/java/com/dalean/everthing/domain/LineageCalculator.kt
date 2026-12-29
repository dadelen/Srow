package com.dalean.everthing.domain

import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.LineageChain
import com.dalean.everthing.data.model.LineageSuggestion
import com.dalean.everthing.domain.classification.CategoryTaxonomy

object LineageCalculator {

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
     * Scans unchained items grouped by explicit subcategory and suggests
     * chronological >= 2 item groups that look like upgrade lineages.
     */
    fun findSuggestedLineages(
        allItems: List<ItemWithDetails>,
        existingChains: List<LineageChain>,
    ): List<LineageSuggestion> {
        if (allItems.size < 2) return emptyList()
        val chainedIds = existingChains
            .flatMap { chain -> chain.items.map { it.item.id } }
            .toSet()
        val chronComparator = compareBy<ItemWithDetails>({ it.item.purchaseDate }, { it.item.id })

        return allItems
            .filter { detail ->
                detail.item.id !in chainedIds &&
                    detail.item.replacedItemId == null &&
                    !detail.item.subcategory.isNullOrBlank() &&
                    detail.item.subcategory.trim() != CategoryTaxonomy.OTHER
            }
            .groupBy { it.item.subcategory!!.trim() }
            .mapNotNull { (sub, group) ->
                if (group.size < 2) return@mapNotNull null
                val ordered = group.sortedWith(chronComparator)
                LineageSuggestion(
                    key = sub,
                    displayTitle = sub,
                    items = ordered,
                )
            }
            .sortedWith(
                compareByDescending<LineageSuggestion> { it.items.size }
                    .thenByDescending { it.items.last().item.purchaseDate }
                    .thenBy { it.displayTitle }
            )
    }
}
