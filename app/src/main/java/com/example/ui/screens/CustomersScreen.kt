package com.example.ui.screens

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import com.example.ui.AppHaptics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomerEntity
import com.example.data.CustomerWithBalance
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.Formatters
import com.example.ui.LedgerUiState
import com.example.sync.SyncStatus
import com.example.ui.components.AnimatedPillSearchBar
import com.example.ui.components.AppMotion
import com.example.ui.components.CloudSyncStatusBadge
import com.example.ui.components.ConfirmActionSheet
import com.example.ui.components.CustomerListSkeleton
import com.example.ui.components.DateWiseListSkeleton
import com.example.ui.components.EmptyStateType
import com.example.ui.components.IOSPullToRefreshBox
import com.example.ui.components.IosCollapsingHeaderContainer
import com.example.ui.components.IosScrollbarPill
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.PremiumEmptyState
import com.example.ui.components.ScrollEdgeShadow
import com.example.ui.components.cardPressScale
import com.example.ui.components.pressScale
import com.example.ui.components.rememberCanScrollBack
import com.example.ui.components.rememberDelayedSkeletonVisible
import com.example.ui.components.rememberIosCollapseProgress
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale


private fun isSameCalendarDay(ts1: Long, ts2: Long): Boolean = Formatters.isSameCalendarDay(ts1, ts2)

private fun formatDateHeaderLabel(timestamp: Long): String {
    val now = System.currentTimeMillis()
    if (Formatters.isSameCalendarDay(timestamp, now)) return "Today"

    val yesterday = Formatters.shiftCalendarDay(now, -1)
    if (Formatters.isSameCalendarDay(timestamp, yesterday)) return "Yesterday"

    return Formatters.formatDateHeader(timestamp)
}

private fun formatTimeLabel(timestamp: Long): String = Formatters.formatTime(timestamp)

private fun shiftCalendarDay(timestamp: Long, days: Int): Long = Formatters.shiftCalendarDay(timestamp, days)

private fun launchNativeDatePicker(
    context: Context,
    currentTs: Long,
    onDateChosen: (Long) -> Unit
) {
    val cal = Calendar.getInstance().apply { timeInMillis = currentTs }
    val dpd = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val selectedCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, dayOfMonth)
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            onDateChosen(selectedCal.timeInMillis)
        },
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH)
    )
    dpd.show()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun CustomersScreen(
    state: LedgerUiState,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onSelectCustomer: (String) -> Unit,
    onAddCustomerClick: () -> Unit,
    onAddEntryForDateClick: ((Long) -> Unit)? = null,
    onActiveDateChange: ((Long?) -> Unit)? = null,
    onDeleteSelectedCustomers: (Set<String>) -> Unit = {},
    onTogglePinCustomer: (String) -> Unit = {},
    onTriggerCloudSync: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onDailyClosingClick: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenNotes: () -> Unit = {},
    onQuickEntryForCustomer: ((customerId: String, txnType: String) -> Unit)? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDark = isAppInDarkTheme()
    val ledgerColors = LocalLedgerColors.current
    val accentGreen = MaterialTheme.colorScheme.primary
    val accentGreenStrong = ledgerColors.creditStrong
    val accentGreenLight = ledgerColors.creditContainer
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    val isSelectionMode = selectedIds.isNotEmpty()
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val currentLang = state.selectedLanguage
    // Persistent View Mode State: "ALL" vs "DATE_WISE"
    var viewMode by rememberSaveable { mutableStateOf("ALL") }
    var selectedDateTimestamp by rememberSaveable { mutableStateOf(Formatters.shiftCalendarDay(System.currentTimeMillis(), 0)) }
    var selectedSortOptionName by rememberSaveable { mutableStateOf(com.example.feature.customers.CustomerSortOption.RECENT.name) }
    val selectedSortOption = remember(selectedSortOptionName) {
        runCatching { com.example.feature.customers.CustomerSortOption.valueOf(selectedSortOptionName) }
            .getOrDefault(com.example.feature.customers.CustomerSortOption.RECENT)
    }
    var sortFeedbackCounter by remember { mutableIntStateOf(0) }
    var showSortFeedbackLabel by remember { mutableStateOf(false) }
    LaunchedEffect(sortFeedbackCounter) {
        if (sortFeedbackCounter > 0) {
            showSortFeedbackLabel = true
            kotlinx.coroutines.delay(1800)
            showSortFeedbackLabel = false
        }
    }
    var selectedAreaFilter by rememberSaveable { mutableStateOf("ALL") }
    val availableAreas = remember(state.customers) {
        state.customers.mapNotNull { it.customer.area.trim().takeIf { a -> a.isNotBlank() } }.distinct().sorted()
    }
    val displayedCustomers = remember(state.customers, selectedSortOption, selectedAreaFilter, state.pinnedCustomerIds) {
        val areaFiltered = if (selectedAreaFilter == "ALL") {
            state.customers
        } else {
            state.customers.filter { it.customer.area.equals(selectedAreaFilter, ignoreCase = true) }
        }
        val sorted = when (selectedSortOption) {
            com.example.feature.customers.CustomerSortOption.RECENT ->
                areaFiltered.sortedByDescending { it.lastTransactionDate ?: it.customer.createdAt }
            com.example.feature.customers.CustomerSortOption.HIGHEST_DUE ->
                areaFiltered.sortedByDescending { it.netBalance }
            com.example.feature.customers.CustomerSortOption.OLDEST_DUE ->
                areaFiltered.sortedWith(
                    compareByDescending<CustomerWithBalance> { it.netBalance > 0 }
                        .thenBy { it.oldestDueDate ?: it.lastTransactionDate ?: it.customer.createdAt }
                )
            com.example.feature.customers.CustomerSortOption.NAME ->
                areaFiltered.sortedBy { it.customer.name.lowercase() }
            com.example.feature.customers.CustomerSortOption.AREA ->
                areaFiltered.sortedWith(
                    compareBy<CustomerWithBalance> { it.customer.area.ifBlank { "zzz" }.lowercase() }
                        .thenBy { it.customer.name.lowercase() }
                )
        }
        val (pinned, unpinned) = sorted.partition { state.pinnedCustomerIds.contains(it.customer.id) }
        pinned + unpinned
    }
    val customerMap = remember(state.customers) { state.customers.associate { it.customer.id to it.customer.name } }

    LaunchedEffect(viewMode, selectedDateTimestamp) {
        if (viewMode == "DATE_WISE") {
            onActiveDateChange?.invoke(selectedDateTimestamp)
        } else {
            onActiveDateChange?.invoke(null)
        }
    }

    val listState = rememberLazyListState()
    val canScrollBack = rememberCanScrollBack(listState)
    val dateListState = rememberLazyListState()
    val canScrollBackDate = rememberCanScrollBack(dateListState)
    val activeListState = if (viewMode == "DATE_WISE") dateListState else listState
    val collapseProgress = rememberIosCollapseProgress(activeListState)
    var isSearchActive by remember { mutableStateOf(false) }

    var localCustomerQuery by remember { mutableStateOf(state.customerSearchQuery) }
    LaunchedEffect(state.customerSearchQuery) {
        if (state.customerSearchQuery != localCustomerQuery) {
            localCustomerQuery = state.customerSearchQuery
        }
    }

    val pullToRevealConnection = remember {
        object : NestedScrollConnection {}
    }

    val screenTitle = if (viewMode == "DATE_WISE") {
        AppStrings.dateWise(currentLang)
    } else {
        AppStrings.navCustomers(currentLang)
    }

    var deletingSingleCustomer by remember { mutableStateOf<CustomerWithBalance?>(null) }

    if (showDeleteConfirmDialog) {
        ConfirmActionSheet(
            title = "Delete ${selectedIds.size} Selected?",
            message = "Selected customers will be moved to trash.",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteSelectedCustomers(selectedIds)
                selectedIds = emptySet()
                showDeleteConfirmDialog = false
            },
            onDismiss = { showDeleteConfirmDialog = false }
        )
    }

    val singleCustToDelete = deletingSingleCustomer
    if (singleCustToDelete != null) {
        ConfirmActionSheet(
            title = "Delete Customer?",
            message = "${singleCustToDelete.customer.name} and their ledger records will be moved to trash.",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteSelectedCustomers(setOf(singleCustToDelete.customer.id))
                deletingSingleCustomer = null
            },
            onDismiss = { deletingSingleCustomer = null }
        )
    }

    IosCollapsingHeaderContainer(
        title = screenTitle,
        collapseProgress = collapseProgress,
        isSearchActive = isSearchActive || localCustomerQuery.isNotBlank(),
        isSelectionMode = isSelectionMode,
        titleHorizontalPadding = 104.dp,
        leadingContent = {
            // Daily Closing Labeled Pill Button (EoD Settlement) (#6)
            Surface(
                onClick = {
                    AppHaptics.light(view)
                    onDailyClosingClick()
                },
                shape = AppShapes.Pill,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = restingCardBorder(isDark),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("daily_closing_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Assessment,
                        contentDescription = "Daily Closing Summary",
                        tint = accentGreenStrong,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Closing",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                }
            }
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotesHeaderIconButton(
                    hasDueReminder = state.hasDueOrOverdueNoteReminder,
                    onClick = onOpenNotes
                )

                CloudSyncStatusBadge(
                    syncState = state.syncState,
                    authUser = state.authUser,
                    onTriggerSync = onTriggerCloudSync,
                    onOpenSettings = onOpenSettings
                )
            }
        },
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
                        if (selectedIds.size == state.customers.size) {
                            selectedIds = emptySet()
                        } else {
                            selectedIds = state.customers.map { it.customer.id }.toSet()
                        }
                    }) {
                        Icon(Icons.Outlined.SelectAll, contentDescription = "Select All", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }

                    IconButton(onClick = {
                        AppHaptics.warning(view)
                        showDeleteConfirmDialog = true
                    }) {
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
                    // ============================================================
                    // 1) LIQUID SPRING SEGMENTED CONTROL: All Customers vs Date-wise
                    // ============================================================
                            val trackBg = if (isDark) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
                            val activePillBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                            val trackBorder = restingCardBorderColor(isDark)
                            val isAllMode = viewMode == "ALL"

                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clip(AppShapes.Medium)
                                    .background(trackBg)
                                    .border(BorderStroke(0.5.dp, trackBorder), AppShapes.Medium)
                                    .padding(3.dp)
                            ) {
                                val segmentWidth = (maxWidth - 4.dp) / 2f
                                val indicatorOffset by animateDpAsState(
                                    targetValue = if (isAllMode) 0.dp else (segmentWidth + 4.dp),
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "SegmentedPillSlide"
                                )

                                // Liquid Sliding Pill Background
                                Surface(
                                    modifier = Modifier
                                        .offset(x = indicatorOffset)
                                        .width(segmentWidth)
                                        .fillMaxHeight()
                                        .softCardShadow(
                                            isDark = isDark,
                                            shape = AppShapes.Small,
                                            elevation = CardElevations.Hover
                                        ),
                                    shape = AppShapes.Small,
                                    color = activePillBg,
                                    border = restingCardBorder(isDark)
                                ) {}

                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val allTextColor by animateColorAsState(
                                        targetValue = if (isAllMode) accentGreenStrong else textSecondary,
                                        animationSpec = tween(180),
                                        label = "AllTabTextColor"
                                    )
                                    val dateTextColor by animateColorAsState(
                                        targetValue = if (!isAllMode) accentGreenStrong else textSecondary,
                                        animationSpec = tween(180),
                                        label = "DateTabTextColor"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(AppShapes.Small)
                                            .pressScale(targetScale = 0.96f)
                                            .clickable {
                                                AppHaptics.selection(view)
                                                viewMode = "ALL"
                                            }
                                            .testTag("toggle_all_customers_tab"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = AppStrings.allCustomers(currentLang),
                                            fontWeight = if (isAllMode) FontWeight.SemiBold else FontWeight.Medium,
                                            fontSize = 13.sp,
                                            color = allTextColor
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(AppShapes.Small)
                                            .pressScale(targetScale = 0.96f)
                                            .clickable {
                                                AppHaptics.selection(view)
                                                viewMode = "DATE_WISE"
                                            }
                                            .testTag("toggle_date_wise_tab"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = AppStrings.dateWise(currentLang),
                                            fontWeight = if (!isAllMode) FontWeight.SemiBold else FontWeight.Medium,
                                            fontSize = 13.sp,
                                            color = dateTextColor
                                        )
                                    }
                                }
                            }
                    Spacer(modifier = Modifier.height(6.dp))

                    // 2) Search Bar: Permanently Visible at Top in All Customers & Date-wise Modes
                    AnimatedPillSearchBar(
                        query = localCustomerQuery,
                        onQueryChange = { newQuery ->
                            localCustomerQuery = newQuery
                            onSearchQueryChange(newQuery)
                        },
                        onSearchActiveChange = { isSearchActive = it },
                        placeholderSequence = if (viewMode == "DATE_WISE") {
                            listOf(
                                "Search entries for this date...",
                                "Search customer name...",
                                "Search notes..."
                            )
                        } else {
                            listOf(
                                AppStrings.search(currentLang),
                                "Search by customer name...",
                                "Search by phone number..."
                            )
                        },
                        testTag = "customer_search_input"
                    )

                    if (viewMode == "ALL") {
                        Spacer(modifier = Modifier.height(8.dp))
                        val activeFilter = if (state.customerFilter == "CUSTOMER") "ALL" else state.customerFilter
                        val unselectedChipBg = if (isDark) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val filters = listOf(
                                Triple("ALL", "${AppStrings.all(currentLang)} (${state.customers.size})", state.customers.size),
                                Triple("OWED", "${AppStrings.youWillGet(currentLang)} • ${Formatters.formatCurrency(state.summary.totalReceivable, state.currencySymbol)}", -1),
                                Triple("ADVANCE", "${AppStrings.youWillGive(currentLang)} • ${Formatters.formatCurrency(state.summary.totalPayable, state.currencySymbol)}", -1)
                            )
                            filters.forEach { (key, label, _) ->
                                val selected = activeFilter == key
                                // Consistent money color rule (#2): Green = Receivable coming to you, Red = Payable you owe
                                val pillBg = when (key) {
                                    "OWED" -> ledgerColors.creditContainer
                                    "ADVANCE" -> ledgerColors.debitContainer
                                    else -> ledgerColors.creditContainer
                                }
                                val pillFg = when (key) {
                                    "OWED" -> ledgerColors.creditStrong
                                    "ADVANCE" -> ledgerColors.debitStrong
                                    else -> accentGreenStrong
                                }
                                Surface(
                                    onClick = {
                                        AppHaptics.light(view)
                                        onFilterChange(if (selected && key != "ALL") "CUSTOMER" else if (key == "ALL") "CUSTOMER" else key)
                                    },
                                    shape = AppShapes.Pill,
                                    color = if (selected) pillBg else unselectedChipBg,
                                    border = BorderStroke(
                                        0.5.dp,
                                        if (selected) pillFg.copy(alpha = 0.45f)
                                        else restingCardBorderColor(isDark)
                                    ),
                                    modifier = Modifier
                                        .pressScale(targetScale = 0.94f)
                                        .testTag("customer_filter_$key")
                                ) {
                                    Text(
                                        text = label,
                                        style = AmountTextStyle.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (selected) pillFg else textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // Single-icon Customer Sort control + Area/Village filter chips
                        Spacer(modifier = Modifier.height(6.dp))
                        val cycleSortOptions = remember {
                            listOf(
                                com.example.feature.customers.CustomerSortOption.RECENT,
                                com.example.feature.customers.CustomerSortOption.HIGHEST_DUE,
                                com.example.feature.customers.CustomerSortOption.OLDEST_DUE,
                                com.example.feature.customers.CustomerSortOption.AREA
                            )
                        }
                        val activeSortLabel = when (selectedSortOption) {
                            com.example.feature.customers.CustomerSortOption.RECENT -> AppStrings.sortRecent(currentLang)
                            com.example.feature.customers.CustomerSortOption.HIGHEST_DUE -> AppStrings.sortHighestDue(currentLang)
                            com.example.feature.customers.CustomerSortOption.OLDEST_DUE -> AppStrings.sortOldestDue(currentLang)
                            com.example.feature.customers.CustomerSortOption.AREA -> AppStrings.sortByArea(currentLang)
                            com.example.feature.customers.CustomerSortOption.NAME -> AppStrings.sortByName(currentLang)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isSortActive = selectedSortOption != com.example.feature.customers.CustomerSortOption.RECENT
                            Surface(
                                onClick = {
                                    AppHaptics.selection(view)
                                    val currentIdx = cycleSortOptions.indexOf(selectedSortOption)
                                    val nextOpt = cycleSortOptions[(currentIdx + 1) % cycleSortOptions.size]
                                    selectedSortOptionName = nextOpt.name
                                    sortFeedbackCounter++
                                },
                                shape = CircleShape,
                                color = if (isSortActive) accentGreenLight else unselectedChipBg,
                                border = BorderStroke(
                                    0.5.dp,
                                    if (isSortActive) accentGreen.copy(alpha = 0.45f)
                                    else restingCardBorderColor(isDark)
                                ),
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("customer_sort_cycle_button")
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AnimatedContent(
                                        targetState = selectedSortOption,
                                        transitionSpec = {
                                            (fadeIn(animationSpec = tween(180)) + scaleIn(
                                                initialScale = 0.76f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )).togetherWith(
                                                fadeOut(animationSpec = tween(140)) + scaleOut(targetScale = 0.76f)
                                            )
                                        },
                                        contentAlignment = Alignment.Center,
                                        label = "customerSortIconTransition"
                                    ) { sortOpt ->
                                        val sortIcon = when (sortOpt) {
                                            com.example.feature.customers.CustomerSortOption.RECENT -> Icons.Outlined.Schedule
                                            com.example.feature.customers.CustomerSortOption.HIGHEST_DUE -> Icons.Outlined.North
                                            com.example.feature.customers.CustomerSortOption.OLDEST_DUE -> Icons.Outlined.History
                                            com.example.feature.customers.CustomerSortOption.AREA -> Icons.Outlined.Place
                                            com.example.feature.customers.CustomerSortOption.NAME -> Icons.Outlined.SortByAlpha
                                        }
                                        Icon(
                                            imageVector = sortIcon,
                                            contentDescription = AppStrings.sortCustomersActionDesc(activeSortLabel, currentLang),
                                            tint = if (sortOpt != com.example.feature.customers.CustomerSortOption.RECENT) accentGreenStrong else textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = showSortFeedbackLabel,
                                enter = fadeIn(tween(160)) + expandHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ),
                                exit = fadeOut(tween(160)) + shrinkHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            ) {
                                TintedBadge(
                                    text = AppStrings.sortedByLabel(activeSortLabel, currentLang),
                                    tone = BadgeTone.Primary,
                                    modifier = Modifier.testTag("customer_sort_feedback_pill")
                                )
                            }

                            if (availableAreas.isNotEmpty()) {
                                androidx.compose.foundation.lazy.LazyRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    items(
                                        items = availableAreas,
                                        key = { areaName -> "area_$areaName" },
                                        contentType = { "area_chip" }
                                    ) { areaName ->
                                        val isAreaSelected = selectedAreaFilter.equals(areaName, ignoreCase = true)
                                        Surface(
                                            onClick = {
                                                AppHaptics.light(view)
                                                selectedAreaFilter = if (isAreaSelected) "ALL" else areaName
                                            },
                                            shape = AppShapes.Small,
                                            color = if (isAreaSelected) accentGreenLight else unselectedChipBg,
                                            border = BorderStroke(
                                                0.5.dp,
                                                if (isAreaSelected) accentGreen.copy(alpha = 0.45f) else restingCardBorderColor(isDark)
                                            )
                                        ) {
                                            Text(
                                                text = "📍 $areaName",
                                                fontSize = 10.5.sp,
                                                fontWeight = if (isAreaSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (isAreaSelected) accentGreenStrong else textSecondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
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
        if (viewMode == "DATE_WISE") {
            // ============================================================
            // 2) DATE-WISE VIEW MODE CONTENT
            // ============================================================
            val dateLabel = formatDateHeaderLabel(selectedDateTimestamp)
            val isFuture = selectedDateTimestamp > (System.currentTimeMillis() + 86400000L)

            val dateTransactions = remember(selectedDateTimestamp, state.allTransactions, localCustomerQuery, customerMap) {
                state.allTransactions
                    .filter { isSameCalendarDay(it.date, selectedDateTimestamp) }
                    .filter { txn ->
                        if (localCustomerQuery.isBlank()) true
                        else {
                            val cName = customerMap[txn.customerId] ?: ""
                            cName.contains(localCustomerQuery, ignoreCase = true) ||
                            txn.description.contains(localCustomerQuery, ignoreCase = true) ||
                            txn.invoiceRef.contains(localCustomerQuery, ignoreCase = true)
                        }
                    }
                    .sortedByDescending { it.date }
            }

            val dailyTotalSum = remember(dateTransactions) {
                dateTransactions.sumOf { txn ->
                    if (txn.type == TransactionType.GAVE_CREDIT.name || txn.type == TransactionType.INVOICE_BILL.name) {
                        txn.amount
                    } else {
                        -txn.amount
                    }
                }
            }

            val reducedMotion = LocalReducedMotion.current
            val showDateSkeleton = rememberDelayedSkeletonVisible(
                isLoading = (state.syncState.status == SyncStatus.SYNCING || state.isCheckingAuth) &&
                    state.allTransactions.isEmpty() &&
                    localCustomerQuery.isBlank()
            )

            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = dateListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(pullToRevealConnection)
                        .padding(horizontal = Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    contentPadding = PaddingValues(top = topContentPadding + Spacing.sm, bottom = 150.dp)
                ) {
                    item(key = "date_wise_selector_header", contentType = "date_selector_header") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Header Date Selector Card
                            Surface(
                                shape = AppShapes.Large,
                                color = MaterialTheme.colorScheme.surface,
                                border = restingCardBorder(isDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Previous Day Chevron
                                    IconButton(
                                        onClick = {
                                            AppHaptics.selection(view)
                                            selectedDateTimestamp = shiftCalendarDay(selectedDateTimestamp, -1)
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ChevronLeft,
                                            contentDescription = "Previous Day",
                                            tint = textSecondary
                                        )
                                    }

                                    // Center Date Label + Calendar Icon (Tapping launches Android Native DatePickerDialog)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .clip(AppShapes.Medium)
                                            .clickable {
                                                launchNativeDatePicker(context, selectedDateTimestamp) { chosenTs ->
                                                    AppHaptics.selection(view)
                                                    selectedDateTimestamp = chosenTs
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarToday,
                                            contentDescription = "Pick Date",
                                            tint = accentGreenStrong,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = dateLabel,
                                            style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textPrimary
                                        )
                                    }

                                    // Next Day Chevron
                                    IconButton(
                                        onClick = {
                                            AppHaptics.selection(view)
                                            selectedDateTimestamp = shiftCalendarDay(selectedDateTimestamp, +1)
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ChevronRight,
                                            contentDescription = "Next Day",
                                            tint = textSecondary
                                        )
                                    }
                                }
                            }

                            // Daily Summary Chip Bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${dateTransactions.size} entries",
                                    style = AmountTextStyle,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textSecondary
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isFuture) {
                                        TintedBadge(
                                            text = "Future date",
                                            tone = BadgeTone.Neutral
                                        )
                                    }

                                    // Daily Running Total Chip
                                    TintedBadge(
                                        text = "Total: ${Formatters.formatCurrency(Math.abs(dailyTotalSum), state.currencySymbol)} ${if (dailyTotalSum >= 0) "(Net Due)" else "(Recd)"}",
                                        tone = BadgeTone.Primary,
                                        tabularDigits = true
                                    )
                                }
                            }
                        }
                    }

                    if (showDateSkeleton) {
                        item(key = "date_wise_skeleton", contentType = "skeleton") {
                            DateWiseListSkeleton(count = 5)
                        }
                    } else if (dateTransactions.isEmpty()) {
                        item(key = "date_wise_empty_state", contentType = "empty_state") {
                            val hasQuery = localCustomerQuery.isNotBlank()
                            PremiumEmptyState(
                                type = if (hasQuery) EmptyStateType.SEARCH else EmptyStateType.DATE_ENTRIES,
                                title = if (hasQuery) {
                                    AppStrings.noResultsForQuery(localCustomerQuery.trim(), currentLang)
                                } else {
                                    AppStrings.noDateEntriesTitle(dateLabel, currentLang)
                                },
                                subtitle = if (hasQuery) {
                                    AppStrings.noResultsSubtitle(currentLang)
                                } else {
                                    AppStrings.noDateEntriesSubtitle(currentLang)
                                },
                                actionLabel = if (hasQuery) {
                                    AppStrings.clearFilters(currentLang)
                                } else {
                                    AppStrings.addEntryForDateAction(dateLabel, currentLang)
                                },
                                onActionClick = {
                                    if (hasQuery) {
                                        localCustomerQuery = ""
                                        onSearchQueryChange("")
                                    } else {
                                        onAddEntryForDateClick?.invoke(selectedDateTimestamp) ?: onAddCustomerClick()
                                    }
                                },
                                actionTestTag = if (hasQuery) "date_wise_clear_filters_button" else "date_wise_add_entry_button",
                                modifier = Modifier.padding(top = Spacing.lg)
                            )
                        }
                    } else {
                        items(
                            items = dateTransactions,
                            key = { it.id },
                            contentType = { txn ->
                                if (txn.type == TransactionType.GAVE_CREDIT.name || txn.type == TransactionType.INVOICE_BILL.name) {
                                    "date_txn_credit"
                                } else {
                                    "date_txn_payment"
                                }
                            }
                        ) { txn ->
                            val custName = customerMap[txn.customerId] ?: "Customer"
                            val isCredit = txn.type == TransactionType.GAVE_CREDIT.name || txn.type == TransactionType.INVOICE_BILL.name
                            val formattedTime = remember(txn.date) { formatTimeLabel(txn.date) }
                            val formattedAmount = remember(txn.amount, state.currencySymbol) {
                                Formatters.formatCurrency(txn.amount, state.currencySymbol)
                            }
                            val subtitleMeta = remember(txn.description, txn.invoiceRef) {
                                listOfNotNull(
                                    txn.description.takeIf { it.isNotBlank() },
                                    txn.invoiceRef.takeIf { it.isNotBlank() }?.let { "#$it" }
                                ).joinToString(" • ")
                            }

                            val dateRowInteraction = remember(txn.id) { MutableInteractionSource() }
                            Surface(
                                shape = AppShapes.Large,
                                color = MaterialTheme.colorScheme.surface,
                                border = restingCardBorder(isDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(
                                        fadeInSpec = AppMotion.fadeInSpec(reducedMotion),
                                        fadeOutSpec = AppMotion.fadeOutSpec(reducedMotion),
                                        placementSpec = AppMotion.standardIntOffsetSpec(reducedMotion)
                                    )
                                    .defaultMinSize(minHeight = 74.dp)
                                    .cardPressScale(interactionSource = dateRowInteraction)
                                    .clip(AppShapes.Large)
                                    .clickable(
                                        interactionSource = dateRowInteraction,
                                        indication = null
                                    ) { onSelectCustomer(txn.customerId) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(if (isCredit) ledgerColors.debitContainer else ledgerColors.creditContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isCredit) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                                                contentDescription = null,
                                                tint = if (isCredit) ledgerColors.debitStrong else ledgerColors.creditStrong,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = custName,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = formattedTime,
                                                    style = AmountTextStyle.copy(fontSize = 12.sp),
                                                    color = textSecondary
                                                )

                                                if (txn.paymentMethod.isNotBlank()) {
                                                    TintedBadge(
                                                        text = txn.paymentMethod,
                                                        tone = BadgeTone.Neutral,
                                                        compact = true
                                                    )
                                                }
                                            }

                                            if (subtitleMeta.isNotBlank()) {
                                                Text(
                                                    text = subtitleMeta,
                                                    fontSize = 11.sp,
                                                    color = textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.wrapContentWidth(Alignment.End)
                                    ) {
                                        Text(
                                            text = formattedAmount,
                                            style = AmountTextStyle.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                textAlign = TextAlign.End
                                            ),
                                            color = if (isCredit) ledgerColors.debitStrong else ledgerColors.creditStrong
                                        )

                                        Text(
                                            text = if (isCredit) AppStrings.saleOnCredit(currentLang) else AppStrings.paymentReceived(currentLang),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.End,
                                            color = if (isCredit) ledgerColors.debitStrong else ledgerColors.creditStrong
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ScrollEdgeShadow(
                    isScrolled = canScrollBackDate,
                    isTop = true,
                    shadowHeight = 16.dp,
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                ScrollEdgeShadow(
                    isScrolled = true,
                    isTop = false,
                    shadowHeight = 24.dp,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                IosScrollbarPill(
                    listState = dateListState,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        } else {
            // ============================================================
            // STANDARD ALL CUSTOMERS LIST VIEW
            // ============================================================
            val reducedMotion = LocalReducedMotion.current
            val showCustomerSkeleton = rememberDelayedSkeletonVisible(
                isLoading = (state.syncState.status == SyncStatus.SYNCING || state.isCheckingAuth) &&
                    state.customers.isEmpty() &&
                    localCustomerQuery.isBlank()
            )
            val customerContentPhase = when {
                showCustomerSkeleton -> "skeleton"
                displayedCustomers.isEmpty() -> "empty"
                else -> "list"
            }

            Crossfade(
                targetState = customerContentPhase,
                animationSpec = AppMotion.fadeInSpec(reducedMotion, AppMotion.FADE_IN_MS),
                label = "customers_list_crossfade",
                modifier = Modifier.fillMaxSize()
            ) { phase ->
                when (phase) {
                    "skeleton" -> {
                        CustomerListSkeleton(
                            count = 6,
                            modifier = Modifier.padding(top = topContentPadding)
                        )
                    }
                    "empty" -> {
                        val hasQuery = localCustomerQuery.isNotBlank() || state.customerSearchQuery.isNotBlank()
                        val activeQuery = localCustomerQuery.ifBlank { state.customerSearchQuery }.trim()
                        val hasFilters = state.customerFilter != "ALL" || selectedAreaFilter != "ALL"
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topContentPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                hasQuery -> PremiumEmptyState(
                                    type = EmptyStateType.SEARCH,
                                    title = AppStrings.noResultsForQuery(activeQuery, currentLang),
                                    subtitle = AppStrings.noResultsSubtitle(currentLang),
                                    actionLabel = AppStrings.clearFilters(currentLang),
                                    onActionClick = {
                                        localCustomerQuery = ""
                                        onSearchQueryChange("")
                                        if (hasFilters) {
                                            selectedAreaFilter = "ALL"
                                            onFilterChange("ALL")
                                        }
                                    },
                                    actionTestTag = "customers_clear_search_button"
                                )
                                hasFilters -> PremiumEmptyState(
                                    type = EmptyStateType.FILTER,
                                    title = AppStrings.noMatchesTitle(currentLang),
                                    subtitle = AppStrings.noMatchesSubtitle(currentLang),
                                    actionLabel = AppStrings.clearFilters(currentLang),
                                    onActionClick = {
                                        selectedAreaFilter = "ALL"
                                        onFilterChange("ALL")
                                    },
                                    actionTestTag = "customers_clear_filters_button"
                                )
                                else -> PremiumEmptyState(
                                    type = EmptyStateType.CUSTOMERS,
                                    title = AppStrings.noCustomersTitle(currentLang),
                                    subtitle = AppStrings.noCustomersSubtitle(currentLang),
                                    actionLabel = AppStrings.addCustomerAction(currentLang),
                                    onActionClick = onAddCustomerClick,
                                    actionTestTag = "customers_empty_add_button"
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
                                modifier = Modifier
                                    .fillMaxSize()
                                    .nestedScroll(pullToRevealConnection)
                                    .padding(horizontal = Spacing.lg),
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                                contentPadding = PaddingValues(top = topContentPadding + Spacing.sm, bottom = 150.dp)
                            ) {
                                items(
                                    items = displayedCustomers,
                                    key = { it.customer.id },
                                    contentType = { item ->
                                        when {
                                            item.netBalance > 0.0 -> "customer_owed"
                                            item.netBalance < 0.0 -> "customer_advance"
                                            else -> "customer_settled"
                                        }
                                    }
                                ) { item ->
                                    val isSelected = selectedIds.contains(item.customer.id)
                                    val isPinned = state.pinnedCustomerIds.contains(item.customer.id)

                                    SwipeRevealRow(
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = AppMotion.fadeInSpec(reducedMotion),
                                            fadeOutSpec = AppMotion.fadeOutSpec(reducedMotion),
                                            placementSpec = AppMotion.standardIntOffsetSpec(reducedMotion)
                                        ),
                                        onDelete = {
                                            deletingSingleCustomer = item
                                        },
                                        onEdit = {
                                            onSelectCustomer(item.customer.id)
                                        },
                                onRemind = if (item.netBalance > 0.0) {
                                    {
                                        val amountFormatted = Formatters.formatCurrency(Math.abs(item.netBalance), state.currencySymbol)
                                        val bizName = state.businessName.ifBlank { "Our Store" }
                                        val upiPart = if (state.upiId.isNotBlank()) "\nUPI ID: ${state.upiId}" else ""
                                        val msg = "Hello ${item.customer.name}, a friendly reminder from *$bizName* that your pending balance is *$amountFormatted*.$upiPart\nThank you!"
                                        val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(android.content.Intent.EXTRA_TEXT, msg)
                                        }
                                        context.startActivity(android.content.Intent.createChooser(sendIntent, "Send Payment Reminder"))
                                    }
                                } else null,
                                onPin = {
                                    onTogglePinCustomer(item.customer.id)
                                },
                                isPinned = isPinned,
                                onQuickSale = if (onQuickEntryForCustomer != null) {
                                    { onQuickEntryForCustomer(item.customer.id, TransactionType.GAVE_CREDIT.name) }
                                } else null,
                                onQuickDeposit = if (onQuickEntryForCustomer != null) {
                                    { onQuickEntryForCustomer(item.customer.id, TransactionType.GOT_PAYMENT.name) }
                                } else null
                            ) {
                                CustomerCardItem(
                                    item = item,
                                    currencySymbol = state.currencySymbol,
                                    isSelected = isSelected,
                                    isPinned = isPinned,
                                    onClick = {
                                        if (isSelectionMode) {
                                            AppHaptics.selection(view)
                                            selectedIds = if (isSelected) selectedIds - item.customer.id else selectedIds + item.customer.id
                                        } else {
                                            onSelectCustomer(item.customer.id)
                                        }
                                    },
                                    onLongClick = {
                                        AppHaptics.medium(view)
                                        selectedIds = if (isSelected) selectedIds - item.customer.id else selectedIds + item.customer.id
                                    },
                                    onTogglePin = { onTogglePinCustomer(item.customer.id) },
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope
                                )
                            }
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
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun CustomerCardItem(
    item: CustomerWithBalance,
    currencySymbol: String,
    isSelected: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTogglePin: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val cust = item.customer
    val net = item.netBalance
    val isOwed = net > 0
    val isDark = isAppInDarkTheme()
    val ledgerColors = LocalLedgerColors.current
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val currentLang = LocalAppLanguage.current

    val (avatarBg, avatarFg) = remember(cust.name, isDark) {
        com.example.feature.customers.CustomersViewModel.avatarColorsForName(cust.name, isDark)
    }
    val avatarInitial = remember(cust.name) {
        cust.name.trim().take(1).uppercase().ifBlank { "C" }
    }
    val ageDays = remember(item.oldestDueDate, item.lastTransactionDate, item.netBalance) {
        com.example.feature.customers.CustomersViewModel.computeAgeingDays(item)
    }
    val isOverdue = isOwed && ageDays >= 30
    val metaParts = remember(cust.businessName, cust.phone, item.lastTransactionDate, isOverdue) {
        val lastActivityText = Formatters.formatRelativeDateOrAge(item.lastTransactionDate ?: 0L)
        buildList {
            cust.businessName.takeIf { it.isNotBlank() }?.let { add(it) }
            cust.phone.takeIf { it.isNotBlank() }?.let { add(it) }
            if (!isOverdue && lastActivityText.isNotBlank()) add(lastActivityText)
        }.joinToString(" • ")
    }

    val cardSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "customer_card_${cust.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ -> spring(dampingRatio = 0.82f, stiffness = 380f) }
            )
        }
    } else Modifier

    val avatarSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                state = rememberSharedContentState(key = "customer_avatar_${cust.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ -> spring(dampingRatio = 0.82f, stiffness = 380f) }
            )
        }
    } else Modifier

    val nameSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "customer_name_${cust.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ -> spring(dampingRatio = 0.82f, stiffness = 380f) }
            )
        }
    } else Modifier

    val balanceSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "customer_balance_${cust.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ -> spring(dampingRatio = 0.82f, stiffness = 380f) }
            )
        }
    } else Modifier

    val cardInteractionSource = remember(cust.id) { MutableInteractionSource() }
    Surface(
        shape = AppShapes.Large,
        color = if (isSelected) {
            ledgerColors.creditContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else restingCardBorder(isDark),
        modifier = cardSharedModifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 74.dp)
            .cardPressScale(interactionSource = cardInteractionSource)
            .clip(AppShapes.Large)
            .combinedClickable(
                interactionSource = cardInteractionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left block: Avatar (44dp) + Name (truncated) + Subtitle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                // Deterministic multi-color 44dp Avatar Circle (#5)
                Surface(
                    shape = CircleShape,
                    color = avatarBg,
                    border = BorderStroke(0.5.dp, avatarFg.copy(alpha = 0.25f)),
                    modifier = avatarSharedModifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = avatarInitial,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = avatarFg
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = cust.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = nameSharedModifier.weight(1f, fill = false)
                        )

                        if (cust.area.isNotBlank()) {
                            TintedBadge(
                                text = cust.area,
                                tone = BadgeTone.Primary,
                                compact = true
                            )
                        }

                        if (isPinned) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isOverdue) {
                            TintedBadge(
                                text = "Overdue ${ageDays}d",
                                tone = BadgeTone.Debit,
                                tabularDigits = true,
                                compact = true
                            )
                        }
                        if (metaParts.isNotBlank()) {
                            Text(
                                text = metaParts,
                                style = AmountTextStyle.copy(fontSize = 12.sp),
                                color = textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Right block: Right-aligned Amount & Status with tabular numbers
            // Consistent Money Color (#2): Positive Receivable = Green (creditStrong), Negative Payable = Red (debitStrong)
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.wrapContentWidth(Alignment.End)
            ) {
                val balanceColor = when {
                    net == 0.0 -> textSecondary
                    isOwed -> ledgerColors.creditStrong
                    else -> ledgerColors.debitStrong
                }
                val formattedNet = remember(net, currencySymbol) {
                    Formatters.formatCurrency(Math.abs(net), currencySymbol)
                }
                Text(
                    text = formattedNet,
                    style = AmountTextStyle.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.End
                    ),
                    color = balanceColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = balanceSharedModifier
                )

                Text(
                    text = if (net == 0.0) "Settled" else (if (isOwed) AppStrings.youWillGet(currentLang) else AppStrings.youWillGive(currentLang)),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                    color = balanceColor
                )
            }
        }
    }
}
