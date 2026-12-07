package com.englearn.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Indigo = Color(0xFF3348E0)

/** Only for marking an answer correct or wrong, never for decoration. */
val CorrectGreen = Color(0xFF1B7F3B)
val WrongRed = Color(0xFFC62828)

private val Ink = Color(0xFF1A1C23)
private val Muted = Color(0xFF5C606C)
private val Line = Color(0xFFD9DBE3)
private val IndigoTint = Color(0xFFE9EBFC)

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
    MaterialTheme(colorScheme = Colors, content = content)
}
