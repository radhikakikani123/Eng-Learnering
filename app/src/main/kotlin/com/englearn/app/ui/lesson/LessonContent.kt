package com.englearn.app.ui.lesson

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.englearn.app.ui.components.PrimaryButton

/** Everything the learner sees in a lesson, without the phone services behind it. */
@Composable
fun LessonContent(
    viewModel: ChoiceLessonViewModel,
    voiceMissing: Boolean,
    onPlay: (String) -> Unit,
    onInstallVoice: () -> Unit,
    onExit: () -> Unit,
) {
    var askToLeave by rememberSaveable { mutableStateOf(false) }
    val state = viewModel.state

    // Only an unfinished lesson has something to lose.
    BackHandler(enabled = state is LessonState.Asking) { askToLeave = true }

    when (state) {
        is LessonState.Failed -> Message("Cannot open the lesson", state.message, onExit)
        is LessonState.Finished ->
            Message("Lesson done", "${state.correct} of ${state.total} correct", onExit)
        is LessonState.Asking -> {
            // A listening question plays itself once when it appears.
            LaunchedEffect(state.exercise.id) { state.exercise.audioText?.let(onPlay) }
            MultipleChoiceScreen(
                state = state,
                voiceMissing = voiceMissing,
                onPlay = onPlay,
                onInstallVoice = onInstallVoice,
                onSelect = viewModel::select,
                onCheck = viewModel::check,
                onContinue = viewModel::next,
                onClose = { askToLeave = true },
            )
        }
    }

    if (askToLeave) {
        AlertDialog(
            onDismissRequest = { askToLeave = false },
            title = { Text("Leave this lesson?") },
            text = { Text("You will start it again from the first question.") },
            confirmButton = { TextButton(onClick = { askToLeave = false; onExit() }) { Text("Leave") } },
            dismissButton = { TextButton(onClick = { askToLeave = false }) { Text("Stay") } },
        )
    }
}

@Composable
private fun Message(title: String, body: String, onExit: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(body, style = MaterialTheme.typography.bodyLarge)
        PrimaryButton("Back to the day", onClick = onExit)
    }
}
