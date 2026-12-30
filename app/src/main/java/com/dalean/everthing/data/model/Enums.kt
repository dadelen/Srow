package com.dalean.everthing.data.model

enum class CalcMode(val label: String) {
    BY_DAY("按天计费"),
    BY_COUNT("按次计费"),
}

enum class ItemStatus(val label: String) {
    ACTIVE("服役中"),
    SOLD("已卖出"),
    RETIRED("已退役"),
}

enum class WishlistStatus(val label: String) {
    PENDING("想买中"),
    PURCHASED("已拔草"),
    DROPPED("已解毒"),
}

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色"),
}

enum class AppSkin(val label: String) {
    DEFAULT("默认极简"),
    VINTAGE_STAMP("复古邮票"),
}

enum class ItemSortOption(val label: String) {
    UNIT_COST_DESC("按天/按次从高到低"),
    UNIT_COST_ASC("按天/按次从低到高"),
    PURCHASE_DATE_DESC("最新购入"),
    MAINTENANCE_DESC("后续支出最高"),
    SERVICE_DAYS_DESC("服役天数最长"),
}

enum class WishlistSortOption(val label: String) {
    CREATED_DATE_DESC("最新加入"),
    PRICE_DESC("预估价从高到低"),
    PRICE_ASC("预估价从低到高"),
    COOLDOWN_READY_FIRST("冷静期优先"),
}
