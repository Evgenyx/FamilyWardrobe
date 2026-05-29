package com.example.familywardrobe.presentation.screens.outfits

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.familywardrobe.domain.model.Category
import com.example.familywardrobe.domain.model.Outfit

enum class OutfitViewMode { LIST, SMALL_GRID, LARGE_GRID, FULL_PHOTO }
enum class OutfitSortMode { DEFAULT, FAVORITES_FIRST, NEWEST_FIRST }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutfitsScreen(
    viewModel: OutfitEditorViewModel = hiltViewModel()
) {
    val s by viewModel.uiState.collectAsState()
    var del by remember { mutableStateOf<Outfit?>(null) }
    val ctx = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current

    var screen by rememberSaveable { mutableStateOf("menu") }
    var hadSubs by rememberSaveable { mutableStateOf(false) }
    var editingOutfitId by remember { mutableLongStateOf(-1L) }
    var showAddDialog by remember { mutableStateOf(false) }

    val outfitCategories = s.categories.filter { it.type == "OUTFIT" }
    val allOutfits = s.availableItems

    AnimatedVisibility(visible = editingOutfitId > 0 || showAddDialog, enter = fadeIn(tween(200)), exit = fadeOut(tween(150))) {
        if (editingOutfitId > 0 || showAddDialog) {
            Dialog(onDismissRequest = { editingOutfitId = -1L; showAddDialog = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                AddEditOutfitScreen(outfitId = editingOutfitId.takeIf { it > 0 }, onDismiss = { editingOutfitId = -1L; showAddDialog = false })
            }
        }
    }

    when {
        screen == "menu" -> {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    TopAppBar(title = { Text("Наряды") })
                    LazyColumn(Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        outfitCategories.filter { it.parentId == null }.forEach { cat ->
                            val subCount = outfitCategories.count { it.parentId == cat.id }
                            val count = allOutfits.count { it.categoryId == cat.id }
                            item {
                                AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
                                    Card(Modifier.fillMaxWidth().clickable {
                                        hadSubs = outfitCategories.any { it.parentId == cat.id }
                                        screen = "category:${cat.id}"
                                    }) {
                                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Dashboard, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) { Text(cat.name, style = MaterialTheme.typography.titleMedium); Text("$count нарядов" + if (subCount > 0) " • $subCount подкатегорий" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                            Icon(Icons.Default.ChevronRight, null)
                                        }
                                    }
                                }
                            }
                        }
                        val uncat = allOutfits.count { it.categoryId == null || it.categoryId == 0L }
                        if (uncat > 0) item {
                            AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
                                Card(Modifier.fillMaxWidth().clickable { screen = "items:0" }) {
                                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Dashboard, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.secondary)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) { Text("Без категории", style = MaterialTheme.typography.titleMedium); Text("$uncat нарядов", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                        Icon(Icons.Default.ChevronRight, null)
                                    }
                                }
                            }
                        }
                        if (outfitCategories.isEmpty() && uncat == 0) item { Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { Text("Нет нарядов") } }
                    }
                }
                FloatingActionButton(onClick = { showAddDialog = true }, containerColor = Color(0xFFFF5722), contentColor = Color.White, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 80.dp)) { Icon(Icons.Default.Add, "Создать", Modifier.size(28.dp)) }
            }
        }
        screen.startsWith("category:") -> {
            val catId = screen.removePrefix("category:").toLongOrNull() ?: 0L
            val cat = outfitCategories.find { it.id == catId } ?: Category(catId, "Категория", null, null, 0, type = "OUTFIT")
            val subCategories = outfitCategories.filter { it.parentId == catId }
            val orphanOutfits = allOutfits.filter { it.categoryId == catId }
            BackHandler { screen = "menu" }
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    TopAppBar(title = { Text(cat.name) }, navigationIcon = { IconButton(onClick = { screen = "menu" }) { Icon(Icons.Default.ArrowBack, "Назад") } })
                    LazyColumn(Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        subCategories.forEach { sub ->
                            val cnt = allOutfits.count { it.categoryId == sub.id }
                            item {
                                AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
                                    Card(Modifier.fillMaxWidth().clickable { screen = "items:${sub.id}" }) {
                                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Dashboard, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(12.dp))
                                            Text("${sub.name} ($cnt)", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                            Icon(Icons.Default.ChevronRight, null)
                                        }
                                    }
                                }
                            }
                        }
                        if (orphanOutfits.isNotEmpty()) {
                            item { HorizontalDivider(Modifier.padding(vertical = 4.dp)) }
                            item {
                                AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
                                    Card(Modifier.fillMaxWidth().clickable { screen = "items:$catId" }) {
                                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Dashboard, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.secondary)
                                            Spacer(Modifier.width(12.dp))
                                            Text("Без подкатегории (${orphanOutfits.size})", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                            Icon(Icons.Default.ChevronRight, null)
                                        }
                                    }
                                }
                            }
                        }
                        if (subCategories.isEmpty() && orphanOutfits.isEmpty()) item { Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) { Text("Нет нарядов") } }
                    }
                }
                FloatingActionButton(onClick = { showAddDialog = true }, containerColor = Color(0xFFFF5722), contentColor = Color.White, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 80.dp)) { Icon(Icons.Default.Add, "Создать", Modifier.size(28.dp)) }
            }
        }
        screen.startsWith("items:") -> {
            val filterId = screen.removePrefix("items:").toLongOrNull() ?: 0L
            val cat = outfitCategories.find { it.id == filterId }
            val outfits = allOutfits.filter { it.categoryId == filterId || (filterId == 0L && (it.categoryId == null || it.categoryId == 0L)) }
            var viewMode by remember { mutableStateOf(OutfitViewMode.LARGE_GRID) }
            var sortMode by remember { mutableStateOf(OutfitSortMode.DEFAULT) }
            val goBack: () -> Unit = {
                val parentId = cat?.parentId
                if (parentId != null && outfitCategories.any { it.parentId == parentId }) screen = "category:$parentId"
                else if (hadSubs) screen = "category:${parentId ?: filterId}"
                else screen = "menu"
            }
            BackHandler(onBack = goBack)

            val sortedOutfits = remember(outfits, sortMode) {
                when (sortMode) {
                    OutfitSortMode.FAVORITES_FIRST -> outfits.sortedByDescending { it.isFavorite }
                    OutfitSortMode.NEWEST_FIRST -> outfits.sortedByDescending { it.createdAt }
                    OutfitSortMode.DEFAULT -> outfits
                }
            }

            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    TopAppBar(title = { Text(cat?.name ?: "Без категории") }, navigationIcon = { IconButton(onClick = goBack) { Icon(Icons.Default.ArrowBack, "Назад") } }, actions = {
                        IconButton(onClick = { sortMode = OutfitSortMode.FAVORITES_FIRST }) {
                            Icon(Icons.Default.Favorite, "Избранные сначала", tint = if (sortMode == OutfitSortMode.FAVORITES_FIRST) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = { sortMode = OutfitSortMode.NEWEST_FIRST }) {
                            Icon(Icons.Default.Schedule, "Новые сначала", tint = if (sortMode == OutfitSortMode.NEWEST_FIRST) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = { screen = "menu" }) { Icon(Icons.Default.Home, "Домой") }
                        IconButton(onClick = { viewMode = when (viewMode) { OutfitViewMode.LIST -> OutfitViewMode.SMALL_GRID; OutfitViewMode.SMALL_GRID -> OutfitViewMode.LARGE_GRID; OutfitViewMode.LARGE_GRID -> OutfitViewMode.FULL_PHOTO; OutfitViewMode.FULL_PHOTO -> OutfitViewMode.LIST } }) {
                            Icon(imageVector = when (viewMode) { OutfitViewMode.LIST -> Icons.Default.ViewList; OutfitViewMode.SMALL_GRID -> Icons.Default.GridView; OutfitViewMode.LARGE_GRID -> Icons.Default.ViewModule; OutfitViewMode.FULL_PHOTO -> Icons.Default.PhotoLibrary }, contentDescription = "Вид")
                        }
                    })
                    if (sortedOutfits.isEmpty()) Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) { Text("Нет нарядов") }
                    else {
                        AnimatedContent(targetState = viewMode, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) }, label = "outfit_view") { mode ->
                            when (mode) {
                                OutfitViewMode.LIST -> LazyColumn(Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(8.dp)) { items(sortedOutfits, key = { it.id }) { o -> OutfitListItem(o, ctx, { editingOutfitId = o.id }, { del = o }, hapticFeedback, viewModel) } }
                                OutfitViewMode.SMALL_GRID -> LazyVerticalGrid(columns = GridCells.Fixed(3), Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(8.dp)) { items(sortedOutfits, key = { it.id }) { o -> OutfitSmallItem(o, ctx) { editingOutfitId = o.id } } }
                                OutfitViewMode.LARGE_GRID -> LazyVerticalGrid(columns = GridCells.Fixed(2), Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(8.dp)) { items(sortedOutfits, key = { it.id }) { o -> OutfitLargeItem(o, ctx, { editingOutfitId = o.id }, { del = o }, hapticFeedback, viewModel) } }
                                OutfitViewMode.FULL_PHOTO -> LazyColumn(Modifier.fillMaxSize().weight(1f)) {
                                    items(sortedOutfits, key = { it.id }) { o ->
                                        Card(Modifier.fillMaxWidth().padding(16.dp).clickable { editingOutfitId = o.id }, shape = MaterialTheme.shapes.large, elevation = CardDefaults.cardElevation(8.dp)) {
                                            Column {
                                                Box(Modifier.fillMaxWidth().height(400.dp), contentAlignment = Alignment.Center) {
                                                    if (o.photoPath != null) AsyncImage(ImageRequest.Builder(ctx).data(o.photoPath).crossfade(true).build(), o.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                                    else Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Dashboard, null, Modifier.size(80.dp), tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.height(16.dp)); Text("Нет фото", style = MaterialTheme.typography.bodyLarge) }
                                                }
                                                Column(Modifier.padding(16.dp)) {
                                                    Text(o.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                    if (o.notes != null) { Spacer(Modifier.height(8.dp)); Text(o.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis) }
                                                    Spacer(Modifier.height(12.dp))
                                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                                        IconButton(onClick = { viewModel.toggleOutfitFavorite(o.id, o.isFavorite) }) {
                                                            Icon(if (o.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Избранное", tint = if (o.isFavorite) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                                        }
                                                        TextButton(onClick = { hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress); del = o }) { Icon(Icons.Default.Delete, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Удалить") }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        else -> screen = "menu"
    }
    del?.let { o -> AlertDialog({ del = null }, title = { Text("Удалить?") }, text = { Text("\"${o.name}\"?") }, confirmButton = { TextButton({ viewModel.deleteOutfit(o); del = null }) { Text("Удалить") } }, dismissButton = { TextButton({ del = null }) { Text("Отмена") } }) }
}

@Composable fun OutfitListItem(o: Outfit, ctx: android.content.Context, onClick: () -> Unit, onDelete: () -> Unit, hapticFeedback: androidx.compose.ui.hapticfeedback.HapticFeedback, viewModel: OutfitEditorViewModel) {
    AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
        Card(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp).clickable(onClick = onClick)) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) { if (o.photoPath != null) AsyncImage(ImageRequest.Builder(ctx).data(o.photoPath).crossfade(true).build(), o.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Icon(Icons.Default.Dashboard, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)) }
                Spacer(Modifier.width(12.dp)); Text(o.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = { viewModel.toggleOutfitFavorite(o.id, o.isFavorite) }, modifier = Modifier.size(32.dp)) {
                    Icon(imageVector = if (o.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Избранное", modifier = Modifier.size(18.dp), tint = if (o.isFavorite) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
                IconButton(onClick = { hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress); onDelete() }, modifier = Modifier.size(32.dp)) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Удалить", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                }
            }
        }
    }
}
@Composable fun OutfitSmallItem(o: Outfit, ctx: android.content.Context, onClick: () -> Unit) {
    AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
        Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
            Column {
                Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) { if (o.photoPath != null) AsyncImage(ImageRequest.Builder(ctx).data(o.photoPath).crossfade(true).build(), o.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Icon(Icons.Default.Dashboard, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)) }
                Text(o.name, Modifier.padding(4.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            }
        }
    }
}
@Composable fun OutfitLargeItem(o: Outfit, ctx: android.content.Context, onClick: () -> Unit, onDelete: () -> Unit, hapticFeedback: androidx.compose.ui.hapticfeedback.HapticFeedback, viewModel: OutfitEditorViewModel) {
    AnimatedVisibility(visible = true, enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))) {
        Card(Modifier.fillMaxWidth().clickable(onClick = onClick), elevation = CardDefaults.cardElevation(2.dp)) {
            Column {
                Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) { if (o.photoPath != null) AsyncImage(ImageRequest.Builder(ctx).data(o.photoPath).crossfade(true).build(), o.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Icon(Icons.Default.Dashboard, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)) }
                Column(Modifier.padding(8.dp)) { Text(o.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium); Spacer(Modifier.height(4.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = { viewModel.toggleOutfitFavorite(o.id, o.isFavorite) }, modifier = Modifier.size(32.dp)) { Icon(imageVector = if (o.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Избранное", modifier = Modifier.size(20.dp), tint = if (o.isFavorite) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)) }
                    IconButton(onClick = { hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress); onDelete() }, modifier = Modifier.size(32.dp)) { Icon(imageVector = Icons.Default.Delete, contentDescription = "Удалить", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)) }
                } }
            }
        }
    }
}