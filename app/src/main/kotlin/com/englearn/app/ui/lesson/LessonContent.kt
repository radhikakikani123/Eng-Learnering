package com.englearn.app.ui.lesson

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.englearn.app.ui.components.PrimaryButton
import com.englearn.app.ui.components.Rounded
import com.englearn.shared.content.Exercise
import com.englearn.shared.lesson.LessonRun

/** Everything the learner sees in a lesson, without the phone services behind it. */
@Composable
fun LessonContent(
    viewModel: LessonViewModel,
    audio: Audio,
    mic: Mic,
    /** Leaves for the day screen. */
    onExit: () -> Unit,
    /** Moves past a finished lesson, whatever the score. */
    onContinue: () -> Unit,
) {
    var askToLeave by rememberSaveable { mutableStateOf(false) }
    val state = viewModel.state

    // Only an unfinished lesson has something to lose.
    BackHandler(enabled = state is LessonState.Playing) { askToLeave = true }

    when (state) {
        is LessonState.Failed -> Message("Cannot open the lesson", state.message) {
            PrimaryButton("Back to the day", onClick = onExit)
        }
        is LessonState.Finished -> ScoreCard(state, viewModel::retry, onContinue)
        is LessonState.Playing -> {
            // A listening exercise plays itself once when it appears.
            LaunchedEffect(state.run.position) {
                val sound = when (val e = state.exercise) {
                    is Exercise.MultipleChoice -> e.audioText
                    is Exercise.Tap -> e.audioText
                    is Exercise.Typing -> e.audioText
                    is Exercise.Speaking -> e.targetText
                    else -> null
                }
                sound?.let { audio.play(it, false) }
            }
            ExerciseScreen(state, viewModel, audio, mic, onClose = { askToLeave = true })
        }
    }

    if (askToLeave) {
        AlertDialog(
            onDismissRequest = { askToLeave = false },
            title = { Text("Leave this lesson?") },
            text = {
                Text(
                    if (viewModel.retrying) "This second try will not be kept. Your best score is."
                    else "Your answers are saved. You will come back to this question.",
                )
            },
            confirmButton = { TextButton(onClick = { askToLeave = false; viewModel.leave(); onExit() }) { Text("Leave") } },
            dismissButton = { TextButton(onClick = { askToLeave = false }) { Text("Stay") } },
        )
    }
}

/** Under the pass mark the learner chooses. Nothing is ever locked. */
@Composable
private fun ScoreCard(state: LessonState.Finished, onRetry: () -> Unit, onContinue: () -> Unit) {
    val body = "${state.score} of ${state.total} correct on the first try"
    if (state.passed) {
        Message("Lesson passed", body) { PrimaryButton("Continue", onClick = onContinue) }
    } else {
        Message("Lesson done", "$body\nYou need ${LessonRun.PASS_PERCENT}% to pass.") {
            PrimaryButton("Try again", onClick = onRetry)
            OutlinedButton(onClick = onContinue, shape = Rounded, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text("Continue")
            }
        }
    }
}

@Composable
private fun Message(title: String, body: String, buttons: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        buttons()
    }
}
