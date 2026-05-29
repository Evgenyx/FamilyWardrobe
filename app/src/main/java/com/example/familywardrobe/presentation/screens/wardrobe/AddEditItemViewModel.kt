package com.example.familywardrobe.presentation.screens.wardrobe

import android.net.Uri
import android.util.Log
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
    val selectedCategoryId: Long? = null,
    val selectedSubCategoryId: Long? = null,
    val selectedSeason: String? = null,
    val selectedColors: Set<String> = emptySet(),
    val categories: List<Category> = emptyList(),
    val photos: List<ItemPhoto> = emptyList(),
    val isEditing: Boolean = false,
    val itemId: Long? = null,
    val isSaving: Boolean = false
)

// Палитра цветов
val COLOR_PALETTE = listOf(
    "Чёрный" to 0xFF000000,
    "Белый" to 0xFFFFFFFF,
    "Серый" to 0xFF9E9E9E,
    "Коричневый" to 0xFF795548,
    "Бежевый" to 0xFFD7CCC8,
    "Красный" to 0xFFF44336,
    "Розовый" to 0xFFE91E63,
    "Оранжевый" to 0xFFFF9800,
    "Жёлтый" to 0xFFFFEB3B,
    "Зелёный" to 0xFF4CAF50,
    "Оливковый" to 0xFF827717,
    "Голубой" to 0xFF03A9F4,
    "Синий" to 0xFF2196F3,
    "Фиолетовый" to 0xFF9C27B0,
    "Бордовый" to 0xFF800020,
    "Коралловый" to 0xFFFF6F61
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
                _uiState.update { it.copy(categories = categories.filter { c -> c.type == "WARDROBE" }) }
            }
        }

        val itemId = savedStateHandle.get<Long>("itemId") ?: -1
        val preselectedCategoryId = savedStateHandle.get<Long>("preselectedCategoryId") ?: 0

        if (itemId > 0) {
            loadItem(itemId)
        } else if (preselectedCategoryId > 0) {
            _uiState.update { it.copy(selectedCategoryId = preselectedCategoryId) }
        }
    }

    fun resetForNewItem() {
        editingItem = null
        val currentCategories = _uiState.value.categories
        _uiState.value = AddEditUiState(categories = currentCategories)
    }

    fun loadExistingItem(itemId: Long) {
        loadItem(itemId)
    }

    private fun loadItem(itemId: Long) {
        Log.d("WARDROBE_EDIT", "Загрузка вещи с ID: $itemId")
        viewModelScope.launch {
            clothingRepository.getItemById(itemId)?.let { item ->
                Log.d("WARDROBE_EDIT", "Вещь найдена: ${item.name}, categoryId=${item.categoryId}")
                editingItem = item
                val allCats = _uiState.value.categories
                val cat = allCats.find { it.id == item.categoryId }
                val isSub = cat?.parentId != null
                _uiState.update {
                    it.copy(
                        name = item.name,
                        selectedCategoryId = if (isSub) cat?.parentId else item.categoryId,
                        selectedSubCategoryId = if (isSub) item.categoryId else null,
                        selectedSeason = item.season,
                        selectedColors = item.color?.split(",")?.map { c -> c.trim() }?.toSet() ?: emptySet(),
                        isEditing = true,
                        itemId = item.id
                    )
                }
                photoRepository.getPhotosForItem(itemId).collectLatest { photos ->
                    _uiState.update { it.copy(photos = photos.sortedBy { p -> p.sortOrder }) }
                }
            } ?: Log.e("WARDROBE_EDIT", "Вещь с ID $itemId НЕ НАЙДЕНА в базе!")
        }
    }

    fun onNameChanged(name: String) { _uiState.update { it.copy(name = name) } }
    fun onCategorySelected(categoryId: Long) { _uiState.update { it.copy(selectedCategoryId = categoryId, selectedSubCategoryId = null) } }
    fun onSubCategorySelected(subCategoryId: Long?) { _uiState.update { it.copy(selectedSubCategoryId = subCategoryId) } }
    fun onSeasonSelected(season: String?) { _uiState.update { it.copy(selectedSeason = season) } }

    fun onColorToggled(colorName: String) {
        val current = _uiState.value.selectedColors.toMutableSet()
        if (current.contains(colorName)) current.remove(colorName) else current.add(colorName)
        _uiState.update { it.copy(selectedColors = current) }
    }

    fun addCategory(name: String, isSubCategory: Boolean) {
        viewModelScope.launch {
            val parentId = if (isSubCategory) _uiState.value.selectedCategoryId else null
            val newId = categoryRepository.insert(
                Category(name = name, parentId = parentId, icon = null, sortOrder = 0, level = null, description = null, type = "WARDROBE")
            )
            if (isSubCategory) _uiState.update { it.copy(selectedSubCategoryId = newId) }
            else _uiState.update { it.copy(selectedCategoryId = newId, selectedSubCategoryId = null) }
        }
    }

    fun addPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val itemId = editingItem?.id ?: 0L
            val actualItemId = if (itemId == 0L) {
                val newItem = ClothingItem(
                    name = _uiState.value.name.ifEmpty { "Новая вещь" },
                    description = null,
                    categoryId = _uiState.value.selectedSubCategoryId ?: _uiState.value.selectedCategoryId ?: 0L,
                    color = null, brand = null, size = null, material = null, season = null,
                    purchaseDate = null, price = null, isFavorite = false, ownerId = 1L,
                    laundryStatus = LaundryStatus.CLEAN, wearCount = 0,
                    lastWornDate = null, createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()
                )
                val id = clothingRepository.insert(newItem)
                editingItem = newItem.copy(id = id)
                _uiState.update { it.copy(itemId = id, isEditing = true) }
                id
            } else itemId

            val sortOrder = _uiState.value.photos.size
            photoRepository.addPhotoFromUri(actualItemId, uri, isPrimary = sortOrder == 0)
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
            photos.forEachIndexed { i, photo -> photos[i] = photo.copy(sortOrder = i, isPrimary = i == 0) }
            _uiState.update { it.copy(photos = photos) }
            viewModelScope.launch { photos.forEach { photo -> photoRepository.updatePhoto(photo) } }
        }
    }

    fun deletePhoto(photo: ItemPhoto) {
        viewModelScope.launch {
            photoRepository.deletePhoto(photo)
            val itemId = editingItem?.id ?: return@launch
            photoRepository.getPhotosForItem(itemId).collectLatest { photos ->
                val updated = photos.sortedBy { p -> p.sortOrder }
                updated.forEachIndexed { index, p ->
                    if (p.sortOrder != index || p.isPrimary != (index == 0)) {
                        photoRepository.updatePhoto(p.copy(sortOrder = index, isPrimary = index == 0))
                    }
                }
                _uiState.update { it.copy(photos = updated) }
            }
        }
    }

    fun saveItem() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val state = _uiState.value
            val finalCategoryId = state.selectedSubCategoryId ?: state.selectedCategoryId ?: 0L

            val item = ClothingItem(
                id = editingItem?.id ?: 0,
                name = state.name.ifEmpty { "Без названия" },
                description = editingItem?.description,
                categoryId = finalCategoryId,
                color = state.selectedColors.joinToString(", "),
                brand = editingItem?.brand, size = editingItem?.size,
                material = editingItem?.material, season = state.selectedSeason,
                purchaseDate = editingItem?.purchaseDate, price = editingItem?.price,
                isFavorite = editingItem?.isFavorite ?: false, ownerId = editingItem?.ownerId ?: 1L,
                laundryStatus = editingItem?.laundryStatus ?: LaundryStatus.CLEAN,
                wearCount = editingItem?.wearCount ?: 0, lastWornDate = editingItem?.lastWornDate,
                createdAt = editingItem?.createdAt ?: System.currentTimeMillis(), updatedAt = System.currentTimeMillis()
            )
            if (editingItem != null) clothingRepository.update(item)
            else { val newId = clothingRepository.insert(item); editingItem = item.copy(id = newId); _uiState.update { it.copy(itemId = newId, isEditing = true) } }
            _uiState.update { it.copy(isSaving = false) }
        }
    }
}