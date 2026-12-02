package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.InvoiceEntity
import com.example.data.InvoiceItem
import com.example.ui.Formatters
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.ui.LedgerUiState
import com.example.sync.SyncStatus
import com.example.ui.components.AnimatedPillSearchBar
import com.example.ui.components.AppMotion
import com.example.ui.components.ConfirmActionSheet
import com.example.ui.components.EmptyStateType
import com.example.ui.components.IOSPullToRefreshBox
import com.example.ui.components.IOSSegmentedControl
import com.example.ui.components.InvoiceListSkeleton
import com.example.ui.components.IosCollapsingHeaderContainer
import com.example.ui.components.IosScrollbarPill
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.PremiumEmptyState
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.components.ScrollEdgeShadow
import com.example.ui.components.SwipeActionItem
import com.example.ui.components.SwipeActionRow
import com.example.ui.components.cardPressScale
import com.example.ui.components.pressScale
import com.example.ui.components.rememberCanScrollBack
import com.example.ui.components.rememberDelayedSkeletonVisible
import com.example.ui.components.rememberIosCollapseProgress
import com.example.ui.components.rememberSwipeActionController
import com.example.ui.i18n.AppStrings
import androidx.compose.foundation.lazy.rememberLazyListState
import com.example.ui.theme.*
import com.example.ui.utils.ReceiptGenerator
import kotlinx.coroutines.flow.distinctUntilChanged
import org.json.JSONArray

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun InvoicesScreen(
    state: LedgerUiState,
    onFilterChange: (String) -> Unit,
    onCreateInvoiceClick: () -> Unit,
    onRecordPayment: (InvoiceEntity, Double, String) -> Unit,
    onDeleteInvoice: (InvoiceEntity) -> Unit,
    onUpdateInvoice: (InvoiceEntity) -> Unit = {},
    onDeleteSelectedInvoices: (List<InvoiceEntity>) -> Unit = {},
    onTriggerCloudSync: () -> Unit = {},
    onShowMessage: (String) -> Unit = {}
) {
    var selectedInvoiceForView by remember { mutableStateOf<InvoiceEntity?>(null) }
    var selectedInvoiceForPayment by remember { mutableStateOf<InvoiceEntity?>(null) }
    var editingInvoice by remember { mutableStateOf<InvoiceEntity?>(null) }
    var deletingSingleInvoice by remember { mutableStateOf<InvoiceEntity?>(null) }

    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    val isSelectionMode = selectedIds.isNotEmpty()
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val swipeController = rememberSwipeActionController(listState)
    val canScrollBack = rememberCanScrollBack(listState)
    val collapseProgress = rememberIosCollapseProgress(listState)
    var isSearchActive by remember { mutableStateOf(false) }

    var invoiceSearchQuery by remember { mutableStateOf("") }
    val filteredInvoices = remember(state.invoices, invoiceSearchQuery) {
        if (invoiceSearchQuery.isBlank()) {
            state.invoices
        } else {
            val q = invoiceSearchQuery.trim().lowercase()
            state.invoices.filter { inv ->
                inv.customerName.lowercase().contains(q) ||
                inv.invoiceNumber.lowercase().contains(q) ||
                inv.notes.lowercase().contains(q) ||
                inv.totalAmount.toString().contains(q)
            }
        }
    }
    val customerPhoneMap = remember(state.customers) {
        state.customers.associate { it.customer.name.lowercase() to it.customer.phone }
    }

    val pullToRevealConnection = remember {
        object : NestedScrollConnection {}
    }

    if (showDeleteConfirmDialog) {
        ConfirmActionSheet(
            title = "Delete ${selectedIds.size} Selected?",
            message = "Selected invoices will be moved to trash.",
            confirmLabel = "Delete",
            onConfirm = {
                val selectedList = state.invoices.filter { selectedIds.contains(it.id) }
                onDeleteSelectedInvoices(selectedList)
                selectedIds = emptySet()
                showDeleteConfirmDialog = false
            },
            onDismiss = { showDeleteConfirmDialog = false }
        )
    }

    val invoiceToDelete = deletingSingleInvoice
    if (invoiceToDelete != null) {
        ConfirmActionSheet(
            title = "Delete Invoice #${invoiceToDelete.invoiceNumber}?",
            message = "This invoice for ${invoiceToDelete.customerName} will be moved to trash.",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteInvoice(invoiceToDelete)
                deletingSingleInvoice = null
            },
            onDismiss = { deletingSingleInvoice = null }
        )
    }

    IosCollapsingHeaderContainer(
        title = AppStrings.navInvoices(state.selectedLanguage),
        collapseProgress = collapseProgress,
        isSearchActive = isSearchActive || invoiceSearchQuery.isNotBlank(),
        isSelectionMode = isSelectionMode,
        titleHorizontalPadding = 16.dp,
        selectionTopBar = {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shadowElevation = CardElevations.Resting
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedIds = emptySet() }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Exit selection", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text(
                        text = "${selectedIds.size} Selected",
                        style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(onClick = {
                        if (selectedIds.size == state.invoices.size) {
                            selectedIds = emptySet()
                        } else {
                            selectedIds = state.invoices.map { it.id }.toSet()
                        }
                    }) {
                        Icon(Icons.Outlined.SelectAll, contentDescription = "Select All", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }

                    IconButton(onClick = { showDeleteConfirmDialog = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete Selected", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        },
        pinnedControls = {
            if (!isSelectionMode) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    // Invoice Status Filter Segmented Control
                    val filters = listOf(
                        "ALL" to "All",
                        "UNPAID" to "Unpaid",
                        "OVERDUE" to "Overdue",
                        "PAID" to "Paid"
                    )
                    val selectedFilterIdx = filters.indexOfFirst { it.first == state.invoiceFilter }.coerceAtLeast(0)
                    IOSSegmentedControl(
                        options = filters.map { it.second },
                        selectedIndex = selectedFilterIdx,
                        onOptionSelected = { idx -> onFilterChange(filters[idx].first) },
                        optionTestTags = filters.map { "inv_filter_${it.first}" }
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Search Bar: Permanently Visible at Top!
                    AnimatedPillSearchBar(
                        query = invoiceSearchQuery,
                        onQueryChange = { invoiceSearchQuery = it },
                        onSearchActiveChange = { isSearchActive = it },
                        placeholderSequence = listOf(
                            "Search receipts & invoices...",
                            "Search by customer name...",
                            "Search by invoice #..."
                        ),
                        testTag = "invoice_search_input"
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    ) { topContentPadding ->
        IOSPullToRefreshBox(
            syncState = state.syncState,
            isSignedIn = state.authUser != null,
            onTriggerSync = onTriggerCloudSync,
            onShowStatusMessage = onShowMessage,
            indicatorTopPadding = topContentPadding,
            modifier = Modifier.fillMaxSize()
        ) {
        val reducedMotion = LocalReducedMotion.current
        val currentLang = state.selectedLanguage
        val showInvoiceSkeleton = rememberDelayedSkeletonVisible(
            isLoading = (state.syncState.status == SyncStatus.SYNCING || state.isCheckingAuth) &&
                state.invoices.isEmpty() &&
                invoiceSearchQuery.isBlank()
        )
        val invoiceContentPhase = when {
            showInvoiceSkeleton -> "skeleton"
            filteredInvoices.isEmpty() -> "empty"
            else -> "list"
        }

        Crossfade(
            targetState = invoiceContentPhase,
            animationSpec = AppMotion.fadeInSpec(reducedMotion, AppMotion.FADE_IN_MS),
            label = "invoices_list_crossfade",
            modifier = Modifier.fillMaxSize()
        ) { phase ->
            when (phase) {
                "skeleton" -> {
                    InvoiceListSkeleton(
                        count = 5,
                        modifier = Modifier.padding(top = topContentPadding)
                    )
                }
                "empty" -> {
                    val hasSearch = invoiceSearchQuery.isNotBlank()
                    val hasFilter = state.invoiceFilter != "ALL"
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topContentPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            hasSearch -> PremiumEmptyState(
                                type = EmptyStateType.SEARCH,
                                title = AppStrings.noResultsForQuery(invoiceSearchQuery.trim(), currentLang),
                                subtitle = AppStrings.noResultsSubtitle(currentLang),
                                actionLabel = AppStrings.clearFilters(currentLang),
                                onActionClick = {
                                    invoiceSearchQuery = ""
                                    if (hasFilter) onFilterChange("ALL")
                                },
                                actionTestTag = "invoices_clear_search_button"
                            )
                            hasFilter -> PremiumEmptyState(
                                type = EmptyStateType.FILTER,
                                title = AppStrings.noMatchesTitle(currentLang),
                                subtitle = AppStrings.noMatchesSubtitle(currentLang),
                                actionLabel = AppStrings.clearFilters(currentLang),
                                onActionClick = { onFilterChange("ALL") },
                                actionTestTag = "invoices_clear_filters_button"
                            )
                            else -> PremiumEmptyState(
                                type = EmptyStateType.INVOICES,
                                title = AppStrings.noInvoicesTitle(currentLang),
                                subtitle = AppStrings.noInvoicesSubtitle(currentLang),
                                actionLabel = AppStrings.createInvoiceAction(currentLang),
                                onActionClick = onCreateInvoiceClick,
                                actionTestTag = "invoices_empty_create_button"
                            )
                        }
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(top = topContentPadding + Spacing.xs, bottom = 0.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(pullToRevealConnection)
                                .padding(horizontal = Spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {

                    if (state.summary.overdueInvoiceCount > 0) {
                        item(key = "invoices_overdue_banner", contentType = "overdue_banner") {
                            val ledgerColors = LocalLedgerColors.current
                            Card(
                                shape = AppShapes.Large,
                                colors = CardDefaults.cardColors(containerColor = ledgerColors.warningContainer),
                                border = androidx.compose.foundation.BorderStroke(0.5.dp, ledgerColors.warning.copy(alpha = 0.30f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = CardElevations.Resting),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(ledgerColors.warning),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = "Overdue Alert",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${state.summary.overdueInvoiceCount} Overdue Invoices Pending",
                                            style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                                            fontWeight = FontWeight.SemiBold,
                                            color = ledgerColors.warningStrong
                                        )
                                        Text(
                                            text = "Review items and send payment reminders to clear receivables.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ledgerColors.warningStrong
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(
                        items = filteredInvoices,
                        key = { it.id },
                        contentType = { inv -> "invoice_card_${inv.status}" }
                    ) { inv ->
                        val isSelected = selectedIds.contains(inv.id)
                        val context = LocalContext.current
                        val ledgerColors = LocalLedgerColors.current
                        val swipeActions = remember(inv.id, ledgerColors.debit) {
                            listOf(
                                SwipeActionItem(
                                    label = "Delete",
                                    icon = Icons.Outlined.Delete,
                                    containerColor = ledgerColors.debit,
                                    contentColor = Color.White,
                                    onClick = { deletingSingleInvoice = inv },
                                    testTag = "invoice_swipe_delete_${inv.id}"
                                )
                            )
                        }
                        SwipeActionRow(
                            itemKey = inv.id,
                            controller = swipeController,
                            actions = swipeActions,
                            enabled = !isSelectionMode,
                            shape = AppShapes.Large,
                            modifier = Modifier.animateItem(
                                fadeInSpec = AppMotion.fadeInSpec(reducedMotion),
                                fadeOutSpec = AppMotion.fadeOutSpec(reducedMotion),
                                placementSpec = AppMotion.standardIntOffsetSpec(reducedMotion)
                            )
                        ) {
                            InvoiceCardItem(
                                invoice = inv,
                                currencySymbol = state.currencySymbol,
                                isSelected = isSelected,
                                onViewClick = {
                                    if (isSelectionMode) {
                                        selectedIds = if (isSelected) selectedIds - inv.id else selectedIds + inv.id
                                    } else {
                                        selectedInvoiceForView = inv
                                    }
                                },
                                onLongClick = {
                                    selectedIds = if (isSelected) selectedIds - inv.id else selectedIds + inv.id
                                },
                                onEditClick = { editingInvoice = inv },
                                onPaymentClick = { selectedInvoiceForPayment = inv },
                                onDeleteClick = { deletingSingleInvoice = inv },
                                onShareWhatsAppClick = {
                                    val customerPhone = customerPhoneMap[inv.customerName.lowercase()]
                                    val receiptData = ReceiptGenerator.createReceiptDataFromInvoice(
                                        invoice = inv,
                                        customerPhone = customerPhone,
                                        businessName = state.businessName,
                                        businessAddress = state.businessAddress,
                                        businessPhone = state.businessPhone,
                                        upiId = state.upiId,
                                        currencySymbol = state.currencySymbol
                                    )
                                    ReceiptGenerator.generateAndShareReceipt(context, receiptData, preferWhatsApp = true)
                                },
                                onSharePdfClick = {
                                    val customerPhone = customerPhoneMap[inv.customerName.lowercase()]
                                    val receiptData = ReceiptGenerator.createReceiptDataFromInvoice(
                                        invoice = inv,
                                        customerPhone = customerPhone,
                                        businessName = state.businessName,
                                        businessAddress = state.businessAddress,
                                        businessPhone = state.businessPhone,
                                        upiId = state.upiId,
                                        currencySymbol = state.currencySymbol
                                    )
                                    ReceiptGenerator.generateAndShareReceiptPdf(context, receiptData, preferWhatsApp = false)
                                }
                            )
                        }
                    }

                    item(key = "invoices_bottom_spacer", contentType = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(145.dp))
                    }
                }

                ScrollEdgeShadow(
                    isScrolled = canScrollBack,
                    isTop = true,
                    shadowHeight = 20.dp,
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                ScrollEdgeShadow(
                    isScrolled = true,
                    isTop = false,
                    shadowHeight = 24.dp,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                IosScrollbarPill(
                    listState = listState,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
                    }
                }
            }
        }
    }
    }

    // Edit Invoice Dialog
    editingInvoice?.let { inv ->
        com.example.ui.components.EditInvoiceDialog(
            invoice = inv,
            currencySymbol = state.currencySymbol,
            onDismiss = { editingInvoice = null },
            onConfirm = { updated ->
                onUpdateInvoice(updated)
                editingInvoice = null
            }
        )
    }

    // Invoice View / Receipt Preview Modal (Shows identical receipt as shared, without redundant tabs)
    selectedInvoiceForView?.let { inv ->
        val customerPhone = customerPhoneMap[inv.customerName.lowercase()]
        val receiptData = remember(inv, customerPhone, state.businessName, state.businessAddress, state.businessPhone, state.upiId, state.currencySymbol) {
            ReceiptGenerator.createReceiptDataFromInvoice(
                invoice = inv,
                customerPhone = customerPhone,
                businessName = state.businessName,
                businessAddress = state.businessAddress,
                businessPhone = state.businessPhone,
                upiId = state.upiId,
                currencySymbol = state.currencySymbol
            )
        }

        ReceiptPreviewDialog(
            receipt = receiptData,
            onDismiss = { selectedInvoiceForView = null },
            onRecordPaymentClick = if (inv.status != InvoiceEntity.STATUS_PAID) {
                {
                    val currentInv = inv
                    selectedInvoiceForView = null
                    selectedInvoiceForPayment = currentInv
                }
            } else null
        )
    }

    // Record Payment Sheet
    selectedInvoiceForPayment?.let { inv ->
        RecordPaymentDialog(
            invoice = inv,
            currencySymbol = state.currencySymbol,
            onDismiss = { selectedInvoiceForPayment = null },
            onConfirm = { amount, method ->
                onRecordPayment(inv, amount, method)
                selectedInvoiceForPayment = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InvoiceCardItem(
    invoice: InvoiceEntity,
    currencySymbol: String,
    isSelected: Boolean = false,
    onViewClick: () -> Unit,
    onLongClick: () -> Unit,
    onEditClick: () -> Unit = {},
    onPaymentClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onShareWhatsAppClick: () -> Unit = {},
    onSharePdfClick: () -> Unit = {}
) {
    val isOverdue = invoice.dueDate < System.currentTimeMillis() && invoice.status != InvoiceEntity.STATUS_PAID
    val statusColor = when {
        invoice.status == InvoiceEntity.STATUS_PAID -> CreditGreen
        isOverdue -> DebitRed
        else -> AmberWarning
    }

    val statusText = when {
        invoice.status == InvoiceEntity.STATUS_PAID -> "PAID"
        isOverdue -> "OVERDUE"
        invoice.status == InvoiceEntity.STATUS_PARTIAL -> "PARTIAL (${Formatters.formatCurrency(invoice.paidAmount, currencySymbol)})"
        else -> "UNPAID"
    }

    val isDark = isAppInDarkTheme()
    val ledgerColors = LocalLedgerColors.current
    val cardInteractionSource = remember(invoice.id) { MutableInteractionSource() }

    Card(
        shape = AppShapes.Large,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                 else restingCardBorder(isDark),
        elevation = CardDefaults.cardElevation(defaultElevation = CardElevations.Resting),
        modifier = Modifier
            .fillMaxWidth()
            .cardPressScale(interactionSource = cardInteractionSource)
            .clip(AppShapes.Large)
            .combinedClickable(
                interactionSource = cardInteractionSource,
                indication = null,
                onClick = onViewClick,
                onLongClick = onLongClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSelected) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Receipt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = invoice.invoiceNumber,
                        style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val statusTone = when {
                        invoice.status == InvoiceEntity.STATUS_PAID -> BadgeTone.Credit
                        isOverdue -> BadgeTone.Debit
                        else -> BadgeTone.Warning
                    }

                    TintedBadge(
                        text = statusText,
                        tone = statusTone,
                        tabularDigits = true
                    )

                    IconButton(onClick = onEditClick, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit Invoice", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }

                    IconButton(onClick = onDeleteClick, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete Invoice", tint = ledgerColors.debitStrong, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = invoice.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Issued: ${Formatters.formatDate(invoice.issueDate)}",
                        style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Due: ${Formatters.formatDate(invoice.dueDate)}",
                        style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                        color = if (isOverdue) ledgerColors.debitStrong else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isOverdue) FontWeight.SemiBold else FontWeight.Normal
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Total Amount",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatCurrency(invoice.totalAmount, currencySymbol),
                        style = MaterialTheme.typography.titleLarge.tabularNumbers(),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HairlineDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val waInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = onShareWhatsAppClick,
                        interactionSource = waInteraction,
                        shape = AppShapes.Medium,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.pressScale(targetScale = 0.93f, interactionSource = waInteraction)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share on WhatsApp",
                            tint = ledgerColors.creditStrong,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("WhatsApp", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = ledgerColors.creditStrong)
                    }

                    val pdfInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = onSharePdfClick,
                        interactionSource = pdfInteraction,
                        shape = AppShapes.Medium,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.pressScale(targetScale = 0.93f, interactionSource = pdfInteraction)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = "Share PDF",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (invoice.status != InvoiceEntity.STATUS_PAID) {
                        Button(
                            onClick = onPaymentClick,
                            shape = AppShapes.Medium,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ledgerColors.creditContainer,
                                contentColor = ledgerColors.creditStrong
                            )
                        ) {
                            Text("Pay", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = onViewClick,
                        shape = AppShapes.Medium,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("View", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun RecordPaymentDialog(
    invoice: InvoiceEntity,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, method: String) -> Unit
) {
    val remainingAmount = invoice.totalAmount - invoice.paidAmount
    var amountText by remember { mutableStateOf(remainingAmount.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }) }
    var selectedMethod by remember { mutableStateOf("UPI") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Payment: ${invoice.invoiceNumber}", style = MaterialTheme.typography.titleLarge.tabularNumbers()) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Remaining: ${Formatters.formatCurrency(remainingAmount, currencySymbol)}",
                    style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    textStyle = LocalTextStyle.current.tabularNumbers(),
                    label = { Text("Payment Received Amount ($currencySymbol)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (amt > 0) {
                                onConfirm(amt, selectedMethod)
                            }
                        }
                    )
                )

                Text(
                    text = "Payment Method",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium
                )

                val paymentMethods = listOf(
                    "CASH" to "Cash",
                    "UPI" to "UPI",
                    "BANK_TRANSFER" to "Bank",
                    "CHEQUE" to "Cheque"
                )
                val paymentMethodIdx = paymentMethods.indexOfFirst { it.first == selectedMethod }.coerceAtLeast(0)
                IOSSegmentedControl(
                    options = paymentMethods.map { it.second },
                    selectedIndex = paymentMethodIdx,
                    onOptionSelected = { idx -> selectedMethod = paymentMethods[idx].first }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        onConfirm(amt, selectedMethod)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreditGreenLight,
                    contentColor = CreditGreenDark
                )
            ) {
                Text("Confirm", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
