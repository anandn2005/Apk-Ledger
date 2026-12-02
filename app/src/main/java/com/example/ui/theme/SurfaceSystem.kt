package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.cardPressScale

// ============================================================
// iOS CALM SURFACE, DEPTH & TINTED BADGE HELPERS
// ============================================================

/**
 * Deeper neutral canvas with subtle brand tint in light mode (#F2F5F3) so pure-white
 * [InsetGroup] containers stand out cleanly without heavy shadows.
 * Dark mode uses Base [DarkBackground] (#0C0C0E) with Level 1 [DarkSurface] (#1C1C1E) groups.
 */
@Composable
fun groupedCanvasColor(isDark: Boolean = isAppInDarkTheme()): Color {
    return if (isDark) MaterialTheme.colorScheme.background else GroupedBackgroundLight
}

/**
 * Elevated container color for sheets, dialogs, and raised popovers:
 * - Light mode: pure white [MaterialTheme.colorScheme.surface]
 * - Dark mode: Level 2 [MaterialTheme.colorScheme.surfaceVariant] (#2C2C2E)
 */
@Composable
fun elevatedSurfaceColor(isDark: Boolean = isAppInDarkTheme()): Color {
    return if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
}

/**
 * Hairline separator color (0.5dp, outline tint at ~0.18 alpha in light mode,
 * subtle white 0.08 alpha in dark mode).
 */
@Composable
fun hairlineDividerColor(isDark: Boolean = isAppInDarkTheme()): Color {
    return if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)
    }
}

/**
 * Calm resting card border:
 * - Light mode: subtle 0.5dp hairline (outline tint at ~0.14 alpha).
 * - Dark mode: faint 0.5dp white border at 0.07 alpha (no shadows or bright borders in dark mode).
 */
@Composable
fun restingCardBorderColor(isDark: Boolean = isAppInDarkTheme()): Color {
    return if (isDark) {
        Color.White.copy(alpha = 0.07f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f)
    }
}

@Composable
fun restingCardBorder(
    isDark: Boolean = isAppInDarkTheme(),
    width: Dp = 0.5.dp
): BorderStroke = BorderStroke(width = width, color = restingCardBorderColor(isDark))

/**
 * Standard 0.5dp iOS hairline divider used across grouped lists, modals, sheets, and bars.
 * Supports [startIndent] so row dividers align with row text rather than touching the card edge.
 */
@Composable
fun HairlineDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 0.dp,
    endIndent: Dp = 0.dp,
    color: Color = hairlineDividerColor(),
    thickness: Dp = 0.5.dp
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent, end = endIndent),
        thickness = thickness,
        color = color
    )
}

/**
 * Semantic tone for [TintedBadge].
 * Uses 14% alpha tint in light mode and 20% alpha tint in dark mode, paired with
 * WCAG AA (>= 4.5:1) strong text/icon shades from [LocalLedgerColors].
 */
enum class BadgeTone {
    Primary,
    Credit,
    Debit,
    Warning,
    Neutral
}

/**
 * Shared soft-tinted status/count badge (DUE, MERGED, SETTLED, PAID, counts, status chips).
 *
 * - Background: semantic color at 14% alpha (light) / 20% alpha (dark)
 * - Foreground (text + optional icon): strong shade of the same semantic color (>= 4.5:1 WCAG AA)
 * - Shape: [AppShapes.Small] (8dp)
 * - Border: none
 */
@Composable
fun TintedBadge(
    text: String,
    tone: BadgeTone = BadgeTone.Primary,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tabularDigits: Boolean = false,
    compact: Boolean = false
) {
    val ledgerColors = LocalLedgerColors.current
    val (bgColor, fgColor) = when (tone) {
        BadgeTone.Primary -> ledgerColors.creditContainer to ledgerColors.creditStrong
        BadgeTone.Credit -> ledgerColors.creditContainer to ledgerColors.creditStrong
        BadgeTone.Debit -> ledgerColors.debitContainer to ledgerColors.debitStrong
        BadgeTone.Warning -> ledgerColors.warningContainer to ledgerColors.warningStrong
        BadgeTone.Neutral -> ledgerColors.neutralContainer to ledgerColors.neutralStrong
    }

    val textStyle = (if (compact) {
        MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    } else {
        MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }).let { if (tabularDigits) it.tabularNumbers() else it }

    Surface(
        shape = AppShapes.Small,
        color = bgColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 2.dp else 3.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(if (compact) 11.dp else 12.dp)
                )
            }
            Text(
                text = text,
                style = textStyle,
                color = fgColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Reusable iOS-style grouped inset container:
 * - Rounded container ([AppShapes.Large], 16dp) with surface fill (white in light, [DarkSurface] in dark).
 * - Zero shadow; calm depth via contrast against [groupedCanvasColor] and a 0.5dp hairline border.
 * - First and last child rows automatically clip cleanly to the container corners.
 * - Optional uppercase section [header] (Footnote style, secondary color) above and [footer] below.
 */
@Composable
fun InsetGroup(
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    border: BorderStroke? = restingCardBorder(),
    shape: Shape = AppShapes.Large,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (!header.isNullOrBlank()) {
            Text(
                text = header.uppercase(),
                style = IosTextStyles.Footnote.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp)
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape),
            shape = shape,
            color = containerColor,
            border = border,
            shadowElevation = CardElevations.Resting,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }

        if (!footer.isNullOrBlank()) {
            Text(
                text = footer,
                style = IosTextStyles.Footnote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp)
            )
        }
    }
}

/**
 * Standard interactive row designed to sit inside an [InsetGroup].
 * Applies subtle press scale + alpha dim (no Material ripple) and an optional inset [HairlineDivider].
 */
@Composable
fun InsetGroupRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    showDivider: Boolean = false,
    dividerStartIndent: Dp = 16.dp,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 12.dp,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val rowModifier = if (onClick != null && enabled) {
        modifier
            .fillMaxWidth()
            .cardPressScale(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    } else {
        modifier.fillMaxWidth()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = rowModifier
                .heightIn(min = 48.dp)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingContent != null) {
                Box(contentAlignment = Alignment.Center) {
                    leadingContent()
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
                content = content
            )

            if (trailingContent != null) {
                Spacer(modifier = Modifier.width(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    content = trailingContent
                )
            }
        }

        if (showDivider) {
            HairlineDivider(startIndent = dividerStartIndent)
        }
    }
}
