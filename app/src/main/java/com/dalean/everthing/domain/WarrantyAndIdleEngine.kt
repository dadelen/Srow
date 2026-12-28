package com.dalean.everthing.domain

import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.domain.classification.CategoryTaxonomy
import java.time.LocalDate

data class WarrantyStatus(
    val warrantyMonths: Int,
    val expiryEpochDay: Long,
    val daysRemaining: Long,
    val isExpiringSoon: Boolean,
    val isExpired: Boolean,
)

enum class IdleStage(val thresholdDays: Long) {
    DAY_60(60L),
    DAY_90(90L),
}

data class IdleAlert(
    val detail: ItemWithDetails,
    val stage: IdleStage,
    val idleDays: Long,
    val lastActivityEpochDay: Long,
)

data class ReminderNotification(
    val dedupKey: String,
    val notificationId: Int,
    val title: String,
    val body: String,
    val itemId: Long,
)

object WarrantyAndIdleEngine {

    const val DEFAULT_ELECTRONICS_WARRANTY_MONTHS = 12
    const val WARRANTY_REMIND_WINDOW_DAYS = 30L

    fun isWarrantyCategory(categoryName: String): Boolean =
        CategoryTaxonomy.isWarrantyCategory(categoryName)

    private val smartWearableIcons = setOf(
        "ic_smartwatch",
        "ic_watch_leather",
        "ic_watch_nylon",
        "ic_watch_sport",
        "ic_watch_lady",
        "ic_watch_black",
        "ic_fitness_band",
        "ic_band_silver",
    )

    fun isSmartWearable(name: String, iconKey: String?): Boolean {
        if (iconKey in smartWearableIcons) return true
        val lower = name.lowercase()
        return lower.contains("apple watch") || lower.contains("iwatch") ||
            lower.contains("智能手表") || lower.contains("华为手表") ||
            lower.contains("手环") || lower.contains("garmin") || lower.contains("佳明")
    }

    fun isSmartWearable(item: ItemEntity): Boolean =
        isSmartWearable(item.name, item.iconKey)

    fun supportsDefaultWarranty(categoryName: String, name: String, iconKey: String?): Boolean =
        isWarrantyCategory(categoryName) || isSmartWearable(name, iconKey)

    fun effectiveWarrantyMonths(item: ItemEntity, categoryName: String): Int {
        val explicit = item.warrantyMonths
        if (explicit != null) return explicit.coerceAtLeast(0)
        return if (supportsDefaultWarranty(categoryName, item.name, item.iconKey)) {
            DEFAULT_ELECTRONICS_WARRANTY_MONTHS
        } else {
            0
        }
    }

    fun formatWarrantyDuration(months: Int): String {
        if (months <= 0) return "无保修"
        return if (months % 12 == 0) {
            "${months / 12} 年"
        } else {
            "$months 个月"
        }
    }

    fun evaluateWarranty(
        item: ItemEntity,
        categoryName: String,
        todayEpochDay: Long = CostCalculator.todayEpochDay(),
    ): WarrantyStatus? {
        val months = effectiveWarrantyMonths(item, categoryName)
        if (months <= 0) return null
        val expiryEpochDay = LocalDate.ofEpochDay(item.purchaseDate)
            .plusMonths(months.toLong())
            .toEpochDay()
        val daysRemaining = expiryEpochDay - todayEpochDay
        return WarrantyStatus(
            warrantyMonths = months,
            expiryEpochDay = expiryEpochDay,
            daysRemaining = daysRemaining,
            isExpiringSoon = daysRemaining in 1L..WARRANTY_REMIND_WINDOW_DAYS,
            isExpired = daysRemaining <= 0L,
        )
    }

    fun evaluateIdleAlert(
        detail: ItemWithDetails,
        todayEpochDay: Long = CostCalculator.todayEpochDay(),
    ): IdleAlert? {
        if (detail.status != ItemStatus.ACTIVE || detail.calcMode != CalcMode.BY_COUNT) return null
        val lastActivity = detail.usageLogs.maxOfOrNull { it.usedDate } ?: detail.item.purchaseDate
        val idleDays = (todayEpochDay - lastActivity).coerceAtLeast(0L)
        val stage = when {
            idleDays >= IdleStage.DAY_90.thresholdDays -> IdleStage.DAY_90
            idleDays >= IdleStage.DAY_60.thresholdDays -> IdleStage.DAY_60
            else -> return null
        }
        return IdleAlert(
            detail = detail,
            stage = stage,
            idleDays = idleDays,
            lastActivityEpochDay = lastActivity,
        )
    }

    fun collectDueReminders(
        items: List<ItemWithDetails>,
        todayEpochDay: Long = CostCalculator.todayEpochDay(),
    ): List<ReminderNotification> {
        val out = mutableListOf<ReminderNotification>()

        for (detail in items) {
            if (detail.status != ItemStatus.ACTIVE) continue
            val item = detail.item

            // 1. Electronics / Appliance warranty reminder (within 30 days before expiry)
            val warranty = evaluateWarranty(item, detail.category.name, todayEpochDay)
            if (warranty != null && warranty.isExpiringSoon) {
                val durationLabel = formatWarrantyDuration(warranty.warrantyMonths)
                val dedupKey = "warranty_${item.id}_${warranty.expiryEpochDay}"
                out.add(
                    ReminderNotification(
                        dedupKey = dedupKey,
                        notificationId = dedupKey.hashCode(),
                        title = "${item.name} 质保快到期",
                        body = "购入快满 $durationLabel（剩 ${warranty.daysRemaining} 天），如在质保内可检查一下是否存在产品问题",
                        itemId = item.id,
                    )
                )
            }

            // 2. Dust-collector idle reminder for BY_COUNT items (60d and 90d)
            val idle = evaluateIdleAlert(detail, todayEpochDay)
            if (idle != null) {
                val dedupKey = "idle_${item.id}_${idle.lastActivityEpochDay}_${idle.stage.name}"
                val unitText = detail.breakdown.unitCostCents?.let {
                    "当前单次 ¥${CostCalculator.formatYuanDouble(it)}"
                } ?: "尚未打卡使用"
                val body = when (idle.stage) {
                    IdleStage.DAY_60 -> "$unitText，已 60 天未打卡，可复盘使用频率或考虑出二手"
                    IdleStage.DAY_90 -> "$unitText，已满 90 天未打卡，闲置越久贬值越快，建议复盘或出二手"
                }
                out.add(
                    ReminderNotification(
                        dedupKey = dedupKey,
                        notificationId = dedupKey.hashCode(),
                        title = "${item.name} 已闲置 ${idle.idleDays} 天",
                        body = body,
                        itemId = item.id,
                    )
                )
            }
        }

        return out
    }
}
