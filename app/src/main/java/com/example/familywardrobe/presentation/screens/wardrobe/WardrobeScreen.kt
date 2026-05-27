package com.example.familywardrobe.presentation.screens.wardrobe

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.familywardrobe.domain.model.Category
import com.example.familywardrobe.domain.model.ClothingItem
import com.example.familywardrobe.domain.model.ItemPhoto
import com.example.familywardrobe.presentation.navigation.Screen
import androidx.compose.ui.text.style.TextAlign

enum class ViewMode { LIST, SMALL_GRID, LARGE_GRID }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardrobeScreen(
    navController: NavController,
    viewModel: WardrobeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var currentCategory by remember { mutableStateOf<Category?>(null) }
    var currentSubCategory by remember { mutableStateOf<Category?>(null) }

    if (currentCategory == null) {
        CategoryMenuScreen(
            categories = uiState.categories.filter { it.parentId == null },
            allCategories = uiState.categories,
            items = uiState.items,
            uncategorizedCount = uiState.items.count { uiState.categories.none { c -> c.id == it.categoryId } },
            onCategoryClick = { cat -> currentCategory = cat },
            onAddItem = { navController.navigate(Screen.AddEditItem.createRoute(null)) }
        )
    } else if (currentSubCategory == null && uiState.categories.any { it.parentId == currentCategory!!.id }) {
        SubCategoryMenuScreen(
            parent = currentCategory!!,
            subCategories = uiState.categories.filter { it.parentId == currentCategory!!.id },
            items = uiState.items,
            onSubCategoryClick = { sub -> currentSubCategory = sub },
            onBack = { currentCategory = null },
            onAddItem = { navController.navigate(Screen.AddEditItem.createRoute(null)) }
        )
    } else {
        val filterId = currentSubCategory?.id ?: currentCategory!!.id
        ItemsScreen(
            items = uiState.items.filter { it.categoryId == filterId },
            categories = uiState.categories,
            photosMap = uiState.photosMap,
            onBack = {
                if (currentSubCategory != null) currentSubCategory = null
                else currentCategory = null
            },
            onHome = { currentCategory = null; currentSubCategory = null },
            onItemClick = { navController.navigate(Screen.AddEditItem.createRoute(it.id)) },
            onToggleFavorite = { id, fav -> viewModel.toggleFavorite(id, fav) },
            onDeleteItem = { viewModel.deleteItem(it) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryMenuScreen(
    categories: List<Category>,
    allCategories: List<Category>,
    items: List<ClothingItem>,
    uncategorizedCount: Int,
    onCategoryClick: (Category) -> Unit,
    onAddItem: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(title = { Text("Гардероб") })
            LazyColumn(Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { cat ->
                    val subCount = allCategories.count { it.parentId == cat.id }
                    val itemCount = items.count { it.categoryId == cat.id }
                    item {
                        Card(Modifier.fillMaxWidth().clickable { onCategoryClick(cat) }) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Folder, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(cat.name, style = MaterialTheme.typography.titleMedium)
                                    Text("$itemCount вещей" + if (subCount > 0) " • $subCount подкатегорий" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Default.ChevronRight, null)
                            }
                        }
                    }
                }
                if (uncategorizedCount > 0) {
                    item {
                        Card(Modifier.fillMaxWidth().clickable {
                            onCategoryClick(Category(id = 0L, name = "Без категории", parentId = null, icon = null, sortOrder = 0))
                        }) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FolderOpen, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Без категории", style = MaterialTheme.typography.titleMedium)
                                    Text("$uncategorizedCount вещей", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Default.ChevronRight, null)
                            }
                        }
                    }
                }
                if (categories.isEmpty() && uncategorizedCount == 0) {
                    item { Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { Text("Нет категорий и вещей") } }
                }
            }
        }
        FloatingActionButton(
            onClick = onAddItem, containerColor = Color(0xFFFF5722), contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 80.dp)
        ) { Icon(Icons.Default.Add, "Добавить", Modifier.size(28.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubCategoryMenuScreen(
    parent: Category,
    subCategories: List<Category>,
    items: List<ClothingItem>,
    onSubCategoryClick: (Category) -> Unit,
    onBack: () -> Unit,
    onAddItem: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(title = { Text(parent.name) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Назад") } })
            LazyColumn(Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                subCategories.forEach { sub ->
                    val cnt = items.count { it.categoryId == sub.id }
                    item {
                        Card(Modifier.fillMaxWidth().clickable { onSubCategoryClick(sub) }) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Folder, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Text("${sub.name} ($cnt)", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                Icon(Icons.Default.ChevronRight, null)
                            }
                        }
                    }
                }
                if (subCategories.isEmpty()) {
                    item { Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) { Text("Нет подкатегорий. Все вещи в этой категории.") } }
                }
            }
        }
        FloatingActionButton(onClick = onAddItem, containerColor = Color(0xFFFF5722), contentColor = Color.White, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 80.dp)) { Icon(Icons.Default.Add, "Добавить", Modifier.size(28.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemsScreen(
    items: List<ClothingItem>,
    categories: List<Category>,
    photosMap: Map<Long, List<ItemPhoto>>,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onItemClick: (ClothingItem) -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit,
    onDeleteItem: (ClothingItem) -> Unit
) {
    var viewMode by remember { mutableStateOf(ViewMode.LARGE_GRID) }
    var showDeleteDialog by remember { mutableStateOf<ClothingItem?>(null) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("Вещи") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Назад") } },
                actions = {
                    IconButton(onClick = onHome) { Icon(Icons.Default.Home, "Домой") }
                    IconButton(onClick = {
                        viewMode = when (viewMode) {
                            ViewMode.LIST -> ViewMode.SMALL_GRID
                            ViewMode.SMALL_GRID -> ViewMode.LARGE_GRID
                            ViewMode.LARGE_GRID -> ViewMode.LIST
                        }
                    }) {
                        Icon(
                            imageVector = when (viewMode) {
                                ViewMode.LIST -> Icons.Default.ViewList
                                ViewMode.SMALL_GRID -> Icons.Default.GridView
                                ViewMode.LARGE_GRID -> Icons.Default.ViewModule
                            },
                            contentDescription = "Вид"
                        )
                    }
                }
            )
            if (items.isEmpty()) Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) { Text("Нет вещей") }
            else {
                when (viewMode) {
                    ViewMode.LIST -> LazyColumn(Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(8.dp)) {
                        items(items, key = { it.id }) { i -> ClothingListItem(i, photosMap[i.id] ?: emptyList(), { onItemClick(i) }, { onToggleFavorite(i.id, i.isFavorite) }, { showDeleteDialog = i }) }
                    }
                    ViewMode.SMALL_GRID -> LazyVerticalGrid(columns = GridCells.Fixed(3), Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(8.dp)) {
                        items(items, key = { it.id }) { i -> SmallGridItem(i, photosMap[i.id] ?: emptyList()) { onItemClick(i) } }
                    }
                    ViewMode.LARGE_GRID -> LazyVerticalGrid(columns = GridCells.Fixed(2), Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(8.dp)) {
                        items(items, key = { it.id }) { i -> ClothingItemCard(i, photosMap[i.id] ?: emptyList(), { onItemClick(i) }, { onToggleFavorite(i.id, i.isFavorite) }, { showDeleteDialog = i }) }
                    }
                }
            }
        }
    }
    showDeleteDialog?.let { item ->
        AlertDialog({ showDeleteDialog = null }, title = { Text("Удалить?") }, text = { Text("\"${item.name}\"?") },
            confirmButton = { TextButton({ onDeleteItem(item); showDeleteDialog = null }) { Text("Удалить") } },
            dismissButton = { TextButton({ showDeleteDialog = null }) { Text("Отмена") } })
    }
}

@Composable fun ClothingListItem(item: ClothingItem, photos: List<ItemPhoto>, onClick: () -> Unit, onFavorite: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp).clickable(onClick = onClick)) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                if (photos.isNotEmpty()) AsyncImage(ImageRequest.Builder(LocalContext.current).data(photos.first().filePath).crossfade(true).build(), item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(Icons.Default.Checkroom, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            }
            Spacer(Modifier.width(12.dp)); Text(item.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton(onClick = onFavorite, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Избр",
                    modifier = Modifier.size(18.dp),
                    tint = if (item.isFavorite) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Удалить",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable fun SmallGridItem(item: ClothingItem, photos: List<ItemPhoto>, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                if (photos.isNotEmpty()) AsyncImage(ImageRequest.Builder(LocalContext.current).data(photos.first().filePath).crossfade(true).build(), item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(Icons.Default.Checkroom, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            }
            Text(item.name, Modifier.padding(4.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable fun ClothingItemCard(item: ClothingItem, photos: List<ItemPhoto>, onClick: () -> Unit, onFavorite: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), elevation = CardDefaults.cardElevation(2.dp)) {
        Column {
            Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                if (photos.isNotEmpty()) AsyncImage(ImageRequest.Builder(LocalContext.current).data(photos.first().filePath).crossfade(true).build(), item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(Icons.Default.Checkroom, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            }
            Column(Modifier.padding(8.dp)) {
                Text(item.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    IconButton(onClick = onFavorite, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Избр",
                            modifier = Modifier.size(20.dp),
                            tint = if (item.isFavorite) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    IconButton(onClick = onClick, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Ред",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Удалить",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}