package com.dalean.everthing.domain

import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.LineageChain
import com.dalean.everthing.data.model.WishlistItemEntity
import kotlin.math.roundToLong

data class RealityCheckResult(
    val subcategory: String,
    val referenceDays: Long,
    val sampleCount: Int,
    val fromLineage: Boolean,
    val projectedDailyCostCents: Double,
)

/**
 * Estimates a wishlist item's realistic daily cost using the user's own historical
 * service duration for the exact same subcategory (or lineage chain).
 */
object RealityCheckCalculator {

    const val MIN_VALID_ACTIVE_DAYS = 30L

    fun evaluate(
        wishlist: WishlistItemEntity,
        allItems: List<ItemWithDetails>,
        lineageChains: List<LineageChain>,
    ): RealityCheckResult? {
        if (wishlist.estimatedPrice <= 0L) return null
        val sub = wishlist.subcategory?.takeIf { it.isNotBlank() }
            ?: ItemSubcategoryMatcher.resolve(wishlist.iconKey, wishlist.name)
            ?: return null

        // Priority 1: Matching lineage chains in the same subcategory
        val matchingChains = lineageChains.filter { chain ->
            chain.avgDaysPerGen >= MIN_VALID_ACTIVE_DAYS &&
                chain.items.any { detail ->
                    val itemSub = detail.item.subcategory?.takeIf { it.isNotBlank() }
                        ?: ItemSubcategoryMatcher.resolve(detail.item.iconKey, detail.item.name)
                    itemSub == sub
                }
        }
        if (matchingChains.isNotEmpty()) {
            val totalGens = matchingChains.sumOf { it.generationCount }
            val weightedDays = matchingChains
                .sumOf { it.avgDaysPerGen.toDouble() * it.generationCount } / totalGens.coerceAtLeast(1)
            val refDays = weightedDays.roundToLong().coerceAtLeast(1L)
            return RealityCheckResult(
                subcategory = sub,
                referenceDays = refDays,
                sampleCount = totalGens,
                fromLineage = true,
                projectedDailyCostCents = wishlist.estimatedPrice.toDouble() / refDays.toDouble(),
            )
        }

        // Priority 2: Historical items in the same subcategory with meaningful lifecycle
        val matchingItems = allItems.filter { detail ->
            val itemSub = detail.item.subcategory?.takeIf { it.isNotBlank() }
                ?: ItemSubcategoryMatcher.resolve(detail.item.iconKey, detail.item.name)
            if (itemSub != sub) return@filter false
            // Completed lifecycles (SOLD/RETIRED) always count; ACTIVE items must be >= 30 days
            detail.status != ItemStatus.ACTIVE || detail.breakdown.serviceDays >= MIN_VALID_ACTIVE_DAYS
        }
        if (matchingItems.isEmpty()) return null

        val avgDays = (matchingItems.sumOf { it.breakdown.serviceDays }.toDouble() / matchingItems.size)
            .roundToLong()
            .coerceAtLeast(1L)

        return RealityCheckResult(
            subcategory = sub,
            referenceDays = avgDays,
            sampleCount = matchingItems.size,
            fromLineage = false,
            projectedDailyCostCents = wishlist.estimatedPrice.toDouble() / avgDays.toDouble(),
        )
    }
}
