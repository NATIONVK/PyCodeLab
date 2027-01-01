package com.nationvk.pythonmaster.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nationvk.pythonmaster.feature.dashboard.DashboardScreen
import com.nationvk.pythonmaster.feature.learn.LearnScreen
import com.nationvk.pythonmaster.feature.practice.PracticeScreen
import com.nationvk.pythonmaster.feature.editor.EditorScreen
import com.nationvk.pythonmaster.feature.profile.ProfileScreen

private data class Destination(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun PythonMasterApp() {
    val navController = rememberNavController()
    val destinations = listOf(
        Destination("home", "Home", Icons.Filled.Home),
        Destination("learn", "Learn", Icons.Filled.MenuBook),
        Destination("practice", "Practice", Icons.Filled.Psychology),
        Destination("code", "Code", Icons.Filled.Code),
        Destination("profile", "Profile", Icons.Filled.Person)
    )
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination
    val isCodeWorkspace = current?.hierarchy?.any { it.route == "code" } == true

    Scaffold(
        bottomBar = {
            if (!isCodeWorkspace) NavigationBar(modifier = Modifier.animateContentSize(tween(160))) {
                destinations.forEach { item ->
                    val iconScale by animateFloatAsState(if (current?.hierarchy?.any { it.route == item.route } == true) 1.12f else 1f, tween(160), label = "navigation-icon-scale-${item.route}")
                    NavigationBarItem(
                        selected = current?.hierarchy?.any { it.route == item.route } == true,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label, modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale }) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(navController = navController, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable(
                "home",
                enterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(180)) { -it / 24 } },
                exitTransition = { fadeOut(tween(130)) + slideOutHorizontally(tween(130)) { -it / 24 } },
                popEnterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(180)) { -it / 24 } },
                popExitTransition = { fadeOut(tween(130)) + slideOutHorizontally(tween(130)) { -it / 24 } }
            ) { DashboardScreen() }
            composable(
                "learn",
                enterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 24 } },
                exitTransition = { fadeOut(tween(130)) + slideOutHorizontally(tween(130)) { -it / 24 } },
                popEnterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 24 } },
                popExitTransition = { fadeOut(tween(130)) + slideOutHorizontally(tween(130)) { it / 24 } }
            ) { LearnScreen() }
            composable(
                "practice",
                enterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 24 } },
                exitTransition = { fadeOut(tween(130)) + slideOutHorizontally(tween(130)) { -it / 24 } },
                popEnterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 24 } },
                popExitTransition = { fadeOut(tween(130)) + slideOutHorizontally(tween(130)) { it / 24 } }
            ) { PracticeScreen() }
            composable(
                "code",
                enterTransition = { fadeIn(tween(190)) + slideInHorizontally(tween(190)) { it / 18 } },
                exitTransition = { fadeOut(tween(130)) + slideOutHorizontally(tween(150)) { it / 18 } },
                popEnterTransition = { fadeIn(tween(190)) + slideInHorizontally(tween(190)) { -it / 18 } },
                popExitTransition = { fadeOut(tween(130)) + slideOutHorizontally(tween(150)) { it / 18 } }
            ) { EditorScreen(onBack = { navController.popBackStack() }) }
            composable(
                "profile",
                enterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 24 } },
                exitTransition = { fadeOut(tween(130)) + slideOutHorizontally(tween(130)) { it / 24 } },
                popEnterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 24 } },
                popExitTransition = { fadeOut(tween(130)) + slideOutHorizontally(tween(130)) { it / 24 } }
            ) { ProfileScreen() }
        }
    }
}
