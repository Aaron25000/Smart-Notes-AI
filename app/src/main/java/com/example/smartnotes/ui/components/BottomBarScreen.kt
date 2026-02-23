package com.example.smartnotes.ui.components

sealed class BottomBarScreen(
    val route: String,
    val title: String
) {
    data object Notes : BottomBarScreen(
        route = "notes",
        title = "Notes"
    )
    data object Settings : BottomBarScreen(
        route = "settings",
        title = "Settings"
    )
}