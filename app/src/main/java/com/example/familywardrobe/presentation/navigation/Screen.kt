package com.example.familywardrobe.presentation.navigation

sealed class Screen(val route: String) {
    object Wardrobe : Screen("wardrobe")
    object AddEditItem : Screen("add_edit_item?itemId={itemId}") {
        fun createRoute(itemId: Long? = null) = if (itemId != null) "add_edit_item?itemId=$itemId" else "add_edit_item?itemId=-1"
    }
    object Outfits : Screen("outfits")
    object AddEditOutfit : Screen("add_edit_outfit?outfitId={outfitId}") {
        fun createRoute(outfitId: Long? = null) = "add_edit_outfit?outfitId=${outfitId ?: -1}"
    }
    object Favorites : Screen("favorites")
    object Calendar : Screen("calendar")
    object Settings : Screen("settings")
}