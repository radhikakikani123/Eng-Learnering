package com.englearn.app

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.englearn.app.ui.day.DayScreen
import com.englearn.app.ui.lesson.LessonRoute

private object Routes {
    const val DAY = "day"
    const val LESSON = "lesson"
}

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.DAY) {
        composable(Routes.DAY) {
            DayScreen(day = 1, onStartLesson = { navController.navigate(Routes.LESSON) { launchSingleTop = true } })
        }
        composable(Routes.LESSON) {
            // Popping to DAY by name is safe against a double tap.
            LessonRoute(day = 1, lessonIndex = 0, onExit = { navController.popBackStack(Routes.DAY, inclusive = false) })
        }
    }
}
