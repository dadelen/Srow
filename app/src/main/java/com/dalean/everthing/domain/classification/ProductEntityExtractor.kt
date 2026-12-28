package com.dalean.everthing.domain.classification

/**
 * Shared, independent entity extractor for both OCR name normalization and
 * forward product classification.
 *
 * Separates four orthogonal attributes:
 * - brand       (e.g. "索尼", "Apple", "小米")
 * - series      (e.g. "iPhone", "MacBook", "Osmo Pocket", "WH-1000XM")
 * - model       (e.g. "16 Pro Max", "M4", "3", "V12", "15 Ultra")
 * - productType (e.g. "手写笔", "吸尘器", "冲锋衣", "公路车")
 */
object ProductEntityExtractor {

    internal data class BrandSpec(
        val canonical: String,
        val aliases: List<String>,
        val fallbackIconKey: String,
        val exclusive: Boolean,
    )

    internal data class SeriesSpec(
        val canonical: String,
        val pattern: Regex,
        val iconKey: String,
        val defaultBrand: String? = null,
    )

    internal data class ProductTypeRule(
        val iconKey: String,
        val label: String,
        val keywords: List<String>,
        val baseScore: Int,
    )

    internal val brandSpecs: List<BrandSpec> = listOf(
        // Exclusive or strongly single-category brands
        BrandSpec("祖玛珑", listOf("祖玛珑", "jo malone"), "ic_perfume", exclusive = true),
        BrandSpec("蒂普提克", listOf("蒂普提克", "diptyque"), "ic_perfume", exclusive = true),
        BrandSpec("拜里朵", listOf("拜里朵", "byredo"), "ic_perfume", exclusive = true),
        BrandSpec("潘海利根", listOf("潘海利根", "penhaligon"), "ic_perfume", exclusive = true),
        BrandSpec("帕尔马", listOf("帕尔马"), "ic_perfume", exclusive = true),
        BrandSpec("欧珑", listOf("欧珑"), "ic_perfume", exclusive = true),
        BrandSpec("兰蔻", listOf("兰蔻", "lancome"), "ic_cream", exclusive = true),
        BrandSpec("雅诗兰黛", listOf("雅诗兰黛", "estee lauder"), "ic_cream", exclusive = true),
        BrandSpec("海蓝之谜", listOf("海蓝之谜", "lamer", "la mer"), "ic_cream", exclusive = true),
        BrandSpec("赫莲娜", listOf("赫莲娜", "helena"), "ic_cream", exclusive = true),
        BrandSpec("修丽可", listOf("修丽可", "skinceuticals"), "ic_cream", exclusive = true),
        BrandSpec("SK-II", listOf("sk2", "sk-ii", "sk-2"), "ic_cream", exclusive = true),
        BrandSpec("资生堂", listOf("资生堂", "shiseido"), "ic_cream", exclusive = true),
        BrandSpec("娇韵诗", listOf("娇韵诗", "clarins"), "ic_cream", exclusive = true),
        BrandSpec("科颜氏", listOf("科颜氏", "kiehl"), "ic_cream", exclusive = true),
        BrandSpec("CPB", listOf("cpb"), "ic_cream", exclusive = true),
        BrandSpec("迪奥", listOf("迪奥", "dior"), "ic_perfume", exclusive = true),
        BrandSpec("YSL", listOf("圣罗兰", "ysl"), "ic_perfume", exclusive = true),
        BrandSpec("阿玛尼", listOf("阿玛尼", "armani"), "ic_perfume", exclusive = true),
        BrandSpec("捷安特", listOf("捷安特", "giant"), "ic_road_bike", exclusive = true),
        BrandSpec("美利达", listOf("美利达", "merida"), "ic_road_bike", exclusive = true),
        BrandSpec("闪电", listOf("specialized"), "ic_road_bike", exclusive = true),
        BrandSpec("崔克", listOf("崔克", "trek"), "ic_road_bike", exclusive = true),
        BrandSpec("喜德盛", listOf("喜德盛"), "ic_road_bike", exclusive = true),
        BrandSpec("瑞豹", listOf("瑞豹"), "ic_road_bike", exclusive = true),
        BrandSpec("始祖鸟", listOf("始祖鸟", "arcteryx", "arc'teryx"), "ic_coat", exclusive = true),
        BrandSpec("北面", listOf("北面", "the north face", "tnf"), "ic_coat", exclusive = true),
        BrandSpec("凯乐石", listOf("凯乐石", "kailas"), "ic_coat", exclusive = true),
        BrandSpec("可隆", listOf("可隆", "kolon"), "ic_coat", exclusive = true),
        BrandSpec("伯希和", listOf("伯希和"), "ic_coat", exclusive = true),
        BrandSpec("猛犸象", listOf("猛犸象", "mammut"), "ic_coat", exclusive = true),
        BrandSpec("巴塔哥尼亚", listOf("巴塔哥尼亚", "patagonia"), "ic_coat", exclusive = true),
        BrandSpec("耐克", listOf("耐克", "nike"), "ic_sneaker", exclusive = true),
        BrandSpec("阿迪达斯", listOf("阿迪达斯", "阿迪", "adidas"), "ic_sneaker", exclusive = true),
        BrandSpec("亚瑟士", listOf("亚瑟士", "asics"), "ic_sneaker", exclusive = true),
        BrandSpec("索康尼", listOf("索康尼", "saucony"), "ic_sneaker", exclusive = true),
        BrandSpec("HOKA", listOf("hoka"), "ic_sneaker", exclusive = true),
        BrandSpec("New Balance", listOf("new balance"), "ic_sneaker", exclusive = true),
        BrandSpec("萨洛蒙", listOf("萨洛蒙", "salomon"), "ic_sneaker", exclusive = true),
        BrandSpec("昂跑", listOf("昂跑", "on running"), "ic_sneaker", exclusive = true),
        BrandSpec("Vans", listOf("vans"), "ic_canvas_shoes", exclusive = true),
        BrandSpec("匡威", listOf("匡威", "converse"), "ic_canvas_shoes", exclusive = true),
        BrandSpec("爱马仕", listOf("爱马仕", "hermes"), "ic_tote_bag", exclusive = true),
        BrandSpec("古驰", listOf("古驰", "gucci"), "ic_tote_bag", exclusive = true),
        BrandSpec("普拉达", listOf("普拉达", "prada"), "ic_tote_bag", exclusive = true),
        BrandSpec("香奈儿", listOf("香奈儿", "chanel"), "ic_tote_bag", exclusive = true),
        BrandSpec("Coach", listOf("coach", "蔻驰"), "ic_tote_bag", exclusive = true),
        BrandSpec("珑骧", listOf("珑骧", "longchamp"), "ic_tote_bag", exclusive = true),
        BrandSpec("Celine", listOf("celine"), "ic_tote_bag", exclusive = true),
        BrandSpec("路易威登", listOf("路易威登", "louis vuitton"), "ic_tote_bag", exclusive = true),
        BrandSpec("大疆", listOf("大疆", "dji"), "ic_drone", exclusive = true),
        BrandSpec("佳能", listOf("佳能", "canon"), "ic_camera", exclusive = true),
        BrandSpec("富士", listOf("富士", "fujifilm", "fuji"), "ic_camera", exclusive = true),
        BrandSpec("尼康", listOf("尼康", "nikon"), "ic_camera", exclusive = true),
        BrandSpec("徕卡", listOf("徕卡", "leica"), "ic_camera", exclusive = true),
        BrandSpec("理光", listOf("理光", "ricoh"), "ic_camera", exclusive = true),
        BrandSpec("哈苏", listOf("哈苏", "hasselblad"), "ic_camera", exclusive = true),
        BrandSpec("松下", listOf("松下", "lumix"), "ic_camera", exclusive = false),
        BrandSpec("适马", listOf("适马", "sigma"), "ic_lens", exclusive = true),
        BrandSpec("腾龙", listOf("腾龙", "tamron"), "ic_lens", exclusive = true),
        BrandSpec("任天堂", listOf("任天堂", "nintendo"), "ic_handheld", exclusive = true),
        BrandSpec("罗技", listOf("罗技", "logitech"), "ic_mouse", exclusive = true),
        BrandSpec("雷蛇", listOf("雷蛇", "razer"), "ic_mouse", exclusive = false),
        BrandSpec("雷柏", listOf("雷柏"), "ic_mouse", exclusive = false),
        BrandSpec("Bose", listOf("bose"), "ic_headphones", exclusive = true),
        BrandSpec("Marshall", listOf("marshall", "马歇尔"), "ic_speaker", exclusive = true),
        BrandSpec("戴森", listOf("戴森", "dyson"), "ic_hairdryer", exclusive = false),
        BrandSpec("徕芬", listOf("徕芬", "laifen"), "ic_hairdryer", exclusive = true),
        BrandSpec("博朗", listOf("博朗", "braun"), "ic_shaver", exclusive = true),
        BrandSpec("石头", listOf("石头", "roborock"), "ic_robot_vacuum", exclusive = false),
        BrandSpec("追觅", listOf("追觅", "dreame"), "ic_robot_vacuum", exclusive = false),
        BrandSpec("科沃斯", listOf("科沃斯", "ecovacs"), "ic_robot_vacuum", exclusive = true),
        BrandSpec("云鲸", listOf("云鲸", "narwal"), "ic_robot_vacuum", exclusive = true),
        BrandSpec("佳明", listOf("佳明", "garmin"), "ic_smartwatch", exclusive = true),
        BrandSpec("九号", listOf("九号", "ninebot"), "ic_ebike", exclusive = true),

        // Multi-category brands (require productType or series+model for confident classification)
        BrandSpec("苹果", listOf("苹果", "apple"), "ic_iphone", exclusive = false),
        BrandSpec("索尼", listOf("索尼", "sony"), "ic_camera", exclusive = false),
        BrandSpec("华为", listOf("华为", "huawei"), "ic_android", exclusive = false),
        BrandSpec("小米", listOf("小米", "xiaomi"), "ic_phone_6", exclusive = false),
        BrandSpec("红米", listOf("红米", "redmi"), "ic_phone_6", exclusive = false),
        BrandSpec("荣耀", listOf("荣耀", "honor"), "ic_android", exclusive = false),
        BrandSpec("一加", listOf("一加", "oneplus"), "ic_android", exclusive = false),
        BrandSpec("OPPO", listOf("oppo"), "ic_phone_4", exclusive = false),
        BrandSpec("vivo", listOf("vivo"), "ic_phone_3", exclusive = false),
        BrandSpec("iQOO", listOf("iqoo"), "ic_android", exclusive = false),
        BrandSpec("三星", listOf("三星", "samsung"), "ic_phone_2", exclusive = false),
        BrandSpec("魅族", listOf("魅族", "meizu"), "ic_phone_5", exclusive = false),
        BrandSpec("努比亚", listOf("努比亚", "nubia"), "ic_android", exclusive = false),
        BrandSpec("真我", listOf("真我", "realme"), "ic_android", exclusive = false),
        BrandSpec("Google", listOf("pixel"), "ic_android", exclusive = false),
        BrandSpec("联想", listOf("联想", "lenovo"), "ic_laptop", exclusive = false),
        BrandSpec("华硕", listOf("华硕", "asus"), "ic_laptop", exclusive = false),
        BrandSpec("明基", listOf("明基", "benq"), "ic_monitor", exclusive = false),
        BrandSpec("绿联", listOf("绿联", "ugreen"), "ic_dock", exclusive = false),
        BrandSpec("安克", listOf("安克", "anker"), "ic_charger", exclusive = false),
        BrandSpec("酷态科", listOf("酷态科", "cuktech"), "ic_powerbank", exclusive = false),
        BrandSpec("倍思", listOf("倍思", "baseus"), "ic_charger", exclusive = false),
        BrandSpec("飞利浦", listOf("飞利浦", "philips"), "ic_shaver", exclusive = false),
        BrandSpec("安踏", listOf("安踏", "anta"), "ic_sneaker", exclusive = false),
        BrandSpec("李宁", listOf("李宁", "li-ning"), "ic_sneaker", exclusive = false),
        BrandSpec("优衣库", listOf("优衣库", "uniqlo"), "ic_coat", exclusive = false),
        BrandSpec("Lululemon", listOf("lululemon"), "ic_coat", exclusive = false),
        BrandSpec("迪卡侬", listOf("迪卡侬", "decathlon"), "ic_road_bike", exclusive = false),
    )

    internal val seriesSpecs: List<SeriesSpec> = listOf(
        // Apple
        SeriesSpec("Apple Pencil", Regex("""\bApple\s*Pencil\b""", RegexOption.IGNORE_CASE), "ic_stylus", "苹果"),
        SeriesSpec("iPhone", Regex("""\biPhone\b""", RegexOption.IGNORE_CASE), "ic_iphone", "苹果"),
        SeriesSpec("iPad", Regex("""\biPad\b""", RegexOption.IGNORE_CASE), "ic_tablet", "苹果"),
        SeriesSpec("MacBook", Regex("""\bMacBook\b""", RegexOption.IGNORE_CASE), "ic_laptop", "苹果"),
        SeriesSpec("Mac mini", Regex("""\bMac\s*mini\b""", RegexOption.IGNORE_CASE), "ic_mac_mini", "苹果"),
        SeriesSpec("Mac Studio", Regex("""\bMac\s*Studio\b""", RegexOption.IGNORE_CASE), "ic_mac_studio", "苹果"),
        SeriesSpec("iMac", Regex("""\biMac\b""", RegexOption.IGNORE_CASE), "ic_desktop", "苹果"),
        SeriesSpec("AirPods Max", Regex("""\bAirPods\s*Max\b""", RegexOption.IGNORE_CASE), "ic_headphones", "苹果"),
        SeriesSpec("AirPods", Regex("""\bAirPods\b""", RegexOption.IGNORE_CASE), "ic_earbuds", "苹果"),
        SeriesSpec("Apple Watch", Regex("""\bApple\s*Watch\b|\biWatch\b""", RegexOption.IGNORE_CASE), "ic_smartwatch", "苹果"),
        SeriesSpec("AirTag", Regex("""\bAirTag\b""", RegexOption.IGNORE_CASE), "ic_airtag", "苹果"),
        SeriesSpec("HomePod", Regex("""\bHomePod\b""", RegexOption.IGNORE_CASE), "ic_speaker", "苹果"),
        SeriesSpec("Studio Display", Regex("""\bStudio\s*Display\b""", RegexOption.IGNORE_CASE), "ic_monitor", "苹果"),
        SeriesSpec("Magic Keyboard", Regex("""\bMagic\s*Keyboard\b|妙控键盘""", RegexOption.IGNORE_CASE), "ic_magic_keyboard", "苹果"),

        // DJI / Action / Camera
        SeriesSpec("Osmo Pocket", Regex("""\bOsmo\s*Pocket\b""", RegexOption.IGNORE_CASE), "ic_action_cam", "大疆"),
        SeriesSpec("Osmo Action", Regex("""\bOsmo\s*Action\b""", RegexOption.IGNORE_CASE), "ic_action_cam", "大疆"),
        SeriesSpec("Pocket", Regex("""\bPocket\s*\d\b""", RegexOption.IGNORE_CASE), "ic_action_cam", "大疆"),
        SeriesSpec("Mavic", Regex("""\bMavic\b|\bDJI\s*Mini\b|\bDJI\s*Air\b|\bDJI\s*Avata\b""", RegexOption.IGNORE_CASE), "ic_drone", "大疆"),
        SeriesSpec("DJI Mic", Regex("""\bDJI\s*Mic\b""", RegexOption.IGNORE_CASE), "ic_microphone", "大疆"),
        SeriesSpec("Insta360", Regex("""\bInsta360\b|影石""", RegexOption.IGNORE_CASE), "ic_action_cam"),
        SeriesSpec("GoPro", Regex("""\bGoPro\b""", RegexOption.IGNORE_CASE), "ic_action_cam"),
        SeriesSpec("X100VI", Regex("""\bX100VI\b|\bXT5\b|\bX-T5\b|\bX-S20\b""", RegexOption.IGNORE_CASE), "ic_camera", "富士"),
        SeriesSpec("A7M4", Regex("""\bA7M4\b|\bA7C2\b|\bA7R5\b|\bZV-E10\b""", RegexOption.IGNORE_CASE), "ic_camera", "索尼"),
        SeriesSpec("GR3", Regex("""\bGR3x?\b|理光\s*GR""", RegexOption.IGNORE_CASE), "ic_camera", "理光"),

        // Audio / Gaming / Peripherals
        SeriesSpec("WH-1000XM", Regex("""\bWH-?1000XM\d?\b""", RegexOption.IGNORE_CASE), "ic_headphones", "索尼"),
        SeriesSpec("WF-1000XM", Regex("""\bWF-?1000XM\d?\b""", RegexOption.IGNORE_CASE), "ic_earbuds", "索尼"),
        SeriesSpec("FreeBuds", Regex("""\bFreeBuds\b""", RegexOption.IGNORE_CASE), "ic_earbuds", "华为"),
        SeriesSpec("Bose QC", Regex("""\bBose\s*QC\b|\bQuietComfort\b""", RegexOption.IGNORE_CASE), "ic_headphones", "Bose"),
        SeriesSpec("Switch", Regex("""\bSwitch\b""", RegexOption.IGNORE_CASE), "ic_handheld", "任天堂"),
        SeriesSpec("Steam Deck", Regex("""\bSteam\s*Deck\b""", RegexOption.IGNORE_CASE), "ic_handheld"),
        SeriesSpec("PS5", Regex("""\bPS[45]\b|\bPlayStation\b""", RegexOption.IGNORE_CASE), "ic_console", "索尼"),
        SeriesSpec("Xbox", Regex("""\bXbox\b""", RegexOption.IGNORE_CASE), "ic_console"),
        SeriesSpec("Kindle", Regex("""\bKindle\b|\bKobo\b|\bBOOX\b""", RegexOption.IGNORE_CASE), "ic_ereader"),
        SeriesSpec("ThinkPad", Regex("""\bThinkPad\b""", RegexOption.IGNORE_CASE), "ic_laptop", "联想"),
        SeriesSpec("Surface Pro", Regex("""\bSurface\s*Pro\b""", RegexOption.IGNORE_CASE), "ic_tablet"),
        SeriesSpec("Surface Laptop", Regex("""\bSurface\s*Laptop\b""", RegexOption.IGNORE_CASE), "ic_laptop"),
        SeriesSpec("MateBook", Regex("""\bMateBook\b""", RegexOption.IGNORE_CASE), "ic_laptop", "华为"),
        SeriesSpec("MatePad", Regex("""\bMatePad\b""", RegexOption.IGNORE_CASE), "ic_tablet", "华为"),
        SeriesSpec("MX Master", Regex("""\bMX\s*Master\b""", RegexOption.IGNORE_CASE), "ic_mouse", "罗技"),
        SeriesSpec("MX Keys", Regex("""\bMX\s*Keys\b""", RegexOption.IGNORE_CASE), "ic_keyboard", "罗技"),
        SeriesSpec("Keychron", Regex("""\bKeychron\b""", RegexOption.IGNORE_CASE), "ic_keyboard"),
        SeriesSpec("HHKB", Regex("""\bHHKB\b""", RegexOption.IGNORE_CASE), "ic_keyboard"),
        SeriesSpec("Galaxy Tab", Regex("""\bGalaxy\s*Tab\b""", RegexOption.IGNORE_CASE), "ic_tablet", "三星"),
        SeriesSpec("Galaxy", Regex("""\bGalaxy\b""", RegexOption.IGNORE_CASE), "ic_phone_2", "三星"),
        SeriesSpec("Pixel", Regex("""\bPixel\b""", RegexOption.IGNORE_CASE), "ic_android", "Google"),
        SeriesSpec("Airwrap", Regex("""\bAirwrap\b""", RegexOption.IGNORE_CASE), "ic_hair_styler", "戴森"),
        SeriesSpec("Dunk", Regex("""\bDunk\b""", RegexOption.IGNORE_CASE), "ic_sneaker", "耐克"),
        SeriesSpec("Van Rysel", Regex("""\bVan\s*Rysel\b""", RegexOption.IGNORE_CASE), "ic_road_bike", "迪卡侬"),
    )

    internal val productTypeRules: List<ProductTypeRule> = listOf(
        // Exact compound types (1000)
        ProductTypeRule("ic_stylus", "手写笔", listOf("手写笔", "电容笔", "触控笔", "华为笔", "m-pencil", "spen", "s pen"), 1000),
        ProductTypeRule("ic_tablet", "平板电脑", listOf("平板电脑", "小米平板", "华为平板"), 1000),
        ProductTypeRule("ic_laptop", "笔记本电脑", listOf("笔记本电脑", "轻薄本", "游戏本", "拯救者", "小新pro", "rog幻"), 1000),
        ProductTypeRule("ic_mac_mini", "迷你主机", listOf("迷你主机"), 1000),
        ProductTypeRule("ic_pc_tower", "台式主机", listOf("台式主机", "台式机", "电脑主机", "机箱", "组装机"), 1000),
        ProductTypeRule("ic_monitor", "显示器", listOf("显示器", "带鱼屏", "电竞屏", "4k屏"), 1000),
        ProductTypeRule("ic_desktop", "台式电脑", listOf("台式电脑", "一体机"), 1000),
        ProductTypeRule("ic_iphone", "苹果手机", listOf("苹果手机"), 1000),
        ProductTypeRule("ic_airtag", "防丢器", listOf("防丢器", "定位器", "追踪器", "huawei tag", "华为tag", "smarttag"), 1000),
        ProductTypeRule("ic_smartwatch", "智能手表", listOf("智能手表", "电话手表", "huawei watch", "华为手表"), 1000),
        ProductTypeRule("ic_fitness_band", "运动手环", listOf("小米手环", "华为手环", "运动手环", "智能手环", "fitbit", "mi band"), 1000),
        ProductTypeRule("ic_earbuds", "蓝牙耳机", listOf("入耳式耳机", "入耳耳机", "蓝牙耳机", "无线耳机", "tws"), 1000),
        ProductTypeRule("ic_headphones", "头戴式耳机", listOf("头戴式耳机", "头戴耳机", "降噪耳机", "监听耳机", "大耳"), 1000),
        ProductTypeRule("ic_ereader", "电子书阅读器", listOf("电子书阅读器", "电纸书", "墨水屏", "文石", "掌阅", "汉王"), 1000),
        ProductTypeRule("ic_magic_keyboard", "薄膜键盘", listOf("苹果键盘", "薄膜键盘"), 1000),
        ProductTypeRule("ic_keyboard_2", "客制化键盘", listOf("客制化键盘", "旋钮键盘"), 1000),
        ProductTypeRule("ic_keyboard", "机械键盘", listOf("机械键盘", "静电容键盘", "蓝牙键盘", "无线键盘"), 1000),
        ProductTypeRule("ic_mouse", "鼠标", listOf("妙控鼠标", "无线鼠标", "游戏鼠标", "人体工学鼠标", "gpw", "狗屁王"), 1000),
        ProductTypeRule("ic_charger", "充电头", listOf("氮化镓", "快充头", "充电头", "电源适配器", "桌面充电站", "手机充电器"), 1000),
        ProductTypeRule("ic_cable", "数据线", listOf("数据线", "充电线", "雷电线", "type-c线", "c2c", "c转c", "编织线"), 1000),
        ProductTypeRule("ic_powerbank", "充电宝", listOf("充电宝", "移动电源", "磁吸充电宝", "powerbank"), 1000),
        ProductTypeRule("ic_storage", "存储设备", listOf("群晖", "威联通", "极空间", "绿联nas", "移动固态硬盘", "移动硬盘", "固态硬盘", "机械硬盘", "nas"), 1000),
        ProductTypeRule("ic_usb_drive", "U盘", listOf("u盘", "优盘", "闪存盘", "usb盘"), 1000),
        ProductTypeRule("ic_dock", "扩展坞", listOf("雷电拓展坞", "雷电扩展坞", "拓展坞", "扩展坞", "分线器", "dock"), 1000),
        ProductTypeRule("ic_router", "路由器", listOf("路由器", "wifi7", "wifi6", "软路由", "光猫"), 1000),
        ProductTypeRule("ic_gpu", "显卡", listOf("独立显卡", "rtx", "gtx", "rx7900", "rx7800", "显卡"), 1000),
        ProductTypeRule("ic_ram", "内存条", listOf("内存条", "ddr5", "ddr4", "闪存条"), 1000),
        ProductTypeRule("ic_speaker", "音箱", listOf("蓝牙音箱", "桌面音箱", "智能音箱", "bose soundlink", "jbl"), 1000),
        ProductTypeRule("ic_microphone", "麦克风", listOf("电容麦", "动圈麦", "领夹麦", "罗德", "rode", "麦克风"), 1000),

        // Audio / Video / Camera
        ProductTypeRule("ic_handheld", "游戏掌机", listOf("游戏掌机", "掌机", "rog ally", "legion go"), 1000),
        ProductTypeRule("ic_console", "游戏主机", listOf("游戏主机", "游戏机"), 1000),
        ProductTypeRule("ic_action_cam", "运动相机", listOf("运动相机", "口袋云台", "口袋相机"), 1000),
        ProductTypeRule("ic_drone", "无人机", listOf("无人机", "航拍机", "御3"), 1000),
        ProductTypeRule("ic_polaroid", "拍立得", listOf("拍立得", "instax", "polaroid", "胶片机", "撕拉片"), 1000),
        ProductTypeRule("ic_lens", "相机镜头", listOf("相机镜头", "定焦镜头", "变焦镜头", "广角镜头", "长焦镜头", "大师镜头", "唯卓仕"), 1000),
        ProductTypeRule("ic_camera_battery", "相机电池", listOf("相机电池", "备用电池", "np-fz100", "fz100", "lp-e6", "电池手柄"), 1000),
        ProductTypeRule("ic_camera_bag", "相机包", listOf("相机包", "摄影包", "内胆包", "pgytech", "peak design"), 1000),
        ProductTypeRule("ic_sd_card", "存储卡", listOf("sd卡", "tf卡", "cfexpress", "cfa卡", "存储卡", "内存卡", "高速卡"), 1000),
        ProductTypeRule("ic_tripod", "三脚架", listOf("三脚架", "独脚架", "八爪鱼支架", "碳纤维脚架"), 1000),
        ProductTypeRule("ic_projector", "投影仪", listOf("投影仪", "极米", "坚果投影", "当贝", "峰米"), 1000),
        ProductTypeRule("ic_vinyl", "黑胶唱机", listOf("黑胶唱片机", "黑胶唱机", "黑胶机", "唱片机"), 1000),
        ProductTypeRule("ic_camera", "相机", listOf("微单相机", "单反相机", "卡片机"), 1000),

        // Appliances & Home
        ProductTypeRule("ic_coffee_machine", "咖啡机", listOf("意式咖啡机", "胶囊咖啡机", "咖啡机", "德龙", "格米莱", "柏翠"), 1000),
        ProductTypeRule("ic_robot_vacuum", "扫地机器人", listOf("扫地机器人", "扫拖机器人", "扫地机", "石头扫地", "追觅扫地"), 1000),
        ProductTypeRule("ic_vacuum", "吸尘器", listOf("无线吸尘器", "手持吸尘器", "洗地机", "吸尘器", "除螨仪"), 1000),
        ProductTypeRule("ic_air_purifier", "空气净化器", listOf("空气净化器", "净化器", "新风机"), 1000),
        ProductTypeRule("ic_humidifier", "加湿器", listOf("加湿器", "除湿机", "空气循环扇", "风扇"), 1000),
        ProductTypeRule("ic_water_dispenser", "饮水机", listOf("即热饮水机", "桌面饮水机", "饮水机", "净饮机", "净水器", "管线机"), 1000),
        ProductTypeRule("ic_kettle", "电水壶", listOf("手冲壶", "温控壶", "细嘴壶", "电水壶", "烧水壶", "恒温水壶"), 1000),
        ProductTypeRule("ic_rice_cooker", "电饭煲", listOf("电饭煲", "电饭锅", "压力锅", "电压力锅"), 1000),
        ProductTypeRule("ic_oven", "烤箱", listOf("微蒸烤", "蒸烤箱", "空气炸锅", "微波炉", "电烤箱"), 1000),
        ProductTypeRule("ic_kitchen_app", "厨房家电", listOf("破壁机", "豆浆机", "料理机", "厨师机", "榨汁机", "面包机", "洗碗机"), 1000),
        ProductTypeRule("ic_hairdryer", "吹风机", listOf("高速吹风机", "负离子吹风机", "吹风机", "电吹风"), 1000),
        ProductTypeRule("ic_hair_styler", "卷发棒", listOf("卷发棒", "直发夹", "美发棒"), 1000),
        ProductTypeRule("ic_toothbrush", "电动牙刷", listOf("电动牙刷", "声波牙刷", "冲牙器", "水牙线"), 1000),
        ProductTypeRule("ic_shaver", "剃须刀", listOf("电动剃须刀", "剃须刀", "刮胡刀", "往复式"), 1000),
        ProductTypeRule("ic_ergo_chair", "工学椅", listOf("人体工学椅", "工学椅", "办公椅", "电竞椅", "赫曼米勒", "冈村", "西昊", "永艺"), 1000),
        ProductTypeRule("ic_desk", "书桌", listOf("电动升降桌", "升降桌", "电脑桌", "办公桌", "实木书桌"), 1000),
        ProductTypeRule("ic_lamp", "台灯", listOf("护眼台灯", "屏幕挂灯", "落地灯", "氛围灯", "明基挂灯", "米家台灯"), 1000),
        ProductTypeRule("ic_pet_feeder", "宠物用品", listOf("宠物喂食器", "智能喂食器", "自动猫砂盆", "猫砂盆", "宠物饮水机"), 1000),

        // Mobility
        ProductTypeRule("ic_road_bike", "公路车", listOf("公路自行车", "公路车", "弯把车", "气动车", "爬坡车"), 1000),
        ProductTypeRule("ic_mtb_bike", "山地车", listOf("山地自行车", "山地车", "越野单车", "软尾车"), 1000),
        ProductTypeRule("ic_folding_bike", "折叠车", listOf("折叠自行车", "折叠车", "brompton", "小布", "大行"), 1000),
        ProductTypeRule("ic_ebike", "电动车", listOf("电动自行车", "电动车", "电瓶车", "小电驴", "小牛电动", "雅迪", "爱玛"), 1000),
        ProductTypeRule("ic_scooter", "滑板车", listOf("电动滑板车", "滑板车", "平衡车"), 1000),
        ProductTypeRule("ic_motorcycle", "摩托车", listOf("摩托车", "机车", "踏板摩托", "仿赛", "巡航车", "杜卡迪", "川崎", "春风"), 1000),
        ProductTypeRule("ic_helmet", "头盔", listOf("骑行头盔", "机车头盔", "全盔", "半盔", "头盔"), 1000),

        // Beauty, Jewelry & Fashion
        ProductTypeRule("ic_beauty_device", "美容仪", listOf("美容仪", "射频仪", "光子嫩肤", "雅萌", "觅光", "初普", "宙斯"), 1000),
        ProductTypeRule("ic_makeup_brush", "化妆刷", listOf("化妆刷", "粉底刷", "散粉刷", "眼影刷"), 1000),
        ProductTypeRule("ic_cushion", "粉底", listOf("气垫粉底", "气垫bb", "粉底液", "粉饼", "散粉", "定妆粉"), 1000),
        ProductTypeRule("ic_eyeshadow", "眼影盘", listOf("眼影盘", "腮红盘", "修容盘", "高光盘"), 1000),
        ProductTypeRule("ic_watch_mech", "机械表", listOf("机械腕表", "机械表", "石英表", "潜水表", "劳力士", "欧米茄", "浪琴", "天梭", "精工", "卡西欧"), 1000),
        ProductTypeRule("ic_sunglasses", "太阳镜", listOf("太阳墨镜", "太阳镜", "墨镜", "雷朋", "gentle monster", "偏光镜"), 1000),
        ProductTypeRule("ic_glasses", "眼镜", listOf("近视眼镜", "光学眼镜", "防蓝光眼镜", "眼镜框", "镜架"), 1000),
        ProductTypeRule("ic_down_jacket", "羽绒服", listOf("羽绒服", "鹅绒服", "羽绒马甲", "棉服"), 1000),
        ProductTypeRule("ic_coat", "外套", listOf("冲锋衣", "硬壳", "软壳", "抓绒衣", "摇粒绒外套", "风衣", "羊绒大衣", "毛呢大衣", "皮衣"), 1000),
        ProductTypeRule("ic_canvas_shoes", "帆布鞋", listOf("帆布鞋", "板鞋", "滑板鞋", "德训鞋", "小白鞋"), 1000),
        ProductTypeRule("ic_heels", "皮鞋", listOf("高跟鞋", "玛丽珍", "切尔西靴", "马丁靴", "乐福鞋", "皮鞋", "长靴", "短靴"), 1000),
        ProductTypeRule("ic_sneaker", "运动鞋", listOf("碳板跑鞋", "越野跑鞋", "运动鞋", "跑鞋", "篮球鞋", "限量球鞋", "球鞋", "aj"), 1000),
        ProductTypeRule("ic_backpack", "双肩包", listOf("双肩包", "通勤包", "电脑包", "书包"), 1000),
        ProductTypeRule("ic_hiking_pack", "登山包", listOf("登山包", "徒步包", "重装包", "小鹰", "osprey", "格里高利"), 1000),
        ProductTypeRule("ic_tote_bag", "手袋", listOf("托特包", "手提包", "单肩包", "斜挎包", "腋下包", "水桶包", "女包", "奢侈品包", "链条包"), 1000),
        ProductTypeRule("ic_luggage", "行李箱", listOf("行李箱", "登机箱", "拉杆箱", "日默瓦", "rimowa", "新秀丽"), 1000),

        // Outdoor & Hobby
        ProductTypeRule("ic_tent", "帐篷", listOf("露营帐篷", "帐篷", "天幕"), 1000),
        ProductTypeRule("ic_camp_chair", "露营椅", listOf("露营椅", "折叠椅", "月亮椅", "克米特椅", "蛋卷桌"), 1000),
        ProductTypeRule("ic_racket", "球拍", listOf("羽毛球拍", "网球拍", "乒乓球拍", "尤尼克斯", "yonex", "威克多", "李宁球拍"), 1000),
        ProductTypeRule("ic_ski", "滑雪装备", listOf("滑雪装备", "滑雪板", "单板", "双板", "雪镜", "雪服", "burton"), 1000),
        ProductTypeRule("ic_massage_gun", "筋膜枪", listOf("筋膜枪", "颈部按摩仪", "按摩仪", "肩颈按摩", "足浴盆"), 1000),
        ProductTypeRule("ic_thermos", "保温杯", listOf("保温杯", "钛杯", "膳魔师", "象印", "虎牌", "运动水壶"), 1000),
        ProductTypeRule("ic_mug", "杯具", listOf("马克杯", "咖啡杯", "陶瓷杯", "玻璃杯", "茶杯"), 1000),
        ProductTypeRule("ic_umbrella", "雨伞", listOf("晴雨伞", "折叠伞", "遮阳伞", "防晒伞", "防风伞", "雨伞", "蕉下"), 1000),
        ProductTypeRule("ic_fountain_pen", "钢笔", listOf("钢笔", "凌美", "lamy", "百乐", "万宝龙", "写乐"), 1000),

        // Specific nouns (500)
        ProductTypeRule("ic_laptop", "笔记本", listOf("笔记本", "笔电", "laptop"), 500),
        ProductTypeRule("ic_desktop", "台式电脑", listOf("desktop", "pc"), 500),
        ProductTypeRule("ic_tablet", "平板", listOf("平板", "tablet"), 500),
        ProductTypeRule("ic_ereader", "电子书", listOf("电子书", "阅读器"), 500),
        ProductTypeRule("ic_speaker", "音箱", listOf("音箱", "音响", "喇叭", "speaker"), 500),
        ProductTypeRule("ic_microphone", "麦克风", listOf("话筒", "录音笔", "mic"), 500),
        ProductTypeRule("ic_keyboard", "键盘", listOf("键盘", "keyboard"), 500),
        ProductTypeRule("ic_mouse", "鼠标", listOf("鼠标", "mouse"), 500),
        ProductTypeRule("ic_camera", "相机", listOf("微单", "单反", "相机", "camera"), 500),
        ProductTypeRule("ic_lens", "镜头", listOf("镜头", "定焦", "变焦", "lens"), 500),
        ProductTypeRule("ic_fridge", "冰箱", listOf("冰箱", "冷柜", "冰柜", "fridge"), 500),
        ProductTypeRule("ic_washer", "洗衣机", listOf("洗衣机", "烘干机", "干衣机", "洗烘一体"), 500),
        ProductTypeRule("ic_ac", "空调", listOf("立式空调", "挂机空调", "空调", "ac"), 500),
        ProductTypeRule("ic_tv", "电视", listOf("电视机", "激光电视", "电视", "tv"), 500),
        ProductTypeRule("ic_sofa", "沙发", listOf("沙发", "贵妃椅", "懒人沙发", "sofa"), 500),
        ProductTypeRule("ic_mattress", "床垫", listOf("乳胶床垫", "弹簧床垫", "床垫", "实木床", "枕头", "被子", "四件套"), 500),
        ProductTypeRule("ic_coat", "外套", listOf("外套", "夹克", "大衣", "西装", "jacket"), 500),
        ProductTypeRule("ic_tshirt", "上装", listOf("短袖", "t恤", "卫衣", "衬衫", "毛衣", "针织衫", "polo衫", "背心", "shirt"), 500),
        ProductTypeRule("ic_pants", "裤装", listOf("牛仔裤", "长裤", "休闲裤", "运动裤", "工装裤", "西裤", "短裤", "裙子", "jeans"), 500),
        ProductTypeRule("ic_hat", "帽子", listOf("帽子", "棒球帽", "鸭舌帽", "渔夫帽", "毛线帽", "围巾", "cap"), 500),
        ProductTypeRule("ic_belt", "皮带", listOf("皮带", "腰带", "belt"), 500),
        ProductTypeRule("ic_wallet", "钱包", listOf("钱包", "卡包", "零钱包", "钥匙包", "wallet"), 500),
        ProductTypeRule("ic_car", "汽车", listOf("新能源车", "汽车", "轿车", "电车", "特斯拉", "model 3", "model y", "su7", "理想", "蔚来", "比亚迪", "suv", "car"), 500),
        ProductTypeRule("ic_skateboard", "滑板", listOf("滑板", "陆冲", "长板"), 500),
        ProductTypeRule("ic_dumbbell", "健身器材", listOf("哑铃", "壶铃", "杠铃", "跑步机", "椭圆机", "划船机", "健身环", "瑜伽垫"), 500),
        ProductTypeRule("ic_ring", "戒指", listOf("钻戒", "戒指", "对戒", "尾戒", "指环"), 500),
        ProductTypeRule("ic_necklace", "项链", listOf("项链", "吊坠", "锁骨链", "珍珠项链", "颈链"), 500),
        ProductTypeRule("ic_bracelet", "手链", listOf("手镯", "手链", "手串", "金镯", "银镯"), 500),
        ProductTypeRule("ic_earrings", "耳饰", listOf("耳环", "耳钉", "耳夹", "耳饰"), 500),
        ProductTypeRule("ic_perfume", "香水", listOf("香水", "香氛", "古龙水", "香薰", "perfume"), 500),
        ProductTypeRule("ic_lipstick", "口红", listOf("口红", "唇釉", "唇泥", "唇膏", "润唇膏", "lipstick"), 500),
        ProductTypeRule("ic_cream", "护肤", listOf("面霜", "乳液", "眼霜", "晚霜", "防晒霜", "隔离霜", "爽肤水", "神仙水"), 500),
        ProductTypeRule("ic_serum", "精华", listOf("精华液", "精华", "安瓶", "小棕瓶", "小黑瓶", "精油"), 500),
        ProductTypeRule("ic_cushion", "底妆", listOf("气垫", "粉底", "粉饼", "遮瑕"), 500),
        ProductTypeRule("ic_eyeshadow", "彩妆", listOf("眼影", "腮红", "眉笔", "睫毛膏", "眼线笔"), 500),
        ProductTypeRule("ic_guitar", "乐器", listOf("吉他", "尤克里里", "电钢琴", "电子琴", "钢琴", "小提琴", "乐器", "guitar"), 500),
        ProductTypeRule("ic_lego", "积木", listOf("乐高", "积木", "拼装模型", "高达", "lego"), 500),
        ProductTypeRule("ic_figurine", "潮玩", listOf("手办", "盲盒", "潮玩", "泡泡玛特", "雕像", "摆件"), 500),
        ProductTypeRule("ic_book", "书籍", listOf("精装书", "实体书", "画册", "漫画", "书籍", "手账本", "book"), 500),
        ProductTypeRule("ic_gift_box", "礼盒", listOf("礼盒", "礼物", "纪念品", "收藏品"), 500),

        // Broad nouns (80-120)
        ProductTypeRule("ic_iphone", "手机", listOf("手机", "phone"), 120),
        ProductTypeRule("ic_earbuds", "耳机", listOf("耳机", "耳塞"), 120),
        ProductTypeRule("ic_laptop", "电脑", listOf("电脑"), 120),
        ProductTypeRule("ic_watch_mech", "手表", listOf("手表", "腕表", "watch"), 120),
        ProductTypeRule("ic_sneaker", "鞋", listOf("鞋子", "球鞋", "鞋"), 120),
        ProductTypeRule("ic_tshirt", "衣服", listOf("衣服", "上衣", "服饰"), 120),
        ProductTypeRule("ic_pants", "裤子", listOf("裤子"), 120),
        ProductTypeRule("ic_backpack", "包", listOf("包包", "背包", "包"), 120),
        ProductTypeRule("ic_road_bike", "自行车", listOf("自行车", "单车", "骑行", "bike"), 120),
        ProductTypeRule("ic_glasses", "眼镜", listOf("眼镜"), 120),
        ProductTypeRule("ic_lamp", "灯具", listOf("台灯", "灯具", "灯"), 120),
        ProductTypeRule("ic_mug", "水杯", listOf("杯子", "水杯"), 120),
        ProductTypeRule("ic_ergo_chair", "椅子", listOf("椅子", "座椅"), 120),
        ProductTypeRule("ic_desk", "桌子", listOf("书桌", "桌子"), 120),
        ProductTypeRule("ic_camera_battery", "电池", listOf("电池"), 120),
        ProductTypeRule("ic_necklace", "首饰", listOf("首饰", "珠宝", "金饰"), 120),
        ProductTypeRule("ic_cream", "护肤品", listOf("护肤品", "护肤"), 120),
        ProductTypeRule("ic_lipstick", "彩妆", listOf("化妆品", "彩妆", "美妆"), 120),
        ProductTypeRule("ic_book", "书", listOf("书"), 80),
        ProductTypeRule("ic_umbrella", "伞", listOf("伞"), 80),
        ProductTypeRule("ic_pet_feeder", "宠物", listOf("宠物", "猫", "狗"), 80),
    )

    private val whitespaceRegex = Regex("""\s+""")
    private val nonModelTokenRegex = Regex("""^(?:5G|4G|3G|202[0-9]|GB|TB|USB-?C|Type-?C)$""", RegexOption.IGNORE_CASE)
    private val modelTokenRegex = Regex(
        """^(?:[A-Za-z]{0,4}\d+[A-Za-z0-9.\-]*|Pro|Max|Ultra|Plus|Mini|Air|SE|OLED|Lite|Note|Fold|Flip|Master|Keys|QuietComfort|QC|Studio|Display|Gen\d*|II|III|IV|V|VI|M\d+(?:Pro|Max|Ultra)?|S|X|T|Ti|FE|GT|Neo|Turbo|Ace|Low|High|Mid|OG|Slim|Detect|Beta|Alpha|SV|AR|LT|GM|GR\d*)$""",
        RegexOption.IGNORE_CASE,
    )

    fun extract(text: String): ProductEntities {
        val raw = text.trim()
        if (raw.isEmpty()) return ProductEntities()
        val rawLower = raw.lowercase()
        val compact = compactText(rawLower)
        if (compact.isEmpty()) return ProductEntities()

        // 1. Brand extraction
        var bestBrand: BrandSpec? = null
        var bestBrandAlias: String? = null
        var bestBrandScore = 0
        for (spec in brandSpecs) {
            for (alias in spec.aliases) {
                if (matchesKeyword(rawLower, compact, alias)) {
                    val len = compactText(alias).length
                    val score = (if (spec.exclusive) 140 else 100) + len * 5
                    if (score > bestBrandScore) {
                        bestBrandScore = score
                        bestBrand = spec
                        bestBrandAlias = alias
                    }
                }
            }
        }

        // 2. Series extraction
        var bestSeries: SeriesSpec? = null
        var bestSeriesMatch: MatchResult? = null
        var bestSeriesScore = 0
        for (spec in seriesSpecs) {
            val match = spec.pattern.find(raw) ?: continue
            val score = 900 + compactText(match.value).length * 10
            if (score > bestSeriesScore) {
                bestSeriesScore = score
                bestSeries = spec
                bestSeriesMatch = match
            }
        }

        // 3. Product type extraction
        var bestType: ProductTypeRule? = null
        var bestTypeScore = 0
        for (rule in productTypeRules) {
            for (kw in rule.keywords) {
                if (matchesKeyword(rawLower, compact, kw)) {
                    val len = compactText(kw).length
                    val score = rule.baseScore + len * 10
                    if (score > bestTypeScore) {
                        bestTypeScore = score
                        bestType = rule
                    }
                }
            }
        }

        // 4. Model extraction (preserve OCR model tokens following series or brand)
        val model = when {
            bestSeriesMatch != null -> {
                val after = raw.substring(bestSeriesMatch.range.last + 1).trim()
                collectLeadingModelTokens(after, maxTokens = 4)
            }
            bestBrand != null && bestBrandAlias != null -> {
                val idx = rawLower.indexOf(bestBrandAlias.lowercase())
                if (idx >= 0) {
                    val after = raw.substring(idx + bestBrandAlias.length).trim()
                    collectLeadingModelTokens(after, maxTokens = 4)
                } else {
                    null
                }
            }
            else -> null
        }

        val resolvedBrand = bestBrand?.canonical ?: bestSeries?.defaultBrand
        val resolvedBrandIcon = bestBrand?.fallbackIconKey

        return ProductEntities(
            brand = resolvedBrand,
            brandAliasMatched = bestBrandAlias,
            series = bestSeries?.canonical,
            model = model?.takeIf { it.isNotEmpty() },
            productType = bestType?.label,
            matchedProductIconKey = bestType?.iconKey,
            matchedBrandIconKey = resolvedBrandIcon,
            matchedSeriesIconKey = bestSeries?.iconKey,
            brandIsExclusive = bestBrand?.exclusive ?: false,
            productTypeScore = bestTypeScore,
            seriesScore = bestSeriesScore,
            brandScore = bestBrandScore,
        )
    }

    internal fun collectLeadingModelTokens(after: String, maxTokens: Int): String? {
        if (after.isEmpty()) return null
        val rawTokens = after.split(whitespaceRegex).filter { it.isNotBlank() }
        val kept = mutableListOf<String>()
        for (raw in rawTokens) {
            val token = raw.trim(',', '，', '.', '。', '-', '—', '/', '；', ';', '(', ')', '（', '）')
            if (token.isEmpty()) continue
            if (nonModelTokenRegex.matches(token)) break
            if (modelTokenRegex.matches(token)) {
                kept.add(token)
                if (kept.size >= maxTokens) break
            } else {
                break
            }
        }
        return kept.takeIf { it.isNotEmpty() }?.joinToString(" ")
    }

    internal fun matchesKeyword(rawLower: String, compact: String, rawKeyword: String): Boolean {
        val kwLower = rawKeyword.trim().lowercase()
        if (kwLower.isEmpty()) return false
        val isPureAscii = kwLower.all { it.code < 128 }
        if (!isPureAscii) {
            return compact.contains(compactText(kwLower))
        }
        val kwCompact = compactText(kwLower)
        if (kwCompact.length <= 3) {
            return containsWithAsciiWordBoundary(rawLower, kwLower)
        }
        return compact.contains(kwCompact)
    }

    private fun containsWithAsciiWordBoundary(text: String, keyword: String): Boolean {
        var startIndex = 0
        while (startIndex <= text.length - keyword.length) {
            val idx = text.indexOf(keyword, startIndex)
            if (idx < 0) return false
            val beforeOk = idx == 0 || !isAsciiLetter(text[idx - 1])
            val afterIdx = idx + keyword.length
            val afterOk = afterIdx == text.length || !isAsciiLetter(text[afterIdx])
            if (beforeOk && afterOk) return true
            startIndex = idx + 1
        }
        return false
    }

    private fun isAsciiLetter(c: Char): Boolean = (c in 'a'..'z') || (c in 'A'..'Z')

    internal fun compactText(s: String): String = buildString(s.length) {
        for (c in s) {
            if (!c.isWhitespace() && c != '-' && c != '_' && c != '/' && c != '·' && c != '　') {
                append(c)
            }
        }
    }
}
