package com.tapelog.app.ui.nav

import androidx.navigation.NavController

/**
 * Navegación de las pestañas inferiores.
 *
 * - Inicio siempre vuelve al Dashboard y elimina las pantallas apiladas encima,
 *   sin guardar ni restaurar un estado anidado que podría llevar a otra pantalla.
 * - Las demás pestañas conservan su estado con saveState/restoreState.
 */
object TabNavigator {

    fun navigate(navController: NavController, route: String, currentRoute: String?) {
        if (route == currentRoute) return
        navController.navigate(route) {
            if (route == Routes.DASHBOARD) {
                popUpTo(Routes.DASHBOARD) { saveState = false }
                launchSingleTop = true
                restoreState = false
            } else {
                popUpTo(Routes.DASHBOARD) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
}
