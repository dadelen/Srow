package com.dalean.everthing.data.repository

import android.content.Context
import android.net.Uri
import com.dalean.everthing.data.db.EverthingDao
import com.dalean.everthing.data.db.EverthingDatabase
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.LineageNodeSnapshot
import com.dalean.everthing.data.model.MaintenanceRecordEntity
import com.dalean.everthing.data.model.UsageLogEntity
import com.dalean.everthing.data.model.WishlistItemEntity
import com.dalean.everthing.data.model.WishlistStatus
import com.dalean.everthing.data.storage.BackupImportMode
import com.dalean.everthing.data.storage.BackupImportSummary
import com.dalean.everthing.data.storage.BackupManager
import com.dalean.everthing.data.storage.BackupPayload
import com.dalean.everthing.data.storage.ImageStorage
import com.dalean.everthing.domain.CostCalculator
import com.dalean.everthing.domain.ItemSubcategoryMatcher
import com.dalean.everthing.domain.classification.CategoryTaxonomy
import com.dalean.everthing.reminder.ReminderNotifier
import com.dalean.everthing.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow

class EverthingRepository(
    private val context: Context,
    private val dao: EverthingDao,
    val imageStorage: ImageStorage,
    private val backupManager: BackupManager,
) {
    val categoriesFlow: Flow<List<CategoryEntity>> = dao.observeCategories()
    val itemsFlow: Flow<List<ItemEntity>> = dao.observeItems()
    val maintenanceFlow: Flow<List<MaintenanceRecordEntity>> = dao.observeAllMaintenanceRecords()
    val usageLogsFlow: Flow<List<UsageLogEntity>> = dao.observeAllUsageLogs()
    val wishlistFlow: Flow<List<WishlistItemEntity>> = dao.observeWishlistItems()

    suspend fun ensureDefaultCategories() {
        if (dao.getAllCategories().isEmpty()) {
            dao.insertCategories(EverthingDatabase.DEFAULT_CATEGORIES)
        }
    }

    suspend fun mergeMissingDefaultCategories() {
        dao.migrateToStandardCategories(
            standardCategories = EverthingDatabase.DEFAULT_CATEGORIES,
            mergeMap = EverthingDatabase.LEGACY_CATEGORY_MERGE_MAP,
        )
    }

    suspend fun backfillMissingSubcategories() {
        val items = dao.getAllItems()
        for (item in items) {
            if (item.subcategory.isNullOrBlank()) {
                val resolved = ItemSubcategoryMatcher.resolve(item.iconKey, item.name)
                if (!resolved.isNullOrBlank()) {
                    dao.updateItem(item.copy(subcategory = resolved))
                }
            }
        }
        val wishlists = dao.getAllWishlistItems()
        for (w in wishlists) {
            if (w.subcategory.isNullOrBlank()) {
                val resolved = ItemSubcategoryMatcher.resolve(w.iconKey, w.name)
                if (!resolved.isNullOrBlank()) {
                    dao.updateWishlistItem(w.copy(subcategory = resolved))
                }
            }
        }
    }

    suspend fun addCategory(
        name: String,
        iconKey: String = "",
        subcategories: String? = null,
    ): Result<Long> = runCatching {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "分类名不能为空" }
        val nextOrder = (dao.getAllCategories().maxOfOrNull { it.sortOrder } ?: -1) + 1
        dao.insertCategory(
            CategoryEntity(
                name = trimmed,
                iconKey = iconKey,
                sortOrder = nextOrder,
                subcategories = subcategories,
            )
        )
    }

    suspend fun updateCategory(
        category: CategoryEntity,
        subcategoryRenames: Map<String, String> = emptyMap(),
    ): Result<Unit> = runCatching {
        require(category.name.trim().isNotEmpty()) { "分类名不能为空" }
        val sanitized = category.copy(name = category.name.trim())
        if (subcategoryRenames.isEmpty()) {
            dao.updateCategory(sanitized)
        } else {
            dao.updateCategoryWithSubcategoryRenames(sanitized, subcategoryRenames)
        }
    }

    suspend fun deleteCategory(category: CategoryEntity): Result<Unit> = runCatching {
        val usedByItems = dao.countItemsInCategory(category.id)
        val usedByWishlist = dao.countWishlistInCategory(category.id)
        require(usedByItems == 0 && usedByWishlist == 0) {
            "该分类下还有 ${usedByItems + usedByWishlist} 条记录，请先修改它们的分类再删除"
        }
        dao.deleteCategory(category)
    }

    suspend fun addSubcategoryToCategory(categoryId: Long, subcategory: String): Result<Unit> = runCatching {
        val clean = subcategory.trim()
        require(clean.isNotEmpty()) { "细分类名不能为空" }
        val category = dao.getCategoryById(categoryId) ?: return@runCatching
        val current = CategoryTaxonomy.presetsFor(category)
        if (clean in current) return@runCatching
        val updated = current + clean
        dao.updateCategory(category.copy(subcategories = updated.joinToString("\n")))
    }

    suspend fun reorderCategories(orderedCategoryIds: List<Long>): Result<Unit> = runCatching {
        val list = dao.getAllCategories()
        val byId = list.associateBy { it.id }
        val orderedIdsSet = orderedCategoryIds.toSet()
        val ordered = orderedCategoryIds.mapNotNull { byId[it] }
        val remaining = list.filter { it.id !in orderedIdsSet }
        val reindexed = (ordered + remaining).mapIndexed { order, cat -> cat.copy(sortOrder = order) }
        dao.updateCategoryOrders(reindexed)
    }

    suspend fun migrateAndDeleteCategory(
        fromCategory: CategoryEntity,
        toCategoryId: Long,
    ): Result<Unit> = runCatching {
        require(fromCategory.id != toCategoryId) { "目标分类不能与当前分类相同" }
        dao.migrateAndDeleteCategory(fromCategory, toCategoryId)
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun deleteImageIfUnreferenced(imagePath: String?) {
        if (imagePath.isNullOrBlank()) return
        if (dao.countImageReferences(imagePath) == 0) {
            imageStorage.deleteImage(imagePath)
        }
    }

    suspend fun deleteImagesIfUnreferenced(imagePaths: List<String>) {
        imagePaths.distinct().forEach { deleteImageIfUnreferenced(it) }
    }

    suspend fun pruneOrphanImages(minAgeMillis: Long = 10L * 60L * 1000L) {
        val referenced = dao.getAllReferencedImagePaths().toSet()
        imageStorage.pruneOrphanImages(referenced, minAgeMillis = minAgeMillis)
    }

    suspend fun saveItem(
        item: ItemEntity,
        markReplacedStatus: ItemStatus? = null,
        replacedResaleCents: Long = 0L,
    ): Long {
        val sanitized = if (item.id != 0L && item.replacedItemId == item.id) {
            item.copy(replacedItemId = null)
        } else {
            item
        }
        val previousImagePath = if (sanitized.id != 0L) {
            dao.getItemById(sanitized.id)?.imagePath
        } else {
            null
        }
        val id = dao.saveItemWithPredecessorUpdate(
            item = sanitized,
            markReplacedStatus = markReplacedStatus,
            replacedResaleCents = replacedResaleCents,
        )
        if (previousImagePath != null && previousImagePath != sanitized.imagePath) {
            deleteImageIfUnreferenced(previousImagePath)
        }
        WidgetUpdater.refreshAllAsync(context)
        return id
    }

    suspend fun deleteItem(item: ItemEntity) {
        dao.deleteItemRelinkingLineage(item)
        deleteImageIfUnreferenced(item.imagePath)
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun linkItemsAsLineage(
        orderedItemIds: List<Long>,
        retireActivePredecessors: Boolean = true,
    ): List<LineageNodeSnapshot> {
        val snapshots = dao.linkItemsAsLineage(orderedItemIds, retireActivePredecessors)
        WidgetUpdater.refreshAllAsync(context)
        return snapshots
    }

    suspend fun restoreLineageSnapshots(snapshots: List<LineageNodeSnapshot>) {
        if (snapshots.isEmpty()) return
        dao.restoreLineageSnapshots(snapshots)
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun unlinkItemFromLineage(itemId: Long) {
        dao.unlinkItemFromLineage(itemId)
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun dissolveLineageChain(
        itemIds: List<Long>,
        restoreRetiredToActive: Boolean = false,
    ) {
        if (itemIds.isEmpty()) return
        dao.dissolveLineageChain(itemIds, restoreRetiredToActive)
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun updateItemStatus(
        item: ItemEntity,
        newStatus: ItemStatus,
        resalePrice: Long = 0L,
        endDate: Long? = null,
    ) {
        val updated = when (newStatus) {
            ItemStatus.ACTIVE -> item.copy(status = ItemStatus.ACTIVE.name, resalePrice = 0L, endDate = null)
            ItemStatus.SOLD -> item.copy(
                status = ItemStatus.SOLD.name,
                resalePrice = resalePrice,
                endDate = endDate ?: CostCalculator.todayEpochDay()
            )
            ItemStatus.RETIRED -> item.copy(
                status = ItemStatus.RETIRED.name,
                resalePrice = 0L,
                endDate = endDate ?: CostCalculator.todayEpochDay()
            )
        }
        dao.updateItem(updated)
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun saveMaintenanceRecord(record: MaintenanceRecordEntity): Long {
        val id = if (record.id == 0L) {
            dao.insertMaintenanceRecord(record)
        } else {
            dao.updateMaintenanceRecord(record)
            record.id
        }
        WidgetUpdater.refreshAllAsync(context)
        return id
    }

    suspend fun deleteMaintenanceRecord(record: MaintenanceRecordEntity) {
        dao.deleteMaintenanceRecord(record)
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun addUsageLog(itemId: Long, usedDate: Long = CostCalculator.todayEpochDay(), note: String? = null): Long {
        val id = dao.insertUsageLog(
            UsageLogEntity(
                itemId = itemId,
                usedDate = usedDate,
                createdAt = System.currentTimeMillis(),
                note = note?.trim()?.takeIf { it.isNotEmpty() },
            )
        )
        WidgetUpdater.refreshAllAsync(context)
        return id
    }

    suspend fun deleteUsageLog(logId: Long) {
        dao.deleteUsageLogById(logId)
        WidgetUpdater.refreshAllAsync(context)
    }

    suspend fun saveWishlistItem(item: WishlistItemEntity): Long {
        val previousImagePath = if (item.id != 0L) {
            dao.getWishlistItemById(item.id)?.imagePath
        } else {
            null
        }
        val id = if (item.id == 0L) {
            dao.insertWishlistItem(item)
        } else {
            dao.updateWishlistItem(item)
            item.id
        }
        if (previousImagePath != null && previousImagePath != item.imagePath) {
            deleteImageIfUnreferenced(previousImagePath)
        }
        return id
    }

    suspend fun deleteWishlistItem(item: WishlistItemEntity) {
        dao.deleteWishlistItem(item)
        deleteImageIfUnreferenced(item.imagePath)
    }

    suspend fun markWishlistDropped(item: WishlistItemEntity) {
        dao.updateWishlistItem(item.copy(status = WishlistStatus.DROPPED.name))
    }

    suspend fun restoreWishlistPending(item: WishlistItemEntity) {
        dao.updateWishlistItem(item.copy(status = WishlistStatus.PENDING.name))
    }

    suspend fun convertWishlistToAsset(
        wishlist: WishlistItemEntity,
        actualPriceCents: Long,
        purchaseDate: Long,
        calcMode: CalcMode,
        replacedItemId: Long? = null,
        markReplacedStatus: ItemStatus? = null,
        replacedResaleCents: Long = 0L,
    ): Long {
        val newItemId = dao.convertWishlistToAsset(
            wishlist = wishlist,
            actualPriceCents = actualPriceCents,
            purchaseDate = purchaseDate,
            calcMode = calcMode,
            replacedItemId = replacedItemId,
            markReplacedStatus = markReplacedStatus,
            replacedResaleCents = replacedResaleCents,
        )
        WidgetUpdater.refreshAllAsync(context)
        return newItemId
    }

    suspend fun exportBackup(uri: Uri): Result<Unit> = backupManager.exportToZip(uri)

    suspend fun inspectBackup(uri: Uri): Result<BackupPayload> = backupManager.inspectZip(uri)

    suspend fun importBackup(
        uri: Uri,
        mode: BackupImportMode = BackupImportMode.MERGE,
    ): Result<BackupImportSummary> {
        val res = backupManager.importFromZip(uri, mode)
        if (res.isSuccess) {
            mergeMissingDefaultCategories()
            backfillMissingSubcategories()
            if (mode == BackupImportMode.OVERWRITE) {
                ReminderNotifier.clearSentHistory(context)
            }
            WidgetUpdater.refreshAllAsync(context)
        }
        return res
    }
}
