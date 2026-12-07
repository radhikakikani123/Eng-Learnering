package com.englearn.app.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.englearn.app.R
import com.englearn.app.ui.components.LessonTopBar
import com.englearn.app.ui.components.OptionCard
import com.englearn.app.ui.components.OptionMark
import com.englearn.app.ui.components.PrimaryButton
import com.englearn.app.ui.theme.CorrectInk
import com.englearn.app.ui.theme.CorrectTint
import com.englearn.app.ui.theme.WrongInk
import com.englearn.app.ui.theme.WrongTint

private val Rounded = RoundedCornerShape(16.dp)

@Composable
fun MultipleChoiceScreen(
    state: LessonState.Asking,
    voiceMissing: Boolean,
    onPlay: (String) -> Unit,
    onInstallVoice: () -> Unit,
    onSelect: (Int) -> Unit,
    onCheck: () -> Unit,
    onContinue: () -> Unit,
    onClose: () -> Unit,
) {
    val exercise = state.exercise
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LessonTopBar(position = state.index + 1, total = state.exercises.size, onClose = onClose)

        // Keyed so every question starts scrolled to the top.
        key(exercise.id) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                exercise.passage?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, Rounded)
                            .padding(16.dp),
                    )
                }
                Text(exercise.prompt, style = MaterialTheme.typography.headlineSmall)
                exercise.audioText?.let { audio ->
                    OutlinedIconButton(onClick = { onPlay(audio) }, shape = Rounded, modifier = Modifier.size(64.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_speaker),
                            contentDescription = "Play the sound",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    if (voiceMissing) MissingVoice(audio, onInstallVoice)
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    exercise.options.forEachIndexed { i, option ->
                        OptionCard(
                            number = i + 1,
                            text = option,
                            mark = when {
                                state.checked && i == exercise.answerIndex -> OptionMark.CORRECT
                                state.checked && i == state.selected -> OptionMark.WRONG
                                i == state.selected -> OptionMark.SELECTED
                                else -> OptionMark.NONE
                            },
                            enabled = !state.checked,
                            onClick = { onSelect(i) },
                            modifier = Modifier.testTag("option-$i"),
                        )
                    }
                }
            }
        }

        if (state.checked) Feedback(state)
        PrimaryButton(
            text = if (state.checked) "Continue" else "Check",
            enabled = state.selected != null,
            onClick = if (state.checked) onContinue else onCheck,
        )
    }
}

/** Without a voice the learner reads what would have been spoken. */
@Composable
private fun MissingVoice(audioText: String, onInstallVoice: () -> Unit) {
    Column {
        Text("No English voice on this phone. The sound says:", style = MaterialTheme.typography.bodyMedium)
        Text(audioText, style = MaterialTheme.typography.headlineMedium)
        TextButton(onClick = onInstallVoice) { Text("Install a voice") }
    }
}

@Composable
private fun Feedback(state: LessonState.Asking) {
    val correct = state.isCorrect
    Text(
        text = if (correct) "Correct." else "Not quite. The answer is: ${state.exercise.options[state.exercise.answerIndex]}",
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
