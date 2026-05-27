package com.example.familywardrobe.domain.model

data class FamilyMember(
    val id: Long = 0,
    val name: String,
    val avatarPath: String? = null
)