package com.englearn.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.englearn.app.R
import com.englearn.app.ui.theme.CorrectGreen
import com.englearn.app.ui.theme.CorrectTint
import com.englearn.app.ui.theme.WrongRed
import com.englearn.app.ui.theme.WrongTint

val Rounded = RoundedCornerShape(16.dp)

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = Rounded,
        colors = ButtonDefaults.buttonColors(
            disabledContainerColor = MaterialTheme.colorScheme.outline,
            disabledContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

/** A rounded bar filled to [fraction]. */
@Composable
fun ProgressTrack(fraction: Float, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(MaterialTheme.colorScheme.outline)) {
        Box(
            Modifier.fillMaxWidth(fraction).fillMaxHeight()
                .clip(CircleShape).background(MaterialTheme.colorScheme.primary),
        )
    }
}

/** Close button, progress bar and "5/12". */
@Composable
fun LessonTopBar(position: Int, total: Int, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconButton(onClick = onClose) {
            Icon(
                painterResource(R.drawable.ic_close),
                contentDescription = "Leave lesson",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ProgressTrack(position.toFloat() / total, Modifier.weight(1f), height = 10.dp)
        Text(
            "$position/$total",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

enum class OptionMark { NONE, SELECTED, CORRECT, WRONG }

@Composable
fun OptionCard(
    number: Int,
    text: String,
    mark: OptionMark,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val (fill, edge) = markColors(mark)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(Rounded)
            .background(fill)
            .border(2.dp, edge, Rounded)
            .selectable(
                selected = mark == OptionMark.SELECTED,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(28.dp).border(2.dp, colors.outline, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
        }
        Text(text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}

/** A word or meaning to tap, used by Matching and Tap. */
@Composable
fun Tile(text: String, mark: OptionMark, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val (fill, edge) = markColors(mark)
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(2.dp, edge, shape)
            .selectable(selected = mark == OptionMark.SELECTED, enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun markColors(mark: OptionMark): Pair<Color, Color> {
    val colors = MaterialTheme.colorScheme
    return when (mark) {
        OptionMark.NONE -> colors.surface to colors.outline
        OptionMark.SELECTED -> colors.primaryContainer to colors.primary
        OptionMark.CORRECT -> CorrectTint to CorrectGreen
        OptionMark.WRONG -> WrongTint to WrongRed
    }
}
