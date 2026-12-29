package com.dalean.everthing.domain

import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.MaintenanceRecordEntity
import com.dalean.everthing.data.model.UsageLogEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CostCalculatorTest {

    private val cat = CategoryEntity(id = 1, name = "数码", iconKey = "laptop")

    @Test
    fun `by-day item includes maintenance and minimum 1 service day`() {
        val today = 20000L
        val item = ItemEntity(
            id = 1,
            name = "MacBook",
            categoryId = 1,
            purchasePrice = 10000_00L,
            purchaseDate = today - 9L, // 10 days inclusive
            calcMode = CalcMode.BY_DAY.name,
            status = ItemStatus.ACTIVE.name,
        )
        val maintenance = listOf(
            MaintenanceRecordEntity(id = 1, itemId = 1, amount = 1000_00L, costType = "维修", occurDate = today)
        )

        val breakdown = CostCalculator.calculateBreakdown(item, maintenance, emptyList(), today)
        assertEquals(10L, breakdown.serviceDays)
        assertEquals(11000_00L, breakdown.netCostCents)
        // Single-item breakdown always uses real serviceDays
        assertEquals(11000_00.0 / 10.0, breakdown.dailyCostCents, 0.01)
        assertEquals(10000_00.0 / 10.0, breakdown.purchaseAmortizationCents!!, 0.01)
        assertEquals(1000_00.0 / 10.0, breakdown.maintenanceAmortizationCents!!, 0.01)
        assertEquals(0.10, breakdown.maintenanceRatio, 0.0001)
    }

    @Test
    fun `by-count item with zero uses returns null unit cost and joins summary only after tier days`() {
        val today = 20000L
        val camera = ItemEntity(
            id = 2,
            name = "Camera",
            categoryId = 1,
            purchasePrice = 1000_00L,
            purchaseDate = today - 9L, // 10 days < 180-day tier
            calcMode = CalcMode.BY_COUNT.name,
            status = ItemStatus.ACTIVE.name,
        )
        val breakdown = CostCalculator.calculateBreakdown(camera, emptyList(), emptyList(), today)
        assertNull(breakdown.unitCostCents)
        assertEquals(1000_00.0 / 10.0, breakdown.dailyCostCents, 0.01)

        val summary = CostCalculator.calculateAssetSummary(
            listOf(ItemWithDetails(camera, cat, emptyList(), emptyList(), breakdown))
        )
        assertEquals(1000_00L, summary.totalSpentCents)
        assertEquals(0.0, summary.activeDailyCostCents, 0.01)
        assertEquals(1, summary.activeCount)
    }

    @Test
    fun `summary daily cost excludes new items below tier days and includes matured items at real daily rate`() {
        val today = 20000L
        assertEquals(7L, CostCalculator.minSummaryBufferDays(50_00L))
        assertEquals(14L, CostCalculator.minSummaryBufferDays(299_00L))
        assertEquals(30L, CostCalculator.minSummaryBufferDays(1200_00L))
        assertEquals(60L, CostCalculator.minSummaryBufferDays(6999_00L))
        assertEquals(90L, CostCalculator.minSummaryBufferDays(14999_00L))

        val newLaptop = ItemEntity(
            id = 10,
            name = "MacBook Pro",
            categoryId = 1,
            purchasePrice = 14600_00L, // >= 10,000 -> 90d tier
            purchaseDate = today,       // day 1 (< 90d -> excluded from summary)
        )
        val oldPhone = ItemEntity(
            id = 11,
            name = "iPhone",
            categoryId = 1,
            purchasePrice = 5000_00L,  // 60d tier, held 500 days -> included at real 10 yuan/day
            purchaseDate = today - 499L,
        )
        val d1 = ItemWithDetails(newLaptop, cat, emptyList(), emptyList(), CostCalculator.calculateBreakdown(newLaptop, emptyList(), emptyList(), today))
        val d2 = ItemWithDetails(oldPhone, cat, emptyList(), emptyList(), CostCalculator.calculateBreakdown(oldPhone, emptyList(), emptyList(), today))

        val summary = CostCalculator.calculateAssetSummary(listOf(d1, d2))
        assertEquals(14600_00.0, d1.breakdown.dailyCostCents, 0.01) // real day-1 rate
        assertEquals(10_00.0, d2.breakdown.dailyCostCents, 0.01)
        assertEquals(10_00.0, summary.activeDailyCostCents, 0.01) // only oldPhone included

        val unfilteredSummary = CostCalculator.calculateAssetSummary(listOf(d1, d2), filterNewItemsByTier = false)
        assertEquals(14610_00.0, unfilteredSummary.activeDailyCostCents, 0.01)
    }

    @Test
    fun `sold item locks endDate and deducts resale price including profit`() {
        val today = 20050L
        val item = ItemEntity(
            id = 3,
            name = "Lens",
            categoryId = 1,
            purchasePrice = 5000_00L,
            purchaseDate = 20000L,
            calcMode = CalcMode.BY_COUNT.name,
            status = ItemStatus.SOLD.name,
            resalePrice = 5500_00L,
            endDate = 20009L, // 10 days locked
        )
        val logs = listOf(
            UsageLogEntity(id = 1, itemId = 3, usedDate = 20001L),
            UsageLogEntity(id = 2, itemId = 3, usedDate = 20005L),
        )
        val breakdown = CostCalculator.calculateBreakdown(item, emptyList(), logs, today)
        assertEquals(10L, breakdown.serviceDays)
        assertEquals(-500_00L, breakdown.netCostCents)
        assertEquals(-250_00.0, breakdown.unitCostCents!!, 0.01)
        // Locked non-ACTIVE item amortizes over real serviceDays, not buffered window
        assertEquals(-50_00.0, breakdown.dailyCostCents, 0.01)
    }

    @Test
    fun `retired item with locked endDate amortizes over real serviceDays without buffer`() {
        val today = 20050L
        val retired = ItemEntity(
            id = 4,
            name = "Retired Laptop",
            categoryId = 1,
            purchasePrice = 10000_00L, // >= 10,000 yuan, would be 730d if active
            purchaseDate = 20000L,
            calcMode = CalcMode.BY_DAY.name,
            status = ItemStatus.RETIRED.name,
            endDate = 20009L, // 10 days locked
        )
        val breakdown = CostCalculator.calculateBreakdown(retired, emptyList(), emptyList(), today)
        assertEquals(10L, breakdown.serviceDays)
        assertEquals(1000_00.0, breakdown.dailyCostCents, 0.01)
        assertEquals(1000_00.0, breakdown.unitCostCents!!, 0.01)
    }

    @Test
    fun `wishlist added days calculation`() {
        assertEquals(0L, CostCalculator.calculateWishlistAddedDays(20000L, 20000L))
        assertEquals(14L, CostCalculator.calculateWishlistAddedDays(19986L, 20000L))
    }

    @Test
    fun `best value ranking favors durable high-value and frequent gear over cheap cables or brief flips`() {
        val today = 20000L

        fun buildDetail(
            id: Long,
            name: String,
            priceCents: Long,
            daysAgo: Long,
            mode: CalcMode = CalcMode.BY_DAY,
            uses: Int = 0,
            maintCents: Long = 0L,
            status: ItemStatus = ItemStatus.ACTIVE,
            resaleCents: Long = 0L,
            endDate: Long? = null,
        ): ItemWithDetails {
            val item = ItemEntity(
                id = id,
                name = name,
                categoryId = 1,
                purchasePrice = priceCents,
                purchaseDate = today - daysAgo + 1L,
                calcMode = mode.name,
                status = status.name,
                resalePrice = resaleCents,
                endDate = endDate,
            )
            val maints = if (maintCents > 0L) {
                listOf(MaintenanceRecordEntity(id = id, itemId = id, amount = maintCents, costType = "维修", occurDate = today))
            } else emptyList()
            val logs = (1..uses).map { UsageLogEntity(id = it.toLong(), itemId = id, usedDate = today) }
            val breakdown = CostCalculator.calculateBreakdown(item, maints, logs, today)
            return ItemWithDetails(item, cat, maints, logs, breakdown)
        }

        val macbook = buildDetail(1, "MacBook", 10000_00L, daysAgo = 1000)
        val roadBike = buildDetail(2, "公路车", 6000_00L, daysAgo = 400, mode = CalcMode.BY_COUNT, uses = 120, maintCents = 300_00L)
        val cable = buildDetail(3, "数据线", 29_00L, daysAgo = 365)
        val newCar = buildDetail(4, "新车", 150000_00L, daysAgo = 15)
        val briefFlip = buildDetail(
            5, "短期倒卖手机", 5000_00L, daysAgo = 5,
            status = ItemStatus.SOLD, resaleCents = 5500_00L, endDate = today
        )

        val ranked = CostCalculator.rankBestValueItems(listOf(cable, briefFlip, newCar, roadBike, macbook), limit = 5)
        assertEquals(listOf("MacBook", "公路车", "新车", "数据线", "短期倒卖手机"), ranked.map { it.item.name })
    }
}
