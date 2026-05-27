package com.example.familywardrobe.data.local.dao

import androidx.room.*
import com.example.familywardrobe.data.local.entity.ClothingItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ClothingItemDao {
    @Query("SELECT * FROM clothing_items ORDER BY updatedAt DESC")
    fun getAllItems(): Flow<List<ClothingItemEntity>>

    @Query("SELECT * FROM clothing_items WHERE id = :id")
    suspend fun getItemById(id: Long): ClothingItemEntity?

    @Query("SELECT * FROM clothing_items WHERE categoryId = :categoryId ORDER BY updatedAt DESC")
    fun getItemsByCategory(categoryId: Long): Flow<List<ClothingItemEntity>>

    @Query("SELECT * FROM clothing_items WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun getFavoriteItems(): Flow<List<ClothingItemEntity>>

    @Query("SELECT * FROM clothing_items WHERE laundryStatus = :status")
    fun getItemsByLaundryStatus(status: String): Flow<List<ClothingItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ClothingItemEntity): Long

    @Update
    suspend fun updateItem(item: ClothingItemEntity)

    @Delete
    suspend fun deleteItem(item: ClothingItemEntity)

    @Query("UPDATE clothing_items SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("UPDATE clothing_items SET laundryStatus = :status WHERE id = :id")
    suspend fun setLaundryStatus(id: Long, status: String)
}