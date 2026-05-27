package com.example.familywardrobe.data.repository

import com.example.familywardrobe.data.local.dao.ClothingItemDao
import com.example.familywardrobe.data.mapper.toDomain
import com.example.familywardrobe.data.mapper.toEntity
import com.example.familywardrobe.domain.model.ClothingItem
import com.example.familywardrobe.domain.model.LaundryStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClothingRepository @Inject constructor(private val dao: ClothingItemDao) {
    fun getAllItems(): Flow<List<ClothingItem>> = dao.getAllItems().map { it.map { it.toDomain() } }
    suspend fun getItemById(id: Long) = dao.getItemById(id)?.toDomain()
    fun getItemsByCategory(categoryId: Long): Flow<List<ClothingItem>> = dao.getItemsByCategory(categoryId).map { it.map { it.toDomain() } }
    fun getFavoriteItems(): Flow<List<ClothingItem>> = dao.getFavoriteItems().map { it.map { it.toDomain() } }
    suspend fun insert(item: ClothingItem): Long = dao.insertItem(item.toEntity())
    suspend fun update(item: ClothingItem) = dao.updateItem(item.toEntity())
    suspend fun delete(item: ClothingItem) = dao.deleteItem(item.toEntity())
    suspend fun setFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)
    suspend fun setLaundryStatus(id: Long, status: LaundryStatus) = dao.setLaundryStatus(id, status.name)
}