package com.example.familywardrobe.presentation.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.familywardrobe.data.repository.ClothingRepository
import com.example.familywardrobe.data.repository.OutfitRepository
import com.example.familywardrobe.data.repository.WearLogRepository
import com.example.familywardrobe.domain.model.ClothingItem
import com.example.familywardrobe.domain.model.Outfit
import com.example.familywardrobe.domain.model.WearLog
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class CalendarUiState(
    val wearLogs: List<WearLog> = emptyList(),
    val items: Map<Long, ClothingItem> = emptyMap(),
    val outfits: Map<Long, Outfit> = emptyMap(),
    val selectedDate: Long = System.currentTimeMillis(),
    val isLoading: Boolean = false
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val wearLogRepository: WearLogRepository,
    private val clothingRepository: ClothingRepository,
    private val outfitRepository: OutfitRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    init { loadData() }

    private fun loadData() {
        viewModelScope.launch {
            // Загружаем все предметы и наряды в мапы для быстрого доступа
            clothingRepository.getAllItems().collect { items ->
                _uiState.update { it.copy(items = items.associateBy { item -> item.id }) }
            }
        }
        viewModelScope.launch {
            outfitRepository.getAllOutfits().collect { outfits ->
                _uiState.update { it.copy(outfits = outfits.associateBy { outfit -> outfit.id }) }
            }
        }
        viewModelScope.launch {
            wearLogRepository.getAllLogs().collect { logs ->
                _uiState.update { it.copy(wearLogs = logs, isLoading = false) }
            }
        }
    }

    fun selectDate(timestamp: Long) {
        _uiState.update { it.copy(selectedDate = timestamp) }
    }

    fun getLogsForSelectedDate(): List<WearLog> {
        val selected = _uiState.value.selectedDate
        val startOfDay = getStartOfDay(selected)
        val endOfDay = startOfDay + 24 * 60 * 60 * 1000
        return _uiState.value.wearLogs.filter { it.date in startOfDay until endOfDay }
    }

    private fun getStartOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun logWear(itemId: Long? = null, outfitId: Long? = null) {
        viewModelScope.launch {
            val log = WearLog(
                date = System.currentTimeMillis(),
                outfitId = outfitId,
                itemId = itemId
            )
            wearLogRepository.insert(log)
            // Если это предмет, обновляем счётчик носок
            if (itemId != null) {
                val item = clothingRepository.getItemById(itemId)
                if (item != null) {
                    clothingRepository.update(
                        item.copy(
                            wearCount = item.wearCount + 1,
                            lastWornDate = System.currentTimeMillis(),
                            laundryStatus = com.example.familywardrobe.domain.model.LaundryStatus.DIRTY
                        )
                    )
                }
            }
            // Если это наряд, обновляем все предметы в нём
            if (outfitId != null) {
                outfitRepository.getOutfitItems(outfitId).collect { outfitItems ->
                    outfitItems.forEach { oi ->
                        val item = clothingRepository.getItemById(oi.itemId)
                        if (item != null) {
                            clothingRepository.update(
                                item.copy(
                                    wearCount = item.wearCount + 1,
                                    lastWornDate = System.currentTimeMillis(),
                                    laundryStatus = com.example.familywardrobe.domain.model.LaundryStatus.DIRTY
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}