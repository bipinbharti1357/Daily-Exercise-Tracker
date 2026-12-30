package com.example.dailyexercisetracker.presentation.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.dailyexercisetracker.R
import com.example.dailyexercisetracker.presentation.dashboard.DashboardRoute
import com.example.dailyexercisetracker.presentation.exercise.ExerciseDetailsRoute
import com.example.dailyexercisetracker.presentation.exercise.ExercisesRoute
import com.example.dailyexercisetracker.presentation.history.HistoryRoute
import com.example.dailyexercisetracker.presentation.settings.SettingsRoute
import com.example.dailyexercisetracker.presentation.task.TasksRoute

const val EXERCISE_ID_ARG = "exerciseId"
private const val DETAILS_ROUTE = "exercise"

private enum class TopLevelDestination(
    val route: String,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
) {
    DASHBOARD("dashboard", R.string.nav_dashboard, R.drawable.ic_dashboard),
    TASKS("tasks", R.string.nav_tasks, R.drawable.ic_task),
    HISTORY("history", R.string.nav_history, R.drawable.ic_history),
    EXERCISES("exercises", R.string.nav_exercises, R.drawable.ic_exercise),
    SETTINGS("settings", R.string.nav_settings, R.drawable.ic_settings),
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route

    Scaffold(
        bottomBar = {
            if (TopLevelDestination.entries.any { it.route == currentRoute }) {
                BottomBar(currentRoute, navController::navigateToTab)
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.DASHBOARD.route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(TopLevelDestination.DASHBOARD.route) {
                DashboardRoute(
                    onExerciseClick = { id ->
                        navController.navigate("$DETAILS_ROUTE/$id") { launchSingleTop = true }
                    },
                    onManageExercises = { navController.navigateToTab(TopLevelDestination.EXERCISES) },
                )
            }
            composable(TopLevelDestination.TASKS.route) { TasksRoute() }
            composable(TopLevelDestination.HISTORY.route) { HistoryRoute() }
            composable(TopLevelDestination.EXERCISES.route) { ExercisesRoute() }
            composable(TopLevelDestination.SETTINGS.route) { SettingsRoute() }
            composable(
                route = "$DETAILS_ROUTE/{$EXERCISE_ID_ARG}",
                arguments = listOf(navArgument(EXERCISE_ID_ARG) { type = NavType.LongType }),
            ) {
                ExerciseDetailsRoute(onBack = { navController.navigateUp() })
            }
        }
    }
}

@Composable
private fun BottomBar(currentRoute: String?, onSelect: (TopLevelDestination) -> Unit) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = destination.route == currentRoute,
                onClick = { onSelect(destination) },
                icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                label = { Text(stringResource(destination.label)) },
            )
        }
    }
}

private fun NavHostController.navigateToTab(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
