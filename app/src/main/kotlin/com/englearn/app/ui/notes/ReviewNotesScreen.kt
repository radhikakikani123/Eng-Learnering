package com.englearn.app.ui.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.englearn.shared.progress.Mistake
import com.englearn.shared.progress.ReviewNotes

/** Made from the day's own answers. Open to be reread at any time. */
@Composable
fun ReviewNotesScreen(day: Int, notes: ReviewNotes, secondsSpent: Long, onDone: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(1) }
    BackHandler(enabled = page == 2) { page = 1 }

    NotesPage(
        title = "Review notes",
        page = page,
        onBack = { if (page == 2) page = 1 else onDone() },
        button = if (page == 1) "Next page" else "Back to the day",
        onButton = { if (page == 1) page = 2 else onDone() },
    ) {
        if (page == 1) Summary(day, notes, secondsSpent) else Details(notes)
    }
}

@Composable
private fun Summary(day: Int, notes: ReviewNotes, secondsSpent: Long) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "DAY $day COMPLETE",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text("What you learned today", style = MaterialTheme.typography.headlineMedium)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Number("${notes.lessonsDone}/${notes.lessonsTotal}", "lessons", Modifier.weight(1f))
        Number("${notes.percentCorrect}%", "correct", Modifier.weight(1f))
        Number("${(secondsSpent + 30) / 60}", "minutes", Modifier.weight(1f))
    }
    NotesCard("Words to practise again (${notes.practise.size})") {
        if (notes.practise.isEmpty()) Hint("You missed none of today's words.")
        notes.practise.forEach { WordRow(it) }
    }
    notes.rule?.let { RuleCard("Rule recap: ${it.title}", it) }
}

@Composable
private fun Number(value: String, label: String, modifier: Modifier) {
    Column(
        modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Hint(label)
    }
}

@Composable
private fun Details(notes: ReviewNotes) {
    NotesCard("Your mistakes (${notes.mistakes.size})") {
        if (notes.mistakes.isEmpty()) Hint("No wrong answers today.")
        notes.mistakes.forEach { MistakeRow(it) }
    }
    NotesCard("Three sentences to remember", tinted = true) {
        notes.examples.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
    }
    if (notes.words.isNotEmpty()) {
        NotesCard("Today's words (${notes.words.size})") { notes.words.forEach { WordRow(it) } }
    }
}

@Composable
private fun MistakeRow(mistake: Mistake) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Hint(mistake.question)
        if (mistake.yourAnswer.isNotEmpty()) {
            Text("You answered: ${mistake.yourAnswer}", style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            "Answer: ${mistake.rightAnswer}",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
