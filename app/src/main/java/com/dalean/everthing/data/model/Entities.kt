package com.dalean.everthing.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Immutable
@Serializable
@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String,
    val sortOrder: Int = 0,
    val subcategories: String? = null,
)

@Immutable
@Serializable
@Entity(
    tableName = "items",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("categoryId"), Index("status"), Index("replacedItemId")]
)
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val categoryId: Long,
    val purchasePrice: Long, // 分
    val purchaseDate: Long,  // LocalDate.toEpochDay()
    val calcMode: String = CalcMode.BY_DAY.name,
    val status: String = ItemStatus.ACTIVE.name,
    val resalePrice: Long = 0L, // 分
    val endDate: Long? = null,  // LocalDate.toEpochDay()
    val imagePath: String? = null,
    val iconKey: String? = null,
    val note: String? = null,
    val specTags: String? = null,
    val replacedItemId: Long? = null,
    val reviewRating: String? = null,
    val reviewedAt: Long? = null,
    val reviewSnoozeUntil: Long? = null,
    val warrantyMonths: Int? = null, // null = follow category default, 0 = none, >0 = custom months
    val subcategory: String? = null,
)

@Immutable
@Serializable
@Entity(
    tableName = "maintenance_records",
    foreignKeys = [
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("itemId")]
)
data class MaintenanceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val amount: Long, // 分
    val costType: String,
    val occurDate: Long, // LocalDate.toEpochDay()
    val note: String? = null,
)

@Immutable
@Serializable
@Entity(
    tableName = "usage_logs",
    foreignKeys = [
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("itemId"), Index("usedDate")]
)
data class UsageLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val usedDate: Long, // LocalDate.toEpochDay()
    val createdAt: Long = System.currentTimeMillis(),
    val note: String? = null,
)

@Immutable
@Serializable
@Entity(
    tableName = "wishlist_items",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("categoryId"), Index("status")]
)
data class WishlistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val categoryId: Long,
    val estimatedPrice: Long, // 分
    val createdDate: Long,    // LocalDate.toEpochDay()
    val cooldownDays: Int? = null,
    val status: String = WishlistStatus.PENDING.name,
    val convertedItemId: Long? = null,
    val imagePath: String? = null,
    val iconKey: String? = null,
    val note: String? = null,
    val specTags: String? = null,
    val buyReason: String? = null,
    val subcategory: String? = null,
)

object SpecTagCodec {
    fun decode(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun encode(tags: List<String>): String? {
        val cleaned = tags.map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        return cleaned.takeIf { it.isNotEmpty() }?.joinToString("\n")
    }
}
