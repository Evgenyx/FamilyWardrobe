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
import java.io.*
import java.text.SimpleDateFormat
import java.util.*
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject

data class SettingsUiState(
    val familyMembers: List<FamilyMember> = emptyList(),
    val categories: List<Category> = emptyList(),
    val newMemberName: String = "",
    val isExporting: Boolean = false,
    val isImporting: Boolean = false
)

data class BackupMeta(
    val version: Int = 1,
    val exportDate: String = ""
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val memberRepo: FamilyMemberRepository,
    private val categoryRepo: CategoryRepository,
    private val context: Context,
    private val database: AppDatabase
) : ViewModel() {

    companion object {
        const val CURRENT_BACKUP_VERSION = 1
    }

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { memberRepo.getAllMembers().collectLatest { _uiState.update { s -> s.copy(familyMembers = it) } } }
        viewModelScope.launch { categoryRepo.getAllCategories().collectLatest { _uiState.update { s -> s.copy(categories = it) } } }
    }

    fun onNewMemberNameChange(n: String) { _uiState.update { it.copy(newMemberName = n) } }

    fun addMember() {
        val n = _uiState.value.newMemberName.trim()
        if (n.isEmpty()) return
        viewModelScope.launch { memberRepo.insert(FamilyMember(name = n)); _uiState.update { it.copy(newMemberName = "") } }
    }

    fun deleteMember(m: FamilyMember) { viewModelScope.launch { memberRepo.delete(m) } }

    fun addCategory(name: String, level: Int?, description: String?, parentId: Long?, type: String = "WARDROBE") {
        viewModelScope.launch {
            categoryRepo.insert(Category(name = name, parentId = parentId, icon = null, sortOrder = 0, level = level, description = description, type = type))
        }
    }

    fun updateCategory(c: Category) { viewModelScope.launch { categoryRepo.update(c) } }
    fun deleteCategory(c: Category) { viewModelScope.launch { categoryRepo.delete(c) } }

    fun exportBackup() {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                withContext(Dispatchers.IO) {
                    val exportDir = File(context.cacheDir, "backup_export").also {
                        it.deleteRecursively()
                        it.mkdirs()
                    }

                    // Копируем фото
                    val photosSource = File(context.filesDir, "item_photos")
                    val photosDest = File(exportDir, "item_photos")
                    if (photosSource.exists()) {
                        photosSource.copyRecursively(photosDest, overwrite = true)
                    }

                    // Копируем базу данных
                    val dbFile = context.getDatabasePath("family_wardrobe.db")
                    if (dbFile.exists()) {
                        val destDb = File(exportDir, "family_wardrobe.db")
                        dbFile.inputStream().use { input ->
                            FileOutputStream(destDb).use { output ->
                                input.copyTo(output)
                            }
                        }
                    }

                    val dbShm = File(dbFile.absolutePath + "-shm")
                    val dbWal = File(dbFile.absolutePath + "-wal")
                    if (dbShm.exists()) {
                        dbShm.inputStream().use { input ->
                            FileOutputStream(File(exportDir, "family_wardrobe.db-shm")).use { output ->
                                input.copyTo(output)
                            }
                        }
                    }
                    if (dbWal.exists()) {
                        dbWal.inputStream().use { input ->
                            FileOutputStream(File(exportDir, "family_wardrobe.db-wal")).use { output ->
                                input.copyTo(output)
                            }
                        }
                    }

                    // Метаданные
                    val meta = BackupMeta(
                        version = CURRENT_BACKUP_VERSION,
                        exportDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                    )
                    File(exportDir, "backup_meta.json").writeText(Gson().toJson(meta))

                    // Создаём ZIP
                    val dateStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                    val zipFile = File(context.getExternalFilesDir(null), "Wardrobe_Backup_$dateStr.zip")
                    ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                        exportDir.walkTopDown().forEach { file ->
                            if (file.isFile) {
                                val entryName = file.relativeTo(exportDir).path.replace("\\", "/")
                                zos.putNextEntry(ZipEntry(entryName))
                                file.inputStream().use { it.copyTo(zos) }
                                zos.closeEntry()
                            }
                        }
                    }

                    // Копируем в Downloads
                    val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
                    val publicZip = File(downloadsDir, "Wardrobe_Backup_$dateStr.zip")
                    zipFile.copyTo(publicZip, overwrite = true)

                    exportDir.deleteRecursively()

                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Резервная копия сохранена в Downloads", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Ошибка экспорта: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } finally {
                _uiState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            try {
                withContext(Dispatchers.IO) {
                    val importDir = File(context.cacheDir, "backup_import").also {
                        it.deleteRecursively()
                        it.mkdirs()
                    }

                    // Распаковываем ZIP
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
                            var entry = zis.nextEntry
                            while (entry != null) {
                                val file = File(importDir, entry.name)
                                if (entry.isDirectory) {
                                    file.mkdirs()
                                } else {
                                    file.parentFile?.mkdirs()
                                    FileOutputStream(file).use { fos -> zis.copyTo(fos) }
                                }
                                zis.closeEntry()
                                entry = zis.nextEntry
                            }
                        }
                    }

                    // Проверяем метаданные и версию
                    val metaFile = File(importDir, "backup_meta.json")
                    if (!metaFile.exists()) throw Exception("Неверный формат архива: отсутствует backup_meta.json")

                    val meta = Gson().fromJson(metaFile.readText(), BackupMeta::class.java)
                    if (meta.version > CURRENT_BACKUP_VERSION) {
                        throw Exception("Бэкап создан в более новой версии приложения (v${meta.version}). Обновите приложение.")
                    }

                    // Проверяем наличие базы данных
                    val dbSource = File(importDir, "family_wardrobe.db")
                    if (!dbSource.exists()) throw Exception("Неверный формат архива: отсутствует база данных")

                    // Закрываем базу данных
                    database.close()

                    // Восстанавливаем базу данных
                    val dbFile = context.getDatabasePath("family_wardrobe.db")
                    val dbShm = File(dbFile.absolutePath + "-shm")
                    val dbWal = File(dbFile.absolutePath + "-wal")

                    if (dbFile.exists()) dbFile.delete()
                    if (dbShm.exists()) dbShm.delete()
                    if (dbWal.exists()) dbWal.delete()

                    dbSource.inputStream().use { input ->
                        FileOutputStream(dbFile).use { output -> input.copyTo(output) }
                    }

                    val sourceShm = File(importDir, "family_wardrobe.db-shm")
                    val sourceWal = File(importDir, "family_wardrobe.db-wal")
                    if (sourceShm.exists()) {
                        sourceShm.inputStream().use { input ->
                            FileOutputStream(dbShm).use { output -> input.copyTo(output) }
                        }
                    }
                    if (sourceWal.exists()) {
                        sourceWal.inputStream().use { input ->
                            FileOutputStream(dbWal).use { output -> input.copyTo(output) }
                        }
                    }

                    // Восстанавливаем фото
                    val photosSource = File(importDir, "item_photos")
                    val photosDest = File(context.filesDir, "item_photos")
                    if (photosSource.exists() && photosSource.isDirectory && photosSource.listFiles()?.isNotEmpty() == true) {
                        if (photosDest.exists()) photosDest.deleteRecursively()
                        photosDest.mkdirs()
                        photosSource.listFiles()?.forEach { photoFile ->
                            if (photoFile.isFile) {
                                val destFile = File(photosDest, photoFile.name)
                                photoFile.inputStream().use { input ->
                                    FileOutputStream(destFile).use { output -> input.copyTo(output) }
                                }
                            }
                        }
                    }

                    importDir.deleteRecursively()

                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Данные восстановлены! Приложение перезапустится.", Toast.LENGTH_SHORT).show()

                        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                        intent?.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        intent?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        android.os.Process.killProcess(android.os.Process.myPid())
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Ошибка импорта: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } finally {
                _uiState.update { it.copy(isImporting = false) }
            }
        }
    }
}