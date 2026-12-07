package com.englearn.app.ui.day

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.englearn.app.R
import com.englearn.app.data.DaySnapshot
import com.englearn.app.ui.components.PrimaryButton
import com.englearn.app.ui.components.ProgressTrack
import com.englearn.app.ui.components.Rounded
import com.englearn.app.ui.theme.ReviewEdge
import com.englearn.app.ui.theme.ReviewInk
import com.englearn.app.ui.theme.ReviewTint
import com.englearn.shared.CourseInfo
import com.englearn.shared.content.Day
import com.englearn.shared.progress.DayStep
import com.englearn.shared.progress.minutesLeft
import com.englearn.shared.progress.nextStep
import kotlin.math.roundToInt

/** The day at a glance: lesson notes, exercises, review notes and one button to go on. */
@Composable
fun DayScreen(
    day: Day,
    progress: DaySnapshot,
    onNotes: () -> Unit,
    onLesson: (index: Int) -> Unit,
    onReview: () -> Unit,
) {
    val lessons = day.lessons.filter { it.playable.isNotEmpty() }
    val done = lessons.count { it.id in progress.done }
    val step = nextStep(progress.notesRead, lessons, progress.done)
    val complete = step == DayStep.Complete
    // The step counts playable lessons; the route needs the place in the whole day.
    fun open(index: Int) = onLesson(day.lessons.indexOf(lessons[index]))

    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Muted("Pathway English", style = MaterialTheme.typography.labelLarge)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Day ${day.day}", style = MaterialTheme.typography.headlineLarge)
                val words = if (day.isReviewDay) "Review day" else "${day.words.size} new words today"
                Muted("${CourseInfo.stageOf(day.day)} · $words", style = MaterialTheme.typography.bodyLarge)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Muted("Day ${day.day} of ${CourseInfo.TOTAL_DAYS}")
                    Muted("${(day.day * 100f / CourseInfo.TOTAL_DAYS).roundToInt()}%")
                }
                ProgressTrack(day.day.toFloat() / CourseInfo.TOTAL_DAYS)
            }
            Week(day.day, complete)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(
                    icon = if (progress.notesRead) R.drawable.ic_check else R.drawable.ic_arrow,
                    title = "Lesson notes",
                    detail = "2 pages · about 8 min read",
                    status = if (progress.notesRead) "Done" else null,
                    current = step == DayStep.ReadNotes,
                    onClick = onNotes,
                )
                Card(
                    icon = if (complete) R.drawable.ic_check else R.drawable.ic_arrow,
                    title = "Exercises",
                    detail = if (step is DayStep.PlayLesson) {
                        "Lesson ${step.index + 1} of ${lessons.size} · about ${minutesLeft(lessons, progress.done)} min left"
                    } else {
                        "$done of ${lessons.size} lessons done"
                    },
                    status = if (complete) "Done" else null,
                    current = step is DayStep.PlayLesson,
                    onClick = when (step) {
                        is DayStep.PlayLesson -> ({ open(step.index) })
                        // The notes are read first.
                        DayStep.ReadNotes -> onNotes
                        DayStep.Complete -> null
                    },
                    bar = done.toFloat() / lessons.size.coerceAtLeast(1),
                )
                Card(
                    icon = if (complete) R.drawable.ic_arrow else R.drawable.ic_lock,
                    title = "Review notes",
                    detail = if (complete) "2 pages · ready to read" else "2 pages · opens after the exercises",
                    current = false,
                    onClick = if (complete) onReview else null,
                    locked = !complete,
                )
            }
            Muted(
                "Aim for about 90 minutes. There is no timer. Most learners finish in 40 to 120 minutes, " +
                    "and both are fine.",
            )
        }

        when (step) {
            DayStep.ReadNotes -> PrimaryButton("Read lesson notes", onClick = onNotes)
            is DayStep.PlayLesson -> {
                val verb = if (done == 0 && lessons[step.index].id !in progress.started) "Start" else "Continue"
                PrimaryButton("$verb lesson ${step.index + 1}", onClick = { open(step.index) })
            }
            DayStep.Complete -> PrimaryButton("Read review notes", onClick = onReview)
        }
    }
}

@Composable
private fun Muted(text: String, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium) {
    Text(text, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The seven days of this week. The seventh is the review day. */
@Composable
private fun Week(today: Int, todayDone: Boolean) {
    val week = (today - 1) / 7
    val first = week * 7 + 1
    val last = minOf(first + 6, CourseInfo.TOTAL_DAYS)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (day in first..last) {
                WeekMark(
                    day = day,
                    review = CourseInfo.isReviewDay(day),
                    done = day < today || (day == today && todayDone),
                    current = day == today,
                )
            }
        }
        if (CourseInfo.isReviewDay(last)) Muted("Week ${week + 1} · Day $last is a review day, no new words")
    }
}

@Composable
private fun WeekMark(day: Int, review: Boolean, done: Boolean, current: Boolean) {
    val colors = MaterialTheme.colorScheme
    val shape = if (review) RoundedCornerShape(10.dp) else CircleShape
    val fill = when {
        done -> colors.primary
        review -> ReviewTint
        else -> colors.surface
    }
    val edge = when {
        done || current -> colors.primary
        review -> ReviewEdge
        else -> colors.outline
    }
    val ink = when {
        done -> Color.White
        review -> ReviewInk
        current -> colors.primary
        else -> colors.onSurfaceVariant
    }
    val state = if (done) "done" else if (current) "today" else "not started"
    Box(
        Modifier.size(36.dp).clip(shape).background(fill).border(if (current) 3.dp else 2.dp, edge, shape)
            .semantics(mergeDescendants = true) {
                contentDescription = "Day $day, ${if (review) "review day, " else ""}$state"
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(if (review) "R" else "$day", style = MaterialTheme.typography.labelLarge, color = ink)
    }
}

@Composable
private fun Card(
    icon: Int,
    title: String,
    detail: String,
    current: Boolean,
    onClick: (() -> Unit)?,
    status: String? = null,
    bar: Float? = null,
    locked: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth()
            .clip(Rounded)
            .background(if (locked) colors.primaryContainer else colors.surface)
            .border(if (current) 2.dp else 1.dp, if (current) colors.primary else colors.outline, Rounded)
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(40.dp).background(
                    if (locked) colors.outline else colors.primaryContainer,
                    RoundedCornerShape(12.dp),
                ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = if (locked) colors.onSurfaceVariant else colors.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (locked) colors.onSurfaceVariant else colors.onSurface,
                )
                Muted(detail)
            }
            if (status != null) {
                Text(status, style = MaterialTheme.typography.labelLarge, color = colors.primary)
            }
        }
        if (bar != null && current) ProgressTrack(bar)
    }
}
