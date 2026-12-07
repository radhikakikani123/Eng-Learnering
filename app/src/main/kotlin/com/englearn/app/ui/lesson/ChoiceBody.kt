package com.englearn.app.ui.lesson

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.englearn.app.ui.components.OptionCard
import com.englearn.app.ui.components.OptionMark
import com.englearn.app.ui.components.Rounded
import com.englearn.shared.content.Exercise

@Composable
fun ChoiceBody(
    exercise: Exercise.MultipleChoice,
    selected: Int?,
    checked: Boolean,
    audio: Audio,
    onSelect: (Int) -> Unit,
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
    exercise.audioText?.let { SoundControls(it, audio) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        exercise.options.forEachIndexed { i, option ->
            OptionCard(
                number = i + 1,
                text = option,
                mark = when {
                    checked && i == exercise.answerIndex -> OptionMark.CORRECT
                    checked && i == selected -> OptionMark.WRONG
                    i == selected -> OptionMark.SELECTED
                    else -> OptionMark.NONE
                },
                enabled = !checked,
                onClick = { onSelect(i) },
                modifier = Modifier.testTag("option-$i"),
            )
        }
    }
}
