package com.dalean.everthing.ui.components

data class ObjectIconSpec(
    val key: String,
    val label: String,
    val group: String,
    val keywords: String = "",
)

data class IconGroupSpec(
    val name: String,
    val icons: List<ObjectIconSpec>,
)

object ItemIconCatalog {

    val all: List<ObjectIconSpec> = listOf(
        // 1. 数码电子 (merged 数码 + 影音摄影)
        ObjectIconSpec("ic_iphone", "手机", "数码电子", "iphone phone 手机"),
        ObjectIconSpec("ic_android", "手机", "数码电子", "android phone 手机 一加 荣耀 pixel"),
        ObjectIconSpec("ic_phone_1", "手机", "数码电子", "phone 手机 华为 mate"),
        ObjectIconSpec("ic_phone_2", "手机", "数码电子", "phone 手机 三星 galaxy"),
        ObjectIconSpec("ic_phone_3", "手机", "数码电子", "phone 手机 vivo"),
        ObjectIconSpec("ic_phone_4", "手机", "数码电子", "phone 手机 oppo find"),
        ObjectIconSpec("ic_phone_5", "手机", "数码电子", "phone 手机 魅族"),
        ObjectIconSpec("ic_phone_6", "手机", "数码电子", "phone 手机 小米"),
        ObjectIconSpec("ic_phone_oneplus", "手机", "数码电子", "phone 手机 一加12"),
        ObjectIconSpec("ic_phone_s24", "手机", "数码电子", "phone 手机 三星直屏"),
        ObjectIconSpec("ic_phone_s24u", "手机", "数码电子", "phone 手机 三星钛灰"),
        ObjectIconSpec("ic_phone_iphone_red", "手机", "数码电子", "phone 手机 红色iphone"),
        ObjectIconSpec("ic_laptop", "笔记本", "数码电子", "macbook laptop 电脑 笔电"),
        ObjectIconSpec("ic_laptop_air", "MacBook Air", "数码电子", "laptop 笔记本 轻薄本"),
        ObjectIconSpec("ic_laptop_pro", "MacBook Pro", "数码电子", "laptop 笔记本 深空黑"),
        ObjectIconSpec("ic_laptop_thinkpad", "ThinkPad", "数码电子", "laptop 笔记本 商务本"),
        ObjectIconSpec("ic_laptop_surface", "Surface", "数码电子", "laptop 笔记本 二合一"),
        ObjectIconSpec("ic_laptop_rog", "游戏本", "数码电子", "laptop 笔记本 rog 电竞本"),
        ObjectIconSpec("ic_laptop_alienware", "外星人", "数码电子", "laptop 笔记本 alienware 游戏本"),
        ObjectIconSpec("ic_desktop", "台式电脑", "数码电子", "pc desktop imac 电脑"),
        ObjectIconSpec("ic_mac_mini", "Mac mini", "数码电子", "mac mini macmini 苹果主机 迷你主机"),
        ObjectIconSpec("ic_mac_studio", "Mac Studio", "数码电子", "mac studio macstudio 苹果主机 工作站"),
        ObjectIconSpec("ic_pc_tower", "台式主机", "数码电子", "pc 主机 机箱 台式机 diy"),
        ObjectIconSpec("ic_monitor", "显示器", "数码电子", "monitor display studio display 屏幕 带鱼屏"),
        ObjectIconSpec("ic_tablet", "平板电脑", "数码电子", "ipad tablet 平板"),
        ObjectIconSpec("ic_stylus", "手写笔", "数码电子", "apple pencil stylus 电容笔"),
        ObjectIconSpec("ic_ereader", "电子书", "数码电子", "kindle ereader 电纸书 阅读器"),
        ObjectIconSpec("ic_earbuds", "蓝牙耳机", "数码电子", "airpods earbuds tws 入耳 耳机"),
        ObjectIconSpec("ic_earbuds_gray", "蓝牙耳机", "数码电子", "earbuds tws 无线耳机 灰色"),
        ObjectIconSpec("ic_tws_airpods_pro", "蓝牙耳机", "数码电子", "earbuds tws 入耳耳机 降噪"),
        ObjectIconSpec("ic_tws_sony", "蓝牙耳机", "数码电子", "earbuds tws 降噪豆 黑色耳机"),
        ObjectIconSpec("ic_tws_silver", "蓝牙耳机", "数码电子", "earbuds tws 无线耳机 银灰"),
        ObjectIconSpec("ic_tws_airpods", "蓝牙耳机", "数码电子", "earbuds tws 半入耳耳机"),
        ObjectIconSpec("ic_tws_huawei", "蓝牙耳机", "数码电子", "earbuds tws 鹅卵石耳机"),
        ObjectIconSpec("ic_tws_marshall", "蓝牙耳机", "数码电子", "earbuds tws 马歇尔耳机"),
        ObjectIconSpec("ic_open_clip_purple", "耳夹耳机", "数码电子", "耳夹 开放式耳机 蓝牙耳机"),
        ObjectIconSpec("ic_open_clip_silver", "耳夹耳机", "数码电子", "耳夹 开放式耳机 蓝牙耳机"),
        ObjectIconSpec("ic_open_bone", "骨传导耳机", "数码电子", "骨传导 韶音 运动耳机 开放式"),
        ObjectIconSpec("ic_open_hook_beige", "耳挂耳机", "数码电子", "耳挂 开放式耳机 运动耳机"),
        ObjectIconSpec("ic_open_beats", "运动耳机", "数码电子", "beats 耳挂 运动耳机"),
        ObjectIconSpec("ic_open_nothing", "耳挂耳机", "数码电子", "耳挂 开放式耳机 透明耳机"),
        ObjectIconSpec("ic_headphones", "头戴耳机", "数码电子", "headphones 头戴 降噪 耳机"),
        ObjectIconSpec("ic_speaker", "蓝牙音箱", "数码电子", "speaker 音响 喇叭"),
        ObjectIconSpec("ic_microphone", "麦克风", "数码电子", "mic 话筒 录音"),
        ObjectIconSpec("ic_vinyl", "黑胶唱机", "数码电子", "vinyl 唱片 音响"),
        ObjectIconSpec("ic_smartwatch", "智能手表", "服饰鞋包", "watch apple watch 华为手表 手表"),
        ObjectIconSpec("ic_watch_leather", "智能手表", "服饰鞋包", "watch 皮带手表 圆形手表"),
        ObjectIconSpec("ic_watch_nylon", "智能手表", "服饰鞋包", "watch 编织表带 圆形手表"),
        ObjectIconSpec("ic_watch_sport", "运动手表", "服饰鞋包", "watch 户外手表 跑步手表"),
        ObjectIconSpec("ic_watch_lady", "女士手表", "服饰鞋包", "watch 浅色手表 女表"),
        ObjectIconSpec("ic_watch_black", "智能手表", "服饰鞋包", "watch 黑色手表 圆形手表"),
        ObjectIconSpec("ic_fitness_band", "运动手环", "服饰鞋包", "band 手环"),
        ObjectIconSpec("ic_band_silver", "运动手环", "服饰鞋包", "band 银色手环 智能手环"),
        ObjectIconSpec("ic_keyboard", "机械键盘", "数码电子", "keyboard 键盘"),
        ObjectIconSpec("ic_keyboard_2", "客制化键盘", "数码电子", "keyboard 机械键盘 旋钮键盘 客制化"),
        ObjectIconSpec("ic_magic_keyboard", "妙控键盘", "数码电子", "magic keyboard 妙控键盘 无线键盘 薄膜键盘"),
        ObjectIconSpec("ic_kb_purple", "机械键盘", "数码电子", "keyboard 旋钮键盘 机械键盘"),
        ObjectIconSpec("ic_kb_nuphy", "矮轴键盘", "数码电子", "keyboard nuphy 矮轴 机械键盘"),
        ObjectIconSpec("ic_kb_hhkb", "静电容键盘", "数码电子", "keyboard 复古键盘 静电容"),
        ObjectIconSpec("ic_kb_mx", "办公键盘", "数码电子", "keyboard mx keys 全尺寸键盘"),
        ObjectIconSpec("ic_kb_wooting", "磁轴键盘", "数码电子", "keyboard wooting 磁轴 游戏键盘"),
        ObjectIconSpec("ic_kb_rog", "电竞键盘", "数码电子", "keyboard rog 游戏键盘 机械键盘"),
        ObjectIconSpec("ic_mouse", "无线鼠标", "数码电子", "mouse 鼠标"),
        ObjectIconSpec("ic_camera", "微单相机", "数码电子", "camera sony fuji canon 单反 相机"),
        ObjectIconSpec("ic_lens", "相机镜头", "数码电子", "lens 镜头"),
        ObjectIconSpec("ic_action_cam", "运动相机", "数码电子", "gopro dji pocket 运动相机"),
        ObjectIconSpec("ic_drone", "无人机", "数码电子", "dji drone 航拍"),
        ObjectIconSpec("ic_polaroid", "拍立得", "数码电子", "polaroid instax 相机"),
        ObjectIconSpec("ic_tripod", "三脚架", "数码电子", "tripod 支架"),
        ObjectIconSpec("ic_camera_bag", "相机包", "数码电子", "摄影包"),
        ObjectIconSpec("ic_bag_peak", "摄影双肩包", "数码电子", "摄影包 相机双肩包"),
        ObjectIconSpec("ic_camera_battery", "相机电池", "数码电子", "battery 电池"),
        ObjectIconSpec("ic_handheld", "游戏掌机", "数码电子", "switch steam deck 掌机 游戏"),
        ObjectIconSpec("ic_console", "游戏主机", "数码电子", "ps5 xbox 游戏机"),
        ObjectIconSpec("ic_projector", "投影仪", "数码电子", "projector 投影"),
        ObjectIconSpec("ic_storage", "硬盘/NAS", "数码电子", "ssd hdd nas 移动硬盘 存储"),
        ObjectIconSpec("ic_usb_drive", "U盘", "数码电子", "usb 闪存盘"),
        ObjectIconSpec("ic_sd_card", "存储卡", "数码电子", "sd tf 内存卡"),
        ObjectIconSpec("ic_router", "路由器", "数码电子", "wifi router 网络"),
        ObjectIconSpec("ic_charger", "充电头", "数码电子", "charger 氮化镓 快充 适配器"),
        ObjectIconSpec("ic_cable", "数据线", "数码电子", "cable 充电线 typec usb"),
        ObjectIconSpec("ic_powerbank", "充电宝", "数码电子", "powerbank 移动电源"),
        ObjectIconSpec("ic_dock", "扩展坞", "数码电子", "hub dock 拓展坞"),
        ObjectIconSpec("ic_gpu", "显卡", "数码电子", "gpu rtx 电脑配件"),
        ObjectIconSpec("ic_ram", "内存条", "数码电子", "ram ddr 内存"),
        ObjectIconSpec("ic_airtag", "防丢器", "数码电子", "airtag tag 定位器 追踪器 钥匙扣"),

        // 2. 家用电器
        ObjectIconSpec("ic_fridge", "冰箱", "家用电器", "fridge 冷藏"),
        ObjectIconSpec("ic_washer", "洗衣机", "家用电器", "washer 烘干机"),
        ObjectIconSpec("ic_ac", "空调", "家用电器", "ac 冷气"),
        ObjectIconSpec("ic_tv", "大屏电视", "家用电器", "tv 电视机"),
        ObjectIconSpec("ic_coffee_machine", "咖啡机", "家用电器", "coffee 意式 咖啡"),
        ObjectIconSpec("ic_kettle", "电水壶", "家用电器", "烧水壶 热水壶"),
        ObjectIconSpec("ic_rice_cooker", "电饭煲", "家用电器", "电饭锅 厨房"),
        ObjectIconSpec("ic_oven", "烤箱", "家用电器", "空气炸锅 微波炉 厨房"),
        ObjectIconSpec("ic_water_dispenser", "饮水机", "家用电器", "净水器 净饮机"),
        ObjectIconSpec("ic_kitchen_app", "厨房家电", "家用电器", "破壁机 料理机 厨房"),
        ObjectIconSpec("ic_robot_vacuum", "扫地机", "家用电器", "扫地机器人 清洁"),
        ObjectIconSpec("ic_vacuum", "吸尘器", "家用电器", "dyson 戴森 清洁"),
        ObjectIconSpec("ic_air_purifier", "净化器", "家用电器", "空气净化器"),
        ObjectIconSpec("ic_humidifier", "加湿器", "家用电器", "除湿 加湿"),
        ObjectIconSpec("ic_hairdryer", "吹风机", "家用电器", "dyson 戴森 吹风"),
        ObjectIconSpec("ic_hair_styler", "卷发棒", "家用电器", "直发夹 美发"),
        ObjectIconSpec("ic_toothbrush", "电动牙刷", "家用电器", "牙刷 冲牙器"),
        ObjectIconSpec("ic_brush_white", "电动牙刷", "家用电器", "声波牙刷 电动牙刷"),
        ObjectIconSpec("ic_brush_black", "电动牙刷", "家用电器", "欧乐b 圆头牙刷 电动牙刷"),
        ObjectIconSpec("ic_brush_metal", "电动牙刷", "家用电器", "金属牙刷 扫振牙刷 电动牙刷"),
        ObjectIconSpec("ic_brush_mint", "电动牙刷", "家用电器", "薄荷绿牙刷 电动牙刷"),
        ObjectIconSpec("ic_brush_mi", "电动牙刷", "家用电器", "数显牙刷 电动牙刷"),
        ObjectIconSpec("ic_brush_navy", "电动牙刷", "家用电器", "蓝色牙刷 电动牙刷"),
        ObjectIconSpec("ic_shaver", "剃须刀", "家用电器", "刮胡刀 须刨"),
        ObjectIconSpec("ic_beauty_device", "美容仪", "家用电器", "射频仪 护肤"),

        // 3. 家居生活
        ObjectIconSpec("ic_ergo_chair", "工学椅", "家居生活", "chair 椅子 办公椅"),
        ObjectIconSpec("ic_desk", "书桌", "家居生活", "desk 升降桌 电脑桌"),
        ObjectIconSpec("ic_sofa", "沙发", "家居生活", "sofa 家具"),
        ObjectIconSpec("ic_lamp", "台灯", "家居生活", "lamp 屏幕挂灯 灯"),
        ObjectIconSpec("ic_mattress", "床垫", "家居生活", "bed 床上"),
        ObjectIconSpec("ic_pillow", "枕头", "家居生活", "pillow 记忆枕 乳胶枕 羽绒枕 床上"),
        ObjectIconSpec("ic_thermos", "保温杯", "家居生活", "杯子 水杯"),
        ObjectIconSpec("ic_mug", "马克杯", "家居生活", "咖啡杯 水杯"),
        ObjectIconSpec("ic_umbrella", "雨伞", "家居生活", "遮阳伞 伞"),
        ObjectIconSpec("ic_pet_feeder", "喂食器", "家居生活", "宠物 猫 狗"),

        // 4. 服饰鞋包
        ObjectIconSpec("ic_coat", "外套冲锋衣", "服饰鞋包", "jacket 外套 冲锋衣 衣服"),
        ObjectIconSpec("ic_down_jacket", "羽绒服", "服饰鞋包", "棉服 衣服"),
        ObjectIconSpec("ic_tshirt", "T恤", "服饰鞋包", "shirt 短袖 卫衣 衣服"),
        ObjectIconSpec("ic_pants", "长裤", "服饰鞋包", "jeans 牛仔裤 裤子"),
        ObjectIconSpec("ic_sneaker", "运动跑鞋", "服饰鞋包", "shoes 球鞋 跑鞋 鞋子"),
        ObjectIconSpec("ic_shoe_vaporfly", "竞速跑鞋", "服饰鞋包", "shoes 碳板跑鞋 马拉松跑鞋 跑鞋"),
        ObjectIconSpec("ic_shoe_dunk", "板鞋", "服饰鞋包", "shoes 熊猫板鞋 滑板鞋 球鞋"),
        ObjectIconSpec("ic_canvas_shoes", "帆布鞋", "服饰鞋包", "板鞋 鞋子"),
        ObjectIconSpec("ic_shoe_converse", "高帮帆布鞋", "服饰鞋包", "shoes 帆布鞋 匡威 高帮鞋"),
        ObjectIconSpec("ic_shoe_salomon", "越野跑鞋", "服饰鞋包", "shoes 徒步鞋 越野鞋 登山鞋"),
        ObjectIconSpec("ic_shoe_drmartens", "马丁靴", "服饰鞋包", "shoes 靴子 短靴 皮靴"),
        ObjectIconSpec("ic_shoe_loafer", "乐福鞋", "服饰鞋包", "shoes 皮鞋 德比鞋 休闲皮鞋"),
        ObjectIconSpec("ic_heels", "高跟鞋", "服饰鞋包", "皮鞋 鞋子"),
        ObjectIconSpec("ic_backpack", "双肩包", "服饰鞋包", "bag 背包 书包"),
        ObjectIconSpec("ic_bag_arcteryx", "双肩包", "服饰鞋包", "bag 户外背包 黑色背包"),
        ObjectIconSpec("ic_bag_kanken", "双肩包", "服饰鞋包", "bag 北极狐 书包 背包"),
        ObjectIconSpec("ic_bag_tumi", "商务双肩包", "服饰鞋包", "bag tumi 电脑包 商务包"),
        ObjectIconSpec("ic_bag_tnf", "户外双肩包", "服饰鞋包", "bag 徒步背包 登山包"),
        ObjectIconSpec("ic_bag_rolltop", "卷口双肩包", "服饰鞋包", "bag 骑行背包 防水背包"),
        ObjectIconSpec("ic_tote_bag", "托特手袋", "服饰鞋包", "tote 挎包 女包 包"),
        ObjectIconSpec("ic_wallet", "钱包卡包", "服饰鞋包", "wallet 卡包"),
        ObjectIconSpec("ic_hiking_pack", "登山包", "服饰鞋包", "徒步 背包 户外"),
        ObjectIconSpec("ic_luggage", "登机箱", "服饰鞋包", "行李箱 拉杆箱"),
        ObjectIconSpec("ic_sunglasses", "太阳墨镜", "服饰鞋包", "墨镜 眼镜"),
        ObjectIconSpec("ic_glasses", "近视眼镜", "服饰鞋包", "眼镜 镜框"),
        ObjectIconSpec("ic_watch_mech", "机械腕表", "服饰鞋包", "watch 手表 腕表"),
        ObjectIconSpec("ic_ring", "戒指", "服饰鞋包", "首饰 珠宝"),
        ObjectIconSpec("ic_necklace", "项链", "服饰鞋包", "吊坠 首饰 珠宝"),
        ObjectIconSpec("ic_bracelet", "手镯手链", "服饰鞋包", "手串 首饰 珠宝"),
        ObjectIconSpec("ic_earrings", "耳环耳钉", "服饰鞋包", "耳饰 首饰 珠宝"),
        ObjectIconSpec("ic_hat", "帽子", "服饰鞋包", "cap 棒球帽"),
        ObjectIconSpec("ic_hat_ny", "棒球帽", "服饰鞋包", "cap 鸭舌帽 帽子"),
        ObjectIconSpec("ic_hat_beanie", "冷帽", "服饰鞋包", "毛线帽 针织帽 瓜皮帽 帽子"),
        ObjectIconSpec("ic_hat_bucket", "渔夫帽", "服饰鞋包", "盆帽 尼龙帽 防晒帽 帽子"),
        ObjectIconSpec("ic_hat_beret", "贝雷帽", "服饰鞋包", "画家帽 羊毛帽 帽子"),
        ObjectIconSpec("ic_hat_straw", "草帽", "服饰鞋包", "巴拿马帽 礼帽 遮阳帽 帽子"),
        ObjectIconSpec("ic_hat_newsboy", "报童帽", "服饰鞋包", "八角帽 鸭舌帽 复古帽 帽子"),
        ObjectIconSpec("ic_belt", "皮带", "服饰鞋包", "腰带"),

        // 5. 交通出行
        ObjectIconSpec("ic_car", "汽车", "交通出行", "car 轿车 suv 电车"),
        ObjectIconSpec("ic_motorcycle", "摩托车", "交通出行", "moto 机车"),
        ObjectIconSpec("ic_ebike", "电动车", "交通出行", "电瓶车 小电驴"),
        ObjectIconSpec("ic_scooter", "滑板车", "交通出行", "平衡车 代步"),
        ObjectIconSpec("ic_helmet", "头盔", "交通出行", "helmet 护具 骑行"),

        // 6. 运动户外
        ObjectIconSpec("ic_road_bike", "公路车", "运动户外", "bike 自行车 骑行"),
        ObjectIconSpec("ic_bike_sworks", "公路车", "运动户外", "bike s-works 闪电 自行车 骑行"),
        ObjectIconSpec("ic_bike_pinarello", "公路车", "运动户外", "bike pinarello 皮纳瑞罗 自行车 骑行"),
        ObjectIconSpec("ic_bike_trek", "公路车", "运动户外", "bike trek 崔克 自行车 骑行"),
        ObjectIconSpec("ic_bike_cervelo", "公路车", "运动户外", "bike cervelo 自行车 骑行"),
        ObjectIconSpec("ic_bike_bianchi", "公路车", "运动户外", "bike bianchi 毕安奇 自行车 骑行"),
        ObjectIconSpec("ic_bike_canyon", "公路车", "运动户外", "bike canyon 自行车 骑行"),
        ObjectIconSpec("ic_mtb_bike", "山地车", "运动户外", "bike 自行车 骑行"),
        ObjectIconSpec("ic_folding_bike", "折叠车", "运动户外", "brompton 自行车 骑行"),
        ObjectIconSpec("ic_tent", "露营帐篷", "运动户外", "camp 露营 户外"),
        ObjectIconSpec("ic_camp_chair", "露营椅", "运动户外", "月亮椅 露营 户外"),
        ObjectIconSpec("ic_racket", "球拍", "运动户外", "羽毛球 网球 乒乓球"),
        ObjectIconSpec("ic_ski", "滑雪装备", "运动户外", "ski 雪板 滑雪"),
        ObjectIconSpec("ic_skateboard", "滑板", "运动户外", "陆冲 滑板"),
        ObjectIconSpec("ic_dumbbell", "哑铃", "运动户外", "健身 力量"),
        ObjectIconSpec("ic_massage_gun", "筋膜枪", "运动户外", "按摩 放松"),

        // 7. 美妆护肤
        ObjectIconSpec("ic_cream", "面霜", "美妆护肤", "护肤 乳液"),
        ObjectIconSpec("ic_serum", "精华液", "美妆护肤", "护肤 精华"),
        ObjectIconSpec("ic_lipstick", "口红", "美妆护肤", "唇釉 彩妆"),
        ObjectIconSpec("ic_cushion", "气垫粉底", "美妆护肤", "粉底液 彩妆"),
        ObjectIconSpec("ic_eyeshadow", "眼影盘", "美妆护肤", "眼影 彩妆"),
        ObjectIconSpec("ic_perfume", "香水", "美妆护肤", "香氛 彩妆"),
        ObjectIconSpec("ic_makeup_brush", "化妆刷", "美妆护肤", "美妆工具 刷子"),

        // 8. 兴趣
        ObjectIconSpec("ic_guitar", "木吉他", "兴趣", "guitar 乐器 音乐"),
        ObjectIconSpec("ic_lego", "积木模型", "兴趣", "lego 乐高 玩具"),
        ObjectIconSpec("ic_figurine", "潮流手办", "兴趣", "盲盒 潮玩 收藏"),
        ObjectIconSpec("ic_book", "精装书籍", "兴趣", "book 书"),
        ObjectIconSpec("ic_fountain_pen", "钢笔", "兴趣", "pen 文具 笔"),

        // 9. 其他
        ObjectIconSpec("ic_gift_box", "珍藏礼盒", "其他", "礼物 礼盒 纪念"),
        ObjectIconSpec("ic_default_box", "默认纸箱", "其他", "box 默认 纸箱 快递 未知"),
    )

    val groups: List<IconGroupSpec> = all
        .groupBy { it.group }
        .map { (name, items) -> IconGroupSpec(name, items) }

    private val validKeys: Set<String> = all.map { it.key }.toSet()

    private val legacyMapping = mapOf(
        "laptop" to "ic_laptop",
        "phone" to "ic_iphone",
        "shirt" to "ic_coat",
        "home" to "ic_coffee_machine",
        "car" to "ic_car",
        "camera" to "ic_camera",
        "box" to "ic_default_box",
    )

    fun search(query: String): List<ObjectIconSpec> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        return all.filter { spec ->
            spec.label.lowercase().contains(q) ||
                spec.group.lowercase().contains(q) ||
                spec.keywords.lowercase().contains(q) ||
                spec.key.removePrefix("ic_").lowercase().contains(q)
        }
    }

    fun normalizeKey(key: String?): String {
        if (key != null && key in validKeys) return key
        if (key != null && key in legacyMapping) return legacyMapping.getValue(key)
        return "ic_default_box"
    }

    fun resolveKeyOrNull(key: String?): String? {
        if (key.isNullOrBlank()) return null
        if (key in validKeys) return key
        if (key in legacyMapping) return legacyMapping.getValue(key)
        return null
    }

    fun assetUriFor(key: String?): String {
        val normalized = normalizeKey(key)
        return "file:///android_asset/icons/$normalized.webp"
    }
}
