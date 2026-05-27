package com.example.familywardrobe.domain.model

data class Outfit(
    val id: Long = 0,
    val name: String,
    val notes: String?,
    val photoPath: String?,
    val isFavorite: Boolean,
    val categoryId: Long? = null,
    val createdAt: Long,
    val lastWornDate: Long?
)