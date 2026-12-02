package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Neutral iOS-like grotesque font family (Inter) bundled locally with Latin + Cyrillic
 * coverage and OpenType tabular numerals ("tnum").
 *
 * Scripts outside Inter (Hindi Devanagari, Simplified Chinese) automatically fall back
 * to Android system fonts (Noto Sans Devanagari / Noto Sans CJK) with generous line
 * heights configured below so ascenders, descenders, and vowel matras never clip.
 *
 * To roll back to the previous typeface, swap [AppFontFamily] below to reference the
 * preserved res/font/poppins_*.ttf files.
 */
val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

/** Single-line switch for the app-wide typeface. */
val AppFontFamily: FontFamily = InterFontFamily

/**
 * Named iOS-like semantic text styles using Normal, Medium, and SemiBold weights only
 * and sp units throughout. Line heights include comfortable headroom for Devanagari and CJK.
 */
object IosTextStyles {
    val LargeTitle = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp
    )

    val Title = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    )

    val Headline = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp
    )

    val Body = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    )

    val Callout = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp
    )

    val Subhead = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    )

    val Footnote = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    )

    val Caption = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp
    )
}

/**
 * Global Material 3 Typography mapped cleanly to the iOS-like scale.
 * Uses only Normal, Medium, and SemiBold weights (no Bold or heavier in the scale).
 */
val Typography = Typography(
    displayLarge = IosTextStyles.LargeTitle,
    displayMedium = IosTextStyles.LargeTitle,
    displaySmall = IosTextStyles.LargeTitle,
    headlineLarge = IosTextStyles.LargeTitle,
    headlineMedium = IosTextStyles.Title,
    headlineSmall = IosTextStyles.Title,
    titleLarge = IosTextStyles.Title,
    titleMedium = IosTextStyles.Headline,
    titleSmall = IosTextStyles.Subhead,
    bodyLarge = IosTextStyles.Body,
    bodyMedium = IosTextStyles.Callout,
    bodySmall = IosTextStyles.Footnote,
    labelLarge = IosTextStyles.Subhead,
    labelMedium = IosTextStyles.Caption,
    labelSmall = IosTextStyles.Caption
)

/**
 * OpenType tabular numerals ("tnum") feature tag ensuring uniform digit advance widths
 * across all currency amounts, balances, quantities, rates, counts, and timestamps.
 */
const val TabularFiguresFeature = "tnum"

/**
 * Shared tabular-digit text style for money amounts, balances, quantities, rates, counts,
 * and date/time numbers.
 */
val AmountTextStyle = TextStyle(
    fontFamily = AppFontFamily,
    fontFeatureSettings = TabularFiguresFeature
)

/** Applies OpenType tabular numerals ("tnum") to any [TextStyle]. */
fun TextStyle.tabularNumbers(): TextStyle = this.copy(
    fontFeatureSettings = TabularFiguresFeature
)

/** Shared helper applying fixed-width tabular digits ("tnum") to a base style. */
fun amountTextStyle(base: TextStyle): TextStyle = base.tabularNumbers()
