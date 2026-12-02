package com.example.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalIsDarkMode = compositionLocalOf { false }
val LocalLedgerColors = staticCompositionLocalOf { LightLedgerColors }

@Composable
@ReadOnlyComposable
fun isAppInDarkTheme(): Boolean = LocalIsDarkMode.current

val MaterialTheme.ledgerColors: LedgerColors
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerColors.current

// Brand Green Aliases
val EmeraldPrimary = Green500
val EmeraldDarkPrimary = Green700
val EmeraldLightContainer = Green50
val EmeraldDarkContainer = Green900

private val DarkColorScheme = darkColorScheme(
    primary = Green400,                     // #4CAF6E (>= 5.0:1 on Level 1 & Level 2)
    onPrimary = Green900,                   // #0A1F12 (>= 6.1:1 on #4CAF6E)
    primaryContainer = DarkGreenTint,       // #15291D
    onPrimaryContainer = Green300,          // #6AD38E
    secondary = DarkTextSecondary,          // #A4A4AD
    onSecondary = DarkBackground,           // #0C0C0E
    secondaryContainer = DarkSurfacePressed,// Level 3 (#3A3A3C)
    onSecondaryContainer = DarkTextPrimary, // #F4F4F5
    tertiary = WarningAmberDarkBase,        // #F59E0B (semantic warning)
    onTertiary = Color(0xFF241502),
    error = DebitRedDarkBase,               // #F87171
    onError = Color(0xFF2B0808),
    errorContainer = StatusRedDarkBg,
    onErrorContainer = DebitRedStrongDark,
    background = DarkBackground,            // Base (#0C0C0E)
    surface = DarkSurface,                  // Level 1 (#1C1C1E)
    surfaceVariant = DarkSurfaceVariant,    // Level 2 (#2C2C2E)
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = DarkSurfacePressed,
    onBackground = DarkTextPrimary,         // #F4F4F5
    onSurface = DarkTextPrimary,            // #F4F4F5
    onSurfaceVariant = DarkTextSecondary,   // #A4A4AD
    outline = DarkBorder,                   // White @ 7% alpha
    outlineVariant = DarkBorderOutline      // White @ 8% alpha
)

private val LightColorScheme = lightColorScheme(
    primary = Green500,                     // Brand Green 500 (#379358)
    onPrimary = Color.White,
    primaryContainer = Green50,             // #F0FAF3
    onPrimaryContainer = Green700,          // #276B40 (>= 5.5:1 on tint)
    secondary = TextSecondary,              // #646D78
    onSecondary = Color.White,
    secondaryContainer = Green100,          // #D9F0DF
    onSecondaryContainer = Green700,        // #276B40
    tertiary = WarningAmberLightBase,       // #D97706 (semantic warning)
    onTertiary = Color.White,
    error = DebitRedLightBase,              // #DC2626
    onError = Color.White,
    errorContainer = StatusRedLight,
    onErrorContainer = DebitRedStrongLight, // #B91C1C
    background = BackgroundLight,           // #FAFCF9
    surface = SurfaceLight,                 // #FFFFFF
    surfaceVariant = SurfaceVariantLight,   // #F2F6F3
    surfaceContainerLowest = SurfaceLight,
    surfaceContainerLow = BackgroundLight,
    surfaceContainer = SurfaceLight,
    surfaceContainerHigh = SurfaceVariantLight,
    surfaceContainerHighest = LightSurfacePressed,
    onBackground = TextPrimary,             // #1B2E22
    onSurface = TextPrimary,                // #1B2E22
    onSurfaceVariant = TextSecondary,       // #646D78
    outline = BorderLight,                  // #E3EFE6
    outlineVariant = BorderOutline          // #CBD5E1
)

val AppMaterialShapes = Shapes(
    extraSmall = AppShapes.Small,
    small = AppShapes.Small,
    medium = AppShapes.Medium,
    large = AppShapes.Large,
    extraLarge = AppShapes.XLarge
)

@Composable
fun LedgerMateTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val ledgerColors = if (darkTheme) DarkLedgerColors else LightLedgerColors

    CompositionLocalProvider(
        LocalIsDarkMode provides darkTheme,
        LocalLedgerColors provides ledgerColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppMaterialShapes,
            content = content
        )
    }
}
