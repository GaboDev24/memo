package com.memo.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
import com.memo.app.ui.components.isReduceMotionEnabled
import com.memo.app.ui.habitform.HabitFormScreen
import com.memo.app.ui.hoy.HoyScreen
import com.memo.app.ui.notes.NotesScreen
import com.memo.app.ui.settings.SettingsScreen
import com.memo.app.ui.summary.SummaryScreen
import com.memo.app.ui.theme.MemoColors
import com.memo.app.ui.theme.MemoTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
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
                val isMainRoute = currentRoute == "main" || currentRoute == null
                val pagerState = rememberPagerState(pageCount = { tabs.size })
                val scope = rememberCoroutineScope()
                val reduceMotion = isReduceMotionEnabled(this)

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        if (isMainRoute) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                tabs.forEachIndexed { index, tab ->
                                    NavigationBarItem(
                                        selected = pagerState.currentPage == index,
                                        onClick = {
                                            scope.launch {
                                                if (reduceMotion) {
                                                    pagerState.scrollToPage(index)
                                                } else {
                                                    pagerState.animateScrollToPage(index)
                                                }
                                            }
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MemoColors.RedPrimary,
                                            selectedTextColor = MemoColors.RedPrimary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    val animDuration = if (reduceMotion) 0 else 260
                    NavHost(
                        navController = navController,
                        startDestination = "main",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("main") {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                when (page) {
                                    0 -> HoyScreen(
                                        onCreateHabit = { navController.navigate("habit/new") },
                                        onEditHabit = { id -> navController.navigate("habit/edit/$id") }
                                    )
                                    1 -> CalendarScreen()
                                    2 -> SummaryScreen()
                                    3 -> NotesScreen()
                                    4 -> SettingsScreen()
                                }
                            }
                        }
                        composable(
                            route = "habit/new",
                            enterTransition = {
                                slideIntoContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Up,
                                    tween(animDuration)
                                )
                            },
                            exitTransition = {
                                slideOutOfContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Down,
                                    tween(animDuration)
                                )
                            }
                        ) {
                            HabitFormScreen(onBack = { navController.popBackStack() })
                        }
                        composable(
                            route = "habit/edit/{habitId}",
                            arguments = listOf(navArgument("habitId") { type = NavType.LongType }),
                            enterTransition = {
                                slideIntoContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Left,
                                    tween(animDuration)
                                )
                            },
                            exitTransition = {
                                slideOutOfContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Right,
                                    tween(animDuration)
                                )
                            }
                        ) {
                            HabitFormScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
