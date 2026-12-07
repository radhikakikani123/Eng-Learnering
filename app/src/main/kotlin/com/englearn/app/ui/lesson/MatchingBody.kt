package com.englearn.app.ui.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.englearn.app.ui.components.OptionMark
import com.englearn.app.ui.components.Tile
import com.englearn.shared.content.Exercise
import com.englearn.shared.lesson.MatchBoard
import kotlin.random.Random

/**
 * The content lists pairs side by side, so the right column is mixed up here.
 * Seeded by the exercise, so rotating the phone does not move the cards.
 */
private fun mixedOrder(exercise: Exercise.Matching): List<Int> {
    val straight = exercise.pairs.indices.toList()
    val mixed = straight.shuffled(Random(exercise.id.hashCode()))
    return if (mixed == straight) straight.drop(1) + straight.first() else mixed
}

@Composable
fun MatchingBody(
    exercise: Exercise.Matching,
    board: MatchBoard,
    onLeft: (Int) -> Unit,
    onRight: (Int) -> Unit,
) {
    val right = remember(exercise.id) { mixedOrder(exercise) }

    fun mark(pair: Int, picked: Int?, wrong: Int?) = when (pair) {
        in board.matched -> OptionMark.CORRECT
        picked -> OptionMark.SELECTED
        wrong -> OptionMark.WRONG
        else -> OptionMark.NONE
    }

    Text("Tap the matching pairs", style = MaterialTheme.typography.headlineSmall)
    // One row per pair so both columns stay level when a meaning is long.
    exercise.pairs.indices.forEach { row ->
        val l = row
        val r = right[row]
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(
                text = exercise.pairs[l].left,
                mark = mark(l, board.left, board.wrong?.first),
                enabled = l !in board.matched,
                onClick = { onLeft(l) },
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("left-$l"),
            )
            Tile(
                text = exercise.pairs[r].right,
                mark = mark(r, board.right, board.wrong?.second),
                enabled = r !in board.matched,
                onClick = { onRight(r) },
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("right-$r"),
            )
        }
    }
    Text(
        text = if (board.wrong != null) {
            "Not a pair. Try again."
        } else {
            "${board.matched.size} of ${exercise.pairs.size} pairs matched."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
