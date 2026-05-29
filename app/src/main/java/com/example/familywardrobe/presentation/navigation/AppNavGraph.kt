package com.example.familywardrobe.presentation.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.familywardrobe.presentation.screens.wardrobe.WardrobeScreen
import com.example.familywardrobe.presentation.screens.outfits.OutfitsScreen
import com.example.familywardrobe.presentation.screens.favorites.FavoritesScreen
import com.example.familywardrobe.presentation.screens.favorites.FavoritesViewModel
import com.example.familywardrobe.presentation.screens.calendar.CalendarScreen
import com.example.familywardrobe.presentation.screens.settings.SettingsScreen

@Composable
fun AppNavGraph(
    navController: NavHostController,
    favoritesViewModel: FavoritesViewModel
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Wardrobe.route,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {
        composable(Screen.Wardrobe.route) { WardrobeScreen() }
        composable(Screen.Outfits.route) { OutfitsScreen() }
        composable(Screen.Favorites.route) { FavoritesScreen(navController = navController, viewModel = favoritesViewModel) }
        composable(Screen.Calendar.route) { CalendarScreen(navController) }
        composable(Screen.Settings.route) { SettingsScreen(navController) }
    }
}