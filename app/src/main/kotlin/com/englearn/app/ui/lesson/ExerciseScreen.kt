package com.englearn.app.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.englearn.app.ui.components.LessonTopBar
import com.englearn.app.ui.components.PrimaryButton
import com.englearn.app.ui.components.Rounded
import com.englearn.app.ui.theme.CorrectInk
import com.englearn.app.ui.theme.CorrectTint
import com.englearn.app.ui.theme.WrongInk
import com.englearn.app.ui.theme.WrongTint
import com.englearn.shared.content.Exercise

/** The phone's voice, as the exercise screens see it. */
data class Audio(
    val voiceMissing: Boolean,
    val play: (text: String, slow: Boolean) -> Unit,
    val installVoice: () -> Unit,
)

/** The frame every exercise shares: progress, the exercise, feedback and one button. */
@Composable
fun ExerciseScreen(
    state: LessonState.Playing,
    viewModel: LessonViewModel,
    audio: Audio,
    mic: Mic,
    onClose: () -> Unit,
) {
    val run = state.run
    val checked = run.answered != null
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LessonTopBar(position = run.position + 1, total = run.queue.size, onClose = onClose)

        // Keyed by position: a missed last item comes straight back and must start fresh.
        key(run.position) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                when (val exercise = state.exercise) {
                    is Exercise.MultipleChoice ->
                        ChoiceBody(exercise, state.draft.selected, checked, audio, viewModel::select)
                    is Exercise.Matching ->
                        MatchingBody(exercise, state.draft.board, viewModel::tapLeft, viewModel::tapRight)
                    is Exercise.Tap ->
                        TapBody(exercise, state.draft.tiles, checked, audio, viewModel::addTile, viewModel::removeTile)
                    is Exercise.Typing ->
                        TypingBody(exercise, state.draft.typed, checked, audio, viewModel::type, viewModel::check)
                    is Exercise.Speaking ->
                        SpeakingBody(exercise, state.draft.speech, checked, audio, mic, viewModel::saidIt)
                    // Left out by the view model until it has a screen.
                    is Exercise.ModelAnswerCard -> Unit
                }
            }
        }

        run.answered?.let { Feedback(it, state) }
        // Matching and Speaking have no Check: they are marked as the learner goes.
        val marksItself = state.exercise is Exercise.Matching || state.exercise is Exercise.Speaking
        PrimaryButton(
            text = if (checked || marksItself) "Continue" else "Check",
            enabled = checked || state.canCheck,
            onClick = if (checked || marksItself) viewModel::next else viewModel::check,
        )
    }
}

@Composable
private fun Feedback(correct: Boolean, state: LessonState.Playing) {
    val answer = when (val e = state.exercise) {
        is Exercise.MultipleChoice -> e.options[e.answerIndex]
        is Exercise.Tap -> e.correctOrder.joinToString(" ")
        is Exercise.Typing -> e.acceptedAnswers.first()
        else -> null
    }
    val text = buildString {
        if (correct) {
            append("Correct.")
        } else {
            if (answer == null) {
                append("All matched, but not on the first try.")
            } else {
                append("Not quite. The answer is: $answer")
                if (answer.last() !in ".!?") append('.')
            }
            if (!state.run.isRepeat) append(" We will ask again at the end.")
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = if (correct) CorrectInk else WrongInk,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (correct) CorrectTint else WrongTint, Rounded)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}
