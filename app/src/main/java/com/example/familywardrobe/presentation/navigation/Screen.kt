package com.example.familywardrobe.presentation.navigation

sealed class Screen(val route: String) {
    object Wardrobe : Screen("wardrobe")
    object AddEditItem : Screen("add_edit_item?itemId={itemId}&preselectedCategoryId={preselectedCategoryId}") {
        fun createRoute(itemId: Long? = null, preselectedCategoryId: Long? = null) =
            "add_edit_item?itemId=${itemId ?: -1}&preselectedCategoryId=${preselectedCategoryId ?: -1}"
    }
    object Outfits : Screen("outfits")
    object AddEditOutfit : Screen("add_edit_outfit?outfitId={outfitId}") {
        fun createRoute(outfitId: Long? = null) = "add_edit_outfit?outfitId=${outfitId ?: -1}"
    }
    object Favorites : Screen("favorites")
    object Calendar : Screen("calendar")
    object Settings : Screen("settings")
}