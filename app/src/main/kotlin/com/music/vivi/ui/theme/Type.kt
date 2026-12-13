/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.theme

import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp


@OptIn(ExperimentalTextApi::class)
private fun variableResourceFontFamily(
    @FontRes resId: Int,
    weights: List<Int>,
): FontFamily = FontFamily(
    weights.map { weight ->
        Font(
            resId = resId,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight)
            ),
        )
    }
)

// outfit.ttf supports wght 100..900
val OutfitFontFamily = variableResourceFontFamily(
    resId = com.music.vivi.R.font.outfit,
    weights = listOf(100, 200, 300, 400, 500, 600, 700, 800, 900),
)

// plus_jakarta_sans.ttf supports wght 200..800
val PlusJakartaSansFontFamily = variableResourceFontFamily(
    resId = com.music.vivi.R.font.plus_jakarta_sans,
    weights = listOf(200, 300, 400, 500, 600, 700, 800),
)

val PoppinsFontFamily = FontFamily(
    Font(com.music.vivi.R.font.poppins_w300, FontWeight.Light),
    Font(com.music.vivi.R.font.poppins_w400, FontWeight.Normal),
    Font(com.music.vivi.R.font.poppins_w500, FontWeight.Medium),
    Font(com.music.vivi.R.font.poppins_w600, FontWeight.SemiBold),
    Font(com.music.vivi.R.font.poppins_w700, FontWeight.Bold)
)

// Define M3 Expressive Typography (15 baseline + 15 emphasized tokens) based on Material Design guidelines
// https://m3.material.io/styles/typography/type-scale-tokens
fun getTypography(brandFont: FontFamily, plainFont: FontFamily = FontFamily.Default): Typography {
    val displayLarge = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Normal,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp
    )
    val displayMedium = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Normal,
        fontSize = 45.sp,
        lineHeight = 52.sp,
        letterSpacing = 0.sp
    )
    val displaySmall = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp
    )
    val headlineLarge = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp
    )
    val headlineMedium = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Normal,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp
    )
    val headlineSmall = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp
    )
    val titleLarge = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Normal, // M3 uses Normal, M2 used Medium
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    )
    val titleMedium = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    )
    val titleSmall = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    )
    val bodyLarge = TextStyle(
        fontFamily = plainFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp // M3 uses 0.5, M2 used 0.15
    )
    val bodyMedium = TextStyle(
        fontFamily = plainFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    )
    val bodySmall = TextStyle(
        fontFamily = plainFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )
    val labelLarge = TextStyle(
        fontFamily = plainFont,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    )
    val labelMedium = TextStyle(
        fontFamily = plainFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
    val labelSmall = TextStyle(
        fontFamily = plainFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )

    return Typography(
        displayLarge = displayLarge,
        displayMedium = displayMedium,
        displaySmall = displaySmall,
        headlineLarge = headlineLarge,
        headlineMedium = headlineMedium,
        headlineSmall = headlineSmall,
        titleLarge = titleLarge,
        titleMedium = titleMedium,
        titleSmall = titleSmall,
        bodyLarge = bodyLarge,
        bodyMedium = bodyMedium,
        bodySmall = bodySmall,
        labelLarge = labelLarge,
        labelMedium = labelMedium,
        labelSmall = labelSmall,
        displayLargeEmphasized = displayLarge.copy(fontWeight = FontWeight.Medium),
        displayMediumEmphasized = displayMedium.copy(fontWeight = FontWeight.Medium),
        displaySmallEmphasized = displaySmall.copy(fontWeight = FontWeight.Medium),
        headlineLargeEmphasized = headlineLarge.copy(fontWeight = FontWeight.Medium),
        headlineMediumEmphasized = headlineMedium.copy(fontWeight = FontWeight.Medium),
        headlineSmallEmphasized = headlineSmall.copy(fontWeight = FontWeight.Medium),
        titleLargeEmphasized = titleLarge.copy(fontWeight = FontWeight.Medium),
        titleMediumEmphasized = titleMedium.copy(fontWeight = FontWeight.Bold),
        titleSmallEmphasized = titleSmall.copy(fontWeight = FontWeight.Bold),
        bodyLargeEmphasized = bodyLarge.copy(fontWeight = FontWeight.Medium),
        bodyMediumEmphasized = bodyMedium.copy(fontWeight = FontWeight.Medium),
        bodySmallEmphasized = bodySmall.copy(fontWeight = FontWeight.Medium),
        labelLargeEmphasized = labelLarge.copy(fontWeight = FontWeight.Bold),
        labelMediumEmphasized = labelMedium.copy(fontWeight = FontWeight.Bold),
        labelSmallEmphasized = labelSmall.copy(fontWeight = FontWeight.Bold),
    )
}

val AppTypography = getTypography(FontFamily.Default)
