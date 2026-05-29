package com.example.familywardrobe.presentation.screens.outfits

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.familywardrobe.data.repository.CategoryRepository
import com.example.familywardrobe.data.repository.ClothingRepository
import com.example.familywardrobe.data.repository.OutfitRepository
import com.example.familywardrobe.data.repository.PhotoRepository
import com.example.familywardrobe.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

data class AddEditOutfitUiState(
    val name: String = "",
    val notes: String = "",
    val selectedItems: List<ClothingItem> = emptyList(),
    val availableItems: List<Outfit> = emptyList(),
    val allClothingItems: List<ClothingItem> = emptyList(),
    val categories: List<Category> = emptyList(),
    val photosMap: Map<Long, List<ItemPhoto>> = emptyMap(),
    val collagePath: String? = null,
    val isEditing: Boolean = false,
    val selectedCategoryId: Long? = null,
    val selectedSubCategoryId: Long? = null,
    val isFavorite: Boolean = false
)

@HiltViewModel
class OutfitEditorViewModel @Inject constructor(
    private val outfitRepository: OutfitRepository,
    private val clothingRepository: ClothingRepository,
    private val categoryRepository: CategoryRepository,
    private val photoRepository: PhotoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditOutfitUiState())
    val uiState: StateFlow<AddEditOutfitUiState> = _uiState.asStateFlow()

    private var editingOutfitId: Long? = null

    init {
        viewModelScope.launch {
            categoryRepository.getAllCategories().collectLatest { categories ->
                _uiState.update { it.copy(categories = categories) }
            }
        }
        viewModelScope.launch {
            clothingRepository.getAllItems().collectLatest { items ->
                _uiState.update { it.copy(allClothingItems = items) }
                items.forEach { item ->
                    launch {
                        photoRepository.getPhotosForItem(item.id).collectLatest { photos ->
                            val map = _uiState.value.photosMap.toMutableMap()
                            map[item.id] = photos.sortedBy { p -> p.sortOrder }
                            _uiState.update { it.copy(photosMap = map) }
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            outfitRepository.getAllOutfits().collectLatest { outfits ->
                _uiState.update { state -> state.copy(availableItems = outfits) }
            }
        }
    }

    fun getPhotosForItem(itemId: Long): List<ItemPhoto> = _uiState.value.photosMap[itemId] ?: emptyList()

    fun loadOutfit(id: Long) {
        editingOutfitId = id
        viewModelScope.launch {
            val o = outfitRepository.getById(id) ?: return@launch
            val allCats = _uiState.value.categories
            val cat = allCats.find { it.id == o.categoryId }
            val isSub = cat?.parentId != null
            _uiState.update {
                it.copy(
                    name = o.name, notes = o.notes ?: "",
                    isEditing = true, collagePath = o.photoPath,
                    selectedCategoryId = if (isSub) cat?.parentId else o.categoryId,
                    selectedSubCategoryId = if (isSub) o.categoryId else null,
                    isFavorite = o.isFavorite
                )
            }
            outfitRepository.getOutfitItems(id).collectLatest { items ->
                val list = items.mapNotNull { oi -> clothingRepository.getItemById(oi.itemId) }
                _uiState.update { it.copy(selectedItems = list) }
            }
        }
    }

    fun resetForNew() {
        editingOutfitId = null
        _uiState.update {
            AddEditOutfitUiState(
                categories = _uiState.value.categories,
                photosMap = _uiState.value.photosMap,
                allClothingItems = _uiState.value.allClothingItems,
                availableItems = _uiState.value.availableItems
            )
        }
    }

    fun onNameChange(n: String) { _uiState.update { it.copy(name = n) } }
    fun onNotesChange(n: String) { _uiState.update { it.copy(notes = n) } }
    fun onOutfitCategorySelected(catId: Long?) { _uiState.update { it.copy(selectedCategoryId = catId, selectedSubCategoryId = null) } }
    fun onOutfitSubCategorySelected(subId: Long?) { _uiState.update { it.copy(selectedSubCategoryId = subId) } }
    fun toggleFavorite() { _uiState.update { it.copy(isFavorite = !it.isFavorite) } }

    fun addItemToOutfit(item: ClothingItem) {
        val c = _uiState.value.selectedItems.toMutableList()
        if (c.none { it.id == item.id }) { c.add(item); _uiState.update { it.copy(selectedItems = c) } }
    }

    fun removeItemFromOutfit(item: ClothingItem) {
        val c = _uiState.value.selectedItems.toMutableList()
        c.removeAll { it.id == item.id }; _uiState.update { it.copy(selectedItems = c) }
    }

    fun generateRandomOutfit() {
        val src = _uiState.value.allClothingItems
        if (src.isNotEmpty()) _uiState.update { it.copy(selectedItems = src.shuffled().take(4)) }
    }

    fun deleteOutfit(o: Outfit) { viewModelScope.launch { outfitRepository.delete(o) } }

    fun toggleOutfitFavorite(outfitId: Long, current: Boolean) {
        viewModelScope.launch {
            val outfit = outfitRepository.getById(outfitId) ?: return@launch
            outfitRepository.update(outfit.copy(isFavorite = !current))
        }
    }

    private suspend fun makeCollage(): String? = withContext(Dispatchers.IO) {
        val items = _uiState.value.selectedItems
        if (items.isEmpty()) return@withContext null

        val cats = _uiState.value.categories
        val pm = _uiState.value.photosMap

        val sorted = items.sortedBy { i -> cats.find { it.id == i.categoryId }?.level ?: 100 }

        val paths = sorted.mapNotNull { pm[it.id]?.firstOrNull()?.filePath }
        if (paths.isEmpty()) return@withContext null

        val count = paths.size
        // Адаптивная ширина: чем больше вещей, тем уже коллаж
        val collageWidth = when {
            count <= 2 -> 400
            count <= 4 -> 350
            count <= 6 -> 300
            else -> 250
        }

        // Загружаем фото с сохранением пропорций
        val bitmaps = paths.mapNotNull { path ->
            BitmapFactory.decodeFile(path)?.let { original ->
                val ratio = original.height.toFloat() / original.width.toFloat()
                val newHeight = (collageWidth * ratio).toInt().coerceIn(100, 600)
                Bitmap.createScaledBitmap(original, collageWidth, newHeight, true)
            }
        }
        if (bitmaps.isEmpty()) return@withContext null

        val collageHeight = bitmaps.sumOf { it.height }
        val collage = Bitmap.createBitmap(collageWidth, collageHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(collage)
        canvas.drawColor(Color.WHITE)

        var y = 0f
        bitmaps.forEach { bitmap ->
            canvas.drawBitmap(bitmap, 0f, y, Paint())
            y += bitmap.height
        }

        val f = File(photoRepository.photosDir, "collage_${System.currentTimeMillis()}.jpg")
        try {
            FileOutputStream(f).use { collage.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            f.absolutePath
        } catch (e: Exception) { null }
    }

    fun saveOutfit() {
        viewModelScope.launch {
            val st = _uiState.value
            val cats = _uiState.value.categories
            val sortedItems = st.selectedItems.sortedBy { item ->
                cats.find { it.id == item.categoryId }?.level ?: 100
            }
            _uiState.update { it.copy(selectedItems = sortedItems) }
            val cp = makeCollage()
            _uiState.update { it.copy(selectedItems = st.selectedItems) }

            val o = Outfit(
                id = editingOutfitId ?: 0,
                name = st.name.ifEmpty { "Наряд" },
                notes = st.notes.ifEmpty { null },
                photoPath = cp,
                isFavorite = st.isFavorite,
                categoryId = st.selectedSubCategoryId ?: st.selectedCategoryId,
                createdAt = System.currentTimeMillis(),
                lastWornDate = null
            )
            val oid = if (editingOutfitId != null) { outfitRepository.update(o); editingOutfitId!! } else { outfitRepository.insert(o) }
            outfitRepository.clearOutfit(oid)
            sortedItems.forEach { outfitRepository.addItemToOutfit(OutfitItem(oid, it.id, "general")) }
        }
    }
}