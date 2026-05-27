package com.example.familywardrobe.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "outfits")
data class OutfitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val notes: String? = null,
    val photoPath: String? = null,
    val isFavorite: Boolean = false,
    val categoryId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastWornDate: Long? = null
)