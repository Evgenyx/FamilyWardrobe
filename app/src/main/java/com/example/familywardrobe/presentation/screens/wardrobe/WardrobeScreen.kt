package com.example.familywardrobe.presentation.screens.wardrobe

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.familywardrobe.domain.model.Category
import com.example.familywardrobe.domain.model.ClothingItem
import com.example.familywardrobe.domain.model.ItemPhoto
import kotlinx.coroutines.delay
import java.util.*

enum class ViewMode { LIST, SMALL_GRID, LARGE_GRID }
enum class SortMode { DEFAULT, FAVORITES_FIRST, NEWEST_FIRST }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardrobeScreen(
    viewModel: WardrobeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var screen by rememberSaveable { mutableStateOf("menu") }
    var hadSubs by rememberSaveable { mutableStateOf(false) }
    var editingItemId by remember { mutableLongStateOf(-1L) }
    var preselectedCategoryId by remember { mutableLongStateOf(-1L) }
    var showAddDialog by remember { mutableStateOf(false) }
    val wornTodayIds = remember { mutableStateListOf<Long>() }

    val cats = uiState.categories

    AnimatedVisibility(visible = editingItemId > 0, enter = fadeIn(tween(200)), exit = fadeOut(tween(150))) {
        if (editingItemId > 0) {
            Dialog(onDismissRequest = { editingItemId = -1L }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                key(editingItemId) { AddEditItemScreen(itemId = editingItemId, preselectedCategoryId = null, onDismiss = { editingItemId = -1L }) }
            }
        }
    }

    AnimatedVisibility(visible = showAddDialog, enter = fadeIn(tween(200)), exit = fadeOut(tween(150))) {
        if (showAddDialog) {
            Dialog(onDismissRequest = { showAddDialog = false; preselectedCategoryId = -1L }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                key(showAddDialog) { AddEditItemScreen(itemId = null, preselectedCategoryId = preselectedCategoryId.takeIf { it > 0 }, onDismiss = { showAddDialog = false; preselectedCategoryId = -1L }) }
            }
        }
    }

    when {
        screen == "menu" -> CategoryMenuScreen(
            categories = cats.filter { it.parentId == null }, allCategories = cats, items = uiState.items,
            uncategorizedCount = uiState.items.count { item -> cats.none { c -> c.id == item.categoryId } },
            onCategoryClick = { cat -> hadSubs = cats.any { it.parentId == cat.id }; screen = "category:${cat.id}" },
            onAddItem = { editingItemId = -1L; preselectedCategoryId = -1L; showAddDialog = true }
        )
        screen.startsWith("category:") -> {
            val catId = screen.removePrefix("category:").toLongOrNull() ?: 0L
            val cat = cats.find { it.id == catId } ?: Category(catId, "Категория", null, null, 0)
            val subs = cats.filter { it.parentId == catId }
            val itemsInCat = uiState.items.filter { it.categoryId == catId }
            BackHandler { screen = "menu" }
            if (subs.isNotEmpty()) CategoryScreenWithSubs(
                category = cat, subCategories = subs, orphanItems = itemsInCat,
                onSubCategoryClick = { sub -> screen = "items:${sub.id}:${cat.id}" },
                onBack = { screen = "menu" },
                onAddItem = { editingItemId = -1L; preselectedCategoryId = catId; showAddDialog = true }
            )
            else ItemsScreen(
                title = cat.name, items = itemsInCat, photosMap = uiState.photosMap,
                goBack = { screen = "menu" }, onHome = { screen = "menu" },
                onItemClick = { editingItemId = it.id },
                onToggleFavorite = { id, fav -> viewModel.toggleFavorite(id, fav) },
                onDeleteItem = { viewModel.deleteItem(it) },
                onWearItem = { viewModel.wearItem(it); wornTodayIds.add(it.id) },
                wornTodayIds = wornTodayIds,
                onAddItem = { editingItemId = -1L; preselectedCategoryId = catId; showAddDialog = true }
            )
        }
        screen.startsWith("items:") -> {
            val parts = screen.removePrefix("items:").split(":")
            val filterId = parts.getOrNull(0)?.toLongOrNull() ?: 0L
            val parentId = parts.getOrNull(1)?.toLongOrNull()
            val cat = cats.find { it.id == filterId }
            val goBack: () -> Unit = {
                if (parentId != null && cats.any { it.parentId == parentId }) screen = "category:$parentId"
                else if (hadSubs) screen = "category:${parentId ?: filterId}"
                else screen = "menu"
            }
            BackHandler(onBack = goBack)
            ItemsScreen(
                title = cat?.name ?: "Вещи", items = uiState.items.filter { it.categoryId == filterId },
                photosMap = uiState.photosMap, goBack = goBack, onHome = { screen = "menu" },
                onItemClick = { editingItemId = it.id },
                onToggleFavorite = { id, fav -> viewModel.toggleFavorite(id, fav) },
                onDeleteItem = { viewModel.deleteItem(it) },
                onWearItem = { viewModel.wearItem(it); wornTodayIds.add(it.id) },
                wornTodayIds = wornTodayIds,
                onAddItem = { editingItemId = -1L; preselectedCategoryId = filterId; showAddDialog = true }
            )
        }
        else -> screen = "menu"
    }
}

@Composable
fun AnimatedFavoriteButton(isFavorite: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    var playAnimation by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(targetValue = if (playAnimation) 1.4f else 1f, animationSpec = tween(300), label = "fav")
    LaunchedEffect(playAnimation) { if (playAnimation) { delay(300); playAnimation = false } }
    IconButton(onClick = { playAnimation = true; onClick() }, modifier = modifier.scale(scale)) {
        Icon(imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Избранное", tint = if (isFavorite) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryMenuScreen(
    categories: List<Category>, allCategories: List<Category>, items: List<ClothingItem>,
    uncategorizedCount: Int, onCategoryClick: (Category) -> Unit, onAddItem: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(title = { Text("Гардероб") })
            LazyColumn(Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { cat ->
                    val subCount = allCategories.count { it.parentId == cat.id }; val itemCount = items.count { it.categoryId == cat.id }
                    item {
                        AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
                            Card(Modifier.fillMaxWidth().clickable { onCategoryClick(cat) }) {
                                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Folder, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) { Text(cat.name, style = MaterialTheme.typography.titleMedium); Text("$itemCount вещей" + if (subCount > 0) " • $subCount подкатегорий" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                    Icon(Icons.Default.ChevronRight, null)
                                }
                            }
                        }
                    }
                }
                if (uncategorizedCount > 0) item {
                    AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
                        Card(Modifier.fillMaxWidth().clickable { onCategoryClick(Category(0L, "Без категории", null, null, 0)) }) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FolderOpen, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) { Text("Без категории", style = MaterialTheme.typography.titleMedium); Text("$uncategorizedCount вещей", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                Icon(Icons.Default.ChevronRight, null)
                            }
                        }
                    }
                }
                if (categories.isEmpty() && uncategorizedCount == 0) item { Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { Text("Нет категорий и вещей") } }
            }
        }
        FloatingActionButton(onClick = onAddItem, containerColor = Color(0xFFFF5722), contentColor = Color.White, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 80.dp)) { Icon(Icons.Default.Add, "Добавить", Modifier.size(28.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreenWithSubs(
    category: Category, subCategories: List<Category>, orphanItems: List<ClothingItem>,
    onSubCategoryClick: (Category) -> Unit, onBack: () -> Unit, onAddItem: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(title = { Text(category.name) }, navigationIcon = { IconButton(onBack) { Icon(Icons.Default.ArrowBack, "Назад") } })
            LazyColumn(Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                subCategories.forEach { sub ->
                    item {
                        AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
                            Card(Modifier.fillMaxWidth().clickable { onSubCategoryClick(sub) }) {
                                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Folder, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Text(sub.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                    Icon(Icons.Default.ChevronRight, null)
                                }
                            }
                        }
                    }
                }
                if (orphanItems.isNotEmpty()) {
                    item { HorizontalDivider(Modifier.padding(vertical = 4.dp)) }
                    item {
                        AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
                            Card(Modifier.fillMaxWidth().clickable { onSubCategoryClick(Category(category.id, "Без подкатегории", category.id, null, 0)) }) {
                                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.FolderOpen, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(12.dp))
                                    Text("Без подкатегории (${orphanItems.size})", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                    Icon(Icons.Default.ChevronRight, null)
                                }
                            }
                        }
                    }
                }
                if (subCategories.isEmpty() && orphanItems.isEmpty()) item { Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) { Text("Нет вещей") } }
            }
        }
        FloatingActionButton(onClick = onAddItem, containerColor = Color(0xFFFF5722), contentColor = Color.White, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 80.dp)) { Icon(Icons.Default.Add, "Добавить", Modifier.size(28.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemsScreen(
    title: String, items: List<ClothingItem>, photosMap: Map<Long, List<ItemPhoto>>,
    goBack: () -> Unit, onHome: () -> Unit, onItemClick: (ClothingItem) -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit, onDeleteItem: (ClothingItem) -> Unit,
    onWearItem: (ClothingItem) -> Unit, wornTodayIds: SnapshotStateList<Long>,
    onAddItem: () -> Unit
) {
    var viewMode by remember { mutableStateOf(ViewMode.LARGE_GRID) }
    var sortMode by remember { mutableStateOf(SortMode.DEFAULT) }
    var showDeleteDialog by remember { mutableStateOf<ClothingItem?>(null) }
    val hapticFeedback = LocalHapticFeedback.current

    val sortedItems = remember(items, sortMode) {
        when (sortMode) {
            SortMode.FAVORITES_FIRST -> items.sortedByDescending { it.isFavorite }
            SortMode.NEWEST_FIRST -> items.sortedByDescending { it.createdAt }
            SortMode.DEFAULT -> items
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(title = { Text(title) }, navigationIcon = { IconButton(onClick = goBack) { Icon(Icons.Default.ArrowBack, "Назад") } }, actions = {
                IconButton(onClick = { sortMode = SortMode.FAVORITES_FIRST }) {
                    Icon(Icons.Default.Favorite, "Избранные сначала", tint = if (sortMode == SortMode.FAVORITES_FIRST) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
                IconButton(onClick = { sortMode = SortMode.NEWEST_FIRST }) {
                    Icon(Icons.Default.Schedule, "Новые сначала", tint = if (sortMode == SortMode.NEWEST_FIRST) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
                IconButton(onHome) { Icon(Icons.Default.Home, "Домой") }
                IconButton({ viewMode = when (viewMode) { ViewMode.LIST -> ViewMode.SMALL_GRID; ViewMode.SMALL_GRID -> ViewMode.LARGE_GRID; ViewMode.LARGE_GRID -> ViewMode.LIST } }) {
                    Icon(imageVector = when (viewMode) { ViewMode.LIST -> Icons.Default.ViewList; ViewMode.SMALL_GRID -> Icons.Default.GridView; ViewMode.LARGE_GRID -> Icons.Default.ViewModule }, contentDescription = "Вид")
                }
            })
            if (sortedItems.isEmpty()) Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) { Text("Нет вещей") }
            else {
                AnimatedContent(targetState = viewMode, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) }, label = "view") { mode ->
                    when (mode) {
                        ViewMode.LIST -> LazyColumn(Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(8.dp)) {
                            items(sortedItems, key = { it.id }) { i ->
                                ClothingListItem(i, photosMap[i.id] ?: emptyList(), { onItemClick(i) }, { onToggleFavorite(i.id, i.isFavorite) }, { showDeleteDialog = i }, hapticFeedback, onWearItem, wornTodayIds)
                            }
                        }
                        ViewMode.SMALL_GRID -> LazyVerticalGrid(columns = GridCells.Fixed(3), Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(8.dp)) {
                            items(sortedItems, key = { it.id }) { i ->
                                SmallGridItem(i, photosMap[i.id] ?: emptyList(), { onItemClick(i) }, { onToggleFavorite(i.id, i.isFavorite) }, { showDeleteDialog = i }, hapticFeedback, onWearItem, wornTodayIds)
                            }
                        }
                        ViewMode.LARGE_GRID -> LazyVerticalGrid(columns = GridCells.Fixed(2), Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(8.dp)) {
                            items(sortedItems, key = { it.id }) { i ->
                                ClothingItemCard(i, photosMap[i.id] ?: emptyList(), { onItemClick(i) }, { onToggleFavorite(i.id, i.isFavorite) }, { showDeleteDialog = i }, hapticFeedback, onWearItem, wornTodayIds)
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(onClick = onAddItem, containerColor = Color(0xFFFF5722), contentColor = Color.White, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 80.dp)) { Icon(Icons.Default.Add, "Добавить", Modifier.size(28.dp)) }
    }
    showDeleteDialog?.let { item -> AlertDialog({ showDeleteDialog = null }, title = { Text("Удалить?") }, text = { Text("\"${item.name}\"?") }, confirmButton = { TextButton({ onDeleteItem(item); showDeleteDialog = null }) { Text("Удалить") } }, dismissButton = { TextButton({ showDeleteDialog = null }) { Text("Отмена") } }) }
}

fun wasWornToday(item: ClothingItem): Boolean {
    val today = Calendar.getInstance()
    val last = item.lastWornDate ?: return false
    val lastCal = Calendar.getInstance().apply { timeInMillis = last }
    return today.get(Calendar.DAY_OF_YEAR) == lastCal.get(Calendar.DAY_OF_YEAR) &&
            today.get(Calendar.YEAR) == lastCal.get(Calendar.YEAR)
}

@Composable
fun WearButton(item: ClothingItem, onWear: () -> Unit, wornTodayIds: List<Long>, modifier: Modifier = Modifier) {
    val alreadyWorn = wasWornToday(item) || item.id in wornTodayIds
    var showAnimation by remember { mutableStateOf(false) }
    LaunchedEffect(showAnimation) { if (showAnimation) { delay(1500); showAnimation = false } }
    IconButton(onClick = { if (!alreadyWorn) { showAnimation = true; onWear() } }, enabled = !alreadyWorn, modifier = modifier) {
        Icon(
            imageVector = if (alreadyWorn) Icons.Default.CheckCircle else Icons.Default.Checkroom,
            contentDescription = if (alreadyWorn) "Надето" else "Надеть",
            tint = if (alreadyWorn) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable fun ClothingListItem(item: ClothingItem, photos: List<ItemPhoto>, onClick: () -> Unit, onFavorite: () -> Unit, onDelete: () -> Unit, hapticFeedback: androidx.compose.ui.hapticfeedback.HapticFeedback, onWearItem: (ClothingItem) -> Unit = {}, wornTodayIds: List<Long> = emptyList()) {
    AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
        Card(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp).clickable(onClick = onClick)) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) { if (photos.isNotEmpty()) AsyncImage(ImageRequest.Builder(LocalContext.current).data(photos.first().filePath).crossfade(true).build(), item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Icon(Icons.Default.Checkroom, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis); if (!item.color.isNullOrBlank()) { Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { item.color.split(",").take(3).forEach { colorName -> val colorValue = COLOR_PALETTE.find { it.first == colorName.trim() }?.second; if (colorValue != null) Box(Modifier.size(8.dp).clip(CircleShape).background(Color(colorValue.toInt()))) } } } }
                WearButton(item = item, onWear = { onWearItem(item) }, wornTodayIds = wornTodayIds, modifier = Modifier.size(32.dp))
                AnimatedFavoriteButton(isFavorite = item.isFavorite, onClick = onFavorite, modifier = Modifier.size(32.dp))
                IconButton(onClick = { hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress); onDelete() }, modifier = Modifier.size(32.dp)) { Icon(imageVector = Icons.Default.Delete, contentDescription = "Удалить", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)) }
            }
        }
    }
}
@Composable fun SmallGridItem(item: ClothingItem, photos: List<ItemPhoto>, onClick: () -> Unit, onFavorite: () -> Unit, onDelete: () -> Unit, hapticFeedback: androidx.compose.ui.hapticfeedback.HapticFeedback, onWearItem: (ClothingItem) -> Unit = {}, wornTodayIds: List<Long> = emptyList()) {
    AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
        Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
            Column {
                Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) { if (photos.isNotEmpty()) AsyncImage(ImageRequest.Builder(LocalContext.current).data(photos.first().filePath).crossfade(true).build(), item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Icon(Icons.Default.Checkroom, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)) }
                Text(item.name, Modifier.padding(horizontal = 4.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    WearButton(item = item, onWear = { onWearItem(item) }, wornTodayIds = wornTodayIds, modifier = Modifier.size(24.dp))
                    AnimatedFavoriteButton(isFavorite = item.isFavorite, onClick = onFavorite, modifier = Modifier.size(24.dp))
                    IconButton(onClick = { hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress); onDelete() }, modifier = Modifier.size(24.dp)) { Icon(imageVector = Icons.Default.Delete, contentDescription = "Удалить", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)) }
                }
            }
        }
    }
}
@Composable fun ClothingItemCard(item: ClothingItem, photos: List<ItemPhoto>, onClick: () -> Unit, onFavorite: () -> Unit, onDelete: () -> Unit, hapticFeedback: androidx.compose.ui.hapticfeedback.HapticFeedback, onWearItem: (ClothingItem) -> Unit = {}, wornTodayIds: List<Long> = emptyList()) {
    var showWearAnimation by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(targetValue = if (showWearAnimation) Color(0xFF4CAF50) else Color.Transparent, animationSpec = tween(500), label = "card_border")
    LaunchedEffect(showWearAnimation) { if (showWearAnimation) { delay(1500); showWearAnimation = false } }
    AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
        Card(Modifier.fillMaxWidth().clickable(onClick = onClick).then(if (showWearAnimation) Modifier.border(2.dp, borderColor, RoundedCornerShape(12.dp)) else Modifier), elevation = CardDefaults.cardElevation(2.dp)) {
            Column {
                Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) { if (photos.isNotEmpty()) AsyncImage(ImageRequest.Builder(LocalContext.current).data(photos.first().filePath).crossfade(true).build(), item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Icon(Icons.Default.Checkroom, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)) }
                Column(Modifier.padding(8.dp)) {
                    Text(item.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                    if (!item.color.isNullOrBlank()) { Spacer(Modifier.height(2.dp)); Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { item.color.split(",").take(5).forEach { colorName -> val colorValue = COLOR_PALETTE.find { it.first == colorName.trim() }?.second; if (colorValue != null) Box(Modifier.size(10.dp).clip(CircleShape).background(Color(colorValue.toInt()))) } } }
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        AnimatedFavoriteButton(isFavorite = item.isFavorite, onClick = onFavorite, modifier = Modifier.size(32.dp))
                        WearButton(item = item, onWear = { showWearAnimation = true; onWearItem(item) }, wornTodayIds = wornTodayIds, modifier = Modifier.size(32.dp))
                        IconButton(onClick = onClick, modifier = Modifier.size(32.dp)) { Icon(imageVector = Icons.Default.Edit, contentDescription = "Ред", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary) }
                        IconButton(onClick = { hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress); onDelete() }, modifier = Modifier.size(32.dp)) { Icon(imageVector = Icons.Default.Delete, contentDescription = "Удалить", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)) }
                    }
                }
            }
        }
    }
}