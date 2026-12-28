package com.dalean.everthing.domain

import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.UsageLogEntity
import com.dalean.everthing.data.model.WishlistItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WarrantyIdleAndRealityCheckTest {

    private val catDigital = CategoryEntity(id = 1, name = "数码", iconKey = "")
    private val catAppliance = CategoryEntity(id = 2, name = "家电", iconKey = "")
    private val catClothes = CategoryEntity(id = 3, name = "服饰箱包", iconKey = "")

    private fun buildDetail(
        id: Long,
        name: String,
        cat: CategoryEntity,
        priceCents: Long,
        purchaseDate: Long,
        calcMode: CalcMode = CalcMode.BY_DAY,
        status: ItemStatus = ItemStatus.ACTIVE,
        endDate: Long? = null,
        iconKey: String? = null,
        warrantyMonths: Int? = null,
        usageLogs: List<UsageLogEntity> = emptyList(),
        replacedItemId: Long? = null,
        today: Long,
    ): ItemWithDetails {
        val item = ItemEntity(
            id = id,
            name = name,
            categoryId = cat.id,
            purchasePrice = priceCents,
            purchaseDate = purchaseDate,
            calcMode = calcMode.name,
            status = status.name,
            endDate = endDate,
            iconKey = iconKey,
            warrantyMonths = warrantyMonths,
            replacedItemId = replacedItemId,
        )
        val breakdown = CostCalculator.calculateBreakdown(item, emptyList(), usageLogs, today)
        return ItemWithDetails(item, cat, emptyList(), usageLogs, breakdown)
    }

    @Test
    fun warrantyDefaultsToOneYearForElectronicsAndAppliancesAndTriggersWithin30Days() {
        val purchase = LocalDate.of(2025, 12, 31).toEpochDay()
        val today = LocalDate.of(2026, 12, 15).toEpochDay() // 16 days before 1-year expiry

        val phone = buildDetail(1, "iPhone 16", catDigital, 799900L, purchase, iconKey = "ic_iphone", today = today)
        val fridge = buildDetail(2, "米家冰箱", catAppliance, 249900L, purchase, iconKey = "ic_fridge", today = today)
        val coat = buildDetail(3, "冲锋衣", catClothes, 129900L, purchase, iconKey = "ic_coat", today = today)
        val noWarrantyPhone = buildDetail(4, "二手手机", catDigital, 200000L, purchase, iconKey = "ic_android", warrantyMonths = 0, today = today)
        val twoYearLaptop = buildDetail(5, "MacBook Pro", catDigital, 1499900L, purchase, iconKey = "ic_laptop", warrantyMonths = 24, today = today)

        val phoneStatus = WarrantyAndIdleEngine.evaluateWarranty(phone.item, catDigital.name, today)
        assertNotNull(phoneStatus)
        assertEquals(12, phoneStatus!!.warrantyMonths)
        assertEquals(16L, phoneStatus.daysRemaining)
        assertTrue(phoneStatus.isExpiringSoon)

        assertNotNull(WarrantyAndIdleEngine.evaluateWarranty(fridge.item, catAppliance.name, today))
        assertNull(WarrantyAndIdleEngine.evaluateWarranty(coat.item, catClothes.name, today))
        assertNull(WarrantyAndIdleEngine.evaluateWarranty(noWarrantyPhone.item, catDigital.name, today))

        val laptopStatus = WarrantyAndIdleEngine.evaluateWarranty(twoYearLaptop.item, catDigital.name, today)
        assertNotNull(laptopStatus)
        assertFalse(laptopStatus!!.isExpiringSoon)

        val reminders = WarrantyAndIdleEngine.collectDueReminders(
            listOf(phone, fridge, coat, noWarrantyPhone, twoYearLaptop),
            today,
        )
        assertEquals(2, reminders.size)
        assertTrue(reminders.all { it.body.contains("检查一下是否存在产品问题") })
    }

    @Test
    fun idleReminderTriggersAt60And90DaysForByCountOnly() {
        val today = LocalDate.of(2026, 12, 25).toEpochDay()

        val active59 = buildDetail(
            id = 1, name = "微单相机", cat = catDigital, priceCents = 800000L,
            purchaseDate = today - 200, calcMode = CalcMode.BY_COUNT,
            usageLogs = listOf(UsageLogEntity(id = 1, itemId = 1, usedDate = today - 59)),
            today = today,
        )
        val idle60 = buildDetail(
            id = 2, name = "拍立得", cat = catDigital, priceCents = 69900L,
            purchaseDate = today - 200, calcMode = CalcMode.BY_COUNT,
            usageLogs = listOf(UsageLogEntity(id = 2, itemId = 2, usedDate = today - 60)),
            today = today,
        )
        val idle95 = buildDetail(
            id = 3, name = "露营帐篷", cat = catClothes, priceCents = 120000L,
            purchaseDate = today - 95, calcMode = CalcMode.BY_COUNT,
            usageLogs = emptyList(),
            today = today,
        )
        val byDayItem = buildDetail(
            id = 4, name = "台灯", cat = catClothes, priceCents = 29900L,
            purchaseDate = today - 120, calcMode = CalcMode.BY_DAY,
            today = today,
        )

        assertNull(WarrantyAndIdleEngine.evaluateIdleAlert(active59, today))
        assertEquals(IdleStage.DAY_60, WarrantyAndIdleEngine.evaluateIdleAlert(idle60, today)?.stage)
        assertEquals(IdleStage.DAY_90, WarrantyAndIdleEngine.evaluateIdleAlert(idle95, today)?.stage)
        assertNull(WarrantyAndIdleEngine.evaluateIdleAlert(byDayItem, today))
    }

    @Test
    fun realityCheckSeparatesPhoneFromLaptopInsideSameDigitalCategory() {
        val today = LocalDate.of(2026, 12, 25).toEpochDay()

        // Two historical phones (~400d and ~600d -> avg 500d) + one 2000d laptop + one brand-new 5d phone (ignored)
        val oldPhone1 = buildDetail(
            id = 1, name = "iPhone 13", cat = catDigital, priceCents = 599900L,
            purchaseDate = today - 1000, status = ItemStatus.SOLD, endDate = today - 600,
            iconKey = "ic_iphone", today = today,
        ) // 401 days
        val oldPhone2 = buildDetail(
            id = 2, name = "iPhone 15", cat = catDigital, priceCents = 699900L,
            purchaseDate = today - 599, status = ItemStatus.ACTIVE,
            iconKey = "ic_iphone", today = today,
        ) // 600 days
        val laptop = buildDetail(
            id = 3, name = "MacBook Air", cat = catDigital, priceCents = 899900L,
            purchaseDate = today - 1999, status = ItemStatus.ACTIVE,
            iconKey = "ic_laptop", today = today,
        ) // 2000 days (must NOT pollute phone average!)
        val brandNewPhone = buildDetail(
            id = 4, name = "备用安卓机", cat = catDigital, priceCents = 199900L,
            purchaseDate = today - 4, status = ItemStatus.ACTIVE,
            iconKey = "ic_android", today = today,
        ) // 5 days (< 30d active threshold -> ignored)

        val wishPhone = WishlistItemEntity(
            id = 10,
            name = "iPhone 17 Pro",
            categoryId = catDigital.id,
            estimatedPrice = 899900L,
            createdDate = today,
            iconKey = null, // verify name-based fallback resolves to 手机
        )

        val result = RealityCheckCalculator.evaluate(
            wishlist = wishPhone,
            allItems = listOf(oldPhone1, oldPhone2, laptop, brandNewPhone),
            lineageChains = emptyList(),
        )
        assertNotNull(result)
        assertEquals("手机", result!!.subcategory)
        assertEquals(2, result.sampleCount)
        assertEquals(501L, result.referenceDays) // (401 + 600) / 2 = 500.5 -> 501
    }

    @Test
    fun warrantySupportsCanonicalCategoriesLegacyAliasesAndSmartWearables() {
        val purchase = LocalDate.of(2025, 12, 31).toEpochDay()
        val today = LocalDate.of(2026, 12, 15).toEpochDay()

        val catDigitalNew = CategoryEntity(id = 10, name = "数码电子", iconKey = "")
        val catApplianceNew = CategoryEntity(id = 11, name = "家用电器", iconKey = "")
        val catOutdoor = CategoryEntity(id = 12, name = "运动户外", iconKey = "")

        // New canonical names
        assertTrue(WarrantyAndIdleEngine.isWarrantyCategory("数码电子"))
        assertTrue(WarrantyAndIdleEngine.isWarrantyCategory("家用电器"))
        val phoneNew = buildDetail(1, "iPhone 17", catDigitalNew, 799900L, purchase, today = today)
        val washerNew = buildDetail(2, "洗衣机", catApplianceNew, 349900L, purchase, today = today)
        assertEquals(12, WarrantyAndIdleEngine.effectiveWarrantyMonths(phoneNew.item, catDigitalNew.name))
        assertEquals(12, WarrantyAndIdleEngine.effectiveWarrantyMonths(washerNew.item, catApplianceNew.name))

        // Legacy aliases that were missing from warrantyPrimaryCategories
        assertTrue(WarrantyAndIdleEngine.isWarrantyCategory("影音游戏"))
        assertTrue(WarrantyAndIdleEngine.isWarrantyCategory("摄影"))
        val console = buildDetail(3, "PS5", CategoryEntity(13, "影音游戏", ""), 359900L, purchase, today = today)
        val camera = buildDetail(4, "索尼 A7M4", CategoryEntity(14, "摄影", ""), 1699900L, purchase, today = today)
        assertEquals(12, WarrantyAndIdleEngine.effectiveWarrantyMonths(console.item, "影音游戏"))
        assertEquals(12, WarrantyAndIdleEngine.effectiveWarrantyMonths(camera.item, "摄影"))

        // Smart wearables under non-warranty categories
        assertTrue(WarrantyAndIdleEngine.supportsDefaultWarranty(catClothes.name, "Apple Watch Ultra", null))
        assertTrue(WarrantyAndIdleEngine.supportsDefaultWarranty(catOutdoor.name, "跑步表", "ic_smartwatch"))
        val watchByName = buildDetail(5, "Apple Watch Ultra", catClothes, 649900L, purchase, today = today)
        val watchByIcon = buildDetail(6, "跑步表", catOutdoor, 199900L, purchase, iconKey = "ic_smartwatch", today = today)
        val watchNoWarranty = buildDetail(7, "Apple Watch S7", catClothes, 120000L, purchase, warrantyMonths = 0, today = today)
        assertEquals(12, WarrantyAndIdleEngine.effectiveWarrantyMonths(watchByName.item, catClothes.name))
        assertEquals(12, WarrantyAndIdleEngine.effectiveWarrantyMonths(watchByIcon.item, catOutdoor.name))
        assertEquals(0, WarrantyAndIdleEngine.effectiveWarrantyMonths(watchNoWarranty.item, catClothes.name))

        // All 8 smart/sport watch & band icons trigger default 12-month warranty and map to "腕表"
        val smartIcons = listOf(
            "ic_smartwatch", "ic_watch_leather", "ic_watch_nylon", "ic_watch_sport",
            "ic_watch_lady", "ic_watch_black", "ic_fitness_band", "ic_band_silver",
        )
        smartIcons.forEach { icon ->
            assertTrue("Expected default warranty for $icon", WarrantyAndIdleEngine.supportsDefaultWarranty(catClothes.name, "手表", icon))
            assertEquals("腕表", com.dalean.everthing.domain.classification.ProductClassifier.subcategoryForIconKey(icon))
        }
        assertFalse(WarrantyAndIdleEngine.supportsDefaultWarranty(catClothes.name, "机械表", "ic_watch_mech"))
    }
}
