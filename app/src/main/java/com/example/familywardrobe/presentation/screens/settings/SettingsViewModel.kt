package com.example.familywardrobe.presentation.screens.settings

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.familywardrobe.data.local.AppDatabase
import com.example.familywardrobe.data.repository.CategoryRepository
import com.example.familywardrobe.data.repository.FamilyMemberRepository
import com.example.familywardrobe.domain.model.Category
import com.example.familywardrobe.domain.model.FamilyMember
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject

data class SettingsUiState(
    val familyMembers: List<FamilyMember> = emptyList(),
    val categories: List<Category> = emptyList(),
    val newMemberName: String = "",
    val isExporting: Boolean = false,
    val isImporting: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val memberRepo: FamilyMemberRepository,
    private val categoryRepo: CategoryRepository,
    private val context: Context,
    private val database: AppDatabase
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { memberRepo.getAllMembers().collectLatest { _uiState.update { s -> s.copy(familyMembers = it) } } }
        viewModelScope.launch { categoryRepo.getAllCategories().collectLatest { _uiState.update { s -> s.copy(categories = it) } } }
    }

    fun onNewMemberNameChange(n: String) { _uiState.update { it.copy(newMemberName = n) } }
    fun addMember() { val n = _uiState.value.newMemberName.trim(); if (n.isEmpty()) return; viewModelScope.launch { memberRepo.insert(FamilyMember(name = n)); _uiState.update { it.copy(newMemberName = "") } } }
    fun deleteMember(m: FamilyMember) { viewModelScope.launch { memberRepo.delete(m) } }

    fun addCategory(name: String, level: Int?, description: String?, parentId: Long?, type: String = "WARDROBE") {
        viewModelScope.launch { categoryRepo.insert(Category(name = name, parentId = parentId, icon = null, sortOrder = 0, level = level, description = description, type = type)) }
    }
    fun updateCategory(c: Category) { viewModelScope.launch { categoryRepo.update(c) } }
    fun deleteCategory(c: Category) { viewModelScope.launch { categoryRepo.delete(c) } }

    fun exportBackup() { /* без изменений */ }
    fun restoreBackup(uri: Uri) { /* без изменений */ }
}