package com.example.familywardrobe.presentation.screens.outfits

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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
    val selectedCategoryId: Long? = null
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
                _uiState.update { it.copy(categories = categories.filter { c -> c.type == "OUTFIT" }) }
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
            _uiState.update {
                it.copy(
                    name = o.name, notes = o.notes ?: "",
                    isEditing = true, collagePath = o.photoPath,
                    selectedCategoryId = o.categoryId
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
    fun onOutfitCategorySelected(catId: Long?) { _uiState.update { it.copy(selectedCategoryId = catId) } }

    fun addItemToOutfit(item: ClothingItem) {
        val c = _uiState.value.selectedItems.toMutableList()
        if (c.none { it.id == item.id }) { c.add(item); _uiState.update { it.copy(selectedItems = c) } }
    }

    fun removeItemFromOutfit(item: ClothingItem) {
        val c = _uiState.value.selectedItems.toMutableList()
        c.removeAll { it.id == item.id }; _uiState.update { it.copy(selectedItems = c) }
    }

    fun generateRandomOutfit() {
        val src = _uiState.value.allClothingItems.filter { it.laundryStatus == LaundryStatus.CLEAN }
            .ifEmpty { _uiState.value.allClothingItems }
        if (src.isNotEmpty()) _uiState.update { it.copy(selectedItems = src.shuffled().take(4)) }
    }

    fun deleteOutfit(o: Outfit) { viewModelScope.launch { outfitRepository.delete(o) } }

    private suspend fun makeCollage(): String? = withContext(Dispatchers.IO) {
        val items = _uiState.value.selectedItems
        if (items.isEmpty()) return@withContext null
        val cats = _uiState.value.categories
        val pm = _uiState.value.photosMap
        val sorted = items.sortedBy { i -> cats.find { it.id == i.categoryId }?.level ?: 100 }
        val paths = sorted.mapNotNull { pm[it.id]?.firstOrNull()?.filePath }
        if (paths.isEmpty()) return@withContext null
        val f = File(photoRepository.photosDir, "collage_${System.currentTimeMillis()}.jpg")
        try {
            val bmps = paths.mapNotNull {
                BitmapFactory.decodeFile(it)?.let { b -> Bitmap.createScaledBitmap(b, 300, 300, true) }
            }
            if (bmps.isEmpty()) return@withContext null
            val collage = Bitmap.createBitmap(300, bmps.size * 300, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(collage); canvas.drawColor(Color.WHITE)
            bmps.forEachIndexed { i, b -> canvas.drawBitmap(b, 0f, (i * 300).toFloat(), Paint()) }
            FileOutputStream(f).use { collage.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            f.absolutePath
        } catch (e: Exception) { null }
    }

    fun saveOutfit() {
        viewModelScope.launch {
            val st = _uiState.value; val cp = makeCollage()
            val o = Outfit(
                id = editingOutfitId ?: 0,
                name = st.name.ifEmpty { "Наряд" },
                notes = st.notes.ifEmpty { null },
                photoPath = cp,
                isFavorite = false,
                categoryId = st.selectedCategoryId,
                createdAt = System.currentTimeMillis(),
                lastWornDate = null
            )
            val oid = if (editingOutfitId != null) {
                outfitRepository.update(o); editingOutfitId!!
            } else {
                outfitRepository.insert(o)
            }
            outfitRepository.clearOutfit(oid)
            st.selectedItems.forEach { outfitRepository.addItemToOutfit(OutfitItem(oid, it.id, "general")) }
        }
    }
}