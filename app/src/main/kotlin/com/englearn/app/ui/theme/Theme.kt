package com.englearn.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Indigo = Color(0xFF3348E0)

/** Only for marking an answer correct or wrong, never for decoration. */
val CorrectGreen = Color(0xFF0F7B3E)
val CorrectTint = Color(0xFFE3F4EA)
val CorrectInk = Color(0xFF0B5A2D)
val WrongRed = Color(0xFFC62828)
val WrongTint = Color(0xFFFDE8E8)
val WrongInk = Color(0xFF8E1B1B)

/** Marks the weekly review day. */
val ReviewTint = Color(0xFFFFF1D6)
val ReviewEdge = Color(0xFFE5B04A)
val ReviewInk = Color(0xFF7A4B00)

private val Ink = Color(0xFF1B2340)
private val Muted = Color(0xFF4B5575)
private val Line = Color(0xFFE1E5F2)
private val IndigoTint = Color(0xFFE8ECFF)

// Every surface role is set so Material's default purple tints never appear.
private val Colors = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = IndigoTint,
    onPrimaryContainer = Indigo,
    secondary = Indigo,
    onSecondary = Color.White,
    secondaryContainer = IndigoTint,
    onSecondaryContainer = Indigo,
    tertiary = Indigo,
    onTertiary = Color.White,
    background = Color.White,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color.White,
    onSurfaceVariant = Muted,
    surfaceTint = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    outline = Line,
    outlineVariant = Line,
)

@Composable
fun EngLearnTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = AppTypography, content = content)
}
