package com.englearn.app.ui.day

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.englearn.app.content.loadDay
import com.englearn.app.ui.components.Rounded
import com.englearn.shared.CourseInfo
import com.englearn.shared.content.Block

private val Block.title
    get() = when (this) {
        Block.WARMUP -> "Warm-up"
        Block.NEW -> "New content"
        Block.PRACTICE -> "Practice"
        Block.SKILL -> "Skill"
        Block.QUIZ -> "Quiz"
    }

/** A plain list of the day's lessons. The designed day screen comes with saved progress. */
@Composable
fun DayScreen(day: Int, onStartLesson: (index: Int) -> Unit) {
    val assets = LocalContext.current.applicationContext.assets
    val content = remember(day) { runCatching { assets.loadDay(day) } }

    Scaffold { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Day $day of ${CourseInfo.TOTAL_DAYS}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            val lessons = content.getOrNull()?.lessons
            if (lessons == null) {
                Text("The lessons for this day cannot be read.", style = MaterialTheme.typography.bodyLarge)
            } else {
                Text(
                    text = "Speaking questions are not added yet. Progress is not saved yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                lessons.forEachIndexed { index, lesson ->
                    OutlinedButton(
                        onClick = { onStartLesson(index) },
                        shape = Rounded,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        Text("Lesson ${index + 1} · ${lesson.block.title}", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
