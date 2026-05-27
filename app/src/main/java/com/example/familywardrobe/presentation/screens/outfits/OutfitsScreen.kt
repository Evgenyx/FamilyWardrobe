package com.example.familywardrobe.presentation.screens.outfits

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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.familywardrobe.domain.model.Category
import com.example.familywardrobe.domain.model.Outfit
import com.example.familywardrobe.presentation.navigation.Screen

enum class OutfitViewMode { LIST, SMALL_GRID, LARGE_GRID, FULL_PHOTO }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutfitsScreen(
    navController: NavController,
    vm: OutfitEditorViewModel = hiltViewModel()
) {
    val s by vm.uiState.collectAsState()
    var del by remember { mutableStateOf<Outfit?>(null) }
    val ctx = LocalContext.current
    var currentCategory by remember { mutableStateOf<Category?>(null) }
    var viewMode by remember { mutableStateOf(OutfitViewMode.LARGE_GRID) }

    val categories = s.categories.filter { it.parentId == null && it.type == "OUTFIT" }
    val allOutfits = s.availableItems

    if (currentCategory == null) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                TopAppBar(title = { Text("Наряды") })
                LazyColumn(Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { cat ->
                        val count = allOutfits.count { it.categoryId == cat.id }
                        item {
                            Card(Modifier.fillMaxWidth().clickable { currentCategory = cat }) {
                                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Dashboard, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Text("${cat.name} ($count)", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                    Icon(Icons.Default.ChevronRight, null)
                                }
                            }
                        }
                    }
                    val uncat = allOutfits.count { it.categoryId == null || it.categoryId == 0L }
                    if (uncat > 0) {
                        item {
                            Card(Modifier.fillMaxWidth().clickable { currentCategory = Category(0L, "Без категории", null, null, 0, type = "OUTFIT") }) {
                                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Dashboard, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(12.dp))
                                    Text("Без категории ($uncat)", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                    Icon(Icons.Default.ChevronRight, null)
                                }
                            }
                        }
                    }
                    if (categories.isEmpty() && uncat == 0) {
                        item { Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { Text("Нет нарядов") } }
                    }
                }
            }
            FloatingActionButton(
                onClick = { navController.navigate(Screen.AddEditOutfit.createRoute(null)) },
                containerColor = Color(0xFFFF5722), contentColor = Color.White,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 80.dp)
            ) { Icon(Icons.Default.Add, "Создать", Modifier.size(28.dp)) }
        }
    } else {
        val outfits = allOutfits.filter { it.categoryId == currentCategory!!.id || (currentCategory!!.id == 0L && (it.categoryId == null || it.categoryId == 0L)) }
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text(currentCategory!!.name) },
                    navigationIcon = { IconButton(onClick = { currentCategory = null }) { Icon(Icons.Default.ArrowBack, "Назад") } },
                    actions = {
                        IconButton(onClick = { currentCategory = null }) { Icon(Icons.Default.Home, "Домой") }
                        IconButton(onClick = {
                            viewMode = when (viewMode) {
                                OutfitViewMode.LIST -> OutfitViewMode.SMALL_GRID
                                OutfitViewMode.SMALL_GRID -> OutfitViewMode.LARGE_GRID
                                OutfitViewMode.LARGE_GRID -> OutfitViewMode.FULL_PHOTO
                                OutfitViewMode.FULL_PHOTO -> OutfitViewMode.LIST
                            }
                        }) {
                            Icon(
                                imageVector = when (viewMode) {
                                    OutfitViewMode.LIST -> Icons.Default.ViewList
                                    OutfitViewMode.SMALL_GRID -> Icons.Default.GridView
                                    OutfitViewMode.LARGE_GRID -> Icons.Default.ViewModule
                                    OutfitViewMode.FULL_PHOTO -> Icons.Default.PhotoLibrary
                                },
                                contentDescription = "Вид"
                            )
                        }
                    }
                )
                if (outfits.isEmpty()) {
                    Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) { Text("Нет нарядов") }
                } else {
                    when (viewMode) {
                        OutfitViewMode.LIST -> LazyColumn(Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(8.dp)) {
                            items(outfits, key = { it.id }) { o -> OutfitListItem(o, ctx, { navController.navigate(Screen.AddEditOutfit.createRoute(o.id)) }, { del = o }) }
                        }
                        OutfitViewMode.SMALL_GRID -> LazyVerticalGrid(columns = GridCells.Fixed(3), Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(8.dp)) {
                            items(outfits, key = { it.id }) { o -> OutfitSmallItem(o, ctx) { navController.navigate(Screen.AddEditOutfit.createRoute(o.id)) } }
                        }
                        OutfitViewMode.LARGE_GRID -> LazyVerticalGrid(columns = GridCells.Fixed(2), Modifier.fillMaxSize().weight(1f), contentPadding = PaddingValues(8.dp)) {
                            items(outfits, key = { it.id }) { o -> OutfitLargeItem(o, ctx, { navController.navigate(Screen.AddEditOutfit.createRoute(o.id)) }, { del = o }) }
                        }
                        OutfitViewMode.FULL_PHOTO -> LazyColumn(Modifier.fillMaxSize().weight(1f)) {
                            items(outfits, key = { it.id }) { o ->
                                Card(
                                    Modifier.fillMaxWidth().padding(16.dp).clickable { navController.navigate(Screen.AddEditOutfit.createRoute(o.id)) },
                                    shape = MaterialTheme.shapes.large,
                                    elevation = CardDefaults.cardElevation(8.dp)
                                ) {
                                    Column {
                                        Box(Modifier.fillMaxWidth().height(400.dp), contentAlignment = Alignment.Center) {
                                            if (o.photoPath != null) {
                                                AsyncImage(ImageRequest.Builder(ctx).data(o.photoPath).crossfade(true).build(), o.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                            } else {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Icon(Icons.Default.Dashboard, null, Modifier.size(80.dp), tint = MaterialTheme.colorScheme.primary)
                                                    Spacer(Modifier.height(16.dp))
                                                    Text("Нет фото", style = MaterialTheme.typography.bodyLarge)
                                                }
                                            }
                                        }
                                        Column(Modifier.padding(16.dp)) {
                                            Text(o.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            if (o.notes != null) {
                                                Spacer(Modifier.height(8.dp))
                                                Text(o.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                            }
                                            Spacer(Modifier.height(12.dp))
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                                TextButton(onClick = { del = o }) { Icon(Icons.Default.Delete, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Удалить") }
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

    del?.let { o ->
        AlertDialog({ del = null }, title = { Text("Удалить?") }, text = { Text("\"${o.name}\"?") },
            confirmButton = { TextButton({ vm.deleteOutfit(o); del = null }) { Text("Удалить") } },
            dismissButton = { TextButton({ del = null }) { Text("Отмена") } })
    }
}

@Composable fun OutfitListItem(o: Outfit, ctx: android.content.Context, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp).clickable(onClick = onClick)) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                if (o.photoPath != null) AsyncImage(ImageRequest.Builder(ctx).data(o.photoPath).crossfade(true).build(), o.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(Icons.Default.Dashboard, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            }
            Spacer(Modifier.width(12.dp)); Text(o.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton(onClick = onDelete, Modifier.size(32.dp)) { Icon(Icons.Default.Delete, "Удалить", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f), Modifier.size(18.dp)) }
        }
    }
}

@Composable fun OutfitSmallItem(o: Outfit, ctx: android.content.Context, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                if (o.photoPath != null) AsyncImage(ImageRequest.Builder(ctx).data(o.photoPath).crossfade(true).build(), o.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(Icons.Default.Dashboard, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            }
            Text(o.name, Modifier.padding(4.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
        }
    }
}

@Composable fun OutfitLargeItem(o: Outfit, ctx: android.content.Context, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), elevation = CardDefaults.cardElevation(2.dp)) {
        Column {
            Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                if (o.photoPath != null) AsyncImage(ImageRequest.Builder(ctx).data(o.photoPath).crossfade(true).build(), o.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(Icons.Default.Dashboard, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            }
            Column(Modifier.padding(8.dp)) {
                Text(o.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onDelete, Modifier.size(32.dp)) { Icon(Icons.Default.Delete, "Удалить", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f), Modifier.size(20.dp)) }
                }
            }
        }
    }
}