package com.example.familywardrobe.domain.model

data class WearLog(
    val id: Long = 0,
    val date: Long,
    val outfitId: Long?,
    val itemId: Long?
)