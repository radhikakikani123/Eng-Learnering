package com.englearn.app.ui.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.englearn.app.ui.components.OptionMark
import com.englearn.app.ui.components.Tile
import com.englearn.shared.content.Exercise

@Composable
fun TapBody(
    exercise: Exercise.Tap,
    chosen: List<Int>,
    checked: Boolean,
    audio: Audio,
    onAdd: (Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    Text(exercise.prompt, style = MaterialTheme.typography.headlineSmall)
    exercise.audioText?.let { SoundControls(it, audio) }

    // The sentence being built. Tapping a word here puts it back.
    Column {
        FlowRow(
            Modifier.fillMaxWidth().heightIn(min = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            chosen.forEach { i ->
                Tile(exercise.tiles[i], OptionMark.NONE, !checked, { onRemove(i) }, Modifier.testTag("chosen-$i"))
            }
        }
        HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outline)
    }

    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        exercise.tiles.forEachIndexed { i, word ->
            if (i !in chosen) {
                Tile(word, OptionMark.NONE, !checked, { onAdd(i) }, Modifier.testTag("tile-$i"))
            }
        }
    }
}
