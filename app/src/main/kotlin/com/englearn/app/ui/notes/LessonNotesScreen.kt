package com.englearn.app.ui.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.englearn.app.R
import com.englearn.app.ui.components.Rounded
import com.englearn.app.ui.lesson.Audio
import com.englearn.shared.content.Day
import com.englearn.shared.content.Word
import com.englearn.shared.progress.WordNote

private const val FIRST_PAGE_WORDS = 4

/** The authored notes read before the exercises. */
@Composable
fun LessonNotesScreen(
    day: Day,
    audio: Audio,
    /** What the button on the last page says. */
    doneLabel: String,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(1) }
    BackHandler(enabled = page == 2) { page = 1 }

    NotesPage(
        title = "Lesson notes",
        page = page,
        onBack = { if (page == 2) page = 1 else onBack() },
        button = if (page == 1) "Next page" else doneLabel,
        onButton = { if (page == 1) page = 2 else onDone() },
    ) {
        if (page == 1) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("TODAY", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(day.notes.goal, style = MaterialTheme.typography.headlineMedium)
            }
            if (day.words.isNotEmpty()) {
                NotesCard("New words (${day.words.size})") {
                    day.words.take(FIRST_PAGE_WORDS).forEach { WordRow(WordNote(it.text, it.meaning)) }
                    val more = day.words.size - FIRST_PAGE_WORDS
                    if (more > 0) Hint("+ $more more on the next page, with sounds")
                }
            }
            day.notes.grammar?.let { RuleCard("Rule: ${it.title}", it) }
        } else {
            if (audio.voiceMissing) {
                Column {
                    Hint("No English voice on this phone, so the words cannot be played.")
                    TextButton(onClick = audio.installVoice) { Text("Install a voice") }
                }
            }
            day.words.forEach { WordWithSound(it, audio) }
        }
    }
}

@Composable
private fun WordWithSound(word: Word, audio: Audio) {
    Row(
        Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, Rounded).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(word.text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Hint(word.meaning)
            Text(word.example, style = MaterialTheme.typography.bodyLarge)
        }
        OutlinedIconButton(
            onClick = { audio.play(word.audioText, false) },
            enabled = !audio.voiceMissing,
            shape = Rounded,
        ) {
            Icon(
                painterResource(R.drawable.ic_speaker),
                contentDescription = "Play ${word.text}",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
