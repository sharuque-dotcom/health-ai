package com.sharuque.sol.ui

import androidx.compose.animation.*
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sharuque.sol.domain.models.SolUiState
import com.sharuque.sol.ui.screens.conversation.ConversationScreen
import com.sharuque.sol.ui.screens.dashboard.DashboardScreen

sealed class SolDestination(val route: String, val label: String, val icon: ImageVector) {
    object Dashboard : SolDestination("dashboard", "Home", Icons.Default.Home)
    object Conversation : SolDestination("conversation", "SOL", Icons.Default.AutoAwesome)
    object Journal : SolDestination("journal", "Journal", Icons.Default.Edit)
    object Health : SolDestination("health", "Health", Icons.Default.Favorite)
    object Habits : SolDestination("habits", "Habits", Icons.Default.Loop)
}

val bottomNavDestinations = listOf(
    SolDestination.Dashboard,
    SolDestination.Conversation,
    SolDestination.Journal,
    SolDestination.Health,
    SolDestination.Habits
)

@Composable
fun SolNavGraph(solUiState: SolUiState) {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            SolBottomNav(
                navController = navController,
                destinations = bottomNavDestinations
            )
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = SolDestination.Dashboard.route,
            modifier = Modifier.padding(paddingValues),
            enterTransition = { fadeIn() + slideInHorizontally() },
            exitTransition = { fadeOut() + slideOutHorizontally() }
        ) {
            composable(SolDestination.Dashboard.route) {
                DashboardScreen(
                    onNavigateToConversation = {
                        navController.navigate(SolDestination.Conversation.route)
                    },
                    onNavigateToJournal = {
                        navController.navigate(SolDestination.Journal.route)
                    }
                )
            }

            composable(SolDestination.Conversation.route) {
                ConversationScreen()
            }

            composable(SolDestination.Journal.route) {
                // JournalScreen() — placeholder
                PlaceholderScreen("Journal — coming soon")
            }

            composable(SolDestination.Health.route) {
                // HealthScreen() — placeholder
                PlaceholderScreen("Health Trends — coming soon")
            }

            composable(SolDestination.Habits.route) {
                // HabitsScreen() — placeholder
                PlaceholderScreen("Habit Tracking — coming soon")
            }
        }
    }
}

@Composable
private fun SolBottomNav(
    navController: androidx.navigation.NavHostController,
    destinations: List<SolDestination>
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        destinations.forEach { destination ->
            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = destination.label
                    )
                },
                label = { Text(destination.label) },
                selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true,
                onClick = {
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                )
            )
        }
    }
}

@Composable
private fun PlaceholderScreen(label: String) {
    androidx.compose.foundation.layout.Box(
        modifier = androidx.compose.ui.Modifier.fillMaxSize(),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
