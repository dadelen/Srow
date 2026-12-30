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
        assertTrue(4L in ids) // cross-category predecessor now searchable
        assertTrue(5L in ids) // same primary prioritized ahead of cross-category
        assertTrue(6L in ids) // other bucket allowed
        // Current predecessor first, same primary before different primary
        assertEquals(1L, candidatesForB.first().item.id)
        assertTrue(ids.indexOf(5L) < ids.indexOf(4L))
    }

    @Test
    fun availablePredecessorsPrioritizesSameSubcategoryThenSamePrimaryThenOthers() {
        val oldPhone = makeDetail(id = 1, name = "iPhone 13", cat = catDigital, subcategory = "手机", priceCents = 500_000, purchaseDate = today - 700)
        val laptop = makeDetail(id = 2, name = "MacBook", cat = catDigital, subcategory = "电脑", priceCents = 900_000, purchaseDate = today - 600)
        val bike = makeDetail(id = 3, name = "Road Bike", cat = catOutdoor, subcategory = "自行车", priceCents = 400_000, purchaseDate = today - 500)
        val digitalNoSub = makeDetail(id = 4, name = "Mystery Gadget", cat = catDigital, subcategory = null, priceCents = 100_000, purchaseDate = today - 400)
        val homeNoSub = makeDetail(id = 5, name = "Lamp", cat = catHome, subcategory = null, priceCents = 20_000, purchaseDate = today - 300)

        val candidates = LineageCalculator.availablePredecessors(
            allItems = listOf(oldPhone, laptop, bike, digitalNoSub, homeNoSub),
            editingItemId = null,
            preferredCategoryId = catDigital.id,
            preferredSubcategory = "手机",
            preferredCategoryName = catDigital.name,
        )
        val ids = candidates.map { it.item.id }
        assertEquals(5, ids.size)
        // Same subcategory first
        assertEquals(1L, ids[0])
        // Same primary next (sorted by purchaseDate desc: 4 then 2)
        assertEquals(listOf(4L, 2L), ids.subList(1, 3))
        // Cross-primary items still available at the end
        assertEquals(setOf(3L, 5L), ids.subList(3, 5).toSet())
    }

    @Test
    fun findActiveAutoSuggestionMatchesLatestUnclaimedActiveInSameSubcategory() {
        val retiredPhone = makeDetail(id = 1, name = "iPhone 12", cat = catDigital, subcategory = "手机", priceCents = 500_000, purchaseDate = today - 900, status = ItemStatus.RETIRED)
        val activePhone1 = makeDetail(id = 2, name = "iPhone 14", cat = catDigital, subcategory = "手机", priceCents = 600_000, purchaseDate = today - 400, status = ItemStatus.ACTIVE)
        val activePhone2 = makeDetail(id = 3, name = "iPhone 15", cat = catDigital, subcategory = "手机", priceCents = 700_000, purchaseDate = today - 100, status = ItemStatus.ACTIVE)
        val activeLaptop = makeDetail(id = 4, name = "MacBook", cat = catDigital, subcategory = "电脑", priceCents = 900_000, purchaseDate = today - 50, status = ItemStatus.ACTIVE)

        val suggestion = LineageCalculator.findActiveAutoSuggestion(
            allItems = listOf(retiredPhone, activePhone1, activePhone2, activeLaptop),
            editingItemId = null,
            subcategory = "手机",
        )
        assertEquals(3L, suggestion?.item?.id)
    }

    @Test
    fun findSuggestedLineagesGroupsUnchainedSameSubcategoryChronologically() {
        val phone1 = makeDetail(
            id = 1,
            name = "iPhone 13",
            cat = catDigital,
            subcategory = "手机",
            priceCents = 500_000,
            purchaseDate = today - 800,
            status = ItemStatus.RETIRED,
            endDate = today - 105,
        )
        val phone2 = makeDetail(
            id = 2,
            name = "iPhone 16",
            cat = catDigital,
            subcategory = "手机",
            priceCents = 700_000,
            purchaseDate = today - 100,
            status = ItemStatus.ACTIVE,
        )
        val soloLaptop = makeDetail(id = 3, name = "MacBook", cat = catDigital, subcategory = "电脑", priceCents = 900_000, purchaseDate = today - 300, status = ItemStatus.ACTIVE)
        val other1 = makeDetail(id = 4, name = "Misc 1", cat = catOther, subcategory = "其他", priceCents = 10_000, purchaseDate = today - 200)
        val other2 = makeDetail(id = 5, name = "Misc 2", cat = catOther, subcategory = "其他", priceCents = 10_000, purchaseDate = today - 100)

        val all = listOf(phone2, soloLaptop, phone1, other1, other2)
        val chains = LineageCalculator.buildChains(all, today)
        val suggestions = LineageCalculator.findSuggestedLineages(all, chains)

        assertEquals(1, suggestions.size)
        assertEquals("手机", suggestions.first().displayTitle)
        assertEquals(listOf(1L, 2L), suggestions.first().items.map { it.item.id })
        assertTrue(suggestions.first().reason.isNotBlank())
        assertTrue(suggestions.first().confidenceScore >= 65)

        // Dismissing by key suppresses the suggestion persistently
        val afterDismiss = LineageCalculator.findSuggestedLineages(
            allItems = all,
            existingChains = chains,
            dismissedKeys = setOf(suggestions.first().key),
        )
        assertTrue(afterDismiss.isEmpty())
    }

    @Test
    fun findSuggestedLineagesRejectsMultiHoldActiveFormFactorConflictShortGapAndPriceMismatch() {
        val catFashion = CategoryEntity(id = 5, name = "服饰鞋包", iconKey = "")
        // 1. Multi-held category (shoes) both active -> must NOT suggest
        val shoe1 = makeDetail(id = 10, name = "Nike Pegasus 39", cat = catFashion, subcategory = "鞋靴", priceCents = 60_000, purchaseDate = today - 400, status = ItemStatus.ACTIVE)
        val shoe2 = makeDetail(id = 11, name = "Nike Pegasus 40", cat = catFashion, subcategory = "鞋靴", priceCents = 70_000, purchaseDate = today - 50, status = ItemStatus.ACTIVE)

        // 2. Form-factor conflict (over-ear vs in-ear) -> must NOT suggest even when older retired
        val overEar = makeDetail(id = 12, name = "Sony 头戴降噪耳机", cat = catDigital, subcategory = "音频耳机", priceCents = 200_000, purchaseDate = today - 600, status = ItemStatus.RETIRED)
        val inEar = makeDetail(id = 13, name = "AirPods 入耳降噪豆", cat = catDigital, subcategory = "音频耳机", priceCents = 180_000, purchaseDate = today - 100, status = ItemStatus.ACTIVE)

        // 3. Price ratio > 4x -> must NOT suggest
        val cheapFan = makeDetail(id = 14, name = "桌面小风扇", cat = catHome, subcategory = "环境家电", priceCents = 5_000, purchaseDate = today - 500, status = ItemStatus.RETIRED)
        val expensivePurifier = makeDetail(id = 15, name = "空气净化器 Pro", cat = catHome, subcategory = "环境家电", priceCents = 300_000, purchaseDate = today - 50, status = ItemStatus.ACTIVE)

        // 4. Short gap (< 45d) -> must NOT suggest
        val tablet1 = makeDetail(id = 16, name = "iPad Air 5", cat = catDigital, subcategory = "平板", priceCents = 400_000, purchaseDate = today - 30, status = ItemStatus.SOLD)
        val tablet2 = makeDetail(id = 17, name = "iPad Air 6", cat = catDigital, subcategory = "平板", priceCents = 450_000, purchaseDate = today - 5, status = ItemStatus.ACTIVE)

        val all = listOf(shoe1, shoe2, overEar, inEar, cheapFan, expensivePurifier, tablet1, tablet2)
        val suggestions = LineageCalculator.findSuggestedLineages(all, emptyList())
        assertTrue("Expected no false-positive suggestions, got: $suggestions", suggestions.isEmpty())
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
