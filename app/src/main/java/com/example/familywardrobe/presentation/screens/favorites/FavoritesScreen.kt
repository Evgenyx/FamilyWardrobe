package com.example.familywardrobe.presentation.screens.favorites

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import com.example.familywardrobe.domain.model.ItemPhoto
import com.example.familywardrobe.domain.model.Outfit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    navController: NavController,
    viewModel: FavoritesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val tabs = listOf("Вещи", "Наряды")

    Scaffold(
        topBar = { TopAppBar(title = { Text("Избранное") }) }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            TabRow(selectedTabIndex = uiState.selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        text = { Text(title) },
                        selected = uiState.selectedTab == index,
                        onClick = { viewModel.selectTab(index) }
                    )
                }
            }

            AnimatedContent(
                targetState = uiState.selectedTab,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
                label = "fav_tab"
            ) { tab ->
                when (tab) {
                    0 -> {
                        if (uiState.favoriteItems.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.FavoriteBorder, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                                    Spacer(Modifier.height(16.dp))
                                    Text("Нет избранных вещей")
                                    Spacer(Modifier.height(8.dp))
                                    Text("Нажмите ♡ в гардеробе, чтобы добавить", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(160.dp),
                                contentPadding = PaddingValues(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(uiState.favoriteItems, key = { it.id }) { item ->
                                    AnimatedVisibility(
                                        visible = true,
                                        enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))
                                    ) {
                                        FavoriteItemCard(
                                            item = item,
                                            photos = uiState.favoritePhotosMap[item.id] ?: emptyList(),
                                            onClick = { viewModel.openItemEditor(item.id) },
                                            onUnfavorite = { viewModel.toggleFavoriteItem(item.id, item.isFavorite) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (uiState.favoriteOutfits.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Dashboard, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                                    Spacer(Modifier.height(16.dp))
                                    Text("Нет избранных нарядов")
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(160.dp),
                                contentPadding = PaddingValues(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(uiState.favoriteOutfits, key = { it.id }) { outfit ->
                                    AnimatedVisibility(
                                        visible = true,
                                        enter = fadeIn(tween(500)) + slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(500))
                                    ) {
                                        Card(modifier = Modifier.fillMaxWidth().clickable { viewModel.openOutfitEditor(outfit.id) }) {
                                            Column {
                                                Box(modifier = Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                                                    if (outfit.photoPath != null) {
                                                        AsyncImage(
                                                            model = ImageRequest.Builder(LocalContext.current).data(outfit.photoPath).crossfade(true).build(),
                                                            contentDescription = outfit.name,
                                                            modifier = Modifier.fillMaxSize(),
                                                            contentScale = ContentScale.Crop
                                                        )
                                                    } else {
                                                        Icon(Icons.Default.Dashboard, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                                                    }
                                                }
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Text(outfit.name)
                                                    Spacer(Modifier.height(4.dp))
                                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                                        IconButton(onClick = { viewModel.toggleFavoriteOutfit(outfit.id, outfit.isFavorite) }) {
                                                            Icon(
                                                                if (outfit.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                                contentDescription = "Убрать из избранного",
                                                                tint = if (outfit.isFavorite) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                                                modifier = Modifier.size(20.dp)
                                                            )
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
        }
    }
}

@Composable
fun FavoriteItemCard(
    item: ClothingItem,
    photos: List<ItemPhoto>,
    onClick: () -> Unit,
    onUnfavorite: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                if (photos.isNotEmpty()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current).data(photos.first().filePath).crossfade(true).build(),
                        contentDescription = item.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(Icons.Default.Checkroom, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                }
            }
            Column(modifier = Modifier.padding(8.dp)) {
                Text(item.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    IconButton(onClick = onUnfavorite, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = "Убрать из избранного",
                            tint = Color(0xFFE91E63),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}