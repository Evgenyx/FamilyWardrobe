package com.example.familywardrobe.presentation.screens.outfits

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.familywardrobe.domain.model.ClothingItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditOutfitScreen(
    outfitId: Long? = null,
    onDismiss: () -> Unit,
    vm: OutfitEditorViewModel = hiltViewModel()
) {
    val s by vm.uiState.collectAsState()
    val ctx = LocalContext.current
    var fid by remember { mutableStateOf<Long?>(null) }
    var sf by remember { mutableStateOf(false) }
    var fullScreenCollage by remember { mutableStateOf(false) }

    LaunchedEffect(outfitId) {
        if (outfitId != null && outfitId > 0) vm.loadOutfit(outfitId)
        else vm.resetForNew()
    }

    val outfitCategories = s.categories.filter { it.type == "OUTFIT" }
    val parentCategories = outfitCategories.filter { it.parentId == null }
    val subCategories = outfitCategories.filter { it.parentId != null }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (s.isEditing) "Редактировать" else "Новый наряд") },
                navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.ArrowBack, "Назад") } },
                actions = {
                    IconButton(onClick = { vm.toggleFavorite() }) {
                        Icon(
                            if (s.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Избранное",
                            tint = if (s.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { vm.generateRandomOutfit() }) { Icon(Icons.Default.Shuffle, "Случайный") }
                    IconButton(onClick = { vm.saveOutfit(); onDismiss() }) { Icon(Icons.Default.Check, "Сохранить") }
                }
            )
        }
    ) { p ->
        Column(
            modifier = Modifier
                .padding(p)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            OutlinedTextField(s.name, { vm.onNameChange(it) }, Modifier.fillMaxWidth(), label = { Text("Название") }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(s.notes, { vm.onNotesChange(it) }, Modifier.fillMaxWidth(), label = { Text("Заметки") }, maxLines = 2)
            Spacer(Modifier.height(12.dp))

            Text("Категория", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            var catExpanded by remember { mutableStateOf(false) }
            val selectedParent = parentCategories.find { it.id == s.selectedCategoryId }
            ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                OutlinedTextField(
                    value = selectedParent?.name ?: "Без категории",
                    onValueChange = {}, readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                    DropdownMenuItem(text = { Text("Без категории") }, onClick = { vm.onOutfitCategorySelected(null); vm.onOutfitSubCategorySelected(null); catExpanded = false })
                    parentCategories.forEach { cat ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (s.selectedCategoryId == cat.id && s.selectedSubCategoryId == null) { Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
                                    Text(cat.name, fontWeight = FontWeight.Bold)
                                }
                            },
                            onClick = { vm.onOutfitCategorySelected(cat.id); vm.onOutfitSubCategorySelected(null); catExpanded = false }
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Text("Подкатегория", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            var subExpanded by remember { mutableStateOf(false) }
            val availableSubs = subCategories.filter { it.parentId == s.selectedCategoryId }
            ExposedDropdownMenuBox(expanded = subExpanded, onExpandedChange = { subExpanded = it }) {
                OutlinedTextField(
                    value = subCategories.find { it.id == s.selectedSubCategoryId }?.name ?: "Не выбрано",
                    onValueChange = {}, readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    enabled = s.selectedCategoryId != null
                )
                ExposedDropdownMenu(expanded = subExpanded, onDismissRequest = { subExpanded = false }) {
                    DropdownMenuItem(text = { Text("Без подкатегории") }, onClick = { vm.onOutfitSubCategorySelected(null); subExpanded = false })
                    availableSubs.forEach { sub ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) { if (s.selectedSubCategoryId == sub.id) { Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }; Text(sub.name) }
                            },
                            onClick = { vm.onOutfitSubCategorySelected(sub.id); subExpanded = false }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Коллаж с возможностью открытия на весь экран
            AnimatedVisibility(visible = s.collagePath != null, enter = fadeIn(tween(500)) + expandVertically(tween(500)), exit = fadeOut(tween(300)) + shrinkVertically(tween(300))) {
                s.collagePath?.let { path ->
                    AsyncImage(
                        model = ImageRequest.Builder(ctx).data(path).crossfade(true).build(),
                        contentDescription = "Коллаж",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clickable { fullScreenCollage = true },
                        contentScale = ContentScale.Fit
                    )
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Состав (${s.selectedItems.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { sf = true }) { Icon(Icons.Default.FilterList, "Фильтр", tint = if (fid != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) }
            }
            if (fid != null) {
                val cn = s.categories.find { it.id == fid }?.name ?: ""
                FilterChip(true, { fid = null }, { Text(cn) }, Modifier.padding(vertical = 4.dp), trailingIcon = { Icon(Icons.Default.Close, "Сброс", Modifier.size(16.dp)) })
            }
            Spacer(Modifier.height(8.dp))

            s.selectedItems.forEach { item ->
                ItemRow(item, vm.getPhotosForItem(item.id), true, onRemove = { vm.removeItemFromOutfit(item) })
                Spacer(Modifier.height(4.dp))
            }

            if (s.selectedItems.isNotEmpty()) { HorizontalDivider(Modifier.padding(vertical = 4.dp)) }

            Text("Доступные вещи", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            val avail = s.allClothingItems.filter { a -> s.selectedItems.none { it.id == a.id } && (fid == null || a.categoryId == fid) }
            if (avail.isEmpty()) Text("Всё добавлено", color = MaterialTheme.colorScheme.onSurfaceVariant)
            else avail.forEach { item ->
                ItemRow(item, vm.getPhotosForItem(item.id), false, onAdd = { vm.addItemToOutfit(item) })
                Spacer(Modifier.height(4.dp))
            }

            Spacer(Modifier.height(80.dp))
        }
    }

    // Полноэкранный просмотр коллажа
    if (fullScreenCollage && s.collagePath != null) {
        Dialog(
            onDismissRequest = { fullScreenCollage = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize().clickable { fullScreenCollage = false }, contentAlignment = Alignment.Center) {
                AsyncImage(
                    model = ImageRequest.Builder(ctx).data(s.collagePath).crossfade(true).build(),
                    contentDescription = "Коллаж наряда",
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }

    if (sf) AlertDialog({ sf = false }, title = { Text("Категория") }, text = {
        LazyColumn {
            item { TextButton({ fid = null; sf = false }, Modifier.fillMaxWidth()) { Text("Все") } }
            items(s.categories) { c -> TextButton({ fid = c.id; sf = false }, Modifier.fillMaxWidth()) { Text(c.name) } }
        }
    }, confirmButton = {}, dismissButton = { TextButton({ sf = false }) { Text("Закрыть") } })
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
    AnimatedVisibility(visible = true, enter = fadeIn(tween(300)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(300))) {
        Card(
            Modifier.fillMaxWidth().then(if (!sel && onAdd != null) Modifier.clickable { onAdd() } else Modifier),
            colors = CardDefaults.cardColors(if (sel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface)
        ) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    if (photos.isNotEmpty()) AsyncImage(ImageRequest.Builder(ctx).data(photos.first().filePath).crossfade(true).build(), item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Icon(Icons.Default.Checkroom, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                }
                Spacer(Modifier.width(8.dp))
                Text(item.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                if (sel && onRemove != null) IconButton(onRemove, Modifier.size(36.dp)) { Icon(Icons.Default.RemoveCircleOutline, "Убрать", tint = MaterialTheme.colorScheme.error) }
                if (!sel && onAdd != null) IconButton(onAdd, Modifier.size(36.dp)) { Icon(Icons.Default.AddCircleOutline, "Добавить", tint = MaterialTheme.colorScheme.primary) }
            }
        }
    }
}