package com.example.familywardrobe.data.local.dao

import androidx.room.*
import com.example.familywardrobe.data.local.entity.ItemPhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemPhotoDao {
    @Query("SELECT * FROM item_photos WHERE itemId = :itemId ORDER BY sortOrder")
    fun getPhotosForItem(itemId: Long): Flow<List<ItemPhotoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: ItemPhotoEntity): Long

    @Update
    suspend fun updatePhoto(photo: ItemPhotoEntity)

    @Delete
    suspend fun deletePhoto(photo: ItemPhotoEntity)

    @Query("DELETE FROM item_photos WHERE itemId = :itemId")
    suspend fun deletePhotosByItemId(itemId: Long)
}