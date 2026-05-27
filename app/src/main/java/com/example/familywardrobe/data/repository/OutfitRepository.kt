package com.example.familywardrobe.data.repository

import com.example.familywardrobe.data.local.dao.OutfitDao
import com.example.familywardrobe.data.mapper.toDomain
import com.example.familywardrobe.data.mapper.toEntity
import com.example.familywardrobe.domain.model.Outfit
import com.example.familywardrobe.domain.model.OutfitItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OutfitRepository @Inject constructor(private val dao: OutfitDao) {
    fun getAllOutfits(): Flow<List<Outfit>> = dao.getAllOutfits().map { it.map { it.toDomain() } }
    suspend fun getById(id: Long) = dao.getOutfitById(id)?.toDomain()
    suspend fun insert(outfit: Outfit): Long = dao.insertOutfit(outfit.toEntity())
    suspend fun update(outfit: Outfit) = dao.updateOutfit(outfit.toEntity())
    suspend fun delete(outfit: Outfit) = dao.deleteOutfit(outfit.toEntity())
    fun getOutfitItems(outfitId: Long): Flow<List<OutfitItem>> = dao.getItemsForOutfit(outfitId).map { it.map { it.toDomain() } }
    suspend fun addItemToOutfit(item: OutfitItem) = dao.insertOutfitItem(item.toEntity())
    suspend fun removeItemFromOutfit(item: OutfitItem) = dao.deleteOutfitItem(item.toEntity())
    suspend fun clearOutfit(outfitId: Long) = dao.deleteAllItemsForOutfit(outfitId)
}