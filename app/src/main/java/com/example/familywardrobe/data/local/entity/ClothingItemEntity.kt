package com.example.familywardrobe.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clothing_items")
data class ClothingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String? = null,
    val categoryId: Long,
    val color: String? = null,
    val brand: String? = null,
    val size: String? = null,
    val material: String? = null,
    val season: String? = null,
    val purchaseDate: Long? = null,
    val price: Double? = null,
    val isFavorite: Boolean = false,
    val ownerId: Long = 1L,
    val laundryStatus: String = "CLEAN",
    val wearCount: Int = 0,
    val lastWornDate: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)