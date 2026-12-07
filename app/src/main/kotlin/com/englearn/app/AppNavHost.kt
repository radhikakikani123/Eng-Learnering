package com.englearn.app

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.englearn.app.ui.day.DayScreen

private object Routes {
    const val DAY = "day"
}

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.DAY) {
        composable(Routes.DAY) { DayScreen(day = 1) }
    }
}
