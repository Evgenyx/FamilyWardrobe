package com.example.familywardrobe.presentation.screens.wardrobe

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.familywardrobe.data.repository.CategoryRepository
import com.example.familywardrobe.data.repository.ClothingRepository
import com.example.familywardrobe.data.repository.PhotoRepository
import com.example.familywardrobe.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddEditUiState(
    val name: String = "",
    val description: String? = null,
    val selectedCategoryId: Long? = null,
    val categories: List<Category> = emptyList(),
    val photos: List<ItemPhoto> = emptyList(),
    val isEditing: Boolean = false,
    val itemId: Long? = null
)

@HiltViewModel
class AddEditItemViewModel @Inject constructor(
    private val clothingRepository: ClothingRepository,
    private val categoryRepository: CategoryRepository,
    private val photoRepository: PhotoRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditUiState())
    val uiState: StateFlow<AddEditUiState> = _uiState.asStateFlow()

    private var editingItem: ClothingItem? = null

    init {
        viewModelScope.launch {
            categoryRepository.getAllCategories().collectLatest { categories ->
                _uiState.update { it.copy(categories = categories) }
            }
        }
        val itemId = savedStateHandle.get<Long>("itemId") ?: -1
        if (itemId > 0) loadItem(itemId)
    }

    private fun loadItem(itemId: Long) {
        viewModelScope.launch {
            clothingRepository.getItemById(itemId)?.let { item ->
                editingItem = item
                _uiState.update { it.copy(name = item.name, description = item.description, selectedCategoryId = item.categoryId, isEditing = true, itemId = item.id) }
                photoRepository.getPhotosForItem(itemId).collectLatest { photos ->
                    _uiState.update { it.copy(photos = photos.sortedBy { p -> p.sortOrder }) }
                }
            }
        }
    }

    fun onNameChanged(name: String) { _uiState.update { it.copy(name = name) } }
    fun onCategorySelected(categoryId: Long) { _uiState.update { it.copy(selectedCategoryId = categoryId) } }

    fun addCategory(name: String) {
        viewModelScope.launch {
            val newId = categoryRepository.insert(Category(name = name, parentId = null, icon = null, sortOrder = 0, level = null, description = null))
            _uiState.update { it.copy(selectedCategoryId = newId) }
        }
    }

    fun addPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val itemId = editingItem?.id ?: 0L
            val actualItemId = if (itemId == 0L) {
                val newItem = ClothingItem(name = _uiState.value.name.ifEmpty { "Новая вещь" }, description = null, categoryId = _uiState.value.selectedCategoryId ?: 0L, color = null, brand = null, size = null, material = null, season = null, purchaseDate = null, price = null, isFavorite = false, ownerId = 1L, laundryStatus = LaundryStatus.CLEAN, wearCount = 0, lastWornDate = null, createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
                val id = clothingRepository.insert(newItem)
                editingItem = newItem.copy(id = id)
                _uiState.update { it.copy(itemId = id, isEditing = true) }
                id
            } else itemId
            photoRepository.addPhotoFromUri(actualItemId, uri, isPrimary = _uiState.value.photos.isEmpty())
            photoRepository.getPhotosForItem(actualItemId).collectLatest { photos ->
                _uiState.update { it.copy(photos = photos.sortedBy { p -> p.sortOrder }) }
            }
        }
    }

    fun movePhotoUp(index: Int) {
        val photos = _uiState.value.photos.toMutableList()
        if (index > 0 && index < photos.size) {
            val temp = photos[index]
            photos[index] = photos[index - 1]
            photos[index - 1] = temp
            photos.forEachIndexed { i, p -> photos[i] = p.copy(sortOrder = i, isPrimary = i == 0) }
            _uiState.update { it.copy(photos = photos) }
            viewModelScope.launch { photos.forEach { photoRepository.updatePhoto(it) } }
        }
    }

    fun deletePhoto(photo: ItemPhoto) {
        viewModelScope.launch {
            photoRepository.deletePhoto(photo)
            val itemId = editingItem?.id ?: return@launch
            photoRepository.getPhotosForItem(itemId).collectLatest { photos ->
                val updated = photos.sortedBy { p -> p.sortOrder }
                updated.forEachIndexed { i, p -> if (p.sortOrder != i || p.isPrimary != (i == 0)) photoRepository.updatePhoto(p.copy(sortOrder = i, isPrimary = i == 0)) }
                _uiState.update { it.copy(photos = updated) }
            }
        }
    }

    fun saveItem() {
        viewModelScope.launch {
            val state = _uiState.value
            val item = ClothingItem(
                id = editingItem?.id ?: 0, name = state.name.ifEmpty { "Без названия" }, description = state.description,
                categoryId = state.selectedCategoryId ?: 0L, color = editingItem?.color, brand = editingItem?.brand,
                size = editingItem?.size, material = editingItem?.material, season = editingItem?.season,
                purchaseDate = editingItem?.purchaseDate, price = editingItem?.price, isFavorite = editingItem?.isFavorite ?: false,
                ownerId = editingItem?.ownerId ?: 1L, laundryStatus = editingItem?.laundryStatus ?: LaundryStatus.CLEAN,
                wearCount = editingItem?.wearCount ?: 0, lastWornDate = editingItem?.lastWornDate,
                createdAt = editingItem?.createdAt ?: System.currentTimeMillis(), updatedAt = System.currentTimeMillis()
            )
            if (editingItem != null) clothingRepository.update(item)
            else { val newId = clothingRepository.insert(item); editingItem = item.copy(id = newId); _uiState.update { it.copy(itemId = newId, isEditing = true) } }
        }
    }
}