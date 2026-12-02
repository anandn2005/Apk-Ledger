package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ============================================================
// BRAND GREEN TONAL SCALE (Single Accent: #379358 light / #4CAF6E dark)
// ============================================================
val Green50 = Color(0xFFF0FAF3)   // Lightest tint, subtle card backgrounds & badge surfaces
val Green100 = Color(0xFFD9F0DF)  // Light tint for icons & selected pill backgrounds
val Green200 = Color(0xFFBCE3C6)  // Soft border tint
val Green300 = Color(0xFF6AD38E)  // Dark-mode high-contrast strong green (>= 5.1:1 on dark tints)
val Green400 = Color(0xFF4CAF6E)  // Dark-mode primary & credit green (>= 5.0:1 on dark levels)
val Green500 = Color(0xFF379358)  // Light-mode primary brand accent & credit base (#379358)
val Green600 = Color(0xFF2E7D4C)  // Pressed state on light mode
val Green700 = Color(0xFF276B40)  // Light-mode high-contrast strong credit shade (>= 5.5:1 on tint)
val Green800 = Color(0xFF1E5231)  // Dark mode active tint
val Green900 = Color(0xFF0A1F12)  // Deep high-contrast ink on bright dark-mode green (>= 6.1:1)

// ============================================================
// CANONICAL SEMANTIC PALETTE (Single Green, Single Red, Single Amber)
// ============================================================
// Debit / Sale on Credit / Danger (merges #EF4444, #DC2626, #B91C1C, #FF3B30, #C62828, #FF453A)
val DebitRedLightBase = Color(0xFFDC2626)       // 4.83:1 on white; solid button & base red
val DebitRedStrongLight = Color(0xFFB91C1C)     // 6.47:1 on white, 5.11:1 on 14% tint
val DebitRedDarkBase = Color(0xFFF87171)        // 6.16:1 on Dark Level 1, 5.05:1 on Level 2
val DebitRedStrongDark = Color(0xFFFCA5A5)      // 6.39:1 on 20% tint over Level 1, 5.26:1 over Level 2

// Warning / Due / Offline Amber (merges #F97316, #F59E0B, #E65100, #D97706, #B45309)
val WarningAmberLightBase = Color(0xFFD97706)   // Base amber for icons & accents
val WarningAmberStrongLight = Color(0xFF9A4707) // Adjusted from #B45309 -> 5.54:1 on 14% tint, 6.42:1 on white
val WarningAmberDarkBase = Color(0xFFF59E0B)    // 7.94:1 on Dark Level 1, 6.50:1 on Level 2
val WarningAmberStrongDark = Color(0xFFFCD34D)  // 7.75:1 on 20% tint over Level 1, 6.55:1 over Level 2

// ============================================================
// LIGHT MODE CANVAS & SURFACES (#FAFCF9 Base — Preserved)
// ============================================================
val BackgroundLight = Color(0xFFFAFCF9)        // Signature warm soft mint canvas
val GroupedBackgroundLight = Color(0xFFF2F5F3) // Slightly deeper brand-tinted neutral for grouped inset lists
val SurfaceLight = Color(0xFFFFFFFF)           // Pure White Cards
val SurfaceVariantLight = Color(0xFFF2F6F3)    // Soft tinted sub-surfaces & inputs
val LightSurfacePressed = Color(0xFFE6ECE8)    // Pressed & selected row surface in light mode
val TextPrimary = Color(0xFF1B2E22)            // Deep slate-green text (> 13:1 on white)
val TextSecondary = Color(0xFF646D78)          // Muted gray adjusted for >= 4.8:1 on #F2F5F3 & 5.25:1 on white
val TextMuted = Color(0xFF8E8E93)              // Subtle hint/icon gray (3.28:1 on white)
val BorderLight = Color(0xFFE3EFE6)            // Soft hairline brand border
val BorderOutline = Color(0xFFCBD5E1)          // Outline gray

// ============================================================
// iOS DARK MODE ELEVATION SCALE (Base -> Level 1 -> Level 2 -> Level 3)
// ============================================================
val DarkBackground = Color(0xFF0C0C0E)         // Base: app background
val DarkSurface = Color(0xFF1C1C1E)            // Level 1: cards & inset groups
val DarkSurfaceVariant = Color(0xFF2C2C2E)     // Level 2: sheets, dialogs, inputs, raised surfaces
val DarkSurfacePressed = Color(0xFF3A3A3C)     // Level 3: pressed & selected rows
val DarkTextPrimary = Color(0xFFF4F4F5)        // Near white (>= 10.3:1 on all dark levels)
val DarkTextSecondary = Color(0xFFA4A4AD)      // Muted gray (>= 4.6:1 on all 4 dark levels incl. Level 3)
val DarkTextMuted = Color(0xFF8E8E93)          // Large icon / hint gray
val DarkBorder = Color(0x12FFFFFF)             // Subtle 7% white hairline border
val DarkBorderOutline = Color(0x14FFFFFF)      // Subtle 8% white outline
val DarkGreenTint = Color(0xFF15291D)          // Soft dark green surface tint

// ============================================================
// SEMANTIC LEDGER COLORS (Single Source of Truth via LocalLedgerColors)
// ============================================================
@Immutable
data class LedgerColors(
    val credit: Color,
    val creditStrong: Color,
    val creditContainer: Color,
    val debit: Color,
    val debitStrong: Color,
    val debitContainer: Color,
    val warning: Color,
    val warningStrong: Color,
    val warningContainer: Color,
    val neutral: Color,
    val neutralStrong: Color,
    val neutralContainer: Color,
    val surfaceLevel3: Color
)

val LightLedgerColors = LedgerColors(
    credit = Green500,
    creditStrong = Green700,
    creditContainer = Green500.copy(alpha = 0.14f),
    debit = DebitRedLightBase,
    debitStrong = DebitRedStrongLight,
    debitContainer = DebitRedLightBase.copy(alpha = 0.14f),
    warning = WarningAmberLightBase,
    warningStrong = WarningAmberStrongLight,
    warningContainer = WarningAmberLightBase.copy(alpha = 0.14f),
    neutral = TextSecondary,
    neutralStrong = Color(0xFF3F4752),
    neutralContainer = TextSecondary.copy(alpha = 0.12f),
    surfaceLevel3 = LightSurfacePressed
)

val DarkLedgerColors = LedgerColors(
    credit = Green400,
    creditStrong = Green300,
    creditContainer = Green400.copy(alpha = 0.20f),
    debit = DebitRedDarkBase,
    debitStrong = DebitRedStrongDark,
    debitContainer = DebitRedDarkBase.copy(alpha = 0.20f),
    warning = WarningAmberDarkBase,
    warningStrong = WarningAmberStrongDark,
    warningContainer = WarningAmberDarkBase.copy(alpha = 0.20f),
    neutral = DarkTextSecondary,
    neutralStrong = DarkTextPrimary,
    neutralContainer = Color.White.copy(alpha = 0.12f),
    surfaceLevel3 = DarkSurfacePressed
)

// ============================================================
// BACKWARDS-COMPATIBLE SEMANTIC ALIASES
// (Mapped strictly to the canonical tokens above so nothing breaks)
// ============================================================
val StatusEmerald = Green500
val StatusEmeraldDark = Green700
val StatusEmeraldLight = Green50
val StatusEmeraldDarkBg = DarkGreenTint

val StatusCoral = WarningAmberLightBase
val StatusCoralLight = Color(0xFFFFFBEB)
val StatusCoralDarkBg = Color(0xFF2B2012)

val StatusRed = DebitRedLightBase
val StatusRedLight = Color(0xFFFEF2F2)
val StatusRedDarkBg = Color(0xFF2C1515)

val CreditGreen = Green500
val CreditGreenLight = Green50
val CreditGreenDark = Green700

val DebitRed = DebitRedLightBase
val DebitRedLight = StatusRedLight
val DebitRedDark = DebitRedStrongLight

val AmberWarning = WarningAmberLightBase
val AmberWarningLight = StatusCoralLight
