package com.example.familywardrobe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.familywardrobe.presentation.navigation.AppNavGraph
import com.example.familywardrobe.presentation.navigation.Screen
import com.example.familywardrobe.presentation.screens.favorites.FavoritesViewModel
import com.example.familywardrobe.presentation.screens.wardrobe.AddEditItemScreen
import com.example.familywardrobe.presentation.screens.outfits.AddEditOutfitScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WardrobeTheme {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                val favoritesViewModel: FavoritesViewModel = hiltViewModel()
                val favState by favoritesViewModel.uiState.collectAsState()

                // Диалог редактирования вещи из избранного
                if (favState.editingItemId > 0) {
                    Dialog(
                        onDismissRequest = { favoritesViewModel.closeEditors() },
                        properties = DialogProperties(usePlatformDefaultWidth = false)
                    ) {
                        AddEditItemScreen(
                            itemId = favState.editingItemId,
                            preselectedCategoryId = null,
                            onDismiss = { favoritesViewModel.closeEditors() }
                        )
                    }
                }

                // Диалог редактирования наряда из избранного
                if (favState.editingOutfitId > 0) {
                    Dialog(
                        onDismissRequest = { favoritesViewModel.closeEditors() },
                        properties = DialogProperties(usePlatformDefaultWidth = false)
                    ) {
                        AddEditOutfitScreen(
                            outfitId = favState.editingOutfitId,
                            onDismiss = { favoritesViewModel.closeEditors() }
                        )
                    }
                }

                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            val items = listOf(
                                Triple(Screen.Wardrobe, Icons.Default.Checkroom, "Гардероб"),
                                Triple(Screen.Outfits, Icons.Default.Dashboard, "Наряды"),
                                Triple(Screen.Favorites, Icons.Default.Favorite, "Избранное"),
                                Triple(Screen.Calendar, Icons.Default.DateRange, "Журнал"),
                                Triple(Screen.Settings, Icons.Default.Settings, "Ещё")
                            )
                            items.forEach { (screen, icon, label) ->
                                NavigationBarItem(
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = {
                                        Text(text = label, maxLines = 1, softWrap = false, fontSize = 12.sp)
                                    },
                                    selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                                    onClick = {
                                        navController.navigate(screen.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    AppNavGraph(navController = navController, favoritesViewModel = favoritesViewModel)
                }
            }
        }
    }
}