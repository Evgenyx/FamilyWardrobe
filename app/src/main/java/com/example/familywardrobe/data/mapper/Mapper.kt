package com.example.familywardrobe.data.mapper

import com.example.familywardrobe.data.local.entity.*
import com.example.familywardrobe.domain.model.*

fun FamilyMemberEntity.toDomain() = FamilyMember(id, name, avatarPath)
fun FamilyMember.toEntity() = FamilyMemberEntity(id, name, avatarPath)

fun ClothingItemEntity.toDomain() = ClothingItem(
    id, name, description, categoryId, color, brand, size, material, season,
    purchaseDate, price, isFavorite, ownerId, LaundryStatus.valueOf(laundryStatus),
    wearCount, lastWornDate, createdAt, updatedAt
)
fun ClothingItem.toEntity() = ClothingItemEntity(
    id, name, description, categoryId, color, brand, size, material, season,
    purchaseDate, price, isFavorite, ownerId, laundryStatus.name, wearCount,
    lastWornDate, createdAt, updatedAt
)

fun CategoryEntity.toDomain() = Category(id, name, parentId, icon, sortOrder, level, description, type)
fun Category.toEntity() = CategoryEntity(id, name, parentId, icon, sortOrder, level, description, type)

fun ItemPhotoEntity.toDomain() = ItemPhoto(id, itemId, filePath, isPrimary, sortOrder)
fun ItemPhoto.toEntity() = ItemPhotoEntity(id, itemId, filePath, isPrimary, sortOrder)

fun OutfitEntity.toDomain() = Outfit(id, name, notes, photoPath, isFavorite, categoryId, createdAt, lastWornDate)
fun Outfit.toEntity() = OutfitEntity(id, name, notes, photoPath, isFavorite, categoryId, createdAt, lastWornDate)

fun OutfitItemEntity.toDomain() = OutfitItem(outfitId, itemId, slotRole)
fun OutfitItem.toEntity() = OutfitItemEntity(outfitId, itemId, slotRole)

fun WearLogEntity.toDomain() = WearLog(id, date, outfitId, itemId)
fun WearLog.toEntity() = WearLogEntity(id, date, outfitId, itemId)