package com.dalean.everthing.domain

import com.dalean.everthing.data.model.AssetSummary
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.CostBreakdown
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.MaintenanceRecordEntity
import com.dalean.everthing.data.model.UsageLogEntity
import com.dalean.everthing.data.model.WishlistItemEntity
import com.dalean.everthing.data.model.WishlistStatus
import com.dalean.everthing.data.model.WishlistSummary
import java.text.DecimalFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln

object CostCalculator {

    private val wholeMoneyFormat = ThreadLocal.withInitial { DecimalFormat("#,##0") }
    private val decimalMoneyFormat = ThreadLocal.withInitial { DecimalFormat("#,##0.00") }
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

    fun calculateServiceDays(
        purchaseDate: Long,
        endDate: Long?,
        todayEpochDay: Long = todayEpochDay(),
    ): Long {
        val effectiveEnd = endDate ?: todayEpochDay
        return (effectiveEnd - purchaseDate + 1L).coerceAtLeast(1L)
    }

    fun calculateBreakdown(
        item: ItemEntity,
        maintenanceRecords: List<MaintenanceRecordEntity>,
        usageLogs: List<UsageLogEntity>,
        todayEpochDay: Long = todayEpochDay(),
    ): CostBreakdown {
        val status = runCatching { ItemStatus.valueOf(item.status) }.getOrDefault(ItemStatus.ACTIVE)
        val calcMode = runCatching { CalcMode.valueOf(item.calcMode) }.getOrDefault(CalcMode.BY_DAY)
        val effectiveEndDate = if (status == ItemStatus.ACTIVE) null else item.endDate
        val serviceDays = calculateServiceDays(item.purchaseDate, effectiveEndDate, todayEpochDay)
        val maintenanceTotal = maintenanceRecords.sumOf { it.amount }
        val resale = if (status == ItemStatus.SOLD) item.resalePrice else 0L
        val netCost = item.purchasePrice + maintenanceTotal - resale
        val dailyCost = netCost.toDouble() / serviceDays.toDouble()
        val useCount = usageLogs.size

        val unitCost: Double?
        val purchaseAmortization: Double?
        val maintenanceAmortization: Double?

        when (calcMode) {
            CalcMode.BY_DAY -> {
                unitCost = dailyCost
                purchaseAmortization = (item.purchasePrice - resale).toDouble() / serviceDays.toDouble()
                maintenanceAmortization = maintenanceTotal.toDouble() / serviceDays.toDouble()
            }
            CalcMode.BY_COUNT -> {
                if (useCount > 0) {
                    unitCost = netCost.toDouble() / useCount.toDouble()
                    purchaseAmortization = (item.purchasePrice - resale).toDouble() / useCount.toDouble()
                    maintenanceAmortization = maintenanceTotal.toDouble() / useCount.toDouble()
                } else {
                    unitCost = null
                    purchaseAmortization = null
                    maintenanceAmortization = null
                }
            }
        }

        val maintenanceRatio = if (item.purchasePrice > 0L) {
            maintenanceTotal.toDouble() / item.purchasePrice.toDouble()
        } else {
            0.0
        }

        return CostBreakdown(
            serviceDays = serviceDays,
            useCount = useCount,
            maintenanceTotalCents = maintenanceTotal,
            netCostCents = netCost,
            dailyCostCents = dailyCost,
            unitCostCents = unitCost,
            purchaseAmortizationCents = purchaseAmortization,
            maintenanceAmortizationCents = maintenanceAmortization,
            maintenanceRatio = maintenanceRatio,
        )
    }

    /**
     * Price-tiered minimum service days required before an ACTIVE item is included
     * in the macro summary daily cost, preventing day-1 spikes from newly bought gear.
     */
    fun minSummaryBufferDays(purchasePriceCents: Long): Long = when {
        purchasePriceCents < 10_000L -> 7L        // < ¥100   : 7 days
        purchasePriceCents < 50_000L -> 14L       // < ¥500   : 14 days
        purchasePriceCents < 200_000L -> 30L      // < ¥2,000 : 30 days
        purchasePriceCents < 1_000_000L -> 60L    // < ¥10,000: 60 days
        else -> 90L                               // >= ¥10,000: 90 days
    }

    fun bufferedDailyCostCents(detail: ItemWithDetails): Double {
        val effectiveDays = maxOf(
            detail.breakdown.serviceDays,
            minSummaryBufferDays(detail.item.purchasePrice),
        )
        return detail.breakdown.netCostCents.toDouble() / effectiveDays.toDouble()
    }

    fun calculateAssetSummary(
        items: List<ItemWithDetails>,
        filterNewItemsByTier: Boolean = true,
    ): AssetSummary {
        var totalPurchase = 0L
        var totalMaintenance = 0L
        var totalResale = 0L
        var activeDailySum = 0.0
        var activeNetCost = 0L
        var activeCount = 0
        var soldCount = 0
        var retiredCount = 0
        var excludedNewActiveCount = 0

        for (detail in items) {
            totalPurchase += detail.item.purchasePrice
            totalMaintenance += detail.breakdown.maintenanceTotalCents
            when (detail.status) {
                ItemStatus.ACTIVE -> {
                    activeCount++
                    if (!filterNewItemsByTier || detail.breakdown.serviceDays >= minSummaryBufferDays(detail.item.purchasePrice)) {
                        activeDailySum += detail.breakdown.dailyCostCents
                    } else {
                        excludedNewActiveCount++
                    }
                    activeNetCost += detail.breakdown.netCostCents
                }
                ItemStatus.SOLD -> {
                    soldCount++
                    totalResale += detail.item.resalePrice
                }
                ItemStatus.RETIRED -> {
                    retiredCount++
                }
            }
        }

        return AssetSummary(
            totalSpentCents = totalPurchase + totalMaintenance,
            activeDailyCostCents = activeDailySum,
            activeCount = activeCount,
            soldCount = soldCount,
            retiredCount = retiredCount,
            totalPurchaseCents = totalPurchase,
            totalMaintenanceCents = totalMaintenance,
            totalResaleCents = totalResale,
            activeNetCostCents = activeNetCost,
            excludedNewActiveCount = excludedNewActiveCount,
        )
    }

    fun calculateWishlistSummary(wishlists: List<WishlistItemEntity>): WishlistSummary {
        var pendingCount = 0
        var pendingTotal = 0L
        var droppedSaved = 0L
        var purchasedCount = 0
        var droppedCount = 0

        for (w in wishlists) {
            when (runCatching { WishlistStatus.valueOf(w.status) }.getOrDefault(WishlistStatus.PENDING)) {
                WishlistStatus.PENDING -> {
                    pendingCount++
                    pendingTotal += w.estimatedPrice
                }
                WishlistStatus.PURCHASED -> purchasedCount++
                WishlistStatus.DROPPED -> {
                    droppedCount++
                    droppedSaved += w.estimatedPrice
                }
            }
        }

        return WishlistSummary(
            pendingCount = pendingCount,
            pendingTotalCents = pendingTotal,
            droppedSavedCents = droppedSaved,
            purchasedCount = purchasedCount,
            droppedCount = droppedCount,
        )
    }

    fun calculateWishlistAddedDays(createdDate: Long, todayEpochDay: Long = todayEpochDay()): Long {
        return (todayEpochDay - createdDate).coerceAtLeast(0L)
    }

    fun formatYuan(cents: Long, includeDecimalsIfNeeded: Boolean = false): String {
        val sign = if (cents < 0) "-" else ""
        val absCents = abs(cents)
        val yuan = absCents / 100.0
        return if (!includeDecimalsIfNeeded && absCents % 100L == 0L) {
            "$sign${wholeMoneyFormat.get()!!.format(absCents / 100L)}"
        } else {
            "$sign${decimalMoneyFormat.get()!!.format(yuan)}"
        }
    }

    fun formatYuanDouble(cents: Double): String {
        val sign = if (cents < 0.0) "-" else ""
        val yuan = abs(cents) / 100.0
        return "$sign${decimalMoneyFormat.get()!!.format(yuan)}"
    }

    fun formatYuanCompact(cents: Long, includeDecimalsIfNeeded: Boolean = false): String {
        val absCents = abs(cents)
        if (absCents < 10_000_000L) {
            return formatYuan(cents, includeDecimalsIfNeeded)
        }
        val sign = if (cents < 0L) "-" else ""
        val yuan = absCents / 100.0
        return if (yuan >= 100_000_000.0) {
            "$sign${formatCompactNumber(yuan / 100_000_000.0)}亿"
        } else {
            "$sign${formatCompactNumber(yuan / 10_000.0)}万"
        }
    }

    fun formatYuanDoubleCompact(cents: Double): String {
        val absCents = abs(cents)
        if (absCents < 10_000_000.0) {
            return formatYuanDouble(cents)
        }
        val sign = if (cents < 0.0) "-" else ""
        val yuan = absCents / 100.0
        return if (yuan >= 100_000_000.0) {
            "$sign${formatCompactNumber(yuan / 100_000_000.0)}亿"
        } else {
            "$sign${formatCompactNumber(yuan / 10_000.0)}万"
        }
    }

    private fun formatCompactNumber(value: Double): String {
        val formatted = String.format(Locale.US, "%.2f", value)
        return formatted.trimEnd('0').trimEnd('.')
    }

    const val MAX_PRICE_YUAN = 99_999_999.99

    fun parseYuanToCents(input: String): Long? {
        val trimmed = input.trim().replace(",", "")
        if (trimmed.isEmpty()) return null
        val value = trimmed.toDoubleOrNull() ?: return null
        if (!value.isFinite() || value < 0.0 || value > MAX_PRICE_YUAN) return null
        return kotlin.math.round(value * 100.0).toLong()
    }

    fun sanitizePriceInput(raw: String): String {
        val cleaned = raw.filter { it.isDigit() || it == '.' }
        val dotIdx = cleaned.indexOf('.')
        return if (dotIdx == -1) {
            cleaned.take(8)
        } else {
            val intPart = cleaned.substring(0, dotIdx).take(8)
            val fracPart = cleaned.substring(dotIdx + 1).filter { it.isDigit() }.take(2)
            "$intPart.$fracPart"
        }
    }

    fun formatYuanInput(cents: Long): String {
        if (cents <= 0L) return ""
        val absCents = abs(cents)
        val whole = absCents / 100L
        val frac = absCents % 100L
        return when {
            frac == 0L -> whole.toString()
            frac % 10L == 0L -> "$whole.${frac / 10L}"
            else -> "$whole.${frac.toString().padStart(2, '0')}"
        }
    }

    fun formatEpochDay(epochDay: Long): String {
        return LocalDate.ofEpochDay(epochDay).format(dateFormatter)
    }

    /**
     * Unified unit-cost sorting that avoids comparing incompatible units or mixing unused BY_COUNT
     * net cost with daily/per-use unit costs:
     * - Bucket 0: BY_DAY items (sorted by daily cost)
     * - Bucket 1: BY_COUNT items with useCount > 0 (sorted by per-use cost)
     * - Bucket 2: BY_COUNT items with useCount == 0 (always sunk to the bottom)
     */
    fun sortItemsByUnitCost(
        items: List<ItemWithDetails>,
        descending: Boolean = true,
    ): List<ItemWithDetails> = items.sortedWith(
        Comparator { a, b ->
            fun bucket(d: ItemWithDetails): Int = when {
                d.calcMode == CalcMode.BY_DAY -> 0
                d.breakdown.unitCostCents != null -> 1
                else -> 2
            }
            val ba = bucket(a)
            val bb = bucket(b)
            if (ba != bb) return@Comparator ba.compareTo(bb)
            if (ba == 2) {
                val priceCmp = b.item.purchasePrice.compareTo(a.item.purchasePrice)
                if (priceCmp != 0) return@Comparator priceCmp
                return@Comparator b.item.id.compareTo(a.item.id)
            }
            val ca = a.breakdown.unitCostCents ?: 0.0
            val cb = b.breakdown.unitCostCents ?: 0.0
            val costCmp = if (descending) cb.compareTo(ca) else ca.compareTo(cb)
            if (costCmp != 0) return@Comparator costCmp
            b.item.id.compareTo(a.item.id)
        }
    )

    /**
     * Composite "Best Value" score so long-lasting high-value items and frequently used
     * by-count gear rank fairly without being crowded out by cheap accessories or brief flips.
     *
     * Score = effectiveUsageDepth * ln(1 + purchaseYuan / 100) / (1 + 1.5 * maintenanceRatio) * resaleBonus
     */
    fun bestValueScore(detail: ItemWithDetails): Double {
        val purchaseCents = detail.item.purchasePrice
        if (purchaseCents <= 0L) return 0.0
        val breakdown = detail.breakdown
        val effectiveDepth = when (detail.calcMode) {
            CalcMode.BY_DAY -> breakdown.serviceDays.toDouble()
            CalcMode.BY_COUNT -> {
                if (breakdown.useCount <= 0) return 0.0
                breakdown.useCount.toDouble() * 8.0
            }
        }
        val purchaseYuan = purchaseCents / 100.0
        val priceWeight = ln(1.0 + purchaseYuan / 100.0)
        val maintenancePenalty = 1.0 / (1.0 + breakdown.maintenanceRatio.coerceAtLeast(0.0) * 1.5)
        val resaleBonus = if (detail.status == ItemStatus.SOLD && detail.item.resalePrice > 0L) {
            val recoveryRatio = (detail.item.resalePrice.toDouble() / purchaseCents.toDouble())
                .coerceIn(0.0, 1.0)
            1.0 + 0.35 * recoveryRatio
        } else {
            1.0
        }
        return effectiveDepth * priceWeight * maintenancePenalty * resaleBonus
    }

    /**
     * Ranks top [limit] best-value items. Prioritizes items that have passed a basic
     * usage threshold (BY_DAY >= 14 days or BY_COUNT >= 3 uses), then falls back to
     * remaining valid items so new users never see an empty leaderboard.
     */
    fun rankBestValueItems(items: List<ItemWithDetails>, limit: Int = 5): List<ItemWithDetails> {
        val candidates = items.filter { detail ->
            detail.item.purchasePrice > 0L && detail.breakdown.unitCostCents != null
        }
        val qualified = candidates.filter { detail ->
            when (detail.calcMode) {
                CalcMode.BY_DAY -> detail.breakdown.serviceDays >= 14L
                CalcMode.BY_COUNT -> detail.breakdown.useCount >= 3
            }
        }
        val sortedQualified = qualified.sortedByDescending { bestValueScore(it) }
        if (sortedQualified.size >= limit) {
            return sortedQualified.take(limit)
        }
        val qualifiedIds = sortedQualified.map { it.item.id }.toSet()
        val fallback = candidates
            .filterNot { it.item.id in qualifiedIds }
            .sortedByDescending { bestValueScore(it) }
        return (sortedQualified + fallback).take(limit)
    }
}
