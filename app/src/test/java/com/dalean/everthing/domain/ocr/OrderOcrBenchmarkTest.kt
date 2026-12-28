package com.dalean.everthing.domain.ocr

import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.domain.ItemAutoMatcher
import com.dalean.everthing.domain.OcrLine
import com.dalean.everthing.domain.OrderScreenshotParser
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class OrderOcrBenchmarkTest {

    private val today = LocalDate.of(2026, 12, 25).toEpochDay()

    private val defaultCategories = listOf(
        CategoryEntity(id = 1, name = "数码", iconKey = "", sortOrder = 0),
        CategoryEntity(id = 2, name = "影音摄影", iconKey = "", sortOrder = 1),
        CategoryEntity(id = 3, name = "家电", iconKey = "", sortOrder = 2),
        CategoryEntity(id = 4, name = "家居日用", iconKey = "", sortOrder = 3),
        CategoryEntity(id = 5, name = "服饰箱包", iconKey = "", sortOrder = 4),
        CategoryEntity(id = 6, name = "出行", iconKey = "", sortOrder = 5),
        CategoryEntity(id = 7, name = "运动户外", iconKey = "", sortOrder = 6),
        CategoryEntity(id = 8, name = "美妆配饰", iconKey = "", sortOrder = 7),
        CategoryEntity(id = 9, name = "其他", iconKey = "", sortOrder = 8),
    )

    data class BenchmarkSample(
        val id: String,
        val scenario: String,
        val lines: List<OcrLine>,
        val imageHeight: Int = 2400,
        val expectOrder: Boolean,
        val expectedNameContains: String? = null,
        val expectedPriceCents: Long? = null,
        val expectedDateEpochDay: Long? = null,
        val expectedSpecs: Set<String> = emptySet(),
        val expectedCategoryName: String? = null,
        val allowAmbiguousName: Boolean = false,
        val allowMissingDate: Boolean = false,
        val dateIsCreateOnly: Boolean = false,
    )

    private fun samples(): List<BenchmarkSample> = listOf(
        // 1. 淘宝 (2)
        BenchmarkSample(
            id = "taobao_1",
            scenario = "淘宝标准订单",
            lines = listOf(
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
            ),
            expectOrder = true,
            expectedNameContains = "iPhone 16 Pro",
            expectedPriceCents = 749900L,
            expectedDateEpochDay = LocalDate.of(2026, 11, 11).toEpochDay(),
            expectedSpecs = setOf("深空灰", "256GB"),
            expectedCategoryName = "数码",
        ),
        BenchmarkSample(
            id = "taobao_2",
            scenario = "淘宝满减多行标题",
            lines = listOf(
                OcrLine("订单详情", 60, 120, 260, 170),
                OcrLine("交易成功", 60, 190, 260, 235),
                OcrLine("SONY索尼官方旗舰店 >", 60, 310, 520, 355),
                OcrLine("【国家补贴】SONY/索尼", 240, 380, 780, 425),
                OcrLine("WH-1000XM5 头戴式主动降噪耳机", 240, 435, 840, 480),
                OcrLine("¥2,499.00", 850, 380, 1040, 425),
                OcrLine("颜色分类：黑色；官方标配", 240, 495, 720, 530),
                OcrLine("店铺满减", 60, 590, 240, 630),
                OcrLine("-¥300.00", 860, 590, 1040, 630),
                OcrLine("实付款", 60, 660, 210, 705),
                OcrLine("¥2,199.00", 830, 660, 1040, 705),
                OcrLine("付款时间", 60, 760, 230, 800),
                OcrLine("2026-10-20 09:15:00", 260, 760, 640, 800),
            ),
            expectOrder = true,
            expectedNameContains = "WH-1000XM5",
            expectedPriceCents = 219900L,
            expectedDateEpochDay = LocalDate.of(2026, 10, 20).toEpochDay(),
            expectedSpecs = setOf("黑色"),
            expectedCategoryName = "数码",
        ),
        // 2. 京东 (2)
        BenchmarkSample(
            id = "jd_1",
            scenario = "京东自营笔记本折行组合内存",
            lines = listOf(
                OcrLine("京东自营 >", 60, 260, 320, 300),
                OcrLine("Apple MacBook Pro 14英寸 笔记本电脑", 240, 340, 840, 385),
                OcrLine("M4芯片 16G+512G 深空黑", 240, 395, 720, 440),
                OcrLine("16G+512G 银色，14英寸 1件", 240, 455, 760, 490),
                OcrLine("商品总额", 60, 540, 230, 580),
                OcrLine("¥12,999.00", 800, 540, 1040, 580),
                OcrLine("实付", 60, 610, 160, 650),
                OcrLine("¥12,499.00", 800, 610, 1040, 650),
                OcrLine("下单时间：2026-09-12 12:30:00", 60, 740, 700, 780),
            ),
            expectOrder = true,
            expectedNameContains = "MacBook Pro",
            expectedPriceCents = 1249900L,
            expectedDateEpochDay = LocalDate.of(2026, 9, 12).toEpochDay(),
            expectedSpecs = setOf("16+512GB", "银色", "14英寸"),
            expectedCategoryName = "数码",
        ),
        BenchmarkSample(
            id = "jd_2",
            scenario = "京东家电带发票实付",
            lines = listOf(
                OcrLine("已完成", 60, 150, 220, 195),
                OcrLine("戴森京东自营官方旗舰店 >", 60, 270, 540, 315),
                OcrLine("戴森 Dyson V12 Detect Slim 轻量无绳吸尘器", 240, 345, 840, 390),
                OcrLine("¥3,999.00", 850, 345, 1040, 390),
                OcrLine("规格：V12 轻量版", 240, 410, 620, 445),
                OcrLine("运费", 60, 510, 180, 550),
                OcrLine("¥0.00", 900, 510, 1040, 550),
                OcrLine("实付款", 60, 580, 220, 625),
                OcrLine("¥3,599.00", 830, 580, 1040, 625),
                OcrLine("电子普通发票 已开具", 60, 680, 460, 720),
                OcrLine("成交时间 2026-08-18 18:22:09", 60, 750, 680, 790),
            ),
            expectOrder = true,
            expectedNameContains = "V12",
            expectedPriceCents = 359900L,
            expectedDateEpochDay = LocalDate.of(2026, 8, 18).toEpochDay(),
            expectedSpecs = setOf("V12轻量版"),
            expectedCategoryName = "家电",
        ),
        // 3. 拼多多 (2)
        BenchmarkSample(
            id = "pdd_1",
            scenario = "拼多多百亿补贴服饰",
            lines = listOf(
                OcrLine("拼多多", 60, 140, 200, 180),
                OcrLine("交易成功", 820, 140, 1020, 180),
                OcrLine("优衣库 摇粒绒外套", 240, 340, 640, 385),
                OcrLine("黑色(建议140-160斤) / XL 【官方标配】 x1", 240, 400, 900, 435),
                OcrLine("实付款 ¥199.00", 60, 560, 420, 600),
                OcrLine("成交时间: 2026-11-02 10:10:10", 60, 680, 640, 720),
            ),
            expectOrder = true,
            expectedNameContains = "优衣库",
            expectedPriceCents = 19900L,
            expectedDateEpochDay = LocalDate.of(2026, 11, 2).toEpochDay(),
            expectedSpecs = setOf("黑色", "XL"),
            expectedCategoryName = "服饰箱包",
        ),
        BenchmarkSample(
            id = "pdd_2",
            scenario = "拼多多百亿补贴数码",
            lines = listOf(
                OcrLine("百亿补贴", 60, 140, 240, 185),
                OcrLine("订单已签收", 800, 140, 1020, 185),
                OcrLine("小米官方旗舰店 >", 60, 280, 420, 325),
                OcrLine("【国补】小米 15 Ultra 16+512GB 徕卡影像5G手机", 240, 360, 840, 405),
                OcrLine("¥6,999.00", 850, 360, 1040, 405),
                OcrLine("颜色：黑色；版本：16+512GB", 240, 430, 760, 465),
                OcrLine("国家补贴", 60, 520, 220, 560),
                OcrLine("-¥500.00", 860, 520, 1040, 560),
                OcrLine("实付金额 ¥6,499.00", 540, 600, 1040, 645),
                OcrLine("支付时间 2026-10-01 08:00:00", 60, 720, 660, 760),
            ),
            expectOrder = true,
            expectedNameContains = "小米 15 Ultra",
            expectedPriceCents = 649900L,
            expectedDateEpochDay = LocalDate.of(2026, 10, 1).toEpochDay(),
            expectedSpecs = setOf("黑色", "16+512GB"),
            expectedCategoryName = "数码",
        ),
        // 4. 闲鱼 (2)
        BenchmarkSample(
            id = "xianyu_1",
            scenario = "闲鱼个人卖家无店铺前缀",
            lines = listOf(
                OcrLine("闲鱼", 60, 120, 160, 165),
                OcrLine("交易成功", 820, 120, 1020, 165),
                OcrLine("富士 X100VI 银色 微单相机 99新箱说全", 240, 310, 920, 355),
                OcrLine("¥11,200.00", 800, 390, 1040, 430),
                OcrLine("运费 ¥0.00", 60, 480, 300, 520),
                OcrLine("实付款", 60, 560, 210, 605),
                OcrLine("¥11,200.00", 780, 560, 1040, 605),
                OcrLine("付款时间 2026-07-07 15:40:00", 60, 680, 660, 720),
                OcrLine("订单编号 389102938102938", 60, 740, 580, 780),
            ),
            expectOrder = true,
            expectedNameContains = "X100VI",
            expectedPriceCents = 1120000L,
            expectedDateEpochDay = LocalDate.of(2026, 7, 7).toEpochDay(),
            expectedSpecs = emptySet(),
            expectedCategoryName = "影音摄影",
        ),
        BenchmarkSample(
            id = "xianyu_2",
            scenario = "闲鱼二手数码",
            lines = listOf(
                OcrLine("goofish", 60, 120, 220, 160),
                OcrLine("订单信息", 60, 200, 240, 240),
                OcrLine("Sony FE 35mm F1.4 GM 镜头", 240, 320, 820, 365),
                OcrLine("实付款 ¥6,800.00", 60, 500, 480, 545),
                OcrLine("成交时间 2026-06-15 21:11:00", 60, 620, 660, 660),
            ),
            expectOrder = true,
            expectedNameContains = "35mm",
            expectedPriceCents = 680000L,
            expectedDateEpochDay = LocalDate.of(2026, 6, 15).toEpochDay(),
            expectedSpecs = setOf("35mm"),
            expectedCategoryName = "影音摄影",
        ),
        // 5. 得物 (2)
        BenchmarkSample(
            id = "dewu_1",
            scenario = "得物球鞋含鉴别与鞋码",
            lines = listOf(
                OcrLine("得物", 60, 120, 180, 165),
                OcrLine("已签收", 840, 120, 1020, 165),
                OcrLine("Nike Dunk Low 黑白熊猫 运动板鞋", 240, 320, 880, 365),
                OcrLine("尺码：42.5码 颜色：黑白", 240, 385, 700, 420),
                OcrLine("查验鉴别已通过", 240, 440, 560, 475),
                OcrLine("商品总价", 60, 540, 220, 580),
                OcrLine("¥699.00", 860, 540, 1040, 580),
                OcrLine("实付款", 60, 620, 220, 665),
                OcrLine("¥729.00", 860, 620, 1040, 665),
                OcrLine("支付时间 2026-05-03 19:20:00", 60, 740, 660, 780),
            ),
            expectOrder = true,
            expectedNameContains = "Dunk Low",
            expectedPriceCents = 72900L,
            expectedDateEpochDay = LocalDate.of(2026, 5, 3).toEpochDay(),
            expectedSpecs = setOf("42.5码"),
            expectedCategoryName = "服饰箱包",
        ),
        BenchmarkSample(
            id = "dewu_2",
            scenario = "得物数码",
            lines = listOf(
                OcrLine("得物", 60, 120, 180, 165),
                OcrLine("订单详情", 420, 120, 620, 165),
                OcrLine("Nintendo Switch OLED 日版 游戏掌机", 240, 320, 880, 365),
                OcrLine("版本：白色 64GB", 240, 385, 620, 420),
                OcrLine("实付 ¥1,689.00", 60, 540, 440, 585),
                OcrLine("下单时间 2026-04-20 11:05:00", 60, 660, 660, 700),
            ),
            expectOrder = true,
            expectedNameContains = "Switch OLED",
            expectedPriceCents = 168900L,
            expectedDateEpochDay = LocalDate.of(2026, 4, 20).toEpochDay(),
            expectedSpecs = setOf("白色", "64GB"),
            expectedCategoryName = "影音摄影",
        ),
        // 6. 局部订单截图 (2) — 无平台名称、无状态栏
        BenchmarkSample(
            id = "crop_1",
            scenario = "局部订单截图无平台",
            lines = listOf(
                OcrLine("DJI Osmo Pocket 3 灵眸口袋云台相机", 80, 120, 780, 175),
                OcrLine("标准版", 80, 195, 240, 235),
                OcrLine("商品总价 ¥3,499.00", 80, 310, 600, 355),
                OcrLine("实付款 ¥3,199.00", 80, 390, 600, 440),
            ),
            imageHeight = 600,
            expectOrder = true,
            expectedNameContains = "Osmo Pocket 3",
            expectedPriceCents = 319900L,
            allowMissingDate = true,
            expectedCategoryName = "影音摄影",
        ),
        BenchmarkSample(
            id = "crop_2",
            scenario = "局部订单截图含实付金额",
            lines = listOf(
                OcrLine("罗技 MX Master 3S 无线鼠标", 80, 110, 700, 160),
                OcrLine("颜色：石墨色", 80, 180, 340, 220),
                OcrLine("实付金额", 80, 290, 260, 335),
                OcrLine("¥549.00", 420, 290, 640, 335),
            ),
            imageHeight = 450,
            expectOrder = true,
            expectedNameContains = "MX Master 3S",
            expectedPriceCents = 54900L,
            allowMissingDate = true,
            expectedSpecs = setOf("石墨色"),
            expectedCategoryName = "数码",
        ),
        // 7. 长截图 (2) — 底部含猜你喜欢 / 为你推荐
        BenchmarkSample(
            id = "long_1",
            scenario = "长截图含猜你喜欢噪声",
            lines = listOf(
                OcrLine("交易成功", 60, 160, 260, 210),
                OcrLine("小米官方旗舰店 >", 60, 280, 420, 325),
                OcrLine("小米手环 9 Pro 运动手环", 240, 360, 780, 405),
                OcrLine("颜色分类：银色", 240, 425, 580, 460),
                OcrLine("实付款 ¥399.00", 60, 560, 460, 605),
                OcrLine("下单时间 2026-10-08 09:00:00", 60, 680, 660, 720),
                OcrLine("—— 猜你喜欢 ——", 360, 1800, 720, 1840),
                OcrLine("iPhone 17 Pro Max 1TB 现货秒发", 60, 1900, 820, 1945),
                OcrLine("实付款 ¥9,999.00", 60, 1980, 480, 2020),
                OcrLine("付款时间 2026-12-01 00:00:00", 60, 2050, 660, 2090),
            ),
            imageHeight = 3200,
            expectOrder = true,
            expectedNameContains = "手环",
            expectedPriceCents = 39900L,
            expectedDateEpochDay = LocalDate.of(2026, 10, 8).toEpochDay(),
            expectedSpecs = setOf("银色"),
            expectedCategoryName = "服饰鞋包",
        ),
        BenchmarkSample(
            id = "long_2",
            scenario = "长截图含为你推荐噪声",
            lines = listOf(
                OcrLine("已完成", 60, 140, 220, 185),
                OcrLine("订单编号 99123456789", 60, 220, 520, 260),
                OcrLine("Apple AirPods Pro 2 USB-C", 240, 340, 800, 385),
                OcrLine("实付款 ¥1,499.00", 60, 500, 480, 545),
                OcrLine("付款时间 2026-09-25 14:20:00", 60, 620, 660, 660),
                OcrLine("为你推荐", 420, 1750, 620, 1795),
                OcrLine("MacBook Air 15英寸 M4", 60, 1860, 680, 1905),
                OcrLine("¥9,499.00", 780, 1860, 1000, 1905),
            ),
            imageHeight = 3000,
            expectOrder = true,
            expectedNameContains = "AirPods Pro 2",
            expectedPriceCents = 149900L,
            expectedDateEpochDay = LocalDate.of(2026, 9, 25).toEpochDay(),
            expectedSpecs = setOf("USB-C"),
            expectedCategoryName = "数码",
        ),
        // 8. 多商品订单 (2) — 实付明确，标题有多个近分候选，不应武断覆盖
        BenchmarkSample(
            id = "multi_1",
            scenario = "多商品订单A",
            lines = listOf(
                OcrLine("交易成功", 60, 140, 240, 185),
                OcrLine("绿联官方旗舰店 >", 60, 260, 420, 305),
                OcrLine("绿联 65W 氮化镓充电头", 240, 340, 760, 385),
                OcrLine("¥129.00", 860, 340, 1040, 385),
                OcrLine("颜色：深空灰", 240, 400, 520, 435),
                OcrLine("绿联 Type-C 100W 编织数据线", 240, 480, 820, 525),
                OcrLine("¥39.00", 880, 480, 1040, 525),
                OcrLine("商品总价", 60, 600, 220, 640),
                OcrLine("¥168.00", 860, 600, 1040, 640),
                OcrLine("实付款", 60, 670, 220, 715),
                OcrLine("¥148.00", 860, 670, 1040, 715),
                OcrLine("付款时间 2026-10-12 16:00:00", 60, 780, 660, 820),
            ),
            expectOrder = true,
            expectedPriceCents = 14800L,
            expectedDateEpochDay = LocalDate.of(2026, 10, 12).toEpochDay(),
            allowAmbiguousName = true,
        ),
        BenchmarkSample(
            id = "multi_2",
            scenario = "多商品订单B",
            lines = listOf(
                OcrLine("订单详情", 60, 120, 240, 165),
                OcrLine("迪卡侬官方旗舰店 >", 60, 240, 460, 285),
                OcrLine("迪卡侬 跑步短袖 T恤", 240, 320, 700, 365),
                OcrLine("¥59.90", 880, 320, 1040, 365),
                OcrLine("迪卡侬 运动长裤 速干", 240, 450, 720, 495),
                OcrLine("¥129.00", 860, 450, 1040, 495),
                OcrLine("实付款", 60, 620, 220, 665),
                OcrLine("¥168.90", 860, 620, 1040, 665),
            ),
            expectOrder = true,
            expectedPriceCents = 16890L,
            allowAmbiguousName = true,
            allowMissingDate = true,
        ),
        // 9. 非订单商品详情页 (3)
        BenchmarkSample(
            id = "pdp_taobao",
            scenario = "淘宝商品详情页",
            lines = listOf(
                OcrLine("¥7,999.00", 60, 920, 320, 980),
                OcrLine("已售 1万+", 800, 930, 1020, 975),
                OcrLine("Apple iPhone 16 Pro 256GB 原色钛金属", 60, 1010, 920, 1060),
                OcrLine("宝贝评价(2341)", 60, 1250, 400, 1295),
                OcrLine("加入购物车", 420, 2220, 680, 2280),
                OcrLine("立即购买", 740, 2220, 980, 2280),
            ),
            expectOrder = false,
        ),
        BenchmarkSample(
            id = "pdp_jd",
            scenario = "京东商品详情页",
            lines = listOf(
                OcrLine("到手价 ¥3,199.00", 60, 900, 520, 960),
                OcrLine("DJI 大疆 Osmo Pocket 3 灵眸口袋云台相机", 60, 990, 960, 1040),
                OcrLine("月销 5000+", 60, 1070, 300, 1110),
                OcrLine("领券立减", 60, 1140, 260, 1180),
                OcrLine("加入购物车", 420, 2220, 680, 2280),
                OcrLine("立即抢购", 740, 2220, 980, 2280),
            ),
            expectOrder = false,
        ),
        BenchmarkSample(
            id = "pdp_pdd",
            scenario = "拼多多商品详情页",
            lines = listOf(
                OcrLine("百亿补贴", 60, 860, 240, 905),
                OcrLine("¥199.00", 60, 920, 300, 975),
                OcrLine("优衣库 摇粒绒外套 男女同款", 60, 1010, 760, 1060),
                OcrLine("已拼 8.6万件", 60, 1080, 340, 1120),
                OcrLine("收藏", 100, 2220, 200, 2280),
                OcrLine("发起拼单", 680, 2220, 960, 2280),
            ),
            expectOrder = false,
        ),
        // 10. 普通商品图片 / 聊天 / 系统设置 (3)
        BenchmarkSample(
            id = "non_chat",
            scenario = "聊天截图",
            lines = listOf(
                OcrLine("16:45", 40, 20, 140, 50),
                OcrLine("周末一起去吃饭吗，人均大概 ¥120 左右", 120, 400, 900, 445),
                OcrLine("好的，明天中午 12 点见", 200, 520, 760, 565),
            ),
            expectOrder = false,
        ),
        BenchmarkSample(
            id = "non_settings",
            scenario = "系统设置截图",
            lines = listOf(
                OcrLine("系统设置", 60, 160, 300, 210),
                OcrLine("WLAN 与互联网", 60, 300, 460, 345),
                OcrLine("显示与亮度", 60, 420, 400, 465),
            ),
            expectOrder = false,
        ),
        BenchmarkSample(
            id = "non_product_photo",
            scenario = "普通商品海报图",
            lines = listOf(
                OcrLine("SONY WH-1000XM5", 200, 400, 820, 480),
                OcrLine("静谧由你掌控", 300, 510, 720, 560),
                OcrLine("官方建议零售价 ¥2,499", 240, 1600, 820, 1650),
            ),
            expectOrder = false,
        ),
        // 11. 支付记录截图 (2)
        BenchmarkSample(
            id = "pay_wechat",
            scenario = "微信支付账单详情",
            lines = listOf(
                OcrLine("账单详情", 420, 120, 620, 165),
                OcrLine("Apple Store", 360, 320, 680, 365),
                OcrLine("-¥7,499.00", 300, 400, 740, 470),
                OcrLine("当前状态", 60, 600, 260, 640),
                OcrLine("支付成功", 760, 600, 980, 640),
                OcrLine("支付时间", 60, 680, 260, 720),
                OcrLine("2026-11-11 20:05:12", 580, 680, 980, 720),
                OcrLine("支付方式", 60, 760, 260, 800),
                OcrLine("招商银行储蓄卡(8888)", 520, 760, 980, 800),
                OcrLine("商户单号", 60, 840, 260, 880),
                OcrLine("4200001928374655", 560, 840, 980, 880),
                OcrLine("收款方全称", 60, 920, 280, 960),
                OcrLine("苹果电子产品商贸有限公司", 480, 920, 980, 960),
            ),
            expectOrder = false,
        ),
        BenchmarkSample(
            id = "pay_alipay",
            scenario = "支付宝账单详情",
            lines = listOf(
                OcrLine("账单详情", 420, 120, 620, 165),
                OcrLine("某数码专营店", 340, 320, 700, 365),
                OcrLine("-1,899.00", 320, 400, 720, 470),
                OcrLine("付款方式", 60, 620, 260, 660),
                OcrLine("花呗", 880, 620, 980, 660),
                OcrLine("创建时间", 60, 700, 260, 740),
                OcrLine("2026-10-02 12:00:00", 580, 700, 980, 740),
                OcrLine("交易订单号", 60, 780, 280, 820),
                OcrLine("20261002220014889900", 500, 780, 980, 820),
            ),
            expectOrder = false,
        ),
        // 12. 日期语义专项 (2)
        BenchmarkSample(
            id = "date_create_only",
            scenario = "仅含创建时间",
            lines = listOf(
                OcrLine("订单详情", 60, 120, 240, 165),
                OcrLine("罗技官方旗舰店 >", 60, 240, 420, 285),
                OcrLine("罗技 MX Keys S 无线键盘", 240, 320, 740, 365),
                OcrLine("实付款 ¥699.00", 60, 500, 460, 545),
                OcrLine("创建时间 2026-11-20 10:00:00", 60, 620, 660, 660),
            ),
            expectOrder = true,
            expectedNameContains = "MX Keys S",
            expectedPriceCents = 69900L,
            expectedDateEpochDay = LocalDate.of(2026, 11, 20).toEpochDay(),
            expectedCategoryName = "数码",
            dateIsCreateOnly = true,
        ),
        BenchmarkSample(
            id = "date_create_vs_pay",
            scenario = "同时含创建时间与付款时间",
            lines = listOf(
                OcrLine("订单详情", 60, 120, 240, 165),
                OcrLine("Apple官方旗舰店 >", 60, 240, 440, 285),
                OcrLine("Apple iPad Air 11英寸", 240, 320, 720, 365),
                OcrLine("实付款 ¥4,599.00", 60, 500, 480, 545),
                OcrLine("创建时间 2026-11-10 23:55:00", 60, 620, 660, 660),
                OcrLine("付款时间 2026-11-11 00:03:00", 60, 680, 660, 720),
            ),
            expectOrder = true,
            expectedNameContains = "iPad Air",
            expectedPriceCents = 459900L,
            expectedDateEpochDay = LocalDate.of(2026, 11, 11).toEpochDay(),
            expectedSpecs = setOf("11英寸"),
            expectedCategoryName = "数码",
        ),
    )

    private fun pct(num: Int, den: Int): String =
        if (den <= 0) "N/A" else String.format(Locale.US, "%.1f%% (%d/%d)", num * 100.0 / den, num, den)

    @Test
    fun measureBenchmarkMetrics() {
        val list = samples()
        var tp = 0
        var fp = 0
        var fn = 0

        var nameHit = 0
        var nameDen = 0

        var priceExact = 0
        var priceDen = 0

        var dateHit = 0
        var dateDen = 0

        var specTp = 0
        var specFp = 0
        var specFn = 0

        var catHit = 0
        var catDen = 0

        var autofilledFields = 0
        var possibleFields = 0

        for (s in list) {
            val draft = OrderScreenshotParser.parseLines(s.lines, imageHeight = s.imageHeight, todayEpochDay = today)
            val predictedOrder = draft.hasAnyField

            if (s.expectOrder && predictedOrder) tp++
            else if (!s.expectOrder && predictedOrder) fp++
            else if (s.expectOrder && !predictedOrder) fn++

            if (s.expectOrder) {
                if (!s.allowAmbiguousName && s.expectedNameContains != null) {
                    nameDen++
                    possibleFields++
                    if (draft.name != null) autofilledFields++
                    if (draft.name?.contains(s.expectedNameContains, ignoreCase = true) == true) {
                        nameHit++
                    }
                }
                if (s.expectedPriceCents != null) {
                    priceDen++
                    possibleFields++
                    if (draft.priceCents != null) autofilledFields++
                    if (draft.priceCents == s.expectedPriceCents) {
                        priceExact++
                    }
                }
                if (!s.allowMissingDate && !s.dateIsCreateOnly && s.expectedDateEpochDay != null) {
                    dateDen++
                    possibleFields++
                    if (draft.purchaseDateEpochDay != null) autofilledFields++
                    if (draft.purchaseDateEpochDay == s.expectedDateEpochDay) {
                        dateHit++
                    }
                }
                val predSpecs = draft.specTags.toSet()
                val matched = predSpecs.intersect(s.expectedSpecs)
                specTp += matched.size
                specFp += (predSpecs - s.expectedSpecs).size
                specFn += (s.expectedSpecs - predSpecs).size

                if (s.expectedCategoryName != null && s.expectedNameContains != null) {
                    catDen++
                    val catMatch = draft.name?.let { ItemAutoMatcher.match(it, defaultCategories) }
                    val catName = defaultCategories.firstOrNull { it.id == catMatch?.categoryId }?.name
                    val expectedCanon = com.dalean.everthing.domain.classification.CategoryTaxonomy.canonicalPrimaryName(s.expectedCategoryName)
                    if (catName != null && com.dalean.everthing.domain.classification.CategoryTaxonomy.canonicalPrimaryName(catName) == expectedCanon) catHit++
                }
            }
        }

        val orderPrecision = if (tp + fp > 0) tp.toDouble() / (tp + fp) else 0.0
        val orderRecall = if (tp + fn > 0) tp.toDouble() / (tp + fn) else 0.0
        val specPrecision = if (specTp + specFp > 0) specTp.toDouble() / (specTp + specFp) else 0.0
        val specRecall = if (specTp + specFn > 0) specTp.toDouble() / (specTp + specFn) else 0.0

        println("=== OCR BENCHMARK METRICS (${list.size} samples) ===")
        println("Order Precision : ${String.format(Locale.US, "%.1f%%", orderPrecision * 100)} (TP=$tp, FP=$fp)")
        println("Order Recall    : ${String.format(Locale.US, "%.1f%%", orderRecall * 100)} (TP=$tp, FN=$fn)")
        println("Name Accuracy   : ${pct(nameHit, nameDen)}")
        println("Price Exact     : ${pct(priceExact, priceDen)}")
        println("Date Accuracy   : ${pct(dateHit, dateDen)}")
        println("Spec Precision  : ${String.format(Locale.US, "%.1f%%", specPrecision * 100)} (TP=$specTp, FP=$specFp)")
        println("Spec Recall     : ${String.format(Locale.US, "%.1f%%", specRecall * 100)} (TP=$specTp, FN=$specFn)")
        println("Category Acc    : ${pct(catHit, catDen)}")
        println("Autofill Cover  : ${pct(autofilledFields, possibleFields)}")

        assertEquals(26, list.size)
    }
}
