package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.FilterListOff
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.AppHaptics
import com.example.ui.theme.AppShapes
import com.example.ui.theme.IosTextStyles
import com.example.ui.theme.Spacing

/**
 * Empty State Illustration & Content types for LedgerMate.
 */
enum class EmptyStateType {
    CUSTOMERS,
    DATE_ENTRIES,
    ITEMS,
    SEARCH,
    FILTER,
    INVOICES,
    NOTES,
    TRANSACTIONS,
    REPORTS,
    TRASH,
    PRICE_HISTORY,
    GENERIC
}

/**
 * Quiet iOS-style empty state:
 * - Single outlined icon (48 dp, muted onSurfaceVariant).
 * - Headline title.
 * - One short Subhead subtitle line.
 * - Optional single tonal action button.
 */
@Composable
fun PremiumEmptyState(
    modifier: Modifier = Modifier,
    type: EmptyStateType = EmptyStateType.GENERIC,
    icon: ImageVector? = null,
    title: String? = null,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    actionTestTag: String? = null,
    actionButton: (@Composable () -> Unit)? = null
) {
    val view = LocalView.current

    val resolvedIcon: ImageVector = icon ?: when (type) {
        EmptyStateType.CUSTOMERS -> Icons.Outlined.Group
        EmptyStateType.DATE_ENTRIES -> Icons.Outlined.CalendarToday
        EmptyStateType.ITEMS -> Icons.Outlined.Inventory2
        EmptyStateType.SEARCH -> Icons.Outlined.Search
        EmptyStateType.FILTER -> Icons.Outlined.FilterListOff
        EmptyStateType.INVOICES -> Icons.AutoMirrored.Outlined.ReceiptLong
        EmptyStateType.NOTES -> Icons.AutoMirrored.Outlined.StickyNote2
        EmptyStateType.TRANSACTIONS -> Icons.Outlined.AccountBalanceWallet
        EmptyStateType.REPORTS -> Icons.Outlined.Assessment
        EmptyStateType.TRASH -> Icons.Outlined.RestoreFromTrash
        EmptyStateType.PRICE_HISTORY -> Icons.Outlined.History
        EmptyStateType.GENERIC -> Icons.Outlined.AccountBalanceWallet
    }

    val resolvedTitle = title ?: when (type) {
        EmptyStateType.CUSTOMERS -> "No customers yet"
        EmptyStateType.DATE_ENTRIES -> "No entries for this day"
        EmptyStateType.ITEMS -> "No items yet"
        EmptyStateType.SEARCH -> "No results"
        EmptyStateType.FILTER -> "No matches"
        EmptyStateType.INVOICES -> "No invoices yet"
        EmptyStateType.NOTES -> "No notes yet"
        EmptyStateType.TRANSACTIONS -> "No transactions yet"
        EmptyStateType.REPORTS -> "No report data yet"
        EmptyStateType.TRASH -> "Trash is empty"
        EmptyStateType.PRICE_HISTORY -> "No price history yet"
        EmptyStateType.GENERIC -> "Nothing here yet"
    }

    val resolvedSubtitle = subtitle ?: when (type) {
        EmptyStateType.CUSTOMERS -> "Add your first customer to start tracking balances."
        EmptyStateType.DATE_ENTRIES -> "Log a sale or payment for this date."
        EmptyStateType.ITEMS -> "Add items and rates for quick billing and lookup."
        EmptyStateType.SEARCH -> "Try a different search term."
        EmptyStateType.FILTER -> "No items match your active filters."
        EmptyStateType.INVOICES -> "Create a receipt or invoice to get started."
        EmptyStateType.NOTES -> "Keep purchase lists, reminders, and quick notes here."
        EmptyStateType.TRANSACTIONS -> "Record a sale or payment to start this ledger."
        EmptyStateType.REPORTS -> "Summaries appear here as you add activity."
        EmptyStateType.TRASH -> "Deleted records stay here for recovery."
        EmptyStateType.PRICE_HISTORY -> "Add a price point to track rate changes."
        EmptyStateType.GENERIC -> ""
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xxxl, horizontal = Spacing.xxl),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = resolvedIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(48.dp)
            )

            Spacer(modifier = Modifier.height(Spacing.lg))

            Text(
                text = resolvedTitle,
                style = IosTextStyles.Headline,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Spacing.sm)
            )

            if (resolvedSubtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = resolvedSubtitle,
                    style = IosTextStyles.Subhead,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = Spacing.lg)
                )
            }

            if (actionButton != null) {
                Spacer(modifier = Modifier.height(Spacing.xl))
                actionButton()
            } else if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                Spacer(modifier = Modifier.height(Spacing.xl))
                val btnModifier = if (actionTestTag != null) {
                    Modifier.testTag(actionTestTag)
                } else {
                    Modifier
                }
                FilledTonalButton(
                    onClick = {
                        AppHaptics.light(view)
                        onActionClick()
                    },
                    shape = AppShapes.Medium,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = Spacing.xl, vertical = Spacing.md),
                    modifier = btnModifier
                ) {
                    Text(
                        text = actionLabel,
                        style = IosTextStyles.Subhead
                    )
                }
            }
        }
    }
}
