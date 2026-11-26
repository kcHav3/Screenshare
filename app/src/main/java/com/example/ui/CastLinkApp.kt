package com.example.ui

import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.*

sealed class Screen(val route: String) {
    object Dashboard : Screen("dashboard")
    object Sender : Screen("sender")
    object Viewer : Screen("viewer")
    object Chat : Screen("chat")
    object Settings : Screen("settings")
}

@Composable
fun CastLinkApp() {
    val navController = rememberNavController()
    var isCasting by remember { mutableStateOf(false) }
    var activeViewersCount by remember { mutableStateOf(0) }

    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route
    ) {
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                onNavigateToSender = { navController.navigate(Screen.Sender.route) },
                onNavigateToViewer = { navController.navigate(Screen.Viewer.route) },
                onNavigateToChat = { navController.navigate(Screen.Chat.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                isCasting = isCasting,
                activeViewersCount = activeViewersCount
            )
        }
        composable(Screen.Sender.route) {
            CastSenderScreen(
                onBack = { navController.popBackStack() },
                isCasting = isCasting,
                onCastingChanged = { isCasting = it },
                activeViewersCount = activeViewersCount,
                onUpdateViewers = { activeViewersCount = it }
            )
        }
        composable(Screen.Viewer.route) {
            RemoteViewerScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Chat.route) {
            SupportChatScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
