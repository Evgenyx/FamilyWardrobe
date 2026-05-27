package com.example.familywardrobe.presentation.screens.outfits

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.familywardrobe.domain.model.ClothingItem
import com.example.familywardrobe.domain.model.LaundryStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditOutfitScreen(
    navController: NavController,
    vm: OutfitEditorViewModel = hiltViewModel()
) {
    val s by vm.uiState.collectAsState()
    val ctx = LocalContext.current
    var fid by remember { mutableStateOf<Long?>(null) }
    var sf by remember { mutableStateOf(false) }

    // Загружаем наряд, если передан id
    val outfitId = navController.currentBackStackEntry?.arguments?.getLong("outfitId") ?: -1
    LaunchedEffect(outfitId) {
        if (outfitId > 0) vm.loadOutfit(outfitId)
        else vm.resetForNew()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (s.isEditing) "Редактировать" else "Новый наряд") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { vm.generateRandomOutfit() }) {
                        Icon(Icons.Default.Shuffle, "Случайный")
                    }
                    IconButton(onClick = { vm.saveOutfit(); navController.popBackStack() }) {
                        Icon(Icons.Default.Check, "Сохранить")
                    }
                }
            )
        }
    ) { p ->
        Column(Modifier.padding(p).fillMaxSize()) {

            // ═══════ ВЫБОР КАТЕГОРИИ НАРЯДА (НОВЫЙ БЛОК) ═══════
            var catExpanded by remember { mutableStateOf(false) }
            val selectedCat = s.categories.find { it.id == s.selectedCategoryId }
            ExposedDropdownMenuBox(
                expanded = catExpanded,
                onExpandedChange = { catExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedCat?.name ?: "Без категории",
                    onValueChange = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .menuAnchor(),
                    readOnly = true,
                    label = { Text("Категория наряда") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) }
                )
                ExposedDropdownMenu(
                    expanded = catExpanded,
                    onDismissRequest = { catExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Без категории") },
                        onClick = { vm.onOutfitCategorySelected(null); catExpanded = false }
                    )
                    s.categories.filter { it.parentId == null }.forEach { c ->
                        DropdownMenuItem(
                            text = { Text(c.name) },
                            onClick = { vm.onOutfitCategorySelected(c.id); catExpanded = false }
                        )
                    }
                }
            }
            // ═══════ КОНЕЦ НОВОГО БЛОКА ═══════

            // Название
            OutlinedTextField(
                s.name, { vm.onNameChange(it) },
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                label = { Text("Название") },
                singleLine = true
            )

            // Заметки
            OutlinedTextField(
                s.notes, { vm.onNotesChange(it) },
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                label = { Text("Заметки") },
                maxLines = 2
            )

            // Коллаж
            s.collagePath?.let {
                AsyncImage(
                    ImageRequest.Builder(ctx).data(it).crossfade(true).build(),
                    "Коллаж",
                    Modifier.fillMaxWidth().height(200.dp).padding(16.dp),
                    contentScale = ContentScale.Fit
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            // Состав наряда
            Row(Modifier.padding(horizontal = 16.dp)) {
                Text("Состав (${s.selectedItems.size})", style = MaterialTheme.typography.titleMedium)
            }

            LazyColumn(Modifier.weight(1f)) {
                // Выбранные вещи
                items(s.selectedItems) { item ->
                    ItemRow(
                        item = item,
                        photos = vm.getPhotosForItem(item.id),
                        sel = true,
                        onRemove = { vm.removeItemFromOutfit(item) }
                    )
                }

                if (s.selectedItems.isNotEmpty()) {
                    item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
                }

                // Заголовок доступных вещей с фильтром
                item {
                    Row(
                        Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Доступные вещи", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { sf = true }) {
                            Icon(
                                Icons.Default.FilterList,
                                "Фильтр",
                                tint = if (fid != null) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (fid != null) {
                        val cn = s.categories.find { it.id == fid }?.name ?: ""
                        FilterChip(
                            true, { fid = null }, { Text(cn) },
                            Modifier.padding(horizontal = 16.dp),
                            trailingIcon = { Icon(Icons.Default.Close, "Сброс", Modifier.size(16.dp)) }
                        )
                    }
                }

                // Доступные вещи
                val avail = s.allClothingItems
                    .filter { a -> s.selectedItems.none { it.id == a.id } && (fid == null || a.categoryId == fid) }

                if (avail.isEmpty()) {
                    item {
                        Text(
                            "Всё добавлено",
                            Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(avail) { item ->
                    ItemRow(
                        item = item,
                        photos = vm.getPhotosForItem(item.id),
                        sel = false,
                        onAdd = { vm.addItemToOutfit(item) }
                    )
                }
            }
        }
    }

    // Диалог фильтра
    if (sf) {
        AlertDialog(
            onDismissRequest = { sf = false },
            title = { Text("Категория") },
            text = {
                LazyColumn {
                    item {
                        TextButton({ fid = null; sf = false }, Modifier.fillMaxWidth()) {
                            Text("Все")
                        }
                    }
                    items(s.categories) { c ->
                        TextButton({ fid = c.id; sf = false }, Modifier.fillMaxWidth()) {
                            Text(c.name)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton({ sf = false }) { Text("Закрыть") } }
        )
    }
}

@Composable
fun ItemRow(
    item: ClothingItem,
    photos: List<com.example.familywardrobe.domain.model.ItemPhoto>,
    sel: Boolean,
    onRemove: (() -> Unit)? = null,
    onAdd: (() -> Unit)? = null
) {
    val ctx = LocalContext.current
    Card(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .then(if (!sel && onAdd != null) Modifier.clickable { onAdd() } else Modifier),
        colors = CardDefaults.cardColors(
            if (sel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (photos.isNotEmpty())
                    AsyncImage(
                        ImageRequest.Builder(ctx).data(photos.first().filePath).crossfade(true).build(),
                        item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                    )
                else
                    Icon(Icons.Default.Checkroom, null, Modifier.size(28.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (item.laundryStatus) {
                        LaundryStatus.CLEAN -> {
                            Icon(Icons.Default.CheckCircle, null, Modifier.size(12.dp), tint = Color(0xFF4CAF50))
                            Text(" Чистое", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4CAF50))
                        }
                        LaundryStatus.DIRTY -> {
                            Icon(Icons.Default.Cancel, null, Modifier.size(12.dp), tint = Color(0xFFF44336))
                            Text(" Грязное", style = MaterialTheme.typography.labelSmall, color = Color(0xFFF44336))
                        }
                        LaundryStatus.WASHING -> {
                            Icon(Icons.Default.WaterDrop, null, Modifier.size(12.dp), tint = Color(0xFF2196F3))
                            Text(" Стирка", style = MaterialTheme.typography.labelSmall, color = Color(0xFF2196F3))
                        }
                    }
                }
            }
            if (sel && onRemove != null)
                IconButton(onRemove, Modifier.size(36.dp)) {
                    Icon(Icons.Default.RemoveCircleOutline, "Убрать", tint = MaterialTheme.colorScheme.error)
                }
            if (!sel && onAdd != null)
                IconButton(onAdd, Modifier.size(36.dp)) {
                    Icon(Icons.Default.AddCircleOutline, "Добавить", tint = MaterialTheme.colorScheme.primary)
                }
        }
    }
}