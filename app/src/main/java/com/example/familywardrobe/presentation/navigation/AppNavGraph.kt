package com.example.familywardrobe.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.familywardrobe.presentation.screens.wardrobe.*
import com.example.familywardrobe.presentation.screens.outfits.*
import com.example.familywardrobe.presentation.screens.favorites.*
import com.example.familywardrobe.presentation.screens.calendar.*
import com.example.familywardrobe.presentation.screens.settings.*

@Composable
fun AppNavGraph(navController: NavHostController) {
    NavHost(navController = navController, startDestination = Screen.Wardrobe.route) {
        composable(Screen.Wardrobe.route) { WardrobeScreen(navController) }
        composable(
            route = Screen.AddEditItem.route,
            arguments = listOf(navArgument("itemId") { type = NavType.LongType; defaultValue = -1L })
        ) { AddEditItemScreen(navController) }
        composable(Screen.Outfits.route) { OutfitsScreen(navController) }
        composable(
            route = Screen.AddEditOutfit.route,
            arguments = listOf(navArgument("outfitId") { type = NavType.LongType; defaultValue = -1L })
        ) { AddEditOutfitScreen(navController) }
        composable(Screen.Favorites.route) { FavoritesScreen(navController) }
        composable(Screen.Calendar.route) { CalendarScreen(navController) }
        composable(Screen.Settings.route) { SettingsScreen(navController) }
    }
}