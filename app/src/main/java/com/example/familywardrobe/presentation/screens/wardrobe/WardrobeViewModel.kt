package com.example.familywardrobe.presentation.screens.wardrobe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.familywardrobe.data.repository.CategoryRepository
import com.example.familywardrobe.data.repository.ClothingRepository
import com.example.familywardrobe.data.repository.PhotoRepository
import com.example.familywardrobe.domain.model.Category
import com.example.familywardrobe.domain.model.ClothingItem
import com.example.familywardrobe.domain.model.ItemPhoto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WardrobeUiState(
    val items: List<ClothingItem> = emptyList(),
    val categories: List<Category> = emptyList(),
    val photosMap: Map<Long, List<ItemPhoto>> = emptyMap(),
    val isLoading: Boolean = false
)

@HiltViewModel
class WardrobeViewModel @Inject constructor(
    private val clothingRepo: ClothingRepository,
    private val photoRepo: PhotoRepository,
    private val categoryRepo: CategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WardrobeUiState(isLoading = true))
    val uiState: StateFlow<WardrobeUiState> = _uiState.asStateFlow()

    init { loadData() }

    private fun loadData() {
        viewModelScope.launch {
            categoryRepo.getAllCategories().collectLatest { categories ->
                _uiState.update { it.copy(categories = categories.filter { c -> c.type == "WARDROBE" }) }
            }
        }
        viewModelScope.launch {
            clothingRepo.getAllItems().collectLatest { items ->
                _uiState.update { it.copy(items = items, isLoading = false) }
                items.forEach { item ->
                    launch {
                        photoRepo.getPhotosForItem(item.id).collectLatest { photos ->
                            val map = _uiState.value.photosMap.toMutableMap()
                            map[item.id] = photos.sortedBy { p -> p.sortOrder }
                            _uiState.update { it.copy(photosMap = map) }
                        }
                    }
                }
            }
        }
    }

    fun getPhotosForItem(itemId: Long): List<ItemPhoto> = _uiState.value.photosMap[itemId] ?: emptyList()
    fun toggleFavorite(itemId: Long, current: Boolean) { viewModelScope.launch { clothingRepo.setFavorite(itemId, !current) } }
    fun deleteItem(item: ClothingItem) {
        viewModelScope.launch {
            photoRepo.deleteAllPhotosForItem(item.id)
            clothingRepo.delete(item)
            val map = _uiState.value.photosMap.toMutableMap(); map.remove(item.id)
            _uiState.update { it.copy(photosMap = map) }
        }
    }
}