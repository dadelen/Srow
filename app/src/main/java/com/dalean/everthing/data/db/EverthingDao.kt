package com.dalean.everthing.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.dalean.everthing.data.model.CalcMode
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.ItemStatus
import com.dalean.everthing.data.model.LineageNodeSnapshot
import com.dalean.everthing.data.model.MaintenanceRecordEntity
import com.dalean.everthing.data.model.UsageLogEntity
import com.dalean.everthing.data.model.WishlistItemEntity
import com.dalean.everthing.data.model.WishlistStatus
import com.dalean.everthing.domain.classification.CategoryTaxonomy
import kotlinx.coroutines.flow.Flow

@Dao
interface EverthingDao {

    // ---- Categories ----
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: Long): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Transaction
    suspend fun updateCategoryOrders(categories: List<CategoryEntity>) {
        categories.forEach { updateCategory(it) }
    }

    @Query("UPDATE items SET subcategory = :newName WHERE categoryId = :categoryId AND subcategory = :oldName")
    suspend fun renameItemSubcategory(categoryId: Long, oldName: String, newName: String)

    @Query("UPDATE wishlist_items SET subcategory = :newName WHERE categoryId = :categoryId AND subcategory = :oldName")
    suspend fun renameWishlistSubcategory(categoryId: Long, oldName: String, newName: String)

    @Transaction
    suspend fun updateCategoryWithSubcategoryRenames(
        category: CategoryEntity,
        subcategoryRenames: Map<String, String>,
    ) {
        updateCategory(category)
        val validPairs = subcategoryRenames.entries
            .map { (oldName, newName) -> oldName.trim() to newName.trim() }
            .filter { (oldName, newName) -> oldName.isNotEmpty() && newName.isNotEmpty() && oldName != newName }
        if (validPairs.isEmpty()) return

        // Two-phase rename via unique temporary placeholders prevents chain/swap collisions (e.g. A->B & B->C)
        val staged = validPairs.mapIndexed { idx, (oldName, newName) ->
            Triple(oldName, "__stow_sub_rename_${category.id}_${idx}__", newName)
        }
        for ((oldName, tempName, _) in staged) {
            renameItemSubcategory(category.id, oldName, tempName)
            renameWishlistSubcategory(category.id, oldName, tempName)
        }
        for ((_, tempName, newName) in staged) {
            renameItemSubcategory(category.id, tempName, newName)
            renameWishlistSubcategory(category.id, tempName, newName)
        }
    }

    @Transaction
    suspend fun migrateAndDeleteCategory(
        fromCategory: CategoryEntity,
        toCategoryId: Long,
    ) {
        reassignItemsCategory(fromCategory.id, toCategoryId)
        reassignWishlistCategory(fromCategory.id, toCategoryId)
        deleteCategory(fromCategory)
    }

    @Query("SELECT COUNT(*) FROM items WHERE categoryId = :categoryId")
    suspend fun countItemsInCategory(categoryId: Long): Int

    @Query("SELECT COUNT(*) FROM wishlist_items WHERE categoryId = :categoryId")
    suspend fun countWishlistInCategory(categoryId: Long): Int

    @Query("UPDATE items SET categoryId = :toCategoryId WHERE categoryId = :fromCategoryId")
    suspend fun reassignItemsCategory(fromCategoryId: Long, toCategoryId: Long)

    @Query("UPDATE wishlist_items SET categoryId = :toCategoryId WHERE categoryId = :fromCategoryId")
    suspend fun reassignWishlistCategory(fromCategoryId: Long, toCategoryId: Long)

    @Transaction
    suspend fun migrateToStandardCategories(
        standardCategories: List<CategoryEntity>,
        mergeMap: Map<String, String>,
    ) {
        val existingByName = getAllCategories().associateBy { it.name }.toMutableMap()

        // 1. Ensure all standard categories exist and have clean sortOrder
        standardCategories.forEach { std ->
            val found = existingByName[std.name]
            if (found == null) {
                val newId = insertCategory(std)
                existingByName[std.name] = std.copy(id = newId)
            } else if (found.sortOrder != std.sortOrder) {
                val updated = found.copy(sortOrder = std.sortOrder)
                updateCategory(updated)
                existingByName[std.name] = updated
            }
        }

        // 2. Reassign items/wishlist from legacy duplicate categories and delete legacy ones
        mergeMap.forEach { (legacyName, targetName) ->
            val legacy = existingByName[legacyName] ?: return@forEach
            val target = existingByName[targetName] ?: return@forEach
            if (legacy.id != target.id) {
                reassignItemsCategory(legacy.id, target.id)
                reassignWishlistCategory(legacy.id, target.id)
                deleteCategory(legacy)
                existingByName.remove(legacyName)
            }
        }
    }

    // ---- Items ----
    @Query("SELECT * FROM items ORDER BY purchaseDate DESC, id DESC")
    fun observeItems(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items")
    suspend fun getAllItems(): List<ItemEntity>

    @Query("SELECT * FROM items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: Long): ItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<ItemEntity>)

    @Update
    suspend fun updateItem(item: ItemEntity)

    @Delete
    suspend fun deleteItem(item: ItemEntity)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun deleteItemById(id: Long)

    @Query("UPDATE items SET replacedItemId = :newPredecessorId WHERE replacedItemId = :oldPredecessorId")
    suspend fun relinkReplacedItems(oldPredecessorId: Long, newPredecessorId: Long?)

    @Transaction
    suspend fun saveItemWithPredecessorUpdate(
        item: ItemEntity,
        markReplacedStatus: ItemStatus?,
        replacedResaleCents: Long,
    ): Long {
        val id = if (item.id == 0L) {
            insertItem(item)
        } else {
            updateItem(item)
            item.id
        }
        val replacedId = item.replacedItemId
        if (replacedId != null && markReplacedStatus != null && markReplacedStatus != ItemStatus.ACTIVE) {
            val prev = getItemById(replacedId)
            if (prev != null) {
                val updatedPrev = when (markReplacedStatus) {
                    ItemStatus.SOLD -> prev.copy(
                        status = ItemStatus.SOLD.name,
                        resalePrice = replacedResaleCents,
                        endDate = item.purchaseDate,
                    )
                    ItemStatus.RETIRED -> prev.copy(
                        status = ItemStatus.RETIRED.name,
                        resalePrice = 0L,
                        endDate = item.purchaseDate,
                    )
                    ItemStatus.ACTIVE -> prev
                }
                updateItem(updatedPrev)
            }
        }
        return id
    }

    @Transaction
    suspend fun deleteItemRelinkingLineage(item: ItemEntity) {
        relinkReplacedItems(item.id, item.replacedItemId)
        deleteItem(item)
    }

    @Transaction
    suspend fun linkItemsAsLineage(
        orderedItemIds: List<Long>,
        retireActivePredecessors: Boolean = true,
    ): List<LineageNodeSnapshot> {
        if (orderedItemIds.size < 2) return emptyList()
        val loaded = orderedItemIds.mapNotNull { getItemById(it) }
        if (loaded.size < 2) return emptyList()
        val snapshots = loaded.map {
            LineageNodeSnapshot(
                itemId = it.id,
                replacedItemId = it.replacedItemId,
                status = it.status,
                resalePrice = it.resalePrice,
                endDate = it.endDate,
            )
        }
        for (i in loaded.indices) {
            val current = loaded[i]
            val prev = if (i > 0) loaded[i - 1] else null
            val next = if (i < loaded.lastIndex) loaded[i + 1] else null
            var updated = if (prev != null && current.replacedItemId != prev.id) {
                current.copy(replacedItemId = prev.id)
            } else {
                current
            }
            if (retireActivePredecessors && next != null && updated.status == ItemStatus.ACTIVE.name) {
                updated = updated.copy(
                    status = ItemStatus.RETIRED.name,
                    resalePrice = 0L,
                    endDate = next.purchaseDate.coerceAtLeast(updated.purchaseDate),
                )
            }
            if (updated != current) {
                updateItem(updated)
            }
        }
        return snapshots
    }

    @Transaction
    suspend fun restoreLineageSnapshots(snapshots: List<LineageNodeSnapshot>) {
        for (snap in snapshots) {
            val current = getItemById(snap.itemId) ?: continue
            val restored = current.copy(
                replacedItemId = snap.replacedItemId,
                status = snap.status,
                resalePrice = snap.resalePrice,
                endDate = snap.endDate,
            )
            if (restored != current) {
                updateItem(restored)
            }
        }
    }

    @Transaction
    suspend fun unlinkItemFromLineage(itemId: Long) {
        val target = getItemById(itemId) ?: return
        // Bridge any direct successor to target's predecessor so the remaining chain stays intact
        relinkReplacedItems(oldPredecessorId = target.id, newPredecessorId = target.replacedItemId)
        if (target.replacedItemId != null) {
            updateItem(target.copy(replacedItemId = null))
        }
    }

    @Transaction
    suspend fun dissolveLineageChain(
        itemIds: List<Long>,
        restoreRetiredToActive: Boolean = false,
    ) {
        for (id in itemIds) {
            val current = getItemById(id) ?: continue
            var updated = if (current.replacedItemId != null) {
                current.copy(replacedItemId = null)
            } else {
                current
            }
            if (restoreRetiredToActive && updated.status == ItemStatus.RETIRED.name) {
                updated = updated.copy(
                    status = ItemStatus.ACTIVE.name,
                    resalePrice = 0L,
                    endDate = null,
                )
            }
            if (updated != current) {
                updateItem(updated)
            }
        }
    }

    @Query("SELECT (SELECT COUNT(*) FROM items WHERE imagePath = :imagePath) + (SELECT COUNT(*) FROM wishlist_items WHERE imagePath = :imagePath)")
    suspend fun countImageReferences(imagePath: String): Int

    @Query("SELECT imagePath FROM items WHERE imagePath IS NOT NULL UNION SELECT imagePath FROM wishlist_items WHERE imagePath IS NOT NULL")
    suspend fun getAllReferencedImagePaths(): List<String>

    // ---- Maintenance Records ----
    @Query("SELECT * FROM maintenance_records ORDER BY occurDate DESC, id DESC")
    fun observeAllMaintenanceRecords(): Flow<List<MaintenanceRecordEntity>>

    @Query("SELECT * FROM maintenance_records")
    suspend fun getAllMaintenanceRecords(): List<MaintenanceRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaintenanceRecord(record: MaintenanceRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaintenanceRecords(records: List<MaintenanceRecordEntity>)

    @Update
    suspend fun updateMaintenanceRecord(record: MaintenanceRecordEntity)

    @Delete
    suspend fun deleteMaintenanceRecord(record: MaintenanceRecordEntity)

    // ---- Usage Logs ----
    @Query("SELECT * FROM usage_logs ORDER BY usedDate DESC, createdAt DESC")
    fun observeAllUsageLogs(): Flow<List<UsageLogEntity>>

    @Query("SELECT * FROM usage_logs")
    suspend fun getAllUsageLogs(): List<UsageLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsageLog(log: UsageLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsageLogs(logs: List<UsageLogEntity>)

    @Delete
    suspend fun deleteUsageLog(log: UsageLogEntity)

    @Query("DELETE FROM usage_logs WHERE id = :logId")
    suspend fun deleteUsageLogById(logId: Long)

    // ---- Wishlist ----
    @Query("SELECT * FROM wishlist_items ORDER BY createdDate DESC, id DESC")
    fun observeWishlistItems(): Flow<List<WishlistItemEntity>>

    @Query("SELECT * FROM wishlist_items")
    suspend fun getAllWishlistItems(): List<WishlistItemEntity>

    @Query("SELECT * FROM wishlist_items WHERE id = :id LIMIT 1")
    suspend fun getWishlistItemById(id: Long): WishlistItemEntity?

    @Transaction
    suspend fun convertWishlistToAsset(
        wishlist: WishlistItemEntity,
        actualPriceCents: Long,
        purchaseDate: Long,
        calcMode: CalcMode,
        replacedItemId: Long? = null,
        markReplacedStatus: ItemStatus? = null,
        replacedResaleCents: Long = 0L,
    ): Long {
        val newItemId = saveItemWithPredecessorUpdate(
            item = ItemEntity(
                name = wishlist.name,
                categoryId = wishlist.categoryId,
                purchasePrice = actualPriceCents,
                purchaseDate = purchaseDate,
                calcMode = calcMode.name,
                status = ItemStatus.ACTIVE.name,
                imagePath = wishlist.imagePath,
                iconKey = wishlist.iconKey,
                note = wishlist.note,
                specTags = wishlist.specTags,
                subcategory = wishlist.subcategory,
                replacedItemId = replacedItemId,
            ),
            markReplacedStatus = markReplacedStatus,
            replacedResaleCents = replacedResaleCents,
        )
        updateWishlistItem(
            wishlist.copy(
                status = WishlistStatus.PURCHASED.name,
                convertedItemId = newItemId,
            )
        )
        return newItemId
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWishlistItem(item: WishlistItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWishlistItems(items: List<WishlistItemEntity>)

    @Update
    suspend fun updateWishlistItem(item: WishlistItemEntity)

    @Delete
    suspend fun deleteWishlistItem(item: WishlistItemEntity)

    // ---- Backup Replace ----
    @Query("DELETE FROM usage_logs")
    suspend fun clearUsageLogs()

    @Query("DELETE FROM maintenance_records")
    suspend fun clearMaintenanceRecords()

    @Query("DELETE FROM wishlist_items")
    suspend fun clearWishlistItems()

    @Query("DELETE FROM items")
    suspend fun clearItems()

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    @Query("UPDATE items SET replacedItemId = :replacedItemId WHERE id = :itemId")
    suspend fun updateItemReplacedId(itemId: Long, replacedItemId: Long?)

    @Transaction
    suspend fun replaceAllData(
        categories: List<CategoryEntity>,
        items: List<ItemEntity>,
        maintenanceRecords: List<MaintenanceRecordEntity>,
        usageLogs: List<UsageLogEntity>,
        wishlistItems: List<WishlistItemEntity>,
    ) {
        clearUsageLogs()
        clearMaintenanceRecords()
        clearWishlistItems()
        clearItems()
        clearCategories()
        insertCategories(categories)
        insertItems(items)
        insertMaintenanceRecords(maintenanceRecords)
        insertUsageLogs(usageLogs)
        insertWishlistItems(wishlistItems)
    }

    @Transaction
    suspend fun mergeBackupData(
        categories: List<CategoryEntity>,
        items: List<ItemEntity>,
        maintenanceRecords: List<MaintenanceRecordEntity>,
        usageLogs: List<UsageLogEntity>,
        wishlistItems: List<WishlistItemEntity>,
        imageNameMap: Map<String, String> = emptyMap(),
    ): BackupMergeCounts {
        // 1. Merge categories by normalized name; union custom subcategories if present
        val existingCats = getAllCategories()
        val existingByName = existingCats.associateBy { it.name.trim().lowercase() }.toMutableMap()
        var nextSortOrder = (existingCats.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val catIdMap = mutableMapOf<Long, Long>()

        for (incoming in categories) {
            val key = incoming.name.trim().lowercase()
            if (key.isEmpty()) continue
            val existing = existingByName[key]
            if (existing != null) {
                catIdMap[incoming.id] = existing.id
                if (!incoming.subcategories.isNullOrBlank()) {
                    val localSubs = CategoryTaxonomy.presetsFor(existing)
                    val incomingSubs = CategoryTaxonomy.presetsFor(incoming)
                    val mergedSubs = (localSubs + incomingSubs).distinct()
                    if (mergedSubs != localSubs) {
                        val updated = existing.copy(subcategories = mergedSubs.joinToString("\n"))
                        updateCategory(updated)
                        existingByName[key] = updated
                    }
                }
            } else {
                val insertedId = insertCategory(
                    incoming.copy(id = 0L, name = incoming.name.trim(), sortOrder = nextSortOrder++)
                )
                catIdMap[incoming.id] = insertedId
                existingByName[key] = incoming.copy(id = insertedId, name = incoming.name.trim())
            }
        }

        val fallbackCategoryId = existingByName["其他"]?.id
            ?: existingByName.values.firstOrNull()?.id
            ?: insertCategory(CategoryEntity(name = "其他", iconKey = "", sortOrder = nextSortOrder++))

        // 2. Merge items with business-fingerprint deduplication and two-phase replacedItemId remap
        val existingItems = getAllItems()
        val itemIdByFingerprint = existingItems.associateTo(mutableMapOf()) {
            Triple(it.name.trim().lowercase(), it.purchaseDate, it.purchasePrice) to it.id
        }
        val itemIdMap = mutableMapOf<Long, Long>()
        val insertedOldItems = mutableListOf<ItemEntity>()
        val insertedOldItemIds = mutableSetOf<Long>()
        var importedItems = 0
        var skippedDuplicates = 0

        for (incoming in items) {
            val fp = Triple(incoming.name.trim().lowercase(), incoming.purchaseDate, incoming.purchasePrice)
            val existingId = itemIdByFingerprint[fp]
            if (existingId != null) {
                itemIdMap[incoming.id] = existingId
                skippedDuplicates++
                continue
            }
            val mappedCategoryId = catIdMap[incoming.categoryId] ?: fallbackCategoryId
            val mappedImage = incoming.imagePath?.let { imageNameMap[it] ?: it }
            val newId = insertItem(
                incoming.copy(
                    id = 0L,
                    categoryId = mappedCategoryId,
                    imagePath = mappedImage,
                    replacedItemId = null,
                )
            )
            itemIdMap[incoming.id] = newId
            itemIdByFingerprint[fp] = newId
            insertedOldItems.add(incoming)
            insertedOldItemIds.add(incoming.id)
            importedItems++
        }

        // Second phase: restore lineage links among merged/existing items
        for (oldItem in insertedOldItems) {
            val oldReplacedId = oldItem.replacedItemId ?: continue
            val newSelfId = itemIdMap[oldItem.id] ?: continue
            val newReplacedId = itemIdMap[oldReplacedId] ?: continue
            if (newReplacedId != newSelfId) {
                updateItemReplacedId(newSelfId, newReplacedId)
            }
        }

        // 3. Merge maintenance records and usage logs only for newly inserted items
        val remappedMaintenance = maintenanceRecords.mapNotNull { rec ->
            if (rec.itemId !in insertedOldItemIds) return@mapNotNull null
            val newItemId = itemIdMap[rec.itemId] ?: return@mapNotNull null
            rec.copy(id = 0L, itemId = newItemId)
        }
        if (remappedMaintenance.isNotEmpty()) {
            insertMaintenanceRecords(remappedMaintenance)
        }

        val remappedUsageLogs = usageLogs.mapNotNull { log ->
            if (log.itemId !in insertedOldItemIds) return@mapNotNull null
            val newItemId = itemIdMap[log.itemId] ?: return@mapNotNull null
            log.copy(id = 0L, itemId = newItemId)
        }
        if (remappedUsageLogs.isNotEmpty()) {
            insertUsageLogs(remappedUsageLogs)
        }

        // 4. Merge wishlist items with business-fingerprint deduplication and convertedItemId remap
        val existingWishlists = getAllWishlistItems()
        val wishlistFingerprints = existingWishlists.mapTo(mutableSetOf()) {
            Triple(it.name.trim().lowercase(), it.estimatedPrice, it.createdDate)
        }
        var importedWishlist = 0

        for (incoming in wishlistItems) {
            val fp = Triple(incoming.name.trim().lowercase(), incoming.estimatedPrice, incoming.createdDate)
            if (fp in wishlistFingerprints) {
                skippedDuplicates++
                continue
            }
            val mappedCategoryId = catIdMap[incoming.categoryId] ?: fallbackCategoryId
            val mappedImage = incoming.imagePath?.let { imageNameMap[it] ?: it }
            val mappedConvertedId = incoming.convertedItemId?.let { itemIdMap[it] }
            insertWishlistItem(
                incoming.copy(
                    id = 0L,
                    categoryId = mappedCategoryId,
                    imagePath = mappedImage,
                    convertedItemId = mappedConvertedId,
                )
            )
            wishlistFingerprints.add(fp)
            importedWishlist++
        }

        return BackupMergeCounts(
            importedItems = importedItems,
            importedWishlist = importedWishlist,
            skippedDuplicates = skippedDuplicates,
        )
    }
}

data class BackupMergeCounts(
    val importedItems: Int,
    val importedWishlist: Int,
    val skippedDuplicates: Int,
)
