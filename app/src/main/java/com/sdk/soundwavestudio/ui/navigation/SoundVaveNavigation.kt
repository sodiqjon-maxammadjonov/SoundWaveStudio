package com.sdk.soundwavestudio.ui.navigation

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sdk.soundwavestudio.R
import com.sdk.soundwavestudio.ui.screens.home.HomeScreen
import com.sdk.soundwavestudio.ui.screens.record.RecordScreen
import com.sdk.soundwavestudio.ui.screens.library.LibraryScreen
import com.sdk.soundwavestudio.ui.screens.settings.SettingsScreen

@Composable
fun SoundWaveNavigation() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                bottomNavItems.forEach { screen ->
                    NavigationBarItem(
                        icon = {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(screen.resourceId)) },
                        selected = currentDestination?.hierarchy?.any {
                            it.route == screen.route
                        } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                // Pop up to the start destination of the graph to
                                // avoid building up a large stack of destinations
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                // Avoid multiple copies of the same destination when
                                // reselecting the same item
                                launchSingleTop = true
                                // Restore state when reselecting a previously selected item
                                restoreState = true
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        },
        content = { paddingValues ->
            NavHost(
                navController = navController,
                startDestination = BottomNavScreen.Home.route,
                modifier = Modifier.padding(paddingValues),
                enterTransition = {
                    slideInHorizontally(initialOffsetX = { 300 }) + fadeIn()
                },
                exitTransition = {
                    slideOutHorizontally(targetOffsetX = { -300 }) + fadeOut()
                },
                popEnterTransition = {
                    slideInHorizontally(initialOffsetX = { -300 }) + fadeIn()
                },
                popExitTransition = {
                    slideOutHorizontally(targetOffsetX = { 300 }) + fadeOut()
                }
            ) {
                composable(BottomNavScreen.Home.route) {
                    HomeScreen(navController = navController)
                }

                composable(BottomNavScreen.Record.route) {
                    RecordScreen(navController = navController)
                }

                composable(BottomNavScreen.Library.route) {
                    LibraryScreen(navController = navController)
                }

                composable(BottomNavScreen.Settings.route) {
                    SettingsScreen(navController = navController)
                }
            }
        }
    )
}

sealed class BottomNavScreen(
    val route: String,
    val resourceId: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    object Home : BottomNavScreen("home", R.string.nav_home, Icons.Filled.Home)
    object Record : BottomNavScreen("record", R.string.nav_record, Icons.Filled.Mic)
    object Library : BottomNavScreen("library", R.string.nav_library, Icons.Filled.LibraryMusic)
    object Settings : BottomNavScreen("settings", R.string.nav_settings, Icons.Filled.Settings)
}

val bottomNavItems = listOf(
    BottomNavScreen.Home,
    BottomNavScreen.Record,
    BottomNavScreen.Library,
    BottomNavScreen.Settings
)