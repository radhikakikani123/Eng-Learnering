package com.englearn.app

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.englearn.app.ui.day.DayScreen
import com.englearn.app.ui.lesson.LessonRoute
import com.englearn.shared.content.ContentValidator

private object Routes {
    const val DAY = "day"
    const val LESSON = "lesson/{index}"
    fun lesson(index: Int) = "lesson/$index"
}

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    // Popping to DAY by name is safe against a double tap.
    val toDay: () -> Unit = { navController.popBackStack(Routes.DAY, inclusive = false) }
    NavHost(navController = navController, startDestination = Routes.DAY) {
        composable(Routes.DAY) {
            DayScreen(day = 1, onStartLesson = { navController.navigate(Routes.lesson(it)) { launchSingleTop = true } })
        }
        composable(Routes.LESSON, arguments = listOf(navArgument("index") { type = NavType.IntType })) { entry ->
            val index = checkNotNull(entry.arguments).getInt("index")
            LessonRoute(
                day = 1,
                lessonIndex = index,
                onExit = toDay,
                onContinue = {
                    if (index + 1 < ContentValidator.LESSONS_PER_CONTENT_DAY) {
                        navController.navigate(Routes.lesson(index + 1)) { popUpTo(Routes.DAY) }
                    } else {
                        toDay()
                    }
                },
            )
        }
    }
}
