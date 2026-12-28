package com.dalean.everthing.domain

import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LineageCalculatorTest {

    private val catDigital = CategoryEntity(id = 1, name = "数码电子", iconKey = "")
    private val catHome = CategoryEntity(id = 2, name = "家居生活", iconKey = "")
    private val catOther = CategoryEntity(id = 3, name = "其他", iconKey = "")
    private val catOutdoor = CategoryEntity(id = 4, name = "运动户外", iconKey = "")
    private val today = LocalDate.of(2026, 12, 21).toEpochDay()

    private fun makeDetail(
        id: Long,
        name: String,
        cat: CategoryEntity = catDigital,
        priceCents: Long,
        purchaseDate: Long,
        status: ItemStatus = ItemStatus.ACTIVE,
        resaleCents: Long = 0L,
        endDate: Long? = null,
        replacedItemId: Long? = null,
        subcategory: String? = null,
    ): ItemWithDetails {
        val item = ItemEntity(
            id = id,
            name = name,
            categoryId = cat.id,
            subcategory = subcategory,
            purchasePrice = priceCents,
            purchaseDate = purchaseDate,
            status = status.name,
            resalePrice = resaleCents,
            endDate = endDate,
            replacedItemId = replacedItemId,
        )
        return ItemWithDetails(
            item = item,
            category = cat,
            maintenanceRecords = emptyList(),
            usageLogs = emptyList(),
            breakdown = CostCalculator.calculateBreakdown(item, emptyList(), emptyList(), today),
        )
    }

    @Test
    fun buildsThreeGenerationChainWithResaleAndAnnualCost() {
        val gen1 = makeDetail(
            id = 1,
            name = "iPhone 12",
            priceCents = 600_000,
            purchaseDate = today - 1095,
            status = ItemStatus.SOLD,
            resaleCents = 200_000,
            endDate = today - 730,
        )
        val gen2 = makeDetail(
            id = 2,
            name = "iPhone 14",
            priceCents = 650_000,
            purchaseDate = today - 730,
            status = ItemStatus.SOLD,
            resaleCents = 300_000,
            endDate = today - 365,
            replacedItemId = 1,
        )
        val gen3 = makeDetail(
            id = 3,
            name = "iPhone 16",
            priceCents = 700_000,
            purchaseDate = today - 365,
            status = ItemStatus.ACTIVE,
            replacedItemId = 2,
        )
        val solo = makeDetail(id = 4, name = "台灯", cat = catHome, priceCents = 20_000, purchaseDate = today - 100)

        val chains = LineageCalculator.buildChains(listOf(gen3, solo, gen1, gen2), today)
        assertEquals(1, chains.size)
        val chain = chains.first()
        assertEquals(3, chain.generationCount)
        assertEquals(listOf(1L, 2L, 3L), chain.items.map { it.item.id })
        assertEquals(1_950_000L, chain.totalPurchaseCents)
        assertEquals(500_000L, chain.totalResaleCents)
        assertEquals(1_450_000L, chain.totalNetCostCents)
        assertEquals(1096L, chain.totalSpanDays)
        assertTrue(chain.annualCostCents > 480_000.0 && chain.annualCostCents < 485_000.0)
        assertNotNull(LineageCalculator.findChainForItem(2L, chains))
    }

    @Test
    fun handlesCycleGracefullyWithoutInfiniteLoop() {
        val a = makeDetail(id = 1, name = "A", priceCents = 100_00, purchaseDate = today - 200, replacedItemId = 2)
        val b = makeDetail(id = 2, name = "B", priceCents = 200_00, purchaseDate = today - 100, replacedItemId = 1)
        val chains = LineageCalculator.buildChains(listOf(a, b), today)
        assertEquals(1, chains.size)
        assertEquals(2, chains.first().generationCount)
    }

    @Test
    fun availablePredecessorsExcludesSelfDescendantsAndClaimed() {
        val a = makeDetail(id = 1, name = "A", priceCents = 100_00, purchaseDate = today - 300)
        val b = makeDetail(id = 2, name = "B", priceCents = 100_00, purchaseDate = today - 200, replacedItemId = 1)
        val c = makeDetail(id = 3, name = "C", priceCents = 100_00, purchaseDate = today - 100, replacedItemId = 2)
        val d = makeDetail(id = 4, name = "D", cat = catHome, priceCents = 50_00, purchaseDate = today - 50)
        val e = makeDetail(id = 5, name = "E", cat = catDigital, priceCents = 80_00, purchaseDate = today - 10)
        val f = makeDetail(id = 6, name = "F", cat = catOther, priceCents = 30_00, purchaseDate = today - 5)

        val candidatesForB = LineageCalculator.availablePredecessors(
            allItems = listOf(a, b, c, d, e, f),
            editingItemId = 2L,
            preferredCategoryId = catDigital.id,
            preferredCategoryName = catDigital.name,
        )
        val ids = candidatesForB.map { it.item.id }
        assertTrue(1L in ids) // current predecessor allowed
        assertFalse(2L in ids) // self excluded
        assertFalse(3L in ids) // descendant excluded
        assertFalse(4L in ids) // different explicit primary excluded
        assertTrue(5L in ids) // same unsubcategorized primary allowed
        assertTrue(6L in ids) // other bucket allowed
        // Current predecessor first
        assertEquals(1L, candidatesForB.first().item.id)
    }

    @Test
    fun availablePredecessorsForExplicitSubcategoryIncludesOnlyMatchingSubcategoryAndOtherBucket() {
        val oldPhone = makeDetail(id = 1, name = "iPhone 13", cat = catDigital, subcategory = "手机", priceCents = 500_000, purchaseDate = today - 700)
        val laptop = makeDetail(id = 2, name = "MacBook", cat = catDigital, subcategory = "电脑", priceCents = 900_000, purchaseDate = today - 600)
        val bike = makeDetail(id = 3, name = "Road Bike", cat = catOutdoor, subcategory = "自行车", priceCents = 400_000, purchaseDate = today - 500)
        val digitalNoSub = makeDetail(id = 4, name = "Mystery Gadget", cat = catDigital, subcategory = null, priceCents = 100_000, purchaseDate = today - 400)
        val homeNoSub = makeDetail(id = 5, name = "Lamp", cat = catHome, subcategory = null, priceCents = 20_000, purchaseDate = today - 300)
        val otherNull = makeDetail(id = 6, name = "Old Thing", cat = catOther, subcategory = null, priceCents = 30_000, purchaseDate = today - 200)
        val otherExplicitSub = makeDetail(id = 7, name = "Gift Box", cat = catOther, subcategory = "礼盒礼品", priceCents = 20_000, purchaseDate = today - 150)
        val otherLabelSub = makeDetail(id = 8, name = "Misc Item", cat = catOther, subcategory = "其他", priceCents = 10_000, purchaseDate = today - 100)

        val candidates = LineageCalculator.availablePredecessors(
            allItems = listOf(oldPhone, laptop, bike, digitalNoSub, homeNoSub, otherNull, otherExplicitSub, otherLabelSub),
            editingItemId = null,
            preferredCategoryId = catDigital.id,
            preferredSubcategory = "手机",
            preferredCategoryName = catDigital.name,
        )
        assertEquals(listOf(1L, 8L, 6L), candidates.map { it.item.id })
    }

    @Test
    fun availablePredecessorsForOtherCategoryShowsOnlyOtherBucket() {
        val phone = makeDetail(id = 1, name = "iPhone", cat = catDigital, subcategory = "手机", priceCents = 500_000, purchaseDate = today - 500)
        val digitalNoSub = makeDetail(id = 2, name = "Gadget", cat = catDigital, subcategory = null, priceCents = 100_000, purchaseDate = today - 400)
        val otherNull = makeDetail(id = 3, name = "Other 1", cat = catOther, subcategory = null, priceCents = 30_000, purchaseDate = today - 300)
        val otherLabel = makeDetail(id = 4, name = "Other 2", cat = catOther, subcategory = "其他", priceCents = 20_000, purchaseDate = today - 200)
        val otherGift = makeDetail(id = 5, name = "Gift", cat = catOther, subcategory = "礼盒礼品", priceCents = 20_000, purchaseDate = today - 100)

        val candidates = LineageCalculator.availablePredecessors(
            allItems = listOf(phone, digitalNoSub, otherNull, otherLabel, otherGift),
            editingItemId = null,
            preferredCategoryId = catOther.id,
            preferredSubcategory = null,
            preferredCategoryName = catOther.name,
        )
        assertEquals(listOf(4L, 3L), candidates.map { it.item.id })
    }

    @Test
    fun availablePredecessorsForExplicitPrimaryWithoutSubcategoryExcludesDifferentSubcategoriesAndPrimaries() {
        val digitalNoSub = makeDetail(id = 1, name = "Gadget", cat = catDigital, subcategory = null, priceCents = 100_000, purchaseDate = today - 500)
        val phone = makeDetail(id = 2, name = "iPhone", cat = catDigital, subcategory = "手机", priceCents = 500_000, purchaseDate = today - 400)
        val homeNoSub = makeDetail(id = 3, name = "Lamp", cat = catHome, subcategory = null, priceCents = 20_000, purchaseDate = today - 300)
        val otherNull = makeDetail(id = 4, name = "Other 1", cat = catOther, subcategory = null, priceCents = 30_000, purchaseDate = today - 200)
        val otherLabel = makeDetail(id = 5, name = "Other 2", cat = catOther, subcategory = "其他", priceCents = 20_000, purchaseDate = today - 100)

        val candidates = LineageCalculator.availablePredecessors(
            allItems = listOf(digitalNoSub, phone, homeNoSub, otherNull, otherLabel),
            editingItemId = null,
            preferredCategoryId = catDigital.id,
            preferredSubcategory = null,
            preferredCategoryName = catDigital.name,
        )
        assertEquals(listOf(1L, 5L, 4L), candidates.map { it.item.id })
    }

    @Test
    fun avgDaysPerGenUsesCompletedGenerationsOnlyAndExposesRecoveryRatio() {
        val gen1 = makeDetail(
            id = 1,
            name = "iPhone 13",
            priceCents = 600_000,
            purchaseDate = today - 900,
            status = ItemStatus.SOLD,
            resaleCents = 300_000,
            endDate = today - 501,
        ) // 400 days
        val gen2 = makeDetail(
            id = 2,
            name = "iPhone 15",
            priceCents = 600_000,
            purchaseDate = today - 500,
            status = ItemStatus.SOLD,
            resaleCents = 300_000,
            endDate = today - 1,
            replacedItemId = 1,
        ) // 500 days
        val gen3 = makeDetail(
            id = 3,
            name = "iPhone 16",
            priceCents = 800_000,
            purchaseDate = today - 1,
            status = ItemStatus.ACTIVE,
            replacedItemId = 2,
        ) // 2 days (active, must not dilute avgDaysPerGen)

        val chain = LineageCalculator.buildChains(listOf(gen1, gen2, gen3), today).single()
        assertEquals(450L, chain.avgDaysPerGen)
        assertEquals(2_000_000L, chain.totalGrossOutflowCents)
        assertEquals(0.30f, chain.resaleRecoveryRatio, 0.001f)
    }

    @Test
    fun avgDaysPerGenCapsActivePredecessorAtNextGenerationPurchaseDate() {
        val gen1 = makeDetail(
            id = 1,
            name = "iPhone 13",
            priceCents = 600_000,
            purchaseDate = today - 1000,
            status = ItemStatus.ACTIVE, // kept active after upgrade
            endDate = null,
        )
        val gen2 = makeDetail(
            id = 2,
            name = "iPhone 16",
            priceCents = 700_000,
            purchaseDate = today - 300,
            status = ItemStatus.ACTIVE,
            replacedItemId = 1,
        )
        // Expected gen1 span capped at gen2 purchaseDate: (today - 300) - (today - 1000) + 1 = 701
        val chain = LineageCalculator.buildChains(listOf(gen1, gen2), today).single()
        assertEquals(701L, chain.avgDaysPerGen)
    }
}
