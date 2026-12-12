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
        val graph: androidx.navigation.NavGraph = controller.createGraph(startDestination = Routes.HOME) {
            composable(Routes.HOME) {}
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
    fun inicioFromStrengthReturnsToHomeWithoutDuplicates() {
        controller.navigate(Routes.STRENGTH)
        tab(Routes.HOME)
        assertEquals(Routes.HOME, controller.currentDestination?.route)
        assertEquals(1, screenCount())
    }

    @Test
    fun inicioFromToolsReturnsToHome() {
        tab(Routes.CALC_MENU)
        tab(Routes.HOME)
        assertEquals(Routes.HOME, controller.currentDestination?.route)
        assertEquals(1, screenCount())
    }

    @Test
    fun inicioFromSettingsReturnsToHome() {
        tab(Routes.SETTINGS)
        tab(Routes.HOME)
        assertEquals(Routes.HOME, controller.currentDestination?.route)
        assertEquals(1, screenCount())
    }

    @Test
    fun inicioFromBodyReturnsToHome() {
        tab(Routes.HISTORY)
        tab(Routes.HOME)
        assertEquals(Routes.HOME, controller.currentDestination?.route)
        assertEquals(1, screenCount())
    }

    @Test
    fun tappingCurrentTabDoesNotCreateAnotherInstance() {
        tab(Routes.HISTORY)
        tab(Routes.HISTORY)
        assertEquals(2, screenCount())
        tab(Routes.HOME)
        tab(Routes.HOME)
        assertEquals(Routes.HOME, controller.currentDestination?.route)
        assertEquals(1, screenCount())
    }

    private fun tab(route: String) {
        TabNavigator.navigate(controller, route, controller.currentDestination?.route)
    }

    private fun screenCount(): Int =
        controller.currentBackStack.value.count { it.destination !is NavGraph }
}
