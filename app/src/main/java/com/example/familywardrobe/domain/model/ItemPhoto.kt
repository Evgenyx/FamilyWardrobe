package com.example.familywardrobe.domain.model

data class ItemPhoto(
    val id: Long = 0,
    val itemId: Long,
    val filePath: String,
    val isPrimary: Boolean,
    val sortOrder: Int
)