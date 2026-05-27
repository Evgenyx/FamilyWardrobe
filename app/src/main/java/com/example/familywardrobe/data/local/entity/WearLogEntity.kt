package com.example.familywardrobe.data.local.entity
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wear_log")
data class WearLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long, // timestamp начала дня
    val outfitId: Long? = null,
    val itemId: Long? = null
)