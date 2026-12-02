package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateGroupedTransactions
import com.example.data.LedgerArchiveHelper
import com.example.data.TransactionEntity
import com.example.ui.AppHaptics
import com.example.ui.Formatters
import com.example.ui.components.AppMotion
import com.example.ui.components.LedgerSheet
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.cardPressScale
import com.example.ui.components.pressScale
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.*

/**
 * Non-destructive Compact Ledger & Archive modal bottom sheet:
 * - Section A: Old entries (30+ days) grouped per date with smooth read-only accordion expansion.
 * - Section B: "Clear & start fresh" action (allowed only when net balance is ₹0; archives atomically).
 * - Section C: Read-only "Archived" history grouped per date + optional PDF export with archived rows.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompactLedgerModalSheet(
    customerName: String,
    activeTransactions: List<TransactionEntity>,
    oldTransactions: List<TransactionEntity>,
    archivedTransactions: List<TransactionEntity>,
    netBalance: Double,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onClearAndStartFresh: () -> Unit,
    onShowNonZeroBalanceWarning: () -> Unit,
    onSharePdfWithArchived: () -> Unit
) {
    val currentLang = LocalAppLanguage.current
    val view = LocalView.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val oldDateGroups = remember(oldTransactions) {
        LedgerArchiveHelper.groupTransactionsByDate(oldTransactions)
    }
    val archivedDateGroups = remember(archivedTransactions) {
        LedgerArchiveHelper.groupTransactionsByDate(archivedTransactions)
    }
    val canClear = remember(activeTransactions, netBalance) {
        activeTransactions.isNotEmpty() && kotlin.math.abs(netBalance) <= 0.005
    }

    var expandedGroupKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBalanceWarningInline by remember { mutableStateOf(false) }
    var showConfirmClearDialog by remember { mutableStateOf(false) }

    val ledgerColors = LocalLedgerColors.current
    LedgerSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = elevatedSurfaceColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .navigationBarsPadding()
                .testTag("compact_ledger_modal_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.compactLedgerTitle(currentLang),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = customerName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("compact_modal_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = AppStrings.cancel(currentLang),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Non-destructive reassurance banner
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                shape = AppShapes.Medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = AppStrings.compactLedgerInfo(currentLang),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // --- SECTION 1: OLD ENTRIES (30+ DAYS) GROUPED BY DATE ---
                item(key = "header_old_entries") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = AppStrings.oldEntries30DaysTitle(currentLang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (oldTransactions.isNotEmpty()) {
                            TintedBadge(
                                text = AppStrings.entriesCountLabel(oldTransactions.size, currentLang),
                                tone = BadgeTone.Neutral,
                                tabularDigits = true
                            )
                        }
                    }
                }

                if (oldDateGroups.isEmpty()) {
                    item(key = "empty_old_entries") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = AppShapes.Large,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ) {
                            Text(
                                text = AppStrings.noOldEntries30Days(currentLang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                            )
                        }
                    }
                } else {
                    items(
                        items = oldDateGroups,
                        key = { "old_${it.dateKey}" }
                    ) { group ->
                        val key = "old_${group.dateKey}"
                        val isExpanded = key in expandedGroupKeys
                        CompactDateGroupAccordionCard(
                            group = group,
                            currencySymbol = currencySymbol,
                            isExpanded = isExpanded,
                            onToggleExpand = {
                                AppHaptics.selection(view)
                                expandedGroupKeys = if (isExpanded) {
                                    expandedGroupKeys - key
                                } else {
                                    expandedGroupKeys + key
                                }
                            }
                        )
                    }
                }

                // --- SECTION 2: CLEAR & START FRESH ---
                item(key = "section_clear_and_start_fresh") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppShapes.Large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            0.5.dp,
                            if (canClear) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else restingCardBorderColor()
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (canClear) ledgerColors.creditContainer
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Archive,
                                        contentDescription = null,
                                        tint = if (canClear) ledgerColors.creditStrong else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = AppStrings.clearAndStartFresh(currentLang),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val balanceLabel = when {
                                        activeTransactions.isEmpty() -> AppStrings.noActiveEntriesToClear(currentLang)
                                        canClear -> "${AppStrings.entriesCountLabel(activeTransactions.size, currentLang)} • ${currencySymbol}0"
                                        else -> {
                                            val absStr = Formatters.formatCurrency(kotlin.math.abs(netBalance), currencySymbol)
                                            val side = if (netBalance > 0) "Due" else "Advance"
                                            "$absStr $side"
                                        }
                                    }
                                    Text(
                                        text = balanceLabel,
                                        style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                        color = if (canClear) ledgerColors.creditStrong else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            val warnReducedMotion = com.example.ui.components.LocalReducedMotion.current
                            AnimatedVisibility(
                                visible = showBalanceWarningInline && !canClear && activeTransactions.isNotEmpty(),
                                enter = androidx.compose.animation.expandVertically(
                                    animationSpec = com.example.ui.components.AppMotion.standardIntSizeSpec(warnReducedMotion)
                                ) + androidx.compose.animation.fadeIn(
                                    animationSpec = com.example.ui.components.AppMotion.fadeInSpec(warnReducedMotion)
                                ),
                                exit = androidx.compose.animation.shrinkVertically(
                                    animationSpec = com.example.ui.components.AppMotion.standardIntSizeSpec(warnReducedMotion)
                                ) + androidx.compose.animation.fadeOut(
                                    animationSpec = com.example.ui.components.AppMotion.fadeOutSpec(warnReducedMotion)
                                )
                            ) {
                                Surface(
                                    shape = AppShapes.Medium,
                                    color = ledgerColors.debitContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            tint = ledgerColors.debitStrong,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = AppStrings.clearLedgerBalanceNotZeroMessage(currentLang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ledgerColors.debitStrong,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            val clearBtnInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    if (canClear) {
                                        AppHaptics.warning(view)
                                        showConfirmClearDialog = true
                                    } else if (activeTransactions.isNotEmpty()) {
                                        AppHaptics.error(view)
                                        showBalanceWarningInline = true
                                        onShowNonZeroBalanceWarning()
                                    }
                                },
                                enabled = activeTransactions.isNotEmpty(),
                                interactionSource = clearBtnInteraction,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .pressScale(
                                        targetScale = 0.94f,
                                        interactionSource = clearBtnInteraction,
                                        enabled = activeTransactions.isNotEmpty()
                                    )
                                    .testTag("clear_and_start_fresh_button"),
                                shape = AppShapes.Medium,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (canClear) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (canClear) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CleaningServices,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = AppStrings.clearAndStartFresh(currentLang),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // --- SECTION 3: ARCHIVED HISTORY (READ-ONLY) ---
                item(key = "header_archived_section") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = AppStrings.archivedSectionTitle(currentLang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (archivedTransactions.isNotEmpty()) {
                            TintedBadge(
                                text = AppStrings.entriesCountLabel(archivedTransactions.size, currentLang),
                                tone = BadgeTone.Neutral,
                                tabularDigits = true
                            )
                        }
                    }
                }

                if (archivedDateGroups.isEmpty()) {
                    item(key = "empty_archived_section") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = AppShapes.Large,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ) {
                            Text(
                                text = AppStrings.noArchivedEntries(currentLang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                            )
                        }
                    }
                } else {
                    items(
                        items = archivedDateGroups,
                        key = { "arch_${it.dateKey}" }
                    ) { group ->
                        val key = "arch_${group.dateKey}"
                        val isExpanded = key in expandedGroupKeys
                        CompactDateGroupAccordionCard(
                            group = group,
                            currencySymbol = currencySymbol,
                            isExpanded = isExpanded,
                            isArchivedBadge = true,
                            onToggleExpand = {
                                AppHaptics.selection(view)
                                expandedGroupKeys = if (isExpanded) {
                                    expandedGroupKeys - key
                                } else {
                                    expandedGroupKeys + key
                                }
                            }
                        )
                    }

                    item(key = "share_pdf_with_archived_btn") {
                        OutlinedButton(
                            onClick = {
                                AppHaptics.light(view)
                                onSharePdfWithArchived()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .heightIn(min = 48.dp)
                                .testTag("share_pdf_with_archived_button"),
                            shape = AppShapes.Medium,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                tint = ledgerColors.creditStrong,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = AppStrings.sharePdfWithArchived(currentLang),
                                color = ledgerColors.creditStrong,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showConfirmClearDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmClearDialog = false },
            containerColor = elevatedSurfaceColor(),
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Archive,
                    contentDescription = null,
                    tint = ledgerColors.creditStrong
                )
            },
            title = {
                Text(
                    text = AppStrings.clearLedgerConfirmTitle(currentLang),
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = AppStrings.clearLedgerConfirmBody(activeTransactions.size, currentLang),
                    style = MaterialTheme.typography.bodyMedium.tabularNumbers()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.success(view)
                        showConfirmClearDialog = false
                        onClearAndStartFresh()
                    },
                    modifier = Modifier.testTag("confirm_clear_ledger_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = AppStrings.clearAndStartFresh(currentLang),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearDialog = false }) {
                    Text(AppStrings.cancel(currentLang))
                }
            }
        )
    }
}

@Composable
private fun CompactDateGroupAccordionCard(
    group: DateGroupedTransactions,
    currencySymbol: String,
    isExpanded: Boolean,
    isArchivedBadge: Boolean = false,
    onToggleExpand: () -> Unit
) {
    val currentLang = LocalAppLanguage.current
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val chevronRotation = animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = AppMotion.standardSpec(reducedMotion),
        label = "compactDateChevron"
    )

    val ledgerColors = LocalLedgerColors.current
    val netColor = when {
        group.isNetCredit -> ledgerColors.creditStrong
        group.isNetDebit -> ledgerColors.debitStrong
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val formattedNet = when {
        group.isNetCredit -> "+ ${Formatters.formatCurrency(group.absNetAmount, currencySymbol)}"
        group.isNetDebit -> "\u2212 ${Formatters.formatCurrency(group.absNetAmount, currencySymbol)}"
        else -> Formatters.formatCurrency(0.0, currencySymbol)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .cardPressScale(interactionSource = interactionSource)
            .clip(AppShapes.Large)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onToggleExpand
            )
            .testTag("compact_date_group_${group.dateKey}"),
        shape = AppShapes.Large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 0.5.dp,
            color = if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            else restingCardBorderColor()
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Date summary row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = Formatters.formatDateHeader(group.representativeTimestamp),
                            style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isArchivedBadge) {
                            TintedBadge(
                                text = AppStrings.archivedSectionTitle(currentLang).uppercase(),
                                tone = BadgeTone.Neutral
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = AppStrings.entriesCountLabel(group.entryCount, currentLang),
                        style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formattedNet,
                        style = MaterialTheme.typography.titleSmall.tabularNumbers(),
                        fontWeight = FontWeight.SemiBold,
                        color = netColor
                    )
                    Icon(
                        imageVector = Icons.Outlined.ExpandMore,
                        contentDescription = if (isExpanded) AppStrings.collapse(currentLang) else AppStrings.expand(currentLang),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { rotationZ = chevronRotation.value }
                    )
                }
            }

            // Read-only expanded individual entries
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(
                    animationSpec = AppMotion.standardIntSizeSpec(reducedMotion)
                ) + fadeIn(animationSpec = AppMotion.fadeInSpec(reducedMotion, 180)),
                exit = shrinkVertically(
                    animationSpec = AppMotion.standardIntSizeSpec(reducedMotion)
                ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(reducedMotion, 150))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                        .padding(start = 16.dp, end = 14.dp, top = 6.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HairlineDivider()
                    group.entries.forEach { entry ->
                        CompactReadOnlyEntryRow(
                            entry = entry,
                            currencySymbol = currencySymbol
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactReadOnlyEntryRow(
    entry: TransactionEntity,
    currencySymbol: String
) {
    val ledgerColors = LocalLedgerColors.current
    val isDebit = entry.isDebitEntry()
    val isZero = kotlin.math.abs(entry.amount) <= 0.005
    val amountColor = when {
        isZero -> MaterialTheme.colorScheme.onSurfaceVariant
        isDebit -> ledgerColors.debitStrong
        else -> ledgerColors.creditStrong
    }
    val signedAmount = when {
        isZero -> Formatters.formatCurrency(0.0, currencySymbol)
        isDebit -> "\u2212 ${Formatters.formatCurrency(entry.amount, currencySymbol)}"
        else -> "+ ${Formatters.formatCurrency(entry.amount, currencySymbol)}"
    }
    val label = entry.description.ifBlank {
        if (isDebit) "Sale on credit" else "Payment received"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Subtle vertical timeline indicator
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(28.dp)
                .clip(AppShapes.Pill)
                .background(amountColor.copy(alpha = 0.5f))
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = buildString {
                append(Formatters.formatTime(entry.date))
                if (entry.isMergedParent() && entry.mergedChildren.isNotEmpty()) {
                    append(" • Merged (${entry.mergedChildren.size})")
                } else if (entry.paymentMethod.isNotBlank() && entry.paymentMethod != "CREDIT") {
                    append(" • ${entry.paymentMethod}")
                }
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = signedAmount,
            style = MaterialTheme.typography.bodySmall.tabularNumbers(),
            fontWeight = FontWeight.SemiBold,
            color = amountColor
        )
    }
}
