package com.dalean.everthing.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.dalean.everthing.data.model.CategoryEntity
import com.dalean.everthing.data.model.ItemEntity
import com.dalean.everthing.data.model.MaintenanceRecordEntity
import com.dalean.everthing.data.model.UsageLogEntity
import com.dalean.everthing.data.model.WishlistItemEntity

@Database(
    entities = [
        CategoryEntity::class,
        ItemEntity::class,
        MaintenanceRecordEntity::class,
        UsageLogEntity::class,
        WishlistItemEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class EverthingDatabase : RoomDatabase() {

    abstract fun dao(): EverthingDao

    companion object {
        val DEFAULT_CATEGORIES = listOf(
            CategoryEntity(name = "数码电子", iconKey = "", sortOrder = 0),
            CategoryEntity(name = "家用电器", iconKey = "", sortOrder = 1),
            CategoryEntity(name = "家居生活", iconKey = "", sortOrder = 2),
            CategoryEntity(name = "服饰鞋包", iconKey = "", sortOrder = 3),
            CategoryEntity(name = "交通出行", iconKey = "", sortOrder = 4),
            CategoryEntity(name = "运动户外", iconKey = "", sortOrder = 5),
            CategoryEntity(name = "美妆护肤", iconKey = "", sortOrder = 6),
            CategoryEntity(name = "兴趣", iconKey = "", sortOrder = 7),
            CategoryEntity(name = "其他", iconKey = "", sortOrder = 8),
        )

        val LEGACY_CATEGORY_MERGE_MAP: Map<String, String> = mapOf(
            "数码" to "数码电子",
            "影音摄影" to "数码电子",
            "影音游戏" to "数码电子",
            "摄影" to "数码电子",
            "家电" to "家用电器",
            "家居日用" to "家居生活",
            "家居" to "家居生活",
            "日用个护" to "家居生活",
            "服饰箱包" to "服饰鞋包",
            "衣物" to "服饰鞋包",
            "鞋服" to "服饰鞋包",
            "箱包" to "服饰鞋包",
            "出行骑行" to "交通出行",
            "出行" to "交通出行",
            "爱车" to "交通出行",
            "美妆配饰" to "美妆护肤",
            "配饰美妆" to "美妆护肤",
            "兴趣其他" to "兴趣",
            "爱好" to "兴趣",
        )

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE items ADD COLUMN specTags TEXT")
                db.execSQL("ALTER TABLE wishlist_items ADD COLUMN specTags TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE items ADD COLUMN replacedItemId INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE items ADD COLUMN reviewRating TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE items ADD COLUMN reviewedAt INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE items ADD COLUMN reviewSnoozeUntil INTEGER DEFAULT NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_items_replacedItemId ON items(replacedItemId)")
                db.execSQL("ALTER TABLE wishlist_items ADD COLUMN buyReason TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE items ADD COLUMN warrantyMonths INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE items ADD COLUMN subcategory TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE wishlist_items ADD COLUMN subcategory TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN subcategories TEXT DEFAULT NULL")
            }
        }

        fun build(context: Context): EverthingDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                EverthingDatabase::class.java,
                "everthing.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .build()
        }
    }
}
