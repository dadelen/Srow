package com.dalean.everthing.ui

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dalean.everthing.data.model.AppSkin
import com.dalean.everthing.data.model.AssetSummary
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.CategorySpend
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemAttention
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.ItemWithDetails
import com.dalean.everthing.data.model.LineageChain
import com.dalean.everthing.data.model.LineageNodeSnapshot
import com.dalean.everthing.data.model.LineageSuggestion
import com.dalean.everthing.data.model.MaintenanceRecordEntity
import com.dalean.everthing.data.model.MonthlySpend
import com.dalean.everthing.data.model.ThemeMode
import com.dalean.everthing.data.model.WishlistItemEntity
import com.dalean.everthing.data.model.WishlistStatus
import com.dalean.everthing.data.model.WishlistSummary
import com.dalean.everthing.data.model.WishlistWithCategory
import com.dalean.everthing.data.preferences.SettingsStore
import com.dalean.everthing.data.preferences.UserSettings
import com.dalean.everthing.data.repository.EverthingRepository
import com.dalean.everthing.data.storage.BackupImportMode
import com.dalean.everthing.data.storage.BackupImportSummary
import com.dalean.everthing.data.storage.BackupPayload
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.domain.LineageCalculator
import com.dalean.everthing.domain.RealityCheckCalculator
import com.dalean.everthing.domain.RealityCheckResult
import com.dalean.everthing.domain.WarrantyAndIdleEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

@Immutable
data class MainUiState(
    val isLoaded: Boolean = false,
    val categories: List<CategoryEntity> = emptyList(),
    val allItems: List<ItemWithDetails> = emptyList(),
    val filteredItems: List<ItemWithDetails> = emptyList(),
    val assetSummary: AssetSummary = AssetSummary(0, 0.0, 0, 0, 0, 0, 0, 0, 0),
    val selectedStatusFilter: ItemStatus? = null, // null = 全部
    val allWishlists: List<WishlistWithCategory> = emptyList(),
    val filteredWishlists: List<WishlistWithCategory> = emptyList(),
    val wishlistSummary: WishlistSummary = WishlistSummary(0, 0, 0, 0, 0),
    val selectedWishlistFilter: WishlistStatus = WishlistStatus.PENDING,
    val categorySpends: List<CategorySpend> = emptyList(),
    val monthlySpends: List<MonthlySpend> = emptyList(),
    val lineageChains: List<LineageChain> = emptyList(),
    val lineageSuggestions: List<LineageSuggestion> = emptyList(),
    val wishlistRealityChecks: Map<Long, RealityCheckResult> = emptyMap(),
    val attentionItems: List<ItemAttention> = emptyList(),
    val attentionItemIds: Set<Long> = emptySet(),
    val categoryUsageCounts: Map<Long, Int> = emptyMap(),
    val settings: UserSettings = UserSettings(),
    val todayEpochDay: Long = CostCalculator.todayEpochDay(),
)

private data class UiFilterState(
    val statusFilter: ItemStatus?,
    val wishlistStatus: WishlistStatus,
)

private data class DerivedData(
    val categories: List<CategoryEntity>,
    val allItems: List<ItemWithDetails>,
    val assetSummary: AssetSummary,
    val allWishlists: List<WishlistWithCategory>,
    val wishlistSummary: WishlistSummary,
    val categorySpends: List<CategorySpend>,
    val monthlySpends: List<MonthlySpend>,
    val lineageChains: List<LineageChain>,
    val lineageSuggestions: List<LineageSuggestion>,
    val wishlistRealityChecks: Map<Long, RealityCheckResult>,
    val attentionItems: List<ItemAttention>,
    val attentionItemIds: Set<Long>,
    val categoryUsageCounts: Map<Long, Int>,
    val settings: UserSettings,
    val todayEpochDay: Long,
)

class MainViewModel(
    private val repository: EverthingRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val statusFilter = MutableStateFlow<ItemStatus?>(null)
    private val wishlistFilter = MutableStateFlow(WishlistStatus.PENDING)
    private val todayEpochDay = MutableStateFlow(CostCalculator.todayEpochDay())

    private val uiFilterFlow = combine(
        statusFilter,
        wishlistFilter,
    ) { status, wishStatus ->
        UiFilterState(status, wishStatus)
    }

    private val dbFlow = combine(
        repository.categoriesFlow,
        repository.itemsFlow,
        repository.maintenanceFlow,
        repository.usageLogsFlow,
        repository.wishlistFlow,
    ) { categories, items, maintenance, usageLogs, wishlists ->
        DbSnapshot(categories, items, maintenance, usageLogs, wishlists)
    }

    private val derivedDbFlow = combine(
        dbFlow,
        settingsStore.settingsFlow,
        todayEpochDay,
    ) { db, settings, today ->
        val categoryMap = db.categories.associateBy { it.id }
        val fallbackCategory = db.categories.firstOrNull()
            ?: CategoryEntity(id = 0, name = "其他", iconKey = "box")
        val maintenanceByItem = db.maintenance.groupBy { it.itemId }
        val usageByItem = db.usageLogs.groupBy { it.itemId }

        val allItems = db.items.map { item ->
            val mRecords = maintenanceByItem[item.id].orEmpty()
            val uLogs = usageByItem[item.id].orEmpty()
            val breakdown = CostCalculator.calculateBreakdown(
                item = item,
                maintenanceRecords = mRecords,
                usageLogs = uLogs,
                todayEpochDay = today,
            )
            ItemWithDetails(
                item = item,
                category = categoryMap[item.categoryId] ?: fallbackCategory,
                maintenanceRecords = mRecords,
                usageLogs = uLogs,
                breakdown = breakdown,
            )
        }

        val assetSummary = CostCalculator.calculateAssetSummary(
            items = allItems,
            filterNewItemsByTier = settings.dailyCostTierFilterEnabled,
        )

        val allWishlists = db.wishlists.map { w ->
            val addedDays = CostCalculator.calculateWishlistAddedDays(w.createdDate, today)
            val cooldown = (w.cooldownDays ?: settings.defaultCooldownDays).coerceAtLeast(1)
            val remaining = (cooldown - addedDays).coerceAtLeast(0L)
            WishlistWithCategory(
                wishlist = w,
                category = categoryMap[w.categoryId] ?: fallbackCategory,
                addedDays = addedDays,
                effectiveCooldownDays = cooldown,
                isReadyToBuy = addedDays >= cooldown,
                remainingDays = remaining,
            )
        }
        val wishlistSummary = CostCalculator.calculateWishlistSummary(db.wishlists)

        val itemsByCat = allItems.groupBy { it.item.categoryId }
        val wishlistsByCat = db.wishlists.groupBy { it.categoryId }
        val categoryUsageCounts = db.categories.associate { cat ->
            cat.id to ((itemsByCat[cat.id]?.size ?: 0) + (wishlistsByCat[cat.id]?.size ?: 0))
        }
        val categorySpends = db.categories.mapNotNull { cat ->
            val catItems = itemsByCat[cat.id].orEmpty()
            val p = catItems.sumOf { it.item.purchasePrice }
            val m = catItems.sumOf { it.breakdown.maintenanceTotalCents }
            if (p + m > 0L) CategorySpend(cat, p, m, itemCount = catItems.size) else null
        }.sortedByDescending { it.totalCents }

        val attentionItems = allItems.mapNotNull { detail ->
            if (detail.status != ItemStatus.ACTIVE) return@mapNotNull null
            val warranty = WarrantyAndIdleEngine.evaluateWarranty(detail.item, detail.category.name, today)
            val expiringDays = warranty?.takeIf { it.isExpiringSoon }?.daysRemaining
            val idleDays = WarrantyAndIdleEngine.evaluateIdleAlert(detail, today)?.idleDays
            if (expiringDays != null || idleDays != null) {
                ItemAttention(
                    detail = detail,
                    warrantyExpiringDays = expiringDays,
                    idleDays = idleDays,
                )
            } else {
                null
            }
        }.sortedWith(
            compareByDescending<ItemAttention> { it.hasWarrantyAlert }
                .thenBy { it.warrantyExpiringDays ?: Long.MAX_VALUE }
                .thenByDescending { it.idleDays ?: 0L }
        )
        val attentionItemIds = attentionItems.mapTo(mutableSetOf()) { it.detail.item.id }

        val currentYm = YearMonth.from(LocalDate.ofEpochDay(today))
        val months = (11 downTo 0).map { currentYm.minusMonths(it.toLong()) }
        val minEpochDay = months.first().atDay(1).toEpochDay()
        val maxEpochDay = months.last().atEndOfMonth().toEpochDay()
        val purchaseByYm = mutableMapOf<YearMonth, Long>()
        val maintByYm = mutableMapOf<YearMonth, Long>()
        for (item in db.items) {
            if (item.purchaseDate in minEpochDay..maxEpochDay) {
                val ym = YearMonth.from(LocalDate.ofEpochDay(item.purchaseDate))
                purchaseByYm[ym] = (purchaseByYm[ym] ?: 0L) + item.purchasePrice
            }
        }
        for (record in db.maintenance) {
            if (record.occurDate in minEpochDay..maxEpochDay) {
                val ym = YearMonth.from(LocalDate.ofEpochDay(record.occurDate))
                maintByYm[ym] = (maintByYm[ym] ?: 0L) + record.amount
            }
        }
        val monthlySpends = months.map { ym ->
            MonthlySpend(
                yearMonthLabel = "${ym.year}年${ym.monthValue}月",
                axisLabel = "${ym.monthValue}",
                purchaseCents = purchaseByYm[ym] ?: 0L,
                maintenanceCents = maintByYm[ym] ?: 0L,
            )
        }

        val lineageChains = LineageCalculator.buildChains(allItems, today)
        val lineageSuggestions = LineageCalculator.findSuggestedLineages(
            allItems = allItems,
            existingChains = lineageChains,
            dismissedKeys = settings.dismissedLineageSuggestionKeys,
        )
        val wishlistRealityChecks = db.wishlists.mapNotNull { w ->
            RealityCheckCalculator.evaluate(w, allItems, lineageChains)?.let { w.id to it }
        }.toMap()

        DerivedData(
            categories = db.categories,
            allItems = allItems,
            assetSummary = assetSummary,
            allWishlists = allWishlists,
            wishlistSummary = wishlistSummary,
            categorySpends = categorySpends,
            monthlySpends = monthlySpends,
            lineageChains = lineageChains,
            lineageSuggestions = lineageSuggestions,
            wishlistRealityChecks = wishlistRealityChecks,
            attentionItems = attentionItems,
            attentionItemIds = attentionItemIds,
            categoryUsageCounts = categoryUsageCounts,
            settings = settings,
            todayEpochDay = today,
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<MainUiState> = combine(
        derivedDbFlow,
        uiFilterFlow,
    ) { derived, filter ->
        val filteredItems = CostCalculator.sortItemsByUnitCost(
            items = derived.allItems.filter { detail ->
                filter.statusFilter == null || detail.status == filter.statusFilter
            },
            descending = true,
        )

        val filteredWishlists = derived.allWishlists
            .filter { entry -> entry.status == filter.wishlistStatus }
            .sortedWith(
                compareByDescending<WishlistWithCategory> { it.wishlist.createdDate }
                    .thenByDescending { it.wishlist.id }
            )

        MainUiState(
            isLoaded = true,
            categories = derived.categories,
            allItems = derived.allItems,
            filteredItems = filteredItems,
            assetSummary = derived.assetSummary,
            selectedStatusFilter = filter.statusFilter,
            allWishlists = derived.allWishlists,
            filteredWishlists = filteredWishlists,
            wishlistSummary = derived.wishlistSummary,
            selectedWishlistFilter = filter.wishlistStatus,
            categorySpends = derived.categorySpends,
            monthlySpends = derived.monthlySpends,
            lineageChains = derived.lineageChains,
            lineageSuggestions = derived.lineageSuggestions,
            wishlistRealityChecks = derived.wishlistRealityChecks,
            attentionItems = derived.attentionItems,
            attentionItemIds = derived.attentionItemIds,
            categoryUsageCounts = derived.categoryUsageCounts,
            settings = derived.settings,
            todayEpochDay = derived.todayEpochDay,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MainUiState(),
        )

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategories()
            if (settingsStore.getSeededCategoryVersion() < 6) {
                repository.mergeMissingDefaultCategories()
                repository.backfillMissingSubcategories()
                settingsStore.setSeededCategoryVersion(6)
            }
            repository.pruneOrphanImages()
        }
    }

    fun discardUnreferencedImages(fileNames: List<String>) {
        if (fileNames.isEmpty()) return
        viewModelScope.launch {
            repository.deleteImagesIfUnreferenced(fileNames)
        }
    }

    fun refreshTodayDate() {
        todayEpochDay.value = CostCalculator.todayEpochDay()
    }

    fun resolveImageFile(fileName: String?): File? = repository.imageStorage.resolveImageFile(fileName)

    suspend fun importImageFromUri(uri: Uri): String? = repository.imageStorage.importFromUri(uri)

    fun toggleStatusFilter(status: ItemStatus?) {
        statusFilter.value = status
    }

    fun setWishlistFilter(status: WishlistStatus) {
        wishlistFilter.value = status
    }

    fun saveItem(
        item: ItemEntity,
        markReplacedStatus: ItemStatus? = null,
        replacedResaleCents: Long = 0L,
        onDone: (Long) -> Unit = {},
    ) {
        viewModelScope.launch {
            val id = repository.saveItem(item, markReplacedStatus, replacedResaleCents)
            onDone(id)
        }
    }

    fun deleteItem(item: ItemEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteItem(item)
            onDone()
        }
    }

    fun linkItemsAsLineage(
        orderedItemIds: List<Long>,
        retireActivePredecessors: Boolean = true,
        onDone: (List<LineageNodeSnapshot>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val snapshots = repository.linkItemsAsLineage(orderedItemIds, retireActivePredecessors)
            onDone(snapshots)
        }
    }

    fun restoreLineageSnapshots(snapshots: List<LineageNodeSnapshot>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.restoreLineageSnapshots(snapshots)
            onDone()
        }
    }

    fun unlinkItemFromLineage(itemId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.unlinkItemFromLineage(itemId)
            onDone()
        }
    }

    fun dissolveLineageChain(
        itemIds: List<Long>,
        subcategory: String? = null,
        restoreRetiredToActive: Boolean = false,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.dissolveLineageChain(itemIds, restoreRetiredToActive)
            // Prevent a freshly dissolved chain from immediately re-appearing as a suggestion
            subcategory?.trim()?.takeIf { it.isNotEmpty() }?.let { sub ->
                settingsStore.dismissLineageSuggestionKey(
                    LineageCalculator.suggestionFingerprint(sub, itemIds)
                )
            }
            onDone()
        }
    }

    fun dismissLineageSuggestion(key: String) {
        viewModelScope.launch {
            settingsStore.dismissLineageSuggestionKey(key)
        }
    }

    fun updateItemStatus(item: ItemEntity, newStatus: ItemStatus, resalePrice: Long = 0L, endDate: Long? = null) {
        viewModelScope.launch {
            repository.updateItemStatus(item, newStatus, resalePrice, endDate)
        }
    }

    fun saveMaintenance(record: MaintenanceRecordEntity) {
        viewModelScope.launch {
            repository.saveMaintenanceRecord(record)
        }
    }

    fun deleteMaintenance(record: MaintenanceRecordEntity) {
        viewModelScope.launch {
            repository.deleteMaintenanceRecord(record)
        }
    }

    fun addUsageLog(itemId: Long, usedDate: Long = CostCalculator.todayEpochDay(), note: String? = null, onInserted: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.addUsageLog(itemId, usedDate, note)
            onInserted(id)
        }
    }

    fun deleteUsageLog(logId: Long) {
        viewModelScope.launch {
            repository.deleteUsageLog(logId)
        }
    }

    fun saveWishlistItem(item: WishlistItemEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveWishlistItem(item)
            onDone(id)
        }
    }

    fun deleteWishlistItem(item: WishlistItemEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteWishlistItem(item)
            onDone()
        }
    }

    fun markWishlistDropped(item: WishlistItemEntity) {
        viewModelScope.launch {
            repository.markWishlistDropped(item)
        }
    }

    fun restoreWishlistPending(item: WishlistItemEntity) {
        viewModelScope.launch {
            repository.restoreWishlistPending(item)
        }
    }

    fun convertWishlistToAsset(
        wishlist: WishlistItemEntity,
        actualPriceCents: Long,
        purchaseDate: Long,
        calcMode: CalcMode,
        replacedItemId: Long? = null,
        markReplacedStatus: ItemStatus? = null,
        replacedResaleCents: Long = 0L,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.convertWishlistToAsset(
                wishlist = wishlist,
                actualPriceCents = actualPriceCents,
                purchaseDate = purchaseDate,
                calcMode = calcMode,
                replacedItemId = replacedItemId,
                markReplacedStatus = markReplacedStatus,
                replacedResaleCents = replacedResaleCents,
            )
            onDone()
        }
    }

    fun addCategory(
        name: String,
        iconKey: String,
        subcategories: String? = null,
        onResult: (Result<Long>) -> Unit = {},
    ) {
        viewModelScope.launch {
            onResult(repository.addCategory(name, iconKey, subcategories))
        }
    }

    fun updateCategory(
        category: CategoryEntity,
        subcategoryRenames: Map<String, String> = emptyMap(),
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            onResult(repository.updateCategory(category, subcategoryRenames))
        }
    }

    fun deleteCategory(category: CategoryEntity, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.deleteCategory(category)
            onResult(res)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setAppSkin(skin: AppSkin) {
        viewModelScope.launch { settingsStore.setAppSkin(skin) }
    }

    fun setDefaultCooldownDays(days: Int) {
        viewModelScope.launch { settingsStore.setDefaultCooldownDays(days) }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setRemindersEnabled(enabled) }
    }

    fun setDailyCostTierFilterEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDailyCostTierFilterEnabled(enabled) }
    }

    fun addSubcategoryToCategory(categoryId: Long, subcategory: String) {
        viewModelScope.launch { repository.addSubcategoryToCategory(categoryId, subcategory) }
    }

    fun reorderCategories(orderedCategoryIds: List<Long>) {
        viewModelScope.launch { repository.reorderCategories(orderedCategoryIds) }
    }

    fun migrateAndDeleteCategory(
        from: CategoryEntity,
        toCategoryId: Long,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = repository.migrateAndDeleteCategory(from, toCategoryId)
            onResult(res)
        }
    }

    fun exportBackup(uri: Uri, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onResult(repository.exportBackup(uri)) }
    }

    fun inspectBackup(uri: Uri, onResult: (Result<BackupPayload>) -> Unit) {
        viewModelScope.launch { onResult(repository.inspectBackup(uri)) }
    }

    fun importBackup(
        uri: Uri,
        mode: BackupImportMode = BackupImportMode.MERGE,
        onResult: (Result<BackupImportSummary>) -> Unit,
    ) {
        viewModelScope.launch {
            onResult(repository.importBackup(uri, mode))
        }
    }

    private data class DbSnapshot(
        val categories: List<CategoryEntity>,
        val items: List<ItemEntity>,
        val maintenance: List<com.dalean.everthing.data.model.MaintenanceRecordEntity>,
        val usageLogs: List<com.dalean.everthing.data.model.UsageLogEntity>,
        val wishlists: List<WishlistItemEntity>,
    )

    class Factory(
        private val repository: EverthingRepository,
        private val settingsStore: SettingsStore,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, settingsStore) as T
        }
    }
}
