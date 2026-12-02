package com.tapelog.app.ui.nav

import android.content.Context
import androidx.navigation.NavGraph
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TabNavigationTest {

    private lateinit var controller: NavHostController

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        controller = NavHostController(context)
        controller.navigatorProvider.addNavigator(ComposeNavigator())
        val graph: androidx.navigation.NavGraph = controller.createGraph(startDestination = Routes.DASHBOARD) {
            composable(Routes.DASHBOARD) {}
            composable(Routes.HISTORY) {}
            composable(Routes.WORKOUTS) {}
            composable(Routes.CALC_MENU) {}
            composable(Routes.SETTINGS) {}
            composable(Routes.STRENGTH) {}
            composable(Routes.DASHBOARD_CUSTOMIZE) {}
        }
        controller.setGraph(graph, null)
    }

    @Test
    fun inicioFromStrengthReturnsToDashboardWithoutDuplicates() {
        controller.navigate(Routes.STRENGTH)
        tab(Routes.DASHBOARD)
        assertEquals(Routes.DASHBOARD, controller.currentDestination?.route)
        assertEquals(1, screenCount())
    }

    @Test
    fun inicioFromToolsReturnsToDashboard() {
        tab(Routes.CALC_MENU)
        tab(Routes.DASHBOARD)
        assertEquals(Routes.DASHBOARD, controller.currentDestination?.route)
        assertEquals(1, screenCount())
    }

    @Test
    fun inicioFromSettingsReturnsToDashboard() {
        tab(Routes.SETTINGS)
        tab(Routes.DASHBOARD)
        assertEquals(Routes.DASHBOARD, controller.currentDestination?.route)
        assertEquals(1, screenCount())
    }

    @Test
    fun inicioFromBodyReturnsToDashboard() {
        tab(Routes.HISTORY)
        tab(Routes.DASHBOARD)
        assertEquals(Routes.DASHBOARD, controller.currentDestination?.route)
        assertEquals(1, screenCount())
    }

    @Test
    fun tappingCurrentTabDoesNotCreateAnotherInstance() {
        tab(Routes.HISTORY)
        tab(Routes.HISTORY)
        assertEquals(2, screenCount())
        tab(Routes.DASHBOARD)
        tab(Routes.DASHBOARD)
        assertEquals(Routes.DASHBOARD, controller.currentDestination?.route)
        assertEquals(1, screenCount())
    }

    private fun tab(route: String) {
        TabNavigator.navigate(controller, route, controller.currentDestination?.route)
    }

    private fun screenCount(): Int =
        controller.currentBackStack.value.count { it.destination !is NavGraph }
}
