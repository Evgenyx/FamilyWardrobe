package com.example.familywardrobe.domain.model

data class Category(
    val id: Long = 0,
    val name: String,
    val parentId: Long?,
    val icon: String?,
    val sortOrder: Int,
    val level: Int? = null,
    val description: String? = null,
    val type: String = "WARDROBE"
)