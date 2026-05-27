package com.example.familywardrobe.data.repository

import android.content.Context
import android.net.Uri
import com.example.familywardrobe.data.local.dao.ItemPhotoDao
import com.example.familywardrobe.data.mapper.toDomain
import com.example.familywardrobe.data.mapper.toEntity
import com.example.familywardrobe.domain.model.ItemPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PhotoRepository @Inject constructor(
    private val dao: ItemPhotoDao,
    private val context: Context
) {
    // Делаем public, чтобы ViewModel могла использовать для коллажа
    val photosDir = File(context.filesDir, "item_photos").also { it.mkdirs() }

    fun getPhotosForItem(itemId: Long): Flow<List<ItemPhoto>> =
        dao.getPhotosForItem(itemId).map { list -> list.map { it.toDomain() } }

    suspend fun addPhotoFromUri(itemId: Long, uri: Uri, isPrimary: Boolean = false): ItemPhoto {
        val fileName = "${UUID.randomUUID()}.jpg"
        val destFile = File(photosDir, fileName)
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output -> input.copyTo(output) }
            }
        }
        val photo = ItemPhoto(
            itemId = itemId,
            filePath = destFile.absolutePath,
            isPrimary = isPrimary,
            sortOrder = 0
        )
        val id = dao.insertPhoto(photo.toEntity())
        return photo.copy(id = id)
    }

    suspend fun updatePhoto(photo: ItemPhoto) {
        dao.updatePhoto(photo.toEntity())
    }

    suspend fun deletePhoto(photo: ItemPhoto) {
        File(photo.filePath).delete()
        dao.deletePhoto(photo.toEntity())
    }

    suspend fun deleteAllPhotosForItem(itemId: Long) {
        val photos = dao.getPhotosForItem(itemId).first()
        for (photoEntity in photos) {
            val photo = photoEntity.toDomain()
            File(photo.filePath).delete()
        }
        dao.deletePhotosByItemId(itemId)
    }
}