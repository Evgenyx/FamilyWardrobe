package com.example.familywardrobe.data.repository

import com.example.familywardrobe.data.local.dao.CategoryDao
import com.example.familywardrobe.data.mapper.toDomain
import com.example.familywardrobe.data.mapper.toEntity
import com.example.familywardrobe.domain.model.Category
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepository @Inject constructor(private val dao: CategoryDao) {
    fun getAllCategories(): Flow<List<Category>> = dao.getAllCategories().map { it.map { it.toDomain() } }
    fun getRootCategories(): Flow<List<Category>> = dao.getRootCategories().map { it.map { it.toDomain() } }
    fun getSubCategories(parentId: Long): Flow<List<Category>> = dao.getSubCategories(parentId).map { it.map { it.toDomain() } }
    suspend fun getById(id: Long) = dao.getCategoryById(id)?.toDomain()
    suspend fun insert(category: Category) = dao.insertCategory(category.toEntity())
    suspend fun update(category: Category) = dao.updateCategory(category.toEntity())
    suspend fun delete(category: Category) = dao.deleteCategory(category.toEntity())
}