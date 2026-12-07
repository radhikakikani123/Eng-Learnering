@file:OptIn(ExperimentalTextApi::class)

package com.englearn.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.englearn.app.R

// Both files are variable fonts: one file covers every weight. Licences are in assets/licenses.
private fun family(resource: Int, vararg weights: FontWeight) = FontFamily(
    weights.map {
        Font(resource, weight = it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
    },
)

private val BodyFont =
    family(R.font.inter, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

private val HeadingFont = family(R.font.space_grotesk, FontWeight.SemiBold, FontWeight.Bold)

private val Default = Typography()

/** Space Grotesk for headings, Inter for everything else. */
val AppTypography = Typography(
    displayLarge = Default.displayLarge.copy(fontFamily = HeadingFont, fontWeight = FontWeight.Bold),
    displayMedium = Default.displayMedium.copy(fontFamily = HeadingFont, fontWeight = FontWeight.Bold),
    displaySmall = Default.displaySmall.copy(fontFamily = HeadingFont, fontWeight = FontWeight.Bold),
    headlineLarge = Default.headlineLarge.copy(fontFamily = HeadingFont, fontWeight = FontWeight.Bold),
    headlineMedium = Default.headlineMedium.copy(fontFamily = HeadingFont, fontWeight = FontWeight.Bold),
    headlineSmall = Default.headlineSmall.copy(fontFamily = HeadingFont, fontWeight = FontWeight.Bold),
    titleLarge = Default.titleLarge.copy(fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold),
    titleMedium = Default.titleMedium.copy(fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold),
    titleSmall = Default.titleSmall.copy(fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold),
    bodyLarge = Default.bodyLarge.copy(fontFamily = BodyFont),
    bodyMedium = Default.bodyMedium.copy(fontFamily = BodyFont),
    bodySmall = Default.bodySmall.copy(fontFamily = BodyFont),
    labelLarge = Default.labelLarge.copy(fontFamily = BodyFont),
    labelMedium = Default.labelMedium.copy(fontFamily = BodyFont),
    labelSmall = Default.labelSmall.copy(fontFamily = BodyFont),
)
