package com.englearn.app.ui.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import com.englearn.app.R
import com.englearn.app.ui.components.Rounded

/** Replay button. Without a voice the learner reads what would have been spoken. */
@Composable
fun SoundControls(text: String, audio: Audio, offerSlow: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedIconButton(onClick = { audio.play(text, false) }, shape = Rounded, modifier = Modifier.size(64.dp)) {
                Icon(
                    painterResource(R.drawable.ic_speaker),
                    contentDescription = "Play the sound",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
            }
            if (offerSlow) {
                OutlinedButton(onClick = { audio.play(text, true) }, shape = Rounded) { Text("Play slowly") }
            }
        }
        if (audio.voiceMissing) {
            Column {
                Text("No English voice on this phone. The sound says:", style = MaterialTheme.typography.bodyMedium)
                Text(text, style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = audio.installVoice) { Text("Install a voice") }
            }
        }
    }
}
