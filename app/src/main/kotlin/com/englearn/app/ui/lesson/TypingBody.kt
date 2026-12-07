package com.englearn.app.ui.lesson

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import com.englearn.app.ui.components.Rounded
import com.englearn.shared.content.Exercise

@Composable
fun TypingBody(
    exercise: Exercise.Typing,
    typed: String,
    checked: Boolean,
    audio: Audio,
    onType: (String) -> Unit,
    onDone: () -> Unit,
) {
    Text(exercise.prompt, style = MaterialTheme.typography.headlineSmall)
    exercise.audioText?.let { SoundControls(it, audio, offerSlow = true) }
    OutlinedTextField(
        value = typed,
        onValueChange = onType,
        readOnly = checked,
        singleLine = true,
        label = { Text("Your answer in English") },
        supportingText = { Text("Capital letters, commas and full stops do not matter.") },
        textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = MaterialTheme.typography.bodyLarge.fontFamily),
        shape = Rounded,
        // Autocorrect off: the learner is practising the spelling.
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth().testTag("answer"),
    )
}
