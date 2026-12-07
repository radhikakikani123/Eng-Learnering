package com.englearn.app.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.englearn.app.R
import com.englearn.app.ui.components.Rounded
import com.englearn.app.ui.theme.WrongInk
import com.englearn.shared.content.Exercise
import com.englearn.shared.lesson.SpeechMatch

/** The microphone, as the screen sees it. */
data class Mic(
    val available: Boolean,
    val start: () -> Unit,
    val stop: () -> Unit,
)

@Composable
fun SpeakingBody(
    exercise: Exercise.Speaking,
    speech: SpeechTry,
    checked: Boolean,
    audio: Audio,
    mic: Mic,
    onSaidIt: () -> Unit,
) {
    Text("Say this sentence", style = MaterialTheme.typography.headlineSmall)
    Column(
        Modifier.fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedIconButton(onClick = { audio.play(exercise.targetText, false) }, shape = Rounded) {
                Icon(
                    painterResource(R.drawable.ic_speaker),
                    contentDescription = "Play the sound",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Text(exercise.targetText, style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            "Listen first, then say it out loud.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (audio.voiceMissing) TextButton(onClick = audio.installVoice) { Text("Install a voice") }
    }

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (mic.available) {
            FilledIconButton(
                onClick = if (speech.listening) mic.stop else mic.start,
                enabled = !checked,
                modifier = Modifier.size(120.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                    .padding(8.dp),
            ) {
                Icon(
                    painterResource(R.drawable.ic_mic),
                    contentDescription = if (speech.listening) "Stop listening" else "Tap to speak",
                    modifier = Modifier.size(48.dp),
                )
            }
            Text(
                if (speech.listening) "Listening…" else "Tap to speak",
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            Text(
                "The microphone is not available. Say the sentence aloud, then tap \"I said it\".",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
        }
        Result(speech)
    }

    if (!checked) {
        OutlinedButton(onClick = onSaidIt, shape = Rounded, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(if (mic.available) "I said it (if the microphone does not work)" else "I said it")
        }
    }
}

@Composable
private fun Result(speech: SpeechTry) {
    val percent = speech.percent
    val low = percent != null && percent < SpeechMatch.PASS_PERCENT
    val text = when {
        speech.problem != null -> speech.problem
        percent == null -> return
        low -> "We heard: \"${speech.heard}\" ($percent% match). Try again, or Continue to move on."
        else -> "We heard: \"${speech.heard}\" ($percent% match)."
    }
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = if (low) WrongInk else MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
