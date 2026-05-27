package com.example.familywardrobe.data.local.dao

import androidx.room.*
import com.example.familywardrobe.data.local.entity.OutfitEntity
import com.example.familywardrobe.data.local.entity.OutfitItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OutfitDao {
    @Query("SELECT * FROM outfits ORDER BY createdAt DESC")
    fun getAllOutfits(): Flow<List<OutfitEntity>>

    @Query("SELECT * FROM outfits WHERE id = :id")
    suspend fun getOutfitById(id: Long): OutfitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOutfit(outfit: OutfitEntity): Long

    @Update
    suspend fun updateOutfit(outfit: OutfitEntity)

    @Delete
    suspend fun deleteOutfit(outfit: OutfitEntity)

    @Query("SELECT * FROM outfit_items WHERE outfitId = :outfitId")
    fun getItemsForOutfit(outfitId: Long): Flow<List<OutfitItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOutfitItem(item: OutfitItemEntity)

    @Delete
    suspend fun deleteOutfitItem(item: OutfitItemEntity)

    @Query("DELETE FROM outfit_items WHERE outfitId = :outfitId")
    suspend fun deleteAllItemsForOutfit(outfitId: Long)
}