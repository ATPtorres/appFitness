package com.tapelog.app.ui.nav

import androidx.navigation.NavController

/**
 * Navegación de las pestañas inferiores.
 *
 * - Inicio siempre vuelve a la cuadrícula principal y elimina las pantallas
 *   apiladas encima, sin guardar ni restaurar un estado anidado.
 * - Las demás pestañas conservan su estado con saveState/restoreState.
 */
object TabNavigator {

    fun navigate(navController: NavController, route: String, currentRoute: String?) {
        if (route == currentRoute) return
        navController.navigate(route) {
            if (route == Routes.HOME) {
                popUpTo(Routes.HOME) { saveState = false }
                launchSingleTop = true
                restoreState = false
            } else {
                popUpTo(Routes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
}
