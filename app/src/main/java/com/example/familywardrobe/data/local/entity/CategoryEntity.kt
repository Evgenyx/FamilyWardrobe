package com.example.familywardrobe.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [Index(value = ["level"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val parentId: Long? = null,
    val icon: String? = null,
    val sortOrder: Int = 0,
    val level: Int? = null,
    val description: String? = null,
    val type: String = "WARDROBE" // WARDROBE или OUTFIT
)