package io.zrok.android.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.zrok.android.ui.screens.AccessScreen
import io.zrok.android.ui.screens.CreateShareScreen
import io.zrok.android.ui.screens.HomeScreen
import io.zrok.android.ui.screens.SettingsScreen
import io.zrok.android.ui.screens.SharesScreen

private data class TopDestination(val route: String, val label: String, val icon: ImageVector)

private val destinations = listOf(
    TopDestination("home", "Environment", Icons.Filled.Home),
    TopDestination("shares", "Shares", Icons.Filled.Share),
    TopDestination("access", "Access", Icons.Filled.VpnKey),
    TopDestination("settings", "Settings", Icons.Filled.Settings),
)

@Composable
fun ZrokRoot() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                destinations.forEach { d ->
                    NavigationBarItem(
                        selected = currentRoute == d.route,
                        onClick = {
                            navController.navigate(d.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(d.icon, contentDescription = d.label) },
                        label = { Text(d.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding),
        ) {
            composable("home") { HomeScreen() }
            composable("shares") {
                SharesScreen(onCreateShare = { navController.navigate("shares/new") })
            }
            composable("shares/new") {
                CreateShareScreen(onCreated = { navController.popBackStack() })
            }
            composable("access") { AccessScreen() }
            composable("settings") { SettingsScreen() }
        }
    }
}
