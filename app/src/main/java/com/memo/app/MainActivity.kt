package com.memo.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.memo.app.data.local.SettingsRepository
import com.memo.app.ui.calendar.CalendarScreen
import com.memo.app.ui.habitform.HabitFormScreen
import com.memo.app.ui.hoy.HoyScreen
import com.memo.app.ui.notes.NotesScreen
import com.memo.app.ui.settings.SettingsScreen
import com.memo.app.ui.summary.SummaryScreen
import com.memo.app.ui.theme.MemoColors
import com.memo.app.ui.theme.MemoTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* El estado se consulta desde Diagnóstico en Ajustes */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val tabs = listOf(
            BottomTab("hoy", "Hoy", Icons.Rounded.CheckCircle),
            BottomTab("calendario", "Calendario", Icons.Rounded.CalendarMonth),
            BottomTab("resumen", "Resumen", Icons.Rounded.BarChart),
            BottomTab("notas", "Notas", Icons.Rounded.NoteAlt),
            BottomTab("ajustes", "Ajustes", Icons.Rounded.Settings)
        )

        setContent {
            val settings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = com.memo.app.data.local.AppSettings()
            )
            MemoTheme(darkTheme = settings.darkThemeEnabled) {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val showBottomBar = tabs.any { it.route == currentRoute }

                Scaffold(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar(
                                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
                            ) {
                                tabs.forEach { tab ->
                                    NavigationBarItem(
                                        selected = currentRoute == tab.route,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo("hoy") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MemoColors.RedPrimary,
                                            selectedTextColor = MemoColors.RedPrimary,
                                            unselectedIconColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "hoy",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("hoy") {
                            HoyScreen(
                                onCreateHabit = { navController.navigate("habit/new") },
                                onEditHabit = { id -> navController.navigate("habit/edit/$id") }
                            )
                        }
                        composable("calendario") { CalendarScreen() }
                        composable("resumen") { SummaryScreen() }
                        composable("notas") { NotesScreen() }
                        composable("ajustes") { SettingsScreen() }
                        composable("habit/new") {
                            HabitFormScreen(onBack = { navController.popBackStack() })
                        }
                        composable(
                            route = "habit/edit/{habitId}",
                            arguments = listOf(navArgument("habitId") { type = NavType.LongType })
                        ) {
                            HabitFormScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
