package com.ryko.ai.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ryko.ai.ui.screens.ChatScreen
import com.ryko.ai.ui.screens.HomeScreen
import com.ryko.ai.ui.screens.ModelStatusScreen
import com.ryko.ai.ui.screens.ExploreScreen

private data class NavItem(val route: String, val label: String)

@Composable
fun RykoAiApp() {
    val navController = rememberNavController()
    val items = listOf(
        NavItem("home", "Home"),
        NavItem("chat", "Chat"),
        NavItem("explore", "Explore"),
        NavItem("models", "AI")
    )
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                items.forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            val icon = when (item.route) {
                                "home" -> Icons.Default.Home
                                "chat" -> Icons.Default.AutoAwesome
                                "explore" -> Icons.Default.Explore
                                else -> Icons.Default.Memory
                            }
                            Icon(icon, contentDescription = item.label)
                        },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding)
        ) {
            composable("home") { HomeScreen(onOpenChat = { navController.navigate("chat") }) }
            composable("chat") { ChatScreen() }
            composable("explore") { ExploreScreen() }
            composable("models") { ModelStatusScreen() }
        }
    }
}
