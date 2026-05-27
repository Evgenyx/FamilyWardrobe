package com.example.familywardrobe.data.local.entity
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "outfit_items",
    primaryKeys = ["outfitId", "itemId"],
    foreignKeys = [
        ForeignKey(entity = OutfitEntity::class, parentColumns = ["id"], childColumns = ["outfitId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ClothingItemEntity::class, parentColumns = ["id"], childColumns = ["itemId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("outfitId"), Index("itemId")]
)
data class OutfitItemEntity(
    val outfitId: Long,
    val itemId: Long,
    val slotRole: String = "general"
)