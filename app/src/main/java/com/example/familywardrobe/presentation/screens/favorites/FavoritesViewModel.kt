package com.example.familywardrobe.presentation.screens.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.familywardrobe.data.repository.ClothingRepository
import com.example.familywardrobe.data.repository.OutfitRepository
import com.example.familywardrobe.data.repository.PhotoRepository
import com.example.familywardrobe.domain.model.ClothingItem
import com.example.familywardrobe.domain.model.ItemPhoto
import com.example.familywardrobe.domain.model.Outfit
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FavoritesUiState(
    val favoriteItems: List<ClothingItem> = emptyList(),
    val favoriteOutfits: List<Outfit> = emptyList(),
    val favoritePhotosMap: Map<Long, List<ItemPhoto>> = emptyMap(),
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val editingItemId: Long = -1L,
    val editingOutfitId: Long = -1L
)

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val clothingRepository: ClothingRepository,
    private val outfitRepository: OutfitRepository,
    private val photoRepository: PhotoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FavoritesUiState())
    val uiState: StateFlow<FavoritesUiState> = _uiState.asStateFlow()

    init { loadFavorites() }

    private fun loadFavorites() {
        viewModelScope.launch {
            clothingRepository.getFavoriteItems().collectLatest { items ->
                _uiState.update { it.copy(favoriteItems = items, isLoading = false) }
                items.forEach { item ->
                    launch {
                        photoRepository.getPhotosForItem(item.id).collectLatest { photos ->
                            val sorted = photos.sortedBy { p -> p.sortOrder }
                            val map = _uiState.value.favoritePhotosMap.toMutableMap()
                            map[item.id] = sorted
                            _uiState.update { it.copy(favoritePhotosMap = map) }
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            outfitRepository.getAllOutfits().collectLatest { outfits ->
                _uiState.update { it.copy(favoriteOutfits = outfits.filter { o -> o.isFavorite }) }
            }
        }
    }

    fun selectTab(tabIndex: Int) { _uiState.update { it.copy(selectedTab = tabIndex) } }

    fun openItemEditor(itemId: Long) { _uiState.update { it.copy(editingItemId = itemId) } }
    fun openOutfitEditor(outfitId: Long) { _uiState.update { it.copy(editingOutfitId = outfitId) } }
    fun closeEditors() { _uiState.update { it.copy(editingItemId = -1L, editingOutfitId = -1L) } }

    fun toggleFavoriteItem(itemId: Long, current: Boolean) {
        viewModelScope.launch { clothingRepository.setFavorite(itemId, !current) }
    }

    fun toggleFavoriteOutfit(outfitId: Long, current: Boolean) {
        viewModelScope.launch {
            val outfit = outfitRepository.getById(outfitId) ?: return@launch
            outfitRepository.update(outfit.copy(isFavorite = !current))
        }
    }
}