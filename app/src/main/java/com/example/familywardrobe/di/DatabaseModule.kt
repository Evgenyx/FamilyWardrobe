package com.example.familywardrobe.di

import androidx.room.Room
import com.example.familywardrobe.data.local.AppDatabase
import com.example.familywardrobe.data.local.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import android.content.Context
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "family_wardrobe.db")
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4
            )
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideFamilyMemberDao(db: AppDatabase) = db.familyMemberDao()
    @Provides fun provideClothingItemDao(db: AppDatabase) = db.clothingItemDao()
    @Provides fun provideCategoryDao(db: AppDatabase) = db.categoryDao()
    @Provides fun provideItemPhotoDao(db: AppDatabase) = db.itemPhotoDao()
    @Provides fun provideOutfitDao(db: AppDatabase) = db.outfitDao()
    @Provides fun provideWearLogDao(db: AppDatabase) = db.wearLogDao()
}