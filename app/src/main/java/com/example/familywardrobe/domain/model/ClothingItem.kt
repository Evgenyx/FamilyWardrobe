package com.example.familywardrobe.domain.model

data class ClothingItem(
    val id: Long = 0,
    val name: String,
    val description: String?,
    val categoryId: Long,
    val color: String?,
    val brand: String?,
    val size: String?,
    val material: String?,
    val season: String?,
    val purchaseDate: Long?,
    val price: Double?,
    val isFavorite: Boolean,
    val ownerId: Long,
    val laundryStatus: LaundryStatus,
    val wearCount: Int,
    val lastWornDate: Long?,
    val createdAt: Long,
    val updatedAt: Long
)

enum class LaundryStatus { CLEAN, DIRTY, WASHING }