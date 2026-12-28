package com.dalean.everthing.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OrderParserTest {

    private val today = LocalDate.of(2026, 12, 21).toEpochDay()

    @Test
    fun parsesTaobaoOrderScreenshotAndIgnoresAdsAndNoise() {
        val lines = listOf(
            OcrLine("14:32", 40, 20, 140, 50),
            OcrLine("5G", 880, 20, 940, 50),
            OcrLine("100%", 950, 20, 1040, 50),
            OcrLine("交易成功", 60, 160, 260, 210),
            OcrLine("Apple官方旗舰店 >", 60, 290, 460, 335),
            OcrLine("iPhone 16 Pro 苹果手机", 240, 370, 790, 415),
            OcrLine("¥7,999.00", 830, 370, 1040, 415),
            OcrLine("颜色分类：深空灰；存储容量：256g；官方标配", 240, 430, 900, 465),
            OcrLine("7天无理由退货 退货宝", 240, 480, 620, 512),
            OcrLine("优惠券", 60, 560, 200, 600),
            OcrLine("-¥500.00", 880, 560, 1040, 600),
            OcrLine("实付款", 60, 650, 210, 695),
            OcrLine("¥7,499.00", 830, 650, 1040, 695),
            OcrLine("下单时间", 60, 760, 230, 800),
            OcrLine("2026-11-11 20:05:12", 260, 760, 640, 800),
            OcrLine("猜你喜欢 iPhone 16 Pro Max 512GB", 60, 1900, 800, 1940),
        )

        val draft = OrderScreenshotParser.parseLines(lines, imageHeight = 2400, todayEpochDay = today)
        assertEquals(749900L, draft.priceCents)
        assertEquals(LocalDate.of(2026, 11, 11).toEpochDay(), draft.purchaseDateEpochDay)
        assertEquals("iPhone 16 Pro", draft.name)
        assertEquals(listOf("深空灰", "256GB"), draft.specTags)
    }

    @Test
    fun parsesJdLaptopOrderWithWrappedTitleAndComboMemory() {
        val lines = listOf(
            OcrLine("京东自营 >", 60, 260, 320, 300),
            OcrLine("Apple MacBook Pro 14英寸 笔记本电脑", 240, 340, 840, 385),
            OcrLine("M4芯片 16G+512G 深空黑", 240, 395, 720, 440),
            OcrLine("16G+512G 银色，14英寸 1件", 240, 455, 760, 490),
            OcrLine("实付", 60, 600, 160, 640),
            OcrLine("¥12,999.00", 800, 600, 1040, 640),
        )

        val draft = OrderScreenshotParser.parseLines(lines, imageHeight = 2400, todayEpochDay = today)
        assertEquals(1299900L, draft.priceCents)
        assertTrue(draft.name?.contains("MacBook Pro") == true)
        assertTrue("16+512GB" in draft.specTags)
        assertTrue("银色" in draft.specTags)
        assertTrue("14英寸" in draft.specTags)
        assertFalse("16GB" in draft.specTags)
        assertFalse("512GB" in draft.specTags)
        assertFalse(draft.specTags.any { it.contains("1件") })
    }

    @Test
    fun avoidsFalsePositivesOn5GAndColorWordsInsideProductName() {
        val lines = listOf(
            OcrLine("5G", 900, 20, 960, 50),
            OcrLine("红米 Note 14 Pro 5G 小白鞋 联名款", 240, 360, 860, 405),
            OcrLine("实付款 ¥1,599.00", 60, 640, 480, 685),
        )

        val draft = OrderScreenshotParser.parseLines(lines, imageHeight = 2400, todayEpochDay = today)
        assertEquals(159900L, draft.priceCents)
        assertTrue(draft.specTags.none { it.equals("5G", ignoreCase = true) })
        assertTrue(draft.specTags.none { it.contains("红") || it.contains("白") })
    }

    @Test
    fun stripsBracketsAndQtyFromClothingSkuRow() {
        val lines = listOf(
            OcrLine("拼多多", 60, 140, 200, 180),
            OcrLine("优衣库 摇粒绒外套", 240, 340, 640, 385),
            OcrLine("黑色(建议140-160斤) / XL 【官方标配】 x1", 240, 400, 900, 435),
            OcrLine("实付款 ¥199.00", 60, 560, 420, 600),
        )

        val draft = OrderScreenshotParser.parseLines(lines, imageHeight = 2400, todayEpochDay = today)
        assertEquals("拼多多截图", draft.sourceHint)
        assertEquals(19900L, draft.priceCents)
        assertEquals(listOf("XL", "黑色"), draft.specTags)
    }

    @Test
    fun neverDumpsPromoOrShippingPhrasesIntoSpecTags() {
        val lines = listOf(
            OcrLine("索尼旗舰店 >", 60, 260, 320, 300),
            OcrLine("索尼 WH-1000XM5 头戴式降噪耳机", 240, 340, 840, 385),
            OcrLine("付款后48小时内发货 假一赔四 2年质保", 240, 400, 820, 432),
            OcrLine("国家补贴 12期免息 赠耳机包", 240, 445, 760, 478),
            OcrLine("实付款 ¥1,899.00", 60, 580, 480, 625),
        )

        val draft = OrderScreenshotParser.parseLines(lines, imageHeight = 2400, todayEpochDay = today)
        assertEquals(189900L, draft.priceCents)
        assertTrue(draft.specTags.isEmpty())
    }

    @Test
    fun prefersFinalPaidOverItemTotalAndIgnoresLogisticsAddress() {
        val lines = listOf(
            OcrLine("交易成功", 60, 140, 240, 185),
            OcrLine("【上海市】快件已由菜鸟驿站代收，取件码3-2-1045，如有疑问请联系快递员", 60, 210, 980, 250),
            OcrLine("上海市浦东新区张江高科技园区科苑路88号1栋302室", 60, 270, 960, 310),
            OcrLine("大疆官方旗舰店 >", 60, 360, 420, 400),
            OcrLine("【百亿补贴】DJI Osmo Pocket 3 灵眸口袋云台相机", 240, 420, 840, 465),
            OcrLine("¥3,499.00", 850, 420, 1040, 465),
            OcrLine("商品总价", 60, 560, 220, 600),
            OcrLine("¥3,499.00", 840, 560, 1040, 600),
            OcrLine("实付款", 60, 640, 220, 680),
            OcrLine("¥3,199.00", 840, 640, 1040, 680),
        )

        val draft = OrderScreenshotParser.parseLines(lines, imageHeight = 2400, todayEpochDay = today)
        assertEquals(319900L, draft.priceCents)
        assertEquals("DJI Osmo Pocket 3", draft.name)
    }

    @Test
    fun refinesDirtyEcommerceTitlesKeepingBrandAndOcrModel() {
        assertEquals(
            "iPhone 16 Pro Max",
            OrderScreenshotParser.refineProductName(
                "【百亿补贴】Apple/苹果 iPhone 16 Pro Max 256G 原色钛金属 5G全网通双卡双待 官方正品顺丰包邮",
                listOf("256GB", "原色钛金属"),
            )
        )
        assertEquals(
            "索尼 WH-1000XM5",
            OrderScreenshotParser.refineProductName(
                "SONY/索尼 WH-1000XM5 头戴式无线蓝牙主动降噪耳机 适用苹果华为小米 送收纳包",
                emptyList(),
            )
        )
        assertEquals(
            "小米 15 Ultra",
            OrderScreenshotParser.refineProductName(
                "【国补】小米 15 Ultra 16+512GB 徕卡影像5G手机 2026新款 适用联通电信",
                listOf("16+512GB"),
            )
        )
        assertEquals(
            "优衣库 摇粒绒外套",
            OrderScreenshotParser.refineProductName(
                "优衣库 摇粒绒外套 男女同款 高颜值保暖 顺丰包邮",
                emptyList(),
            )
        )
    }

    @Test
    fun rejectsRandomNonOrderScreenshots() {
        val chatLines = listOf(
            OcrLine("16:45", 40, 20, 140, 50),
            OcrLine("周末一起去吃饭吗，人均大概 ¥120 左右", 120, 400, 900, 445),
            OcrLine("好的，明天中午 12 点见", 200, 520, 760, 565),
        )
        val chatDraft = OrderScreenshotParser.parseLines(chatLines, imageHeight = 2400, todayEpochDay = today)
        assertFalse(chatDraft.hasAnyField)

        val articleLines = listOf(
            OcrLine("系统设置", 60, 160, 300, 210),
            OcrLine("WLAN 与互联网", 60, 300, 460, 345),
            OcrLine("显示与亮度", 60, 420, 400, 465),
        )
        val articleDraft = OrderScreenshotParser.parseLines(articleLines, imageHeight = 2400, todayEpochDay = today)
        assertFalse(articleDraft.hasAnyField)
    }
}
