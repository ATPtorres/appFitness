package com.tapelog.app.ui.nav

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tapelog.app.TapelogApp
import com.tapelog.app.core.TapeBg
import com.tapelog.app.core.TapeOnYellow
import com.tapelog.app.core.TapeOutline
import com.tapelog.app.core.TapeSurface
import com.tapelog.app.core.TapeTextSecondary
import com.tapelog.app.core.TapeType
import com.tapelog.app.core.TapeYellow
import com.tapelog.app.domain.ProgressMetric
import com.tapelog.app.ui.analytics.AnalyticsScreen
import com.tapelog.app.ui.calc.CaloriesCalcScreen
import com.tapelog.app.ui.calc.FfmiCalcScreen
import com.tapelog.app.ui.calc.MiscCalcScreen
import com.tapelog.app.ui.calc.OneRmCalcScreen
import com.tapelog.app.ui.calc.PhotoCompareScreen
import com.tapelog.app.ui.calc.PlatesTimerScreen
import com.tapelog.app.ui.dashboard.DashboardScreen
import com.tapelog.app.ui.detail.CompareScreen
import com.tapelog.app.ui.detail.DetailScreen
import com.tapelog.app.ui.edit.RecordEditScreen
import com.tapelog.app.ui.gallery.PhotoViewerScreen
import com.tapelog.app.ui.history.HistoryScreen
import com.tapelog.app.ui.home.HomeScreen
import com.tapelog.app.ui.home.RoutineDetailScreen
import com.tapelog.app.ui.photos.PhotoProgressScreen
import com.tapelog.app.ui.recomp.RecompositionScreen
import com.tapelog.app.ui.settings.DashboardCustomizeScreen
import com.tapelog.app.ui.settings.SettingsScreen
import com.tapelog.app.ui.strength.StrengthRecordEditScreen
import com.tapelog.app.ui.strength.StrengthRecordsScreen
import com.tapelog.app.ui.workout.ActiveWorkoutScreen
import com.tapelog.app.ui.workout.WorkoutExercisesScreen
import com.tapelog.app.ui.workout.WorkoutHistoryScreen
import com.tapelog.app.ui.workout.WorkoutRoutinesScreen
import com.tapelog.app.ui.workout.WorkoutStatsScreen
import com.tapelog.app.ui.workout.WorkoutViewModel
import com.tapelog.app.ui.workout.WorkoutViewModelFactory
import com.tapelog.app.ui.workout.WorkoutsScreen

private data class TabItem(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val route: String)

@Composable
fun AppNavHost(
    widgetAction: String? = null,
    onWidgetActionConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val app = LocalContext.current.applicationContext as TapelogApp

    LaunchedEffect(widgetAction) {
        when (widgetAction) {
            com.tapelog.app.widget.StartWorkoutWidget.ACTION_START_WORKOUT -> {
                navController.navigate(Routes.WORKOUT_ACTIVE) { launchSingleTop = true }
                onWidgetActionConsumed()
            }
            com.tapelog.app.widget.LastRoutineWidget.ACTION_OPEN_ROUTINES -> {
                navController.navigate(Routes.WORKOUT_ROUTINES) { launchSingleTop = true }
                onWidgetActionConsumed()
            }
            com.tapelog.app.widget.LogWeightWidget.ACTION_LOG_WEIGHT -> {
                navController.navigate(Routes.edit(0))
                onWidgetActionConsumed()
            }
        }
    }
    val workoutViewModel: WorkoutViewModel = viewModel(
        factory = WorkoutViewModelFactory(app.container.workoutRepository, app.container.profileStore, app.container.workoutRoutineRepository)
    )
    val tabs = listOf(
        TabItem("Inicio", Icons.Default.Home, Routes.HOME),
        TabItem("Body", Icons.AutoMirrored.Filled.List, Routes.HISTORY),
        TabItem("Entrenos", Icons.Default.FitnessCenter, Routes.WORKOUTS),
        TabItem("Herramientas", Icons.Default.Build, Routes.CALC_MENU),
        TabItem("Ajustes", Icons.Default.Settings, Routes.SETTINGS),
    )
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = TapeBg,
        bottomBar = {
            Column {
                HorizontalDivider(thickness = 1.dp, color = TapeOutline)
                NavigationBar(
                    containerColor = TapeSurface,
                    tonalElevation = 0.dp,
                ) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { TabNavigator.navigate(navController, tab.route, currentRoute) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = {
                                Text(
                                    tab.label,
                                    style = TapeType.CaptionStrong.copy(fontSize = 10.sp),
                                    maxLines = 1,
                                )
                            },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = TapeOnYellow,
                                selectedTextColor = TapeYellow,
                                indicatorColor = TapeYellow,
                                unselectedIconColor = TapeTextSecondary,
                                unselectedTextColor = TapeTextSecondary,
                                disabledIconColor = TapeTextSecondary.copy(alpha = 0.4f),
                                disabledTextColor = TapeTextSecondary.copy(alpha = 0.4f),
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 10 } },
            exitTransition = { fadeOut(tween(140)) + slideOutHorizontally(tween(180)) { -it / 12 } },
            popEnterTransition = { fadeIn(tween(180)) + slideInHorizontally(tween(220)) { -it / 10 } },
            popExitTransition = { fadeOut(tween(140)) + slideOutHorizontally(tween(180)) { it / 12 } },
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenDashboard = { navController.navigate(Routes.DASHBOARD) },
                    onOpenWorkouts = { navController.navigate(Routes.WORKOUTS) },
                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                    onOpenStrength = { navController.navigate(Routes.STRENGTH) },
                    onOpenAnalytics = { navController.navigate(Routes.analytics()) },
                    onOpenPhotos = { navController.navigate(Routes.PHOTO_PROGRESS) },
                    onOpenTools = { navController.navigate(Routes.CALC_MENU) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onNewRecord = { navController.navigate(Routes.edit(0)) },
                    onOpenRoutine = { navController.navigate(Routes.routineDetail(it)) },
                )
            }
            composable(
                route = Routes.ROUTINE_DETAIL,
                arguments = listOf(navArgument("routineId") { type = NavType.LongType }),
            ) { entry ->
                RoutineDetailScreen(
                    routineId = entry.arguments?.getLong("routineId") ?: 0L,
                    onBack = { navController.popBackStack() },
                    onStarted = {
                        navController.navigate(Routes.WORKOUT_ACTIVE) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    onStartWorkout = { navController.navigate(Routes.WORKOUT_ACTIVE) { launchSingleTop = true } },
                    onNewRecord = { navController.navigate(Routes.edit(0)) },
                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                    onOpenCompare = { navController.navigate(Routes.COMPARE) },
                    onOpenStrength = { navController.navigate(Routes.STRENGTH) },
                    onOpenAnalytics = { metric -> navController.navigate(Routes.analytics(metric)) },
                    onOpenPhotoProgress = { navController.navigate(Routes.PHOTO_PROGRESS) },
                    onOpenCalc = { navController.navigate(it) },
                    onOpenDetail = { navController.navigate(Routes.detail(it)) },
                    onOpenPhoto = { navController.navigate(Routes.viewer(it)) },
                )
            }
            composable(Routes.HISTORY) {
                HistoryScreen(
                    onOpenDetail = { navController.navigate(Routes.detail(it)) },
                    onOpenPhoto = { navController.navigate(Routes.viewer(it)) },
                )
            }
            composable(Routes.STRENGTH) {
                StrengthRecordsScreen(
                    onBack = { navController.popBackStack() },
                    onCreate = { navController.navigate(Routes.strengthEdit(0)) },
                    onEdit = { navController.navigate(Routes.strengthEdit(it)) },
                )
            }
            composable(Routes.WORKOUTS) {
                WorkoutsScreen(
                    viewModel = workoutViewModel,
                    onOpenActive = { navController.navigate(Routes.WORKOUT_ACTIVE) },
                    onOpenRoutines = { navController.navigate(Routes.WORKOUT_ROUTINES) },
                    onOpenExercises = { navController.navigate(Routes.WORKOUT_EXERCISES) },
                    onOpenHistory = { navController.navigate(Routes.WORKOUT_HISTORY) },
                    onOpenStats = { navController.navigate(Routes.WORKOUT_STATS) },
                )
            }
            composable(Routes.WORKOUT_ACTIVE) {
                ActiveWorkoutScreen(
                    viewModel = workoutViewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.WORKOUT_ROUTINES) {
                WorkoutRoutinesScreen(
                    viewModel = workoutViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenActive = { navController.navigate(Routes.WORKOUT_ACTIVE) },
                )
            }
            composable(Routes.WORKOUT_EXERCISES) {
                WorkoutExercisesScreen(
                    viewModel = workoutViewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.WORKOUT_HISTORY) {
                WorkoutHistoryScreen(
                    viewModel = workoutViewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.WORKOUT_STATS) {
                WorkoutStatsScreen(
                    viewModel = workoutViewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.CALC_MENU) {
                CalcMenuScreen(onOpen = { navController.navigate(it) })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onOpenDashboardCustomize = { navController.navigate(Routes.DASHBOARD_CUSTOMIZE) },
                )
            }
            composable(Routes.DASHBOARD_CUSTOMIZE) {
                DashboardCustomizeScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.COMPARE) {
                CompareScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPhoto = { navController.navigate(Routes.viewer(it)) },
                )
            }
            composable(
                route = Routes.ANALYTICS_PATTERN,
                arguments = listOf(
                    navArgument("metric") {
                        type = NavType.StringType
                        defaultValue = ProgressMetric.WEIGHT.name
                    },
                ),
            ) { entry ->
                val metric = entry.arguments?.getString("metric")
                    ?.let { name -> ProgressMetric.entries.firstOrNull { it.name == name } }
                    ?: ProgressMetric.WEIGHT
                AnalyticsScreen(initialMetric = metric, onBack = { navController.popBackStack() })
            }
            composable(Routes.PHOTO_PROGRESS) {
                PhotoProgressScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPhoto = { navController.navigate(Routes.viewer(it)) },
                )
            }
            composable(
                route = "edit/{recordId}",
                arguments = listOf(navArgument("recordId") { type = NavType.LongType; defaultValue = 0L }),
            ) { entry ->
                RecordEditScreen(
                    recordId = entry.arguments?.getLong("recordId") ?: 0L,
                    onSaved = { navController.popBackStack() },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = "detail/{recordId}",
                arguments = listOf(navArgument("recordId") { type = NavType.LongType }),
            ) { entry ->
                DetailScreen(
                    recordId = entry.arguments?.getLong("recordId") ?: 0L,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.edit(it)) },
                    onCompare = { navController.navigate(Routes.COMPARE) },
                    onOpenPhoto = { navController.navigate(Routes.viewer(it)) },
                )
            }
            composable(
                route = "viewer/{photoId}",
                arguments = listOf(navArgument("photoId") { type = NavType.LongType }),
            ) { entry ->
                PhotoViewerScreen(
                    photoId = entry.arguments?.getLong("photoId") ?: 0L,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.STRENGTH_EDIT,
                arguments = listOf(navArgument("strengthId") { type = NavType.LongType; defaultValue = 0L }),
            ) { entry ->
                StrengthRecordEditScreen(
                    recordId = entry.arguments?.getLong("strengthId") ?: 0L,
                    onSaved = { navController.popBackStack() },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.CALC_FFMI) { FfmiCalcScreen { navController.popBackStack() } }
            composable(Routes.CALC_CALORIES) { CaloriesCalcScreen { navController.popBackStack() } }
            composable(Routes.CALC_ONERM) { OneRmCalcScreen { navController.popBackStack() } }
            composable(Routes.CALC_PLATES) { PlatesTimerScreen { navController.popBackStack() } }
            composable(Routes.CALC_PHOTOS) {
                PhotoCompareScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPhoto = { navController.navigate(Routes.viewer(it)) },
                )
            }
            composable(Routes.CALC_RECOMP) {
                RecompositionScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.CALC_MISC) { MiscCalcScreen { navController.popBackStack() } }
        }
    }
}
