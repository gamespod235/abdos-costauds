package com.local.abs30

import com.local.abs30.ui.screens.CreditsScreen
import com.local.abs30.ui.components.FirstLaunchPermissions
import com.local.abs30.ui.screens.StreakScreen
import com.local.abs30.ui.theme.Bg
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.InsertChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.local.abs30.ui.screens.DayScreen
import com.local.abs30.ui.screens.ExerciseDetailScreen
import com.local.abs30.ui.screens.HomeScreen
import com.local.abs30.ui.screens.LibraryScreen
import com.local.abs30.ui.screens.ProgramEditorScreen
import com.local.abs30.ui.screens.ProgramScreen
import com.local.abs30.ui.screens.ReportScreen
import com.local.abs30.ui.screens.SettingsScreen
import com.local.abs30.ui.screens.WorkoutScreen
import com.local.abs30.ui.theme.AbsTheme
import com.local.abs30.ui.theme.Blue

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = (application as AbsApp).repo
        setContent {
            val settings by repo.settings.collectAsState()
            val dark = when (settings.themeMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            // Status and navigation bar icons follow the theme chosen in the app, not only the system one.
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            AbsTheme(dark = dark) {
                AppNav()
                FirstLaunchPermissions()
            }
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Entraînement", Icons.Default.FitnessCenter),
    Tab("library", "Exercices", Icons.Default.ViewList),
    Tab("report", "Rapport", Icons.Default.InsertChart),
    Tab("settings", "Réglages", Icons.Default.Settings),
)

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = tabs.any { it.route == route }

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            if (showBar) NavigationBar(containerColor = Bg) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = route == tab.route,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, null) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Blue, selectedTextColor = Blue, indicatorColor = Blue.copy(alpha = 0.12f)),
                    )
                }
            }
        },
    ) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(bottom = if (showBar) pad.calculateBottomPadding() else androidx.compose.ui.unit.Dp(0f))) {
            composable("home") {
                HomeScreen(
                    onOpenProgram = { nav.navigate("program/$it") },
                    onCreateProgram = { nav.navigate("editor") },
                    onOpenDaily = { id -> nav.navigate("day/$id/1") },
                    onOpenStreak = { nav.navigate("streak") { launchSingleTop = true } },
                )
            }
            composable("library") {
                LibraryScreen(onOpen = { nav.navigate("exercise/$it") })
            }
            composable("report") { ReportScreen() }
            composable("settings") { SettingsScreen(onOpenCredits = { nav.navigate("credits") }) }
            composable("credits") { CreditsScreen(onBack = { nav.popBackStack() }) }
            composable("streak") { StreakScreen(onBack = { nav.popBackStack() }) }
            composable("editor") {
                ProgramEditorScreen(
                    onBack = { nav.popBackStack() },
                    onCreated = { id -> nav.popBackStack(); nav.navigate("program/$id") },
                )
            }
            composable("program/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                val id = e.arguments!!.getLong("id")
                ProgramScreen(
                    programId = id,
                    onBack = { nav.popBackStack() },
                    onOpenDay = { day -> nav.navigate("day/$id/$day") },
                    onOpenProgram = { other -> nav.popBackStack(); nav.navigate("program/$other") },
                )
            }
            composable(
                "day/{id}/{day}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }, navArgument("day") { type = NavType.IntType }),
            ) { e ->
                val id = e.arguments!!.getLong("id")
                val day = e.arguments!!.getInt("day")
                DayScreen(
                    programId = id, day = day,
                    onBack = { nav.popBackStack() },
                    onStart = { nav.navigate("workout/$id/$day") },
                    onOpenExercise = { nav.navigate("exercise/$it") },
                )
            }
            composable(
                "workout/{id}/{day}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }, navArgument("day") { type = NavType.IntType }),
            ) { e ->
                WorkoutScreen(
                    programId = e.arguments!!.getLong("id"),
                    day = e.arguments!!.getInt("day"),
                    onExit = { nav.popBackStack() },
                    // Programs come back to their grid; the daily posture program comes back to its day screen.
                    onFinished = { if (!nav.popBackStack("program/{id}", inclusive = false)) nav.popBackStack() },
                )
            }
            composable("exercise/{exId}", arguments = listOf(navArgument("exId") { type = NavType.IntType })) { e ->
                ExerciseDetailScreen(exerciseId = e.arguments!!.getInt("exId"), onBack = { nav.popBackStack() })
            }
        }
    }
}
