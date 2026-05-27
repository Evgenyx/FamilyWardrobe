package com.example.familywardrobe.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.familywardrobe.data.local.dao.*
import com.example.familywardrobe.data.local.entity.*

@Database(
    entities = [
        FamilyMemberEntity::class, ClothingItemEntity::class, CategoryEntity::class,
        ItemPhotoEntity::class, OutfitEntity::class, OutfitItemEntity::class, WearLogEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun familyMemberDao(): FamilyMemberDao
    abstract fun clothingItemDao(): ClothingItemDao
    abstract fun categoryDao(): CategoryDao
    abstract fun itemPhotoDao(): ItemPhotoDao
    abstract fun outfitDao(): OutfitDao
    abstract fun wearLogDao(): WearLogDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN level INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE categories ADD COLUMN description TEXT DEFAULT NULL")
            }
        }
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE outfits ADD COLUMN categoryId INTEGER DEFAULT NULL")
            }
        }
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN type TEXT DEFAULT 'WARDROBE'")
            }
        }
    }
}