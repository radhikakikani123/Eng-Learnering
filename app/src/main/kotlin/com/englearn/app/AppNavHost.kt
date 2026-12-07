package com.englearn.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.englearn.app.content.loadDay
import com.englearn.app.data.DaySnapshot
import com.englearn.app.ui.day.DayScreen
import com.englearn.app.ui.lesson.CountTime
import com.englearn.app.ui.lesson.LessonRoute
import com.englearn.app.ui.lesson.asAudio
import com.englearn.app.ui.lesson.rememberPhoneSpeaker
import com.englearn.app.ui.notes.LessonNotesScreen
import com.englearn.app.ui.notes.ReviewNotesScreen
import com.englearn.shared.content.Day
import com.englearn.shared.progress.DayStep
import com.englearn.shared.progress.nextStep
import kotlinx.coroutines.launch

private object Routes {
    const val DAY = "day"
    const val NOTES = "notes"
    const val REVIEW = "review"
    const val LESSON = "lesson/{index}"
    fun lesson(index: Int) = "lesson/$index"
}

// Only Day 1 is written so far.
private const val TODAY = 1

@Composable
fun AppNavHost() {
    val context = LocalContext.current
    val repository = (context.applicationContext as EngLearnApp).progress
    val content = remember { runCatching { context.applicationContext.assets.loadDay(TODAY) } }
    val day = content.getOrNull()
    if (day == null) {
        Scaffold { insets ->
            Text(
                "The lessons for this day cannot be read.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(insets).padding(24.dp),
            )
        }
        return
    }

    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    // Popping to DAY by name is safe against a double tap.
    val toDay: () -> Unit = { navController.popBackStack(Routes.DAY, inclusive = false) }

    /** Leaves whatever is above the day screen for [route]. */
    fun open(route: String) = navController.navigate(route) {
        popUpTo(Routes.DAY)
        launchSingleTop = true
    }

    NavHost(navController = navController, startDestination = Routes.DAY) {
        composable(Routes.DAY) {
            // Null until read, so the button never shows the wrong step first.
            val progress by remember { repository.day(TODAY) }.collectAsStateWithLifecycle<DaySnapshot?>(null)
            Screen {
                progress?.let {
                    DayScreen(
                        day = day,
                        progress = it,
                        onNotes = { open(Routes.NOTES) },
                        onLesson = { index -> open(Routes.lesson(index)) },
                        onReview = { open(Routes.REVIEW) },
                    )
                }
            }
        }
        composable(Routes.NOTES) {
            val progress by remember { repository.day(TODAY) }.collectAsStateWithLifecycle<DaySnapshot?>(null)
            val speaker = rememberPhoneSpeaker()
            CountTime { repository.addTime(TODAY, it) }
            Screen {
                progress?.let {
                    val next = nextStep(notesRead = true, day.lessons, it.done)
                    LessonNotesScreen(
                        day = day,
                        audio = speaker.asAudio(context),
                        doneLabel = if (it.notesRead) "Back to the day" else "Start the exercises",
                        onDone = {
                            repository.readNotes(TODAY)
                            if (!it.notesRead && next is DayStep.PlayLesson) open(Routes.lesson(next.index)) else toDay()
                        },
                        onBack = toDay,
                    )
                }
            }
        }
        composable(Routes.REVIEW) {
            val progress by remember { repository.day(TODAY) }.collectAsStateWithLifecycle<DaySnapshot?>(null)
            Screen {
                progress?.let {
                    val notes = it.reviewNotes
                    if (notes == null) {
                        Text("The review notes are not ready.", Modifier.padding(24.dp))
                    } else {
                        ReviewNotesScreen(TODAY, notes, it.secondsSpent, onDone = toDay)
                    }
                }
            }
        }
        composable(Routes.LESSON, arguments = listOf(navArgument("index") { type = NavType.IntType })) { entry ->
            val index = checkNotNull(entry.arguments).getInt("index")
            LessonRoute(
                day = TODAY,
                lessonIndex = index,
                onExit = toDay,
                onContinue = {
                    scope.launch {
                        val done = repository.snapshot(TODAY).done
                        when {
                            day.lessons.all { it.playable.isEmpty() || it.id in done } -> open(Routes.REVIEW)
                            index + 1 < day.lessons.size -> open(Routes.lesson(index + 1))
                            else -> toDay()
                        }
                    }
                },
            )
        }
    }

    // Told once; the repository keeps trying meanwhile.
    var told by rememberSaveable { mutableStateOf(false) }
    if (repository.saveFailed && !told) {
        AlertDialog(
            onDismissRequest = { told = true },
            title = { Text("Progress was not saved") },
            text = { Text("The app will keep trying. Check that the phone has free space.") },
            confirmButton = { TextButton(onClick = { told = true }) { Text("OK") } },
        )
    }
}

/** Keeps a screen clear of the system bars. */
@Composable
private fun Screen(content: @Composable () -> Unit) {
    Scaffold { insets -> Box(Modifier.padding(insets)) { content() } }
}
