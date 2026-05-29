package com.example.familywardrobe.presentation.screens.wardrobe

import android.Manifest
import android.net.Uri
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditItemScreen(
    itemId: Long? = null,
    preselectedCategoryId: Long? = null,
    onDismiss: () -> Unit,
    viewModel: AddEditItemViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var currentCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showAddSubCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var fullScreenPhoto by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(itemId) {
        if (itemId == null || itemId <= 0) viewModel.resetForNewItem()
        else viewModel.loadExistingItem(itemId)
    }

    LaunchedEffect(preselectedCategoryId) {
        if (preselectedCategoryId != null && preselectedCategoryId > 0) {
            viewModel.onCategorySelected(preselectedCategoryId)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success -> if (success) currentCameraUri?.let { viewModel.addPhotoFromUri(it) } }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val photoFile = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "${UUID.randomUUID()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            currentCameraUri = uri
            cameraLauncher.launch(uri)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris -> uris.forEach { viewModel.addPhotoFromUri(it) } }

    val wardrobeCategories = uiState.categories.filter { it.type == "WARDROBE" }
    val parentCategories = wardrobeCategories.filter { it.parentId == null }
    val subCategories = wardrobeCategories.filter { it.parentId != null }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.isEditing) "Редактирование" else "Новая вещь") },
                navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.ArrowBack, "Назад") } },
                actions = {
                    Button(
                        onClick = { viewModel.saveItem(); onDismiss() },
                        enabled = !uiState.isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Check, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Сохранить")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            OutlinedTextField(value = uiState.name, onValueChange = { viewModel.onNameChanged(it) }, label = { Text("Название") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))

            // Категория
            Text("Категория", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            var categoryExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = categoryExpanded, onExpandedChange = { categoryExpanded = it }) {
                OutlinedTextField(
                    value = parentCategories.find { it.id == uiState.selectedCategoryId }?.name ?: "Выберите категорию",
                    onValueChange = {}, readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                    parentCategories.forEach { cat ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (uiState.selectedCategoryId == cat.id) { Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
                                    Text(cat.name, fontWeight = FontWeight.Bold)
                                }
                            },
                            onClick = { viewModel.onCategorySelected(cat.id); categoryExpanded = false }
                        )
                    }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    DropdownMenuItem(
                        text = { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Создать категорию", color = MaterialTheme.colorScheme.primary) } },
                        onClick = { categoryExpanded = false; showAddCategoryDialog = true }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Подкатегория
            Text("Подкатегория", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            var subCategoryExpanded by remember { mutableStateOf(false) }
            val availableSubs = subCategories.filter { it.parentId == uiState.selectedCategoryId }
            ExposedDropdownMenuBox(expanded = subCategoryExpanded, onExpandedChange = { subCategoryExpanded = it }) {
                OutlinedTextField(
                    value = subCategories.find { it.id == uiState.selectedSubCategoryId }?.name ?: "Не выбрано",
                    onValueChange = {}, readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subCategoryExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    enabled = uiState.selectedCategoryId != null
                )
                ExposedDropdownMenu(expanded = subCategoryExpanded, onDismissRequest = { subCategoryExpanded = false }) {
                    DropdownMenuItem(text = { Text("Без подкатегории") }, onClick = { viewModel.onSubCategorySelected(null); subCategoryExpanded = false })
                    availableSubs.forEach { sub ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) { if (uiState.selectedSubCategoryId == sub.id) { Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }; Text(sub.name) }
                            },
                            onClick = { viewModel.onSubCategorySelected(sub.id); subCategoryExpanded = false }
                        )
                    }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    DropdownMenuItem(
                        text = { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Создать подкатегорию", color = MaterialTheme.colorScheme.primary) } },
                        onClick = { subCategoryExpanded = false; showAddSubCategoryDialog = true }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Сезон
            Text("Сезон", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            var seasonExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = seasonExpanded, onExpandedChange = { seasonExpanded = it }) {
                OutlinedTextField(
                    value = uiState.selectedSeason ?: "Не выбрано",
                    onValueChange = {}, readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = seasonExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = seasonExpanded, onDismissRequest = { seasonExpanded = false }) {
                    listOf("Лето", "Осень", "Зима", "Весна", "Демисезон").forEach { season ->
                        DropdownMenuItem(text = { Text(season) }, onClick = { viewModel.onSeasonSelected(season); seasonExpanded = false })
                    }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    DropdownMenuItem(text = { Text("Не выбрано") }, onClick = { viewModel.onSeasonSelected(null); seasonExpanded = false })
                }
            }

            Spacer(Modifier.height(12.dp))

            // Цвета
            Text("Цвета", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.height(160.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(COLOR_PALETTE) { (name, colorValue) ->
                    val isSelected = uiState.selectedColors.contains(name)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(colorValue.toInt()))
                            .then(if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                            .clickable { viewModel.onColorToggled(name) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(Icons.Default.Check, null, tint = if (name == "Чёрный" || name == "Бордовый" || name == "Синий" || name == "Фиолетовый" || name == "Коричневый") Color.White else Color.Black, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Фотографии
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Фотографии", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.width(8.dp))
                if (uiState.photos.isNotEmpty()) Text("(${uiState.photos.size} шт.)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                itemsIndexed(uiState.photos) { index, photo ->
                    Box(modifier = Modifier.size(140.dp)) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(photo.filePath).crossfade(true).build(),
                            contentDescription = "Фото ${index + 1}",
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                                .clickable { fullScreenPhoto = photo.filePath }
                                .then(if (index == 0) Modifier.border(4.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier),
                            contentScale = ContentScale.Crop
                        )
                        if (index == 0) {
                            Box(Modifier.align(Alignment.TopStart).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(bottomEnd = 12.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                                Text("ОБЛОЖКА", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                        if (index > 0) {
                            FloatingActionButton(
                                onClick = { viewModel.movePhotoUp(index) },
                                modifier = Modifier.align(Alignment.CenterStart).offset(x = (-12).dp).size(36.dp),
                                containerColor = Color.White, contentColor = MaterialTheme.colorScheme.primary,
                                shape = CircleShape, elevation = FloatingActionButtonDefaults.elevation(4.dp)
                            ) { Icon(Icons.Default.ArrowLeft, "Обложка", Modifier.size(20.dp)) }
                        }
                        FloatingActionButton(
                            onClick = { viewModel.deletePhoto(photo) },
                            modifier = Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-12).dp).size(32.dp),
                            containerColor = Color.White, contentColor = MaterialTheme.colorScheme.error,
                            shape = CircleShape, elevation = FloatingActionButtonDefaults.elevation(4.dp)
                        ) { Icon(Icons.Default.Close, "Удалить", Modifier.size(18.dp)) }
                    }
                }
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(80.dp)) {
                        IconButton(onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) }, modifier = Modifier.size(56.dp)) {
                            Icon(Icons.Default.CameraAlt, "Камера", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        }
                        Text("Камера", style = MaterialTheme.typography.bodySmall)
                    }
                }
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(80.dp)) {
                        IconButton(onClick = { galleryLauncher.launch("image/*") }, modifier = Modifier.size(56.dp)) {
                            Icon(Icons.Default.PhotoLibrary, "Галерея", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        }
                        Text("Галерея", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    // Полноэкранный просмотр фото
    if (fullScreenPhoto != null) {
        Dialog(
            onDismissRequest = { fullScreenPhoto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize().clickable { fullScreenPhoto = null }, contentAlignment = Alignment.Center) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(fullScreenPhoto).crossfade(true).build(),
                    contentDescription = "Просмотр фото",
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }

    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("Новая категория гардероба") },
            text = { OutlinedTextField(newCategoryName, { newCategoryName = it }, label = { Text("Название") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { Button(onClick = { if (newCategoryName.isNotBlank()) { viewModel.addCategory(newCategoryName.trim(), false); newCategoryName = ""; showAddCategoryDialog = false } }) { Text("Добавить") } },
            dismissButton = { TextButton({ newCategoryName = ""; showAddCategoryDialog = false }) { Text("Отмена") } }
        )
    }

    if (showAddSubCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddSubCategoryDialog = false },
            title = { Text("Новая подкатегория") },
            text = { OutlinedTextField(newCategoryName, { newCategoryName = it }, label = { Text("Название") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { Button(onClick = { if (newCategoryName.isNotBlank()) { viewModel.addCategory(newCategoryName.trim(), true); newCategoryName = ""; showAddSubCategoryDialog = false } }) { Text("Добавить") } },
            dismissButton = { TextButton({ newCategoryName = ""; showAddSubCategoryDialog = false }) { Text("Отмена") } }
        )
    }
}