package com.dalean.everthing.domain.classification

import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.ui.components.ItemIconCatalog

/**
 * Forward product classifier powered by [ProductSemanticParser].
 *
 * Guarantees:
 * - Accessories, cleaning tools, and replacement parts are classified by their `coreProduct`,
 *   NEVER by their `applicableObject` (e.g. 保温杯刷 -> 清洁工具, 迪卡侬脚撑 -> 骑行配件).
 * - Multi-category brand mentions alone never force a category.
 * - Unclear/truncated non-standard items return UNKNOWN (`shouldAutoClassify = false`).
 */
object ProductClassifier {

    private val iconGroupByKey: Map<String, String> =
        ItemIconCatalog.all.associate { it.key to it.group }

    private val iconToSubcategory: Map<String, String> = mapOf(
        "ic_iphone" to "手机", "ic_android" to "手机", "ic_phone_1" to "手机", "ic_phone_2" to "手机",
        "ic_phone_3" to "手机", "ic_phone_4" to "手机", "ic_phone_5" to "手机", "ic_phone_6" to "手机",
        "ic_laptop" to "电脑", "ic_desktop" to "电脑", "ic_mac_mini" to "电脑", "ic_mac_studio" to "电脑", "ic_pc_tower" to "电脑",
        "ic_gpu" to "电脑", "ic_ram" to "电脑",
        "ic_tablet" to "平板", "ic_stylus" to "平板", "ic_ereader" to "平板", "ic_monitor" to "显示器",
        "ic_earbuds" to "音频耳机", "ic_headphones" to "音频耳机", "ic_speaker" to "音频耳机", "ic_microphone" to "音频耳机", "ic_vinyl" to "音频耳机",
        "ic_smartwatch" to "腕表", "ic_watch_leather" to "腕表", "ic_watch_nylon" to "腕表",
        "ic_watch_sport" to "腕表", "ic_watch_lady" to "腕表", "ic_watch_black" to "腕表",
        "ic_fitness_band" to "腕表", "ic_band_silver" to "腕表",
        "ic_keyboard" to "键鼠外设", "ic_keyboard_2" to "键鼠外设", "ic_magic_keyboard" to "键鼠外设", "ic_mouse" to "键鼠外设",
        "ic_camera" to "摄影器材", "ic_polaroid" to "摄影器材", "ic_action_cam" to "摄影器材", "ic_drone" to "摄影器材",
        "ic_lens" to "摄影器材", "ic_tripod" to "摄影器材", "ic_camera_bag" to "摄影器材", "ic_camera_battery" to "摄影器材",
        "ic_handheld" to "游戏机", "ic_console" to "游戏机", "ic_projector" to "游戏机",
        "ic_storage" to "存储网络", "ic_usb_drive" to "存储网络", "ic_sd_card" to "存储网络", "ic_router" to "存储网络",
        "ic_charger" to "充电配件", "ic_cable" to "充电配件", "ic_powerbank" to "充电配件",
        "ic_dock" to "数码配件", "ic_airtag" to "数码配件",
        "ic_fridge" to "大家电", "ic_washer" to "大家电", "ic_ac" to "大家电", "ic_tv" to "大家电",
        "ic_robot_vacuum" to "清洁家电", "ic_vacuum" to "清洁家电",
        "ic_air_purifier" to "环境家电", "ic_humidifier" to "环境家电",
        "ic_coffee_machine" to "厨房家电", "ic_kettle" to "厨房家电", "ic_rice_cooker" to "厨房家电", "ic_oven" to "厨房家电",
        "ic_water_dispenser" to "厨房家电", "ic_kitchen_app" to "厨房家电",
        "ic_hairdryer" to "个护电器", "ic_hair_styler" to "个护电器", "ic_toothbrush" to "个护电器",
        "ic_shaver" to "个护电器", "ic_beauty_device" to "个护电器",
        "ic_ergo_chair" to "家具", "ic_desk" to "家具", "ic_sofa" to "家具", "ic_mattress" to "床品",
        "ic_lamp" to "灯具", "ic_thermos" to "杯具", "ic_mug" to "杯具", "ic_umbrella" to "日用小件", "ic_pet_feeder" to "宠物用品",
        "ic_coat" to "外套", "ic_down_jacket" to "外套", "ic_tshirt" to "上装", "ic_pants" to "下装",
        "ic_sneaker" to "鞋靴", "ic_canvas_shoes" to "鞋靴", "ic_heels" to "鞋靴",
        "ic_hat" to "服饰配饰", "ic_belt" to "服饰配饰", "ic_backpack" to "箱包", "ic_tote_bag" to "箱包",
        "ic_wallet" to "箱包", "ic_luggage" to "行李箱", "ic_hiking_pack" to "箱包",
        "ic_sunglasses" to "眼镜", "ic_glasses" to "眼镜",
        "ic_watch_mech" to "腕表", "ic_ring" to "首饰", "ic_necklace" to "首饰", "ic_bracelet" to "首饰", "ic_earrings" to "首饰",
        "ic_car" to "汽车", "ic_motorcycle" to "两轮电摩", "ic_ebike" to "两轮电摩", "ic_scooter" to "两轮电摩",
        "ic_road_bike" to "自行车", "ic_mtb_bike" to "自行车", "ic_folding_bike" to "自行车", "ic_helmet" to "出行护具",
        "ic_tent" to "露营装备", "ic_camp_chair" to "露营装备", "ic_racket" to "球拍球类",
        "ic_ski" to "滑雪滑板", "ic_skateboard" to "滑雪滑板", "ic_dumbbell" to "健身器材", "ic_massage_gun" to "健身器材",
        "ic_perfume" to "香水", "ic_lipstick" to "彩妆", "ic_cushion" to "彩妆", "ic_eyeshadow" to "彩妆",
        "ic_makeup_brush" to "美妆工具", "ic_cream" to "护肤", "ic_serum" to "护肤",
        "ic_guitar" to "乐器", "ic_lego" to "潮玩模型", "ic_figurine" to "潮玩模型",
        "ic_book" to "书籍文具", "ic_fountain_pen" to "书籍文具", "ic_gift_box" to "礼盒礼品",
    )

    private const val MIN_AUTO_SCORE = 120
    private const val MIN_AUTO_MARGIN = 15

    fun subcategoryForIconKey(iconKey: String?): String? {
        val normalized = ItemIconCatalog.resolveKeyOrNull(iconKey) ?: return null
        if (normalized == "ic_default_box") return null
        return iconToSubcategory[normalized]
    }

    fun classify(itemName: String): ProductClassification {
        val trimmed = itemName.trim()
        if (trimmed.isEmpty()) {
            return ProductClassification(
                entities = ProductEntities(),
                candidates = emptyList(),
                best = null,
                margin = 0,
                confidence = 0f,
                isAmbiguous = false,
                shouldAutoClassify = false,
                reason = "empty_name",
            )
        }

        val semantics = ProductSemanticParser.parse(trimmed)

        // 1. High-confidence semantic head-noun result (accessories / cleaning tools / storage cards)
        if (semantics.primaryCategoryHint != null && semantics.coreProduct != null) {
            val icon = semantics.iconKeyHint ?: "ic_default_box"
            val cand = ClassificationCandidate(
                primaryCategory = semantics.primaryCategoryHint,
                subcategory = semantics.subcategoryHint,
                iconKey = icon,
                score = semantics.coreConfidence,
                reasons = buildList {
                    add("coreProduct=${semantics.coreProduct}")
                    if (semantics.relation != ProductRelation.NONE) add("relation=${semantics.relation}")
                    if (semantics.applicableObject != null) add("applicableTo=${semantics.applicableObject}")
                },
            )
            return ProductClassification(
                entities = ProductEntities(
                    brand = semantics.brand,
                    series = semantics.series,
                    model = semantics.model,
                    productType = semantics.productType,
                    matchedProductIconKey = icon,
                    productTypeScore = semantics.coreConfidence,
                ),
                candidates = listOf(cand),
                best = cand,
                margin = cand.score,
                confidence = 0.92f,
                isAmbiguous = false,
                shouldAutoClassify = true,
                reason = cand.reasons.joinToString("+"),
            )
        }

        // 2. Explicit applicability prefix with unknown accessory head noun -> UNKNOWN (never classify as host!)
        if (semantics.relation == ProductRelation.APPLICABLE_TO && semantics.coreProduct == null) {
            return ProductClassification(
                entities = ProductEntities(),
                candidates = emptyList(),
                best = null,
                margin = 0,
                confidence = 0f,
                isAmbiguous = true,
                shouldAutoClassify = false,
                reason = "unknown_accessory_for(${semantics.applicableObject ?: ""})",
            )
        }

        // 3. General entity-based forward classification
        val entities = ProductEntityExtractor.extract(trimmed)
        val rawCandidates = mutableListOf<ClassificationCandidate>()

        if (entities.matchedProductIconKey != null) {
            val icon = entities.matchedProductIconKey
            val group = iconGroupByKey[icon] ?: "其他"
            rawCandidates.add(
                ClassificationCandidate(
                    primaryCategory = group,
                    subcategory = iconToSubcategory[icon],
                    iconKey = icon,
                    score = entities.productTypeScore,
                    reasons = listOf("productType=${entities.productType}"),
                )
            )
        }

        if (entities.matchedSeriesIconKey != null) {
            val icon = entities.matchedSeriesIconKey
            val group = iconGroupByKey[icon] ?: "其他"
            rawCandidates.add(
                ClassificationCandidate(
                    primaryCategory = group,
                    subcategory = iconToSubcategory[icon],
                    iconKey = icon,
                    score = entities.seriesScore,
                    reasons = listOf("series=${entities.series}"),
                )
            )
        }

        if (entities.matchedBrandIconKey != null) {
            val icon = entities.matchedBrandIconKey
            val group = iconGroupByKey[icon] ?: "其他"
            val hasModelNumber = entities.model?.any { it.isDigit() } == true
            val score = when {
                entities.brandIsExclusive -> entities.brandScore + 40
                hasModelNumber -> entities.brandScore + 30
                else -> entities.brandScore - 30
            }
            rawCandidates.add(
                ClassificationCandidate(
                    primaryCategory = group,
                    subcategory = iconToSubcategory[icon],
                    iconKey = icon,
                    score = score,
                    reasons = buildList {
                        add("brand=${entities.brand}")
                        if (entities.brandIsExclusive) add("exclusive")
                        if (hasModelNumber) add("with_model=${entities.model}")
                    },
                )
            )
        }

        if (rawCandidates.isEmpty()) {
            return ProductClassification(
                entities = entities,
                candidates = emptyList(),
                best = null,
                margin = 0,
                confidence = 0f,
                isAmbiguous = false,
                shouldAutoClassify = false,
                reason = "UNKNOWN",
            )
        }

        val merged = rawCandidates
            .groupBy { it.primaryCategory to it.iconKey }
            .map { (_, group) ->
                val top = group.maxBy { it.score }
                top.copy(reasons = group.flatMap { it.reasons }.distinct())
            }
            .sortedByDescending { it.score }

        val best = merged.first()
        val second = merged.getOrNull(1)
        val margin = if (second != null) best.score - second.score else best.score

        val hasCategoryConflict = second != null &&
            second.primaryCategory != best.primaryCategory &&
            margin < MIN_AUTO_MARGIN

        val confidence = when {
            best.score >= 900 -> 0.94f
            best.score >= 500 -> 0.84f
            best.score >= 160 -> 0.76f
            best.score >= MIN_AUTO_SCORE -> 0.70f
            else -> 0.35f
        }.let { if (hasCategoryConflict) (it - 0.30f).coerceAtLeast(0.2f) else it }

        val shouldAuto = best.score >= MIN_AUTO_SCORE && !hasCategoryConflict
        val reason = when {
            hasCategoryConflict -> "category_conflict(margin=$margin)"
            best.score < MIN_AUTO_SCORE -> "low_score(${best.score})"
            else -> best.reasons.joinToString("+")
        }

        return ProductClassification(
            entities = entities,
            candidates = merged,
            best = best,
            margin = margin,
            confidence = confidence,
            isAmbiguous = hasCategoryConflict,
            shouldAutoClassify = shouldAuto,
            reason = reason,
        )
    }

    fun resolveCategoryId(
        groupName: String,
        categories: List<CategoryEntity>,
        subcategory: String? = null,
    ): Long? {
        if (categories.isEmpty()) return null
        val canonical = CategoryTaxonomy.canonicalPrimaryName(groupName)
        categories.firstOrNull { it.name == groupName }?.let { return it.id }
        categories.firstOrNull { CategoryTaxonomy.canonicalPrimaryName(it.name) == canonical }?.let { return it.id }
        val cleanSub = subcategory?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanSub != null) {
            categories.firstOrNull { cleanSub in CategoryTaxonomy.presetsFor(it) }?.let { return it.id }
        }
        categories.firstOrNull { it.name.contains(groupName) || groupName.contains(it.name) }
            ?.let { return it.id }
        return null
    }
}
