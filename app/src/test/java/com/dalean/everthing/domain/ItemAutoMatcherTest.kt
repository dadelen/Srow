package com.dalean.everthing.domain

import com.dalean.everthing.data.model.CategoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ItemAutoMatcherTest {

    private val defaultCategories = listOf(
        CategoryEntity(id = 1, name = "数码电子", iconKey = "", sortOrder = 0),
        CategoryEntity(id = 2, name = "家用电器", iconKey = "", sortOrder = 1),
        CategoryEntity(id = 3, name = "家居生活", iconKey = "", sortOrder = 2),
        CategoryEntity(id = 4, name = "服饰鞋包", iconKey = "", sortOrder = 3),
        CategoryEntity(id = 5, name = "交通出行", iconKey = "", sortOrder = 4),
        CategoryEntity(id = 6, name = "运动户外", iconKey = "", sortOrder = 5),
        CategoryEntity(id = 7, name = "美妆护肤", iconKey = "", sortOrder = 6),
        CategoryEntity(id = 8, name = "兴趣", iconKey = "", sortOrder = 7),
        CategoryEntity(id = 9, name = "其他", iconKey = "", sortOrder = 8),
    )

    @Test
    fun `tier 1 exact models beat generic brand and short words`() {
        val pencil = ItemAutoMatcher.match("Apple Pencil Pro", defaultCategories)
        assertNotNull(pencil)
        assertEquals("ic_stylus", pencil!!.iconKey)
        assertEquals(1L, pencil.categoryId)

        val macMini = ItemAutoMatcher.match("Mac mini M4", defaultCategories)
        assertEquals("ic_mac_mini", macMini?.iconKey)
        assertEquals(1L, macMini?.categoryId)

        val xm5 = ItemAutoMatcher.match("索尼 WH-1000XM5", defaultCategories)
        assertEquals("ic_headphones", xm5?.iconKey)
        assertEquals(1L, xm5?.categoryId)

        val pocket = ItemAutoMatcher.match("大疆 Osmo Pocket 3", defaultCategories)
        assertEquals("ic_action_cam", pocket?.iconKey)
        assertEquals(1L, pocket?.categoryId)

        val camBattery = ItemAutoMatcher.match("索尼相机电池 NP-FZ100", defaultCategories)
        assertEquals("ic_camera_battery", camBattery?.iconKey)
        assertEquals(1L, camBattery?.categoryId)

        val bike = ItemAutoMatcher.match("迪卡侬 Van Rysel 公路车", defaultCategories)
        assertEquals("ic_road_bike", bike?.iconKey)
        assertEquals(6L, bike?.categoryId)
    }

    @Test
    fun `tier 2 specific categories and aliases match accurately`() {
        val lipstick = ItemAutoMatcher.match("YSL 小金条口红", defaultCategories)
        assertEquals("ic_lipstick", lipstick?.iconKey)
        assertEquals(7L, lipstick?.categoryId)

        val vacuum = ItemAutoMatcher.match("戴森 V12 吸尘器", defaultCategories)
        assertEquals("ic_vacuum", vacuum?.iconKey)
        assertEquals(2L, vacuum?.categoryId)

        val jacket = ItemAutoMatcher.match("始祖鸟 Beta 冲锋衣", defaultCategories)
        assertEquals("ic_coat", jacket?.iconKey)
        assertEquals(4L, jacket?.categoryId)

        val shoes = ItemAutoMatcher.match("Vans Old Skool 帆布鞋", defaultCategories)
        assertEquals("ic_canvas_shoes", shoes?.iconKey)
        assertEquals(4L, shoes?.categoryId)
    }

    @Test
    fun `tier 3 brand and broad noun fallbacks work when no specific term exists`() {
        val oneplus = ItemAutoMatcher.match("一加 13", defaultCategories)
        assertEquals("ic_android", oneplus?.iconKey)
        assertEquals(1L, oneplus?.categoryId)

        val xiaomiUltra = ItemAutoMatcher.match("小米 15 Ultra", defaultCategories)
        assertEquals("ic_phone_6", xiaomiUltra?.iconKey)
        assertEquals(1L, xiaomiUltra?.categoryId)

        val perfume = ItemAutoMatcher.match("祖玛珑 鼠尾草与海盐", defaultCategories)
        assertEquals("ic_perfume", perfume?.iconKey)
        assertEquals(7L, perfume?.categoryId)
    }

    @Test
    fun `short ascii keywords respect word boundaries`() {
        // "MacBook" contains "ac" substring, must NOT match air conditioner ("ac")
        val macbook = ItemAutoMatcher.match("MacBook Air 13", defaultCategories)
        assertEquals("ic_laptop", macbook?.iconKey)

        // "scarf" contains "car" substring, must NOT match ic_car
        val scarf = ItemAutoMatcher.match("Cashmere Scarf", defaultCategories)
        assertNull(scarf)
    }

    @Test
    fun `blank input returns null`() {
        assertNull(ItemAutoMatcher.match("", defaultCategories))
        assertNull(ItemAutoMatcher.match("   ", defaultCategories))
    }
}
