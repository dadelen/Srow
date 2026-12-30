package com.dalean.everthing.data.model

import androidx.compose.runtime.Immutable
import com.dalean.everthing.domain.classification.ProductEntities
import com.dalean.everthing.domain.ocr.DocumentType
import com.dalean.everthing.domain.ocr.FieldCandidate
import java.math.BigDecimal
import java.time.LocalDate

@Immutable
data class CostBreakdown(
    val serviceDays: Long,
    val useCount: Int,
    val maintenanceTotalCents: Long,
    val netCostCents: Long,
    val dailyCostCents: Double,
    val unitCostCents: Double?, // BY_DAY -> dailyCostCents; BY_COUNT -> null if useCount == 0
    val purchaseAmortizationCents: Double?,
    val maintenanceAmortizationCents: Double?,
    val maintenanceRatio: Double, // 维护费 / 初始购入价
)

@Immutable
data class ItemWithDetails(
    val item: ItemEntity,
    val category: CategoryEntity,
    val maintenanceRecords: List<MaintenanceRecordEntity>,
    val usageLogs: List<UsageLogEntity>,
    val breakdown: CostBreakdown,
) {
    val calcMode: CalcMode get() = runCatching { CalcMode.valueOf(item.calcMode) }.getOrDefault(CalcMode.BY_DAY)
    val status: ItemStatus get() = runCatching { ItemStatus.valueOf(item.status) }.getOrDefault(ItemStatus.ACTIVE)
}

@Immutable
data class WishlistWithCategory(
    val wishlist: WishlistItemEntity,
    val category: CategoryEntity,
    val addedDays: Long,
    val effectiveCooldownDays: Int,
    val isReadyToBuy: Boolean,
    val remainingDays: Long,
) {
    val status: WishlistStatus get() = runCatching { WishlistStatus.valueOf(wishlist.status) }.getOrDefault(WishlistStatus.PENDING)
}

@Immutable
data class AssetSummary(
    val totalSpentCents: Long,       // 所有物品累计投入（初始购入 + 维护费）
    val activeDailyCostCents: Double, // 所有在役物品日均成本总和（按天 + 按次）
    val activeCount: Int,
    val soldCount: Int,
    val retiredCount: Int,
    val totalPurchaseCents: Long,
    val totalMaintenanceCents: Long,
    val totalResaleCents: Long,
    val activeNetCostCents: Long,
    val excludedNewActiveCount: Int = 0, // 开启新购阶梯过滤后暂未计入日成本汇总的在役物品数
)

@Immutable
data class WishlistSummary(
    val pendingCount: Int,
    val pendingTotalCents: Long,
    val droppedSavedCents: Long,
    val purchasedCount: Int,
    val droppedCount: Int,
)

@Immutable
data class CategorySpend(
    val category: CategoryEntity,
    val purchaseCents: Long,
    val maintenanceCents: Long,
    val itemCount: Int = 0,
) {
    val totalCents: Long get() = purchaseCents + maintenanceCents
}

@Immutable
data class ItemAttention(
    val detail: ItemWithDetails,
    val warrantyExpiringDays: Long? = null,
    val idleDays: Long? = null,
) {
    val hasWarrantyAlert: Boolean get() = warrantyExpiringDays != null
    val hasIdleAlert: Boolean get() = idleDays != null
}

@Immutable
data class MonthlySpend(
    val yearMonthLabel: String, // e.g., "2026年12月"
    val axisLabel: String,      // e.g., "12"
    val purchaseCents: Long,
    val maintenanceCents: Long,
) {
    val totalCents: Long get() = purchaseCents + maintenanceCents
}

@Immutable
data class LineageChain(
    val rootId: Long,
    val items: List<ItemWithDetails>, // chronological: gen 1 -> latest
    val totalPurchaseCents: Long,
    val totalMaintenanceCents: Long,
    val totalResaleCents: Long,
    val totalNetCostCents: Long,
    val totalSpanDays: Long,
    val annualCostCents: Double,
    val avgDaysPerGen: Long,
) {
    val generationCount: Int get() = items.size
    val latest: ItemWithDetails get() = items.last()
    val subcategoryLabel: String?
        get() = items.lastOrNull { !it.item.subcategory.isNullOrBlank() }?.item?.subcategory
    val totalGrossOutflowCents: Long
        get() = totalPurchaseCents + totalMaintenanceCents
    val resaleRecoveryRatio: Float
        get() = if (totalGrossOutflowCents > 0L) {
            (totalResaleCents.toFloat() / totalGrossOutflowCents.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    val displayTitle: String
        get() = subcategoryLabel ?: latest.category.name
}

@Immutable
data class LineageSuggestion(
    val key: String,
    val displayTitle: String,
    val items: List<ItemWithDetails>, // chronological: oldest -> newest
    val reason: String = "",
    val confidenceScore: Int = 0,
)

@Immutable
data class LineageNodeSnapshot(
    val itemId: Long,
    val replacedItemId: Long?,
    val status: String,
    val resalePrice: Long,
    val endDate: Long?,
)

data class ParsedOrderDraft(
    val name: String? = null,
    val priceCents: Long? = null,
    val purchaseDateEpochDay: Long? = null,
    val specTags: List<String> = emptyList(),
    val sourceHint: String? = null,
    val documentType: DocumentType = DocumentType.NON_ORDER,
    val documentConfidence: Float = 0f,
    val ocrFailed: Boolean = false,
    val ocrFailureReason: String? = null,
    val rawProductTitle: String? = null,
    val productEntities: ProductEntities? = null,
    val productNameCandidates: List<FieldCandidate<String>> = emptyList(),
    val amountCandidates: List<FieldCandidate<BigDecimal>> = emptyList(),
    val dateCandidates: List<FieldCandidate<LocalDate>> = emptyList(),
    val specificationCandidates: List<FieldCandidate<List<String>>> = emptyList(),
) {
    val hasAnyField: Boolean
        get() = !name.isNullOrBlank() || priceCents != null || purchaseDateEpochDay != null || specTags.isNotEmpty()
}
