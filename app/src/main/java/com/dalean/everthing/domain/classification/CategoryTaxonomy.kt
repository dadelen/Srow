package com.dalean.everthing.domain.classification

import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.SpecTagCodec

/**
 * Single source of truth for the 8 mutually-exclusive primary categories
 * and their standard second-level subcategories.
 */
object CategoryTaxonomy {

    const val DIGITAL = "数码电子"
    const val APPLIANCE = "家用电器"
    const val HOME = "家居生活"
    const val FASHION = "服饰鞋包"
    const val MOBILITY = "交通出行"
    const val OUTDOOR = "运动户外"
    const val BEAUTY = "美妆护肤"
    const val INTEREST = "兴趣"
    const val OTHER = "其他"

    val groups: List<Pair<String, List<String>>> = listOf(
        DIGITAL to listOf(
            "手机", "电脑", "平板", "显示器", "音频耳机",
            "键鼠外设", "摄影器材", "游戏机", "存储网络", "充电配件", "数码配件",
        ),
        APPLIANCE to listOf(
            "大家电", "厨房家电", "清洁家电", "环境家电", "个护电器",
        ),
        HOME to listOf(
            "家具", "灯具", "床品", "杯具", "清洁工具", "日用小件", "宠物用品",
        ),
        FASHION to listOf(
            "外套", "上装", "下装", "鞋靴", "箱包", "行李箱", "眼镜", "腕表", "首饰", "服饰配饰",
        ),
        MOBILITY to listOf(
            "汽车", "两轮电摩", "出行护具",
        ),
        OUTDOOR to listOf(
            "自行车", "骑行配件", "露营装备", "球拍球类", "滑雪滑板", "健身器材",
        ),
        BEAUTY to listOf(
            "护肤", "彩妆", "香水", "美妆工具",
        ),
        INTEREST to listOf(
            "乐器", "潮玩模型", "书籍文具",
        ),
        OTHER to listOf(
            "礼盒礼品", "其他",
        ),
    )

    private val presetsByPrimary: Map<String, List<String>> = groups.toMap()

    private val primaryBySubcategory: Map<String, String> = groups
        .flatMap { (primary, subs) -> subs.map { it to primary } }
        .toMap()

    private val legacyPrimaryAliases: Map<String, String> = mapOf(
        "数码" to DIGITAL,
        "影音摄影" to DIGITAL,
        "影音游戏" to DIGITAL,
        "摄影" to DIGITAL,
        "家电" to APPLIANCE,
        "家居日用" to HOME,
        "家居" to HOME,
        "日用个护" to HOME,
        "服饰箱包" to FASHION,
        "衣物" to FASHION,
        "鞋服" to FASHION,
        "箱包" to FASHION,
        "出行骑行" to MOBILITY,
        "出行" to MOBILITY,
        "爱车" to MOBILITY,
        "美妆配饰" to BEAUTY,
        "配饰美妆" to BEAUTY,
        "兴趣其他" to INTEREST,
        "爱好" to INTEREST,
    )

    val warrantyPrimaryCategories: Set<String> = setOf(
        DIGITAL, APPLIANCE, "数码", "影音摄影", "影音游戏", "摄影", "家电",
    )

    fun canonicalPrimaryName(name: String): String = legacyPrimaryAliases[name] ?: name

    fun presetsFor(categoryName: String): List<String> {
        return presetsByPrimary[categoryName]
            ?: presetsByPrimary[canonicalPrimaryName(categoryName)]
            ?: emptyList()
    }

    fun presetsFor(category: CategoryEntity): List<String> {
        val custom = category.subcategories
        if (custom != null) {
            return SpecTagCodec.decode(custom)
        }
        return presetsFor(category.name)
    }

    fun primaryCategoryForSubcategory(subcategory: String): String? =
        primaryBySubcategory[subcategory]

    fun isWarrantyCategory(categoryName: String): Boolean {
        val canonical = canonicalPrimaryName(categoryName)
        return canonical == DIGITAL || canonical == APPLIANCE
    }

    fun formatLabel(categoryName: String, subcategory: String?): String {
        val sub = subcategory?.trim().orEmpty()
        return if (sub.isNotEmpty()) "$categoryName · $sub" else categoryName
    }
}
