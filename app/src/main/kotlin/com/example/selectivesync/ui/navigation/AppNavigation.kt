package com.example.selectivesync.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.selectivesync.data.local.FileManager
import com.example.selectivesync.data.local.SettingsDataStore
import com.example.selectivesync.data.repository.SyncthingRepository
import com.example.selectivesync.ui.books.BooksScreen
import com.example.selectivesync.ui.books.BooksViewModel
import com.example.selectivesync.ui.settings.SettingsScreen
import com.example.selectivesync.ui.settings.SettingsViewModel

sealed class Screen(val route: String) {
    data object Books : Screen("books")
    data object Settings : Screen("settings")
}

@Composable
fun AppNavigation(
    settingsDataStore: SettingsDataStore,
    repository: SyncthingRepository,
    fileManager: FileManager
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Books.route
    ) {
        composable(Screen.Books.route) { backStackEntry ->
            val viewModel = remember { BooksViewModel(settingsDataStore, repository, fileManager) }

            // Reload books when returning from settings (refresh flag set by SettingsScreen)
            val refreshTrigger = backStackEntry.savedStateHandle.get<Boolean>("refresh") ?: false
            if (refreshTrigger) {
                backStackEntry.savedStateHandle.remove<Boolean>("refresh")
                viewModel.loadBooks()
            }

            BooksScreen(
                viewModel = viewModel,
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }
        composable(Screen.Settings.route) {
            val viewModel = remember { SettingsViewModel(settingsDataStore, repository) }
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    // Signal BooksScreen to reload after settings change
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("refresh", true)
                    navController.popBackStack()
                }
            )
        }
    }
}
