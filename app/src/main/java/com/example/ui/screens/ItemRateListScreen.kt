package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.components.cardPressScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import com.example.data.AppPreferencesManager
import com.example.data.RateVariant
import com.example.ui.components.IosCollapsingHeaderContainer
import com.example.ui.components.IosScrollbarPill
import com.example.ui.components.rememberIosCollapseProgress
import com.example.ui.components.FluentPriceHistoryChart
import com.example.ui.components.rememberIsolatedNestedScrollConnection
import com.example.ui.components.CategoryIconPickerDialog
import com.example.ui.components.VectorIconRegistry
import com.example.ui.components.VectorIconView
import com.example.ui.i18n.AppStrings
import com.example.ui.components.ItemRateSkeletonList
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import com.example.sync.SyncStatus
import com.example.ui.components.AnimatedPillSearchBar
import com.example.ui.components.AnimatedRollingText
import com.example.ui.components.AppMotion
import com.example.ui.components.CloudSyncStatusBadge
import com.example.ui.components.ConfirmActionSheet
import com.example.ui.components.EmptyStateType
import com.example.ui.components.IOSPullToRefreshBox
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.PremiumEmptyState
import com.example.ui.components.ScrollEdgeShadow
import com.example.ui.components.rememberCanScrollBack
import com.example.ui.components.rememberDelayedSkeletonVisible
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.RateItemEntity
import com.example.data.Money
import com.example.data.MoneyMath
import com.example.ui.Formatters
import com.example.ui.LedgerUiState
import com.example.ui.LedgerViewModel
import com.example.ui.theme.*
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import com.example.ui.AppHaptics
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class PricePoint(
    val date: Long,
    val buyRate: Double,
    val sellPrice: Double,
    val sellPriceStr: String = "",
    val qty: Double? = null
) {
    fun getDisplaySellPrice(): String {
        val cleanStr = if (sellPriceStr.isNotBlank()) sellPriceStr.substringBefore(" (").trim() else String.format("%.2f", sellPrice)
        return cleanStr
    }
}

fun parsePriceHistory(json: String): List<PricePoint> {
    if (json.isBlank()) return emptyList()
    android.os.Trace.beginSection("parsePriceHistory")
    val list = mutableListOf<PricePoint>()
    try {
        val array = JSONArray(json)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val parsedQty = if (obj.has("qty") && !obj.isNull("qty")) {
                obj.optDouble("qty", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
            } else {
                null
            }
            list.add(
                PricePoint(
                    date = obj.optLong("date", System.currentTimeMillis()),
                    buyRate = obj.optDouble("buyRate", 0.0),
                    sellPrice = obj.optDouble("sellPrice", 0.0),
                    sellPriceStr = obj.optString("sellPriceStr", ""),
                    qty = parsedQty
                )
            )
        }
    } catch (e: Exception) {
        // Fallback
    } finally {
        android.os.Trace.endSection()
    }
    // Deduplicate incoming price points by price and timestamp window (3-second bucket)
    return list.distinctBy { "${it.buyRate}_${it.sellPrice}_${it.date / 3000}" }.sortedByDescending { it.date }
}

fun encodePriceHistory(list: List<PricePoint>): String {
    android.os.Trace.beginSection("encodePriceHistory")
    return try {
        val array = JSONArray()
        list.forEach { p ->
            val obj = JSONObject()
            obj.put("date", p.date)
            obj.put("buyRate", p.buyRate)
            obj.put("sellPrice", p.sellPrice)
            obj.put("sellPriceStr", p.sellPriceStr)
            if (p.qty != null && p.qty.isFinite() && p.qty > 0.0) {
                obj.put("qty", p.qty)
            }
            array.put(obj)
        }
        array.toString()
    } finally {
        android.os.Trace.endSection()
    }
}

private data class PinUndoBannerState(
    val message: String,
    val previousPinnedIds: List<String>,
    val timestamp: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ItemRateListScreen(
    state: LedgerUiState,
    viewModel: LedgerViewModel,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onOpenNotes: () -> Unit = {},
    onSelectionModeChange: (Boolean) -> Unit = {},
    onCreateInvoiceFromItems: (List<com.example.data.RateItemEntity>) -> Unit = {},
    onCreateInvoiceWithCartItems: (List<com.example.data.InvoiceItem>) -> Unit = {}
) {
    var showAddEditSheet by remember { mutableStateOf(false) }
    var itemToEdit by remember { mutableStateOf<RateItemEntity?>(null) }
    var historyItem by remember { mutableStateOf<RateItemEntity?>(null) }
    var selectedVariantIdForHistory by remember { mutableStateOf<String?>(null) }
    var itemForRateUpdate by remember { mutableStateOf<RateItemEntity?>(null) }

    // Multi-select / Mass Delete state & Quick-Bill Counter Cart state
    var selectedItemIds by remember { mutableStateOf(setOf<String>()) }
    var cartItemsMap by remember { mutableStateOf<Map<String, com.example.data.InvoiceItem>>(emptyMap()) }
    var isCompactView by rememberSaveable { mutableStateOf(false) }
    var isCounterMode by rememberSaveable { mutableStateOf(false) }
    val isSelectionMode = selectedItemIds.isNotEmpty()
    val hasActiveCart = isSelectionMode || cartItemsMap.isNotEmpty()
    var showConfirmMassDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(hasActiveCart) {
        onSelectionModeChange(hasActiveCart)
    }

    // Inline Category creation and Edit states
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var categoryToEdit by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val canScrollBack = rememberCanScrollBack(listState)
    val collapseProgress = rememberIosCollapseProgress(listState)
    var isSearchActive by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val categoryRowState = rememberLazyListState()
    var isCategoryPillsVisible by rememberSaveable { mutableStateOf(false) }

    val view = LocalView.current

    // Pinned section states
    val pinnedOrderList = state.pinnedRateItemIds
    val pinnedSet = remember(pinnedOrderList) { pinnedOrderList.toSet() }
    val isPinnedSectionCollapsed = state.isPinnedItemsCollapsed
    var isPinnedShowAllExpanded by rememberSaveable { mutableStateOf(false) }
    var isPinnedReorderMode by rememberSaveable { mutableStateOf(false) }
    var showPinnedHeaderMenu by remember { mutableStateOf(false) }
    var pinUndoBanner by remember { mutableStateOf<PinUndoBannerState?>(null) }

    LaunchedEffect(pinUndoBanner?.timestamp) {
        if (pinUndoBanner != null) {
            delay(4500)
            pinUndoBanner = null
        }
    }

    LaunchedEffect(pinnedOrderList.isEmpty()) {
        if (pinnedOrderList.isEmpty()) {
            isPinnedReorderMode = false
        }
    }

    val triggerPinWithUndo: (idsToPin: Collection<String>) -> Unit = { idsToPin ->
        val beforeIds = state.pinnedRateItemIds
        val newlyPinnedCount = idsToPin.count { it !in pinnedSet }.coerceAtLeast(idsToPin.size)
        AppHaptics.light(view)
        viewModel.pinRateItems(idsToPin)
        pinUndoBanner = PinUndoBannerState(
            message = AppStrings.itemsPinnedMessage(newlyPinnedCount, state.selectedLanguage),
            previousPinnedIds = beforeIds
        )
    }

    val triggerUnpinWithUndo: (idsToUnpin: Collection<String>) -> Unit = { idsToUnpin ->
        val beforeIds = state.pinnedRateItemIds
        val unpinnedCount = idsToUnpin.count { it in pinnedSet }.coerceAtLeast(idsToUnpin.size)
        AppHaptics.light(view)
        viewModel.unpinRateItems(idsToUnpin)
        pinUndoBanner = PinUndoBannerState(
            message = AppStrings.itemsUnpinnedMessage(unpinnedCount, state.selectedLanguage),
            previousPinnedIds = beforeIds
        )
    }

    val pullToRevealConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 15f && listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                    if (!isCategoryPillsVisible) {
                        isCategoryPillsVisible = true
                    }
                }
                return Offset.Zero
            }
        }
    }

    // Auto-open item if requested from Homescreen Widget
    LaunchedEffect(state.targetRateItemIdToOpen) {
        val targetId = state.targetRateItemIdToOpen
        if (!targetId.isNullOrBlank()) {
            val found = state.rateItems.find { it.id == targetId }
            if (found != null) {
                itemToEdit = found
                showAddEditSheet = true
                viewModel.clearTargetRateItemId()
            }
        }
    }

    var localRateQuery by remember { mutableStateOf(state.rateSearchQuery) }
    LaunchedEffect(state.rateSearchQuery) {
        if (state.rateSearchQuery != localRateQuery) {
            localRateQuery = state.rateSearchQuery
        }
    }

    IosCollapsingHeaderContainer(
        title = AppStrings.navItems(state.selectedLanguage),
        collapseProgress = collapseProgress,
        isSearchActive = isSearchActive || localRateQuery.isNotBlank(),
        isSelectionMode = isSelectionMode,
        titleHorizontalPadding = 96.dp,
        modifier = modifier,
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
                    onTriggerSync = { viewModel.triggerCloudSync() },
                    onOpenSettings = onOpenSettings
                )
            }
        },
        selectionTopBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { selectedItemIds = emptySet() }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear Selection",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${selectedItemIds.size} Selected",
                                style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                            val selectLedgerColors = LocalLedgerColors.current
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Pin / Unpin button in Select Mode Header
                                // If any selected item is not pinned -> Pin all selected items
                                // If all selected items are already pinned -> Unpin all selected items
                                val anySelectedUnpinned = selectedItemIds.any { it !in pinnedSet }
                                val pinActionLabel = if (anySelectedUnpinned) {
                                    AppStrings.pin(state.selectedLanguage)
                                } else {
                                    AppStrings.unpin(state.selectedLanguage)
                                }
                                Surface(
                                    onClick = {
                                        val ids = selectedItemIds.toList()
                                        if (anySelectedUnpinned) {
                                            triggerPinWithUndo(ids)
                                        } else {
                                            triggerUnpinWithUndo(ids)
                                        }
                                        selectedItemIds = emptySet()
                                    },
                                    shape = AppShapes.Large,
                                    color = if (anySelectedUnpinned) {
                                        selectLedgerColors.creditContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = BorderStroke(
                                        0.5.dp,
                                        if (anySelectedUnpinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("select_mode_pin_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PushPin,
                                            contentDescription = pinActionLabel,
                                            tint = if (anySelectedUnpinned) selectLedgerColors.creditStrong else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .graphicsLayer { rotationZ = if (anySelectedUnpinned) 35f else 0f }
                                        )
                                        Text(
                                            text = pinActionLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (anySelectedUnpinned) selectLedgerColors.creditStrong else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                val allSelected = selectedItemIds.size == state.rateItems.size && state.rateItems.isNotEmpty()
                                // Minimalist toggle icon button with SF outline style
                                IconButton(
                                    onClick = {
                                        if (allSelected) {
                                            selectedItemIds = emptySet()
                                        } else {
                                            selectedItemIds = state.rateItems.map { it.id }.toSet()
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (allSelected) Icons.Outlined.CheckCircle else Icons.Outlined.SelectAll,
                                        contentDescription = if (allSelected) "Deselect All" else "Select All",
                                        tint = if (allSelected) selectLedgerColors.creditStrong else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // Delete action: neutral gray outline icon by default
                                IconButton(
                                    onClick = {
                                        AppHaptics.warning(view)
                                        showConfirmMassDeleteDialog = true
                                    }
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "Delete Selected Items",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        HairlineDivider()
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            AnimatedPillSearchBar(
                                query = localRateQuery,
                                onQueryChange = { newQuery ->
                                    localRateQuery = newQuery
                                    viewModel.setRateSearchQuery(newQuery)
                                },
                                onSearchActiveChange = { isSearchActive = it },
                                placeholderSequence = listOf(
                                    "Search items...",
                                    "Search Pulses",
                                    "Search Rice & Grains",
                                    "Search Dry Fruit",
                                    "Search Oils & Ghee"
                                ),
                                testTag = "rate_item_search_input"
                            )
                        }

                        // Cart Mode Toggle Button (+ / - Quantity Stepper)
                        val isControlsDark = isAppInDarkTheme()
                        val controlsLedgerColors = LocalLedgerColors.current
                        val isCartModeActive = isCounterMode || cartItemsMap.isNotEmpty()
                        Surface(
                            onClick = {
                                isCounterMode = !isCounterMode
                                isCompactView = false
                            },
                            shape = AppShapes.Medium,
                            color = if (isCartModeActive)
                                controlsLedgerColors.creditContainer
                            else
                                MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                0.5.dp,
                                if (isCartModeActive)
                                    MaterialTheme.colorScheme.primary
                                else
                                    restingCardBorderColor(isControlsDark)
                            ),
                            shadowElevation = CardElevations.Resting,
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("rate_cart_mode_toggle")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ShoppingCart,
                                    contentDescription = "Cart",
                                    tint = if (isCartModeActive)
                                        controlsLedgerColors.creditStrong
                                    else
                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Cart",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCartModeActive) controlsLedgerColors.creditStrong else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Category Filter Toggle Button with label (#6)
                        val isFilterActive = isCategoryPillsVisible || state.selectedRateCategory != "ALL"
                        Surface(
                            onClick = { isCategoryPillsVisible = !isCategoryPillsVisible },
                            shape = AppShapes.Medium,
                            color = if (isFilterActive)
                                controlsLedgerColors.creditContainer
                            else
                                MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                0.5.dp,
                                if (isFilterActive)
                                    MaterialTheme.colorScheme.primary
                                else
                                    restingCardBorderColor(isControlsDark)
                            ),
                            shadowElevation = CardElevations.Resting,
                            modifier = Modifier.height(44.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isCategoryPillsVisible) Icons.Outlined.FilterListOff else Icons.Outlined.FilterList,
                                    contentDescription = "Filter items by category",
                                    tint = if (isFilterActive)
                                        controlsLedgerColors.creditStrong
                                    else
                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Filter",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isFilterActive) controlsLedgerColors.creditStrong else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // iOS-Style Continuous Segmented Category Track with Animated Sliding Pill & Edge Fade-out Gradient Mask
                    AnimatedVisibility(
                        visible = isCategoryPillsVisible,
                        enter = expandVertically(animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(animationSpec = tween(200)),
                        exit = shrinkVertically(animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) + fadeOut(animationSpec = tween(180))
                    ) {
                        val isDark = isAppInDarkTheme()
                        val trackLedgerColors = LocalLedgerColors.current
                        val edgeFadeColor = MaterialTheme.colorScheme.surfaceVariant

                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = AppShapes.XLarge,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = restingCardBorder(isDark),
                                shadowElevation = CardElevations.Resting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    LazyRow(
                                        state = categoryRowState,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        contentPadding = PaddingValues(start = 6.dp, end = 34.dp, top = 4.dp, bottom = 4.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        itemsIndexed(
                                            items = state.rateCategories,
                                            key = { _, cat -> "cat_segment_$cat" },
                                            contentType = { _, _ -> "category_pill" }
                                        ) { index, cat ->
                                            val isSelected = cat.equals(state.selectedRateCategory, ignoreCase = true)
                                            val pillScale by animateFloatAsState(
                                                targetValue = if (isSelected) 1.02f else 1.0f,
                                                animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
                                                label = "catPillScale"
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .graphicsLayer {
                                                        scaleX = pillScale
                                                        scaleY = pillScale
                                                    }
                                                    .clip(AppShapes.Large)
                                                    .then(
                                                        if (isSelected) {
                                                            Modifier.background(
                                                                color = MaterialTheme.colorScheme.primary,
                                                                shape = AppShapes.Large
                                                            )
                                                        } else {
                                                            Modifier.background(Color.Transparent)
                                                        }
                                                    )
                                                    .combinedClickable(
                                                        onClick = {
                                                            AppHaptics.light(view)
                                                            viewModel.setRateCategoryFilter(cat)
                                                            coroutineScope.launch {
                                                                categoryRowState.animateScrollToItem((index - 1).coerceAtLeast(0))
                                                            }
                                                        },
                                                        onLongClick = {
                                                            if (cat != "ALL") {
                                                                AppHaptics.medium(view)
                                                                categoryToEdit = cat
                                                            }
                                                        }
                                                    )
                                                    .padding(horizontal = 13.dp, vertical = 6.dp)
                                                    .testTag("category_pill_$cat"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    val catIcon = if (cat == "ALL") {
                                                        Icons.Outlined.Apps
                                                    } else {
                                                        val catItem = VectorIconRegistry.findByKey(state.categoryIconMap[cat])
                                                            ?: VectorIconRegistry.inferIconForCategory(cat)
                                                        catItem.fallbackVector
                                                    }

                                                    Icon(
                                                        imageVector = if (isSelected) Icons.Filled.Check else catIcon,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp),
                                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = if (cat == "ALL") AppStrings.all(state.selectedLanguage) else cat,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    )
                                                }
                                            }
                                        }

                                        // Inline + Add Category Action Chip
                                        item(
                                            key = "add_category_chip_btn",
                                            contentType = "add_category_btn"
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(AppShapes.Large)
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .border(0.5.dp, restingCardBorderColor(isDark), AppShapes.Large)
                                                    .clickable {
                                                        showAddCategoryDialog = true
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                                    .testTag("add_category_pill_button"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.Add,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp),
                                                        tint = trackLedgerColors.creditStrong
                                                    )
                                                    Text(
                                                        text = "Add",
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = trackLedgerColors.creditStrong
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Right-edge Fade-out Gradient Mask overlay to eliminate harsh text truncation
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .fillMaxHeight()
                                            .width(34.dp)
                                            .background(
                                                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                                    colors = listOf(Color.Transparent, edgeFadeColor)
                                                )
                                            )
                                    )

                                    // Left-edge Fade-out Gradient Mask overlay when scrolled backward
                                    if (categoryRowState.canScrollBackward) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .fillMaxHeight()
                                                .width(22.dp)
                                                .background(
                                                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                                        colors = listOf(edgeFadeColor, Color.Transparent)
                                                    )
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Universal Fixed Table Header (ITEM NAME | BUY | SELL)
            Surface(
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSelectionMode) {
                        Spacer(modifier = Modifier.width(34.dp))
                    }
                    Text(
                        text = "ITEM NAME",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp
                        ).tabularNumbers(),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp,
                        modifier = Modifier.weight(1.5f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "BUY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp
                        ).tabularNumbers(),
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp,
                        modifier = Modifier.weight(0.85f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "SELL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp
                        ).tabularNumbers(),
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp,
                        modifier = Modifier.weight(1.0f)
                    )
                }
            }

            HairlineDivider()
        }
    ) { topContentPadding ->
            IOSPullToRefreshBox(
                syncState = state.syncState,
                isSignedIn = state.authUser != null,
                onTriggerSync = { viewModel.triggerCloudSync() },
                onShowStatusMessage = { msg -> viewModel.showUserMessage(msg) },
                indicatorTopPadding = topContentPadding,
                modifier = Modifier.fillMaxSize()
            ) {
            // List of Rate Items with smooth delayed skeleton, Crossfade, and calm empty states
            val listReducedMotion = LocalReducedMotion.current
            val showRateSkeleton = rememberDelayedSkeletonVisible(
                isLoading = (state.syncState.status == SyncStatus.SYNCING || state.isCheckingAuth) &&
                    state.rateItems.isEmpty() &&
                    state.rateSearchQuery.isBlank()
            )
            val rateContentPhase = when {
                showRateSkeleton -> "skeleton"
                state.rateItems.isEmpty() -> "empty"
                else -> "list"
            }

            Crossfade(
                targetState = rateContentPhase,
                animationSpec = AppMotion.fadeInSpec(listReducedMotion, AppMotion.FADE_IN_MS),
                label = "rate_items_list_crossfade",
                modifier = Modifier.fillMaxSize()
            ) { phase ->
                when (phase) {
                    "skeleton" -> {
                        ItemRateSkeletonList(
                            count = 8,
                            modifier = Modifier.padding(top = topContentPadding)
                        )
                    }
                    "empty" -> {
                        val lang = state.selectedLanguage
                        val hasQuery = state.rateSearchQuery.isNotBlank()
                        val hasCategoryFilter = state.selectedRateCategory != "ALL"
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topContentPadding)
                                .nestedScroll(pullToRevealConnection),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                hasQuery -> PremiumEmptyState(
                                    type = EmptyStateType.SEARCH,
                                    title = AppStrings.noResultsForQuery(state.rateSearchQuery.trim(), lang),
                                    subtitle = AppStrings.noResultsSubtitle(lang),
                                    actionLabel = AppStrings.clearFilters(lang),
                                    onActionClick = {
                                        viewModel.setRateSearchQuery("")
                                        if (hasCategoryFilter) viewModel.setRateCategoryFilter("ALL")
                                    },
                                    actionTestTag = "rate_items_clear_search_button"
                                )
                                hasCategoryFilter -> PremiumEmptyState(
                                    type = EmptyStateType.FILTER,
                                    title = AppStrings.noMatchesTitle(lang),
                                    subtitle = AppStrings.noMatchesSubtitle(lang),
                                    actionLabel = AppStrings.clearFilters(lang),
                                    onActionClick = { viewModel.setRateCategoryFilter("ALL") },
                                    actionTestTag = "rate_items_clear_filters_button"
                                )
                                else -> PremiumEmptyState(
                                    type = EmptyStateType.ITEMS,
                                    title = AppStrings.noItemsTitle(lang),
                                    subtitle = AppStrings.noItemsSubtitle(lang),
                                    actionLabel = AppStrings.addNewItemAction(lang),
                                    onActionClick = {
                                        itemToEdit = null
                                        showAddEditSheet = true
                                    },
                                    actionTestTag = "rate_items_empty_add_button"
                                )
                            }
                        }
                    }
                    else -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                    val cartSnapshot = remember(cartItemsMap) {
                        if (cartItemsMap.isEmpty()) VariantCartSnapshot.Empty else VariantCartSnapshot(cartItemsMap)
                    }
                    val onAdjustCartQtyStable = remember {
                        { key: String, desc: String, unitPrice: Double, delta: Double ->
                            val existing = cartItemsMap[key]
                            val nextQty = ((existing?.quantity ?: 0.0) + delta).coerceAtLeast(0.0)
                            cartItemsMap = if (nextQty <= 0.0) {
                                cartItemsMap - key
                            } else {
                                cartItemsMap + (key to com.example.data.InvoiceItem(
                                    description = desc,
                                    quantity = nextQty,
                                    unitPrice = unitPrice
                                ))
                            }
                        }
                    }

                    val itemById = remember(state.rateItems) {
                        state.rateItems.associateBy { it.id }
                    }
                    val pinnedMatchingItems = remember(state.rateItems, pinnedOrderList) {
                        pinnedOrderList.mapNotNull { itemById[it] }
                    }
                    val unpinnedMatchingItems = remember(state.rateItems, pinnedSet) {
                        state.rateItems.filter { it.id !in pinnedSet }
                    }
                    val isDarkThemeActive = isAppInDarkTheme()

                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = topContentPadding, bottom = 145.dp),
                        verticalArrangement = Arrangement.Top,
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(pullToRevealConnection)
                    ) {
                        // iOS Messages-Style Pinned Section at the very top of the list
                        if (pinnedMatchingItems.isNotEmpty()) {
                            item(
                                key = "pinned_items_section_card",
                                contentType = "pinned_section"
                            ) {
                                val cardBgColor = MaterialTheme.colorScheme.primaryContainer
                                val cardBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkThemeActive) 0.30f else 0.28f)
                                val headerAccentColor = LocalLedgerColors.current.creditStrong
                                val visiblePinnedItems = remember(
                                    pinnedMatchingItems,
                                    isPinnedSectionCollapsed,
                                    isPinnedShowAllExpanded,
                                    isPinnedReorderMode
                                ) {
                                    when {
                                        isPinnedSectionCollapsed && !isPinnedReorderMode -> emptyList()
                                        isPinnedShowAllExpanded || isPinnedReorderMode || pinnedMatchingItems.size <= 6 -> pinnedMatchingItems
                                        else -> pinnedMatchingItems.take(6)
                                    }
                                }
                                val hiddenPinnedCount = (pinnedMatchingItems.size - 6).coerceAtLeast(0)

                                Surface(
                                    shape = AppShapes.Large,
                                    color = cardBgColor,
                                    border = BorderStroke(0.5.dp, cardBorderColor),
                                    shadowElevation = CardElevations.Resting,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .animateItem(
                                            fadeInSpec = tween(220),
                                            placementSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            ),
                                            fadeOutSpec = tween(180)
                                        )
                                        .animateContentSize(
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                        .testTag("pinned_items_section_card")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        // Pinned Section Small Header: Pin icon, "Pinned", count, and 3-option menu
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = if (isPinnedSectionCollapsed && !isPinnedReorderMode) 8.dp else 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.clickable {
                                                    if (!isPinnedReorderMode) {
                                                        viewModel.setPinnedItemsCollapsed(!isPinnedSectionCollapsed)
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PushPin,
                                                    contentDescription = null,
                                                    tint = headerAccentColor,
                                                    modifier = Modifier
                                                        .size(15.dp)
                                                        .graphicsLayer { rotationZ = 35f }
                                                )
                                                Text(
                                                    text = AppStrings.pinned(state.selectedLanguage),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = headerAccentColor
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = headerAccentColor.copy(alpha = if (isDarkThemeActive) 0.22f else 0.14f)
                                                ) {
                                                    Text(
                                                        text = "${pinnedMatchingItems.size}",
                                                        style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = headerAccentColor,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                AnimatedVisibility(
                                                    visible = isPinnedReorderMode,
                                                    enter = fadeIn(tween(180)) + scaleIn(
                                                        initialScale = 0.88f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                    ),
                                                    exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.88f)
                                                ) {
                                                    Surface(
                                                        onClick = {
                                                            AppHaptics.light(view)
                                                            isPinnedReorderMode = false
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = StatusEmerald,
                                                        modifier = Modifier.testTag("pinned_reorder_done_button")
                                                    ) {
                                                        Text(
                                                            text = AppStrings.done(state.selectedLanguage),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = Color.White,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                }

                                                Box {
                                                    IconButton(
                                                        onClick = {
                                                            showPinnedHeaderMenu = true
                                                        },
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .testTag("pinned_section_menu_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.MoreHoriz,
                                                            contentDescription = "Pinned section options",
                                                            tint = headerAccentColor,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }

                                                    DropdownMenu(
                                                        expanded = showPinnedHeaderMenu,
                                                        onDismissRequest = { showPinnedHeaderMenu = false }
                                                    ) {
                                                        // Option 1: Reorder
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(
                                                                    text = if (isPinnedReorderMode) AppStrings.done(state.selectedLanguage) else AppStrings.reorder(state.selectedLanguage),
                                                                    fontWeight = FontWeight.Medium
                                                                )
                                                            },
                                                            leadingIcon = {
                                                                Icon(
                                                                    imageVector = if (isPinnedReorderMode) Icons.Default.Check else Icons.Default.DragHandle,
                                                                    contentDescription = null
                                                                )
                                                            },
                                                            onClick = {
                                                                showPinnedHeaderMenu = false
                                                                AppHaptics.light(view)
                                                                if (!isPinnedReorderMode && isPinnedSectionCollapsed) {
                                                                    viewModel.setPinnedItemsCollapsed(false)
                                                                }
                                                                isPinnedReorderMode = !isPinnedReorderMode
                                                            }
                                                        )
                                                        // Option 2: Unpin all
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(
                                                                    text = AppStrings.unpinAll(state.selectedLanguage),
                                                                    fontWeight = FontWeight.Medium
                                                                )
                                                            },
                                                            leadingIcon = {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.PushPin,
                                                                    contentDescription = null
                                                                )
                                                            },
                                                            onClick = {
                                                                showPinnedHeaderMenu = false
                                                                isPinnedReorderMode = false
                                                                val allIds = state.pinnedRateItemIds
                                                                if (allIds.isNotEmpty()) {
                                                                    triggerUnpinWithUndo(allIds)
                                                                }
                                                            }
                                                        )
                                                        // Option 3: Collapse / Expand
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(
                                                                    text = if (isPinnedSectionCollapsed) AppStrings.expand(state.selectedLanguage) else AppStrings.collapse(state.selectedLanguage),
                                                                    fontWeight = FontWeight.Medium
                                                                )
                                                            },
                                                            leadingIcon = {
                                                                Icon(
                                                                    imageVector = if (isPinnedSectionCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                                                    contentDescription = null
                                                                )
                                                            },
                                                            onClick = {
                                                                showPinnedHeaderMenu = false
                                                                if (!isPinnedSectionCollapsed) {
                                                                    isPinnedReorderMode = false
                                                                }
                                                                viewModel.setPinnedItemsCollapsed(!isPinnedSectionCollapsed)
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Pinned Items List inside the rounded light green card with iOS-style spring motion
                                        AnimatedVisibility(
                                            visible = !isPinnedSectionCollapsed || isPinnedReorderMode,
                                            enter = expandVertically(
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            ) + fadeIn(tween(190)),
                                            exit = shrinkVertically(
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            ) + fadeOut(tween(150))
                                        ) {
                                            val densityLocal = LocalDensity.current
                                            val approxRowStepPx = remember(densityLocal) { with(densityLocal) { 46.dp.toPx() } }
                                            var draggedPinnedId by remember { mutableStateOf<String?>(null) }
                                            var draggedPinnedOffsetY by remember { mutableFloatStateOf(0f) }

                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .animateContentSize(
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                    )
                                                    .padding(bottom = 6.dp)
                                            ) {
                                                visiblePinnedItems.forEachIndexed { pIndex, item ->
                                                    key(item.id) {
                                                        val isSelected = selectedItemIds.contains(item.id)
                                                        val itemCartQty = cartSnapshot.quantities[item.id]?.quantity ?: 0.0
                                                        val isLastVisible = pIndex == visiblePinnedItems.lastIndex && (hiddenPinnedCount == 0 || isPinnedReorderMode)
                                                        val isDraggingThis = draggedPinnedId == item.id

                                                        // Smooth iOS-style spring placement animation when pinned order shifts
                                                        var previousIndex by remember(item.id) { mutableIntStateOf(pIndex) }
                                                        val placementOffsetY = remember(item.id) { Animatable(0f) }
                                                        LaunchedEffect(pIndex) {
                                                            val indexDelta = previousIndex - pIndex
                                                            previousIndex = pIndex
                                                            if (indexDelta != 0 && !isDraggingThis) {
                                                                placementOffsetY.snapTo(indexDelta * approxRowStepPx)
                                                                placementOffsetY.animateTo(
                                                                    targetValue = 0f,
                                                                    animationSpec = spring(
                                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                                        stiffness = Spring.StiffnessMediumLow
                                                                    )
                                                                )
                                                            }
                                                        }

                                                        val dragScale by animateFloatAsState(
                                                            targetValue = if (isDraggingThis) 1.025f else 1.0f,
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                                stiffness = Spring.StiffnessMedium
                                                            ),
                                                            label = "pinnedDragScale"
                                                        )
                                                        val dragElevation by animateDpAsState(
                                                            targetValue = if (isDraggingThis) 8.dp else 0.dp,
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                                stiffness = Spring.StiffnessMedium
                                                            ),
                                                            label = "pinnedDragElevation"
                                                        )

                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .zIndex(if (isDraggingThis) 10f else 0f)
                                                                .graphicsLayer {
                                                                    scaleX = dragScale
                                                                    scaleY = dragScale
                                                                    translationY = if (isDraggingThis) {
                                                                        draggedPinnedOffsetY.coerceIn(-approxRowStepPx * 0.65f, approxRowStepPx * 0.65f)
                                                                    } else {
                                                                        placementOffsetY.value
                                                                    }
                                                                }
                                                                .shadow(
                                                                    elevation = dragElevation,
                                                                    shape = RoundedCornerShape(12.dp),
                                                                    clip = false
                                                                )
                                                        ) {
                                                            RateItemCard(
                                                                item = item,
                                                                rowIndex = pIndex,
                                                                currencySymbol = state.currencySymbol,
                                                                isSelected = isSelected,
                                                                isSelectionMode = isSelectionMode,
                                                                isCompactView = isCompactView,
                                                                isCounterMode = isCounterMode || cartSnapshot.quantities.isNotEmpty(),
                                                                cartQuantity = itemCartQty,
                                                                variantCartSnapshot = if (item.variants.isNotEmpty()) cartSnapshot else VariantCartSnapshot.Empty,
                                                                onAdjustCartQty = onAdjustCartQtyStable,
                                                                isPinned = true,
                                                                isInPinnedSection = true,
                                                                isReorderMode = isPinnedReorderMode,
                                                                showBottomDivider = !isLastVisible && !isDraggingThis,
                                                                onReorderDragStart = {
                                                                    draggedPinnedId = item.id
                                                                    draggedPinnedOffsetY = 0f
                                                                    AppHaptics.medium(view)
                                                                },
                                                                onReorderDragDelta = { deltaY ->
                                                                    draggedPinnedOffsetY += deltaY
                                                                },
                                                                onReorderDragEnd = {
                                                                    if (draggedPinnedId == item.id) {
                                                                        draggedPinnedId = null
                                                                        draggedPinnedOffsetY = 0f
                                                                        AppHaptics.medium(view)
                                                                    }
                                                                },
                                                                onMoveReorder = { delta ->
                                                                    val fullOrder = state.pinnedRateItemIds.toMutableList()
                                                                    val currentFullIdx = fullOrder.indexOf(item.id)
                                                                    if (currentFullIdx != -1) {
                                                                        val targetVisibleIdx = (pIndex + delta).coerceIn(0, visiblePinnedItems.lastIndex)
                                                                        if (targetVisibleIdx != pIndex) {
                                                                            val targetItemId = visiblePinnedItems[targetVisibleIdx].id
                                                                            val targetFullIdx = fullOrder.indexOf(targetItemId)
                                                                            if (targetFullIdx != -1) {
                                                                                val moved = fullOrder.removeAt(currentFullIdx)
                                                                                fullOrder.add(targetFullIdx, moved)
                                                                                draggedPinnedOffsetY = 0f
                                                                                AppHaptics.selection(view)
                                                                                viewModel.setPinnedRateItemsOrder(fullOrder)
                                                                            }
                                                                        }
                                                                    }
                                                                },
                                                                onToggleSelect = {
                                                                    selectedItemIds = if (isSelected) {
                                                                        selectedItemIds - item.id
                                                                    } else {
                                                                        selectedItemIds + item.id
                                                                    }
                                                                },
                                                                onLongClick = {
                                                                    if (!isSelectionMode && !isPinnedReorderMode) {
                                                                        selectedItemIds = setOf(item.id)
                                                                    }
                                                                },
                                                                onEdit = {
                                                                    itemToEdit = item
                                                                    showAddEditSheet = true
                                                                },
                                                                onDelete = {
                                                                    viewModel.deleteRateItem(item)
                                                                },
                                                                onViewHistory = { targetVariantId ->
                                                                    historyItem = item
                                                                    selectedVariantIdForHistory = targetVariantId
                                                                },
                                                                onUpdateRateClick = { itemForRateUpdate = item }
                                                            )
                                                        }
                                                    }
                                                }

                                                // Show more / Show less footer when >6 pinned items exist
                                                if (hiddenPinnedCount > 0 && !isPinnedReorderMode) {
                                                    val showMoreChevronRotation by animateFloatAsState(
                                                        targetValue = if (isPinnedShowAllExpanded) 180f else 0f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        ),
                                                        label = "pinnedShowMoreChevron"
                                                    )
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                isPinnedShowAllExpanded = !isPinnedShowAllExpanded
                                                            }
                                                            .padding(top = 6.dp, bottom = 2.dp)
                                                            .testTag("pinned_show_more_button"),
                                                        horizontalArrangement = Arrangement.Center,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = if (isPinnedShowAllExpanded) {
                                                                AppStrings.showLess(state.selectedLanguage)
                                                            } else {
                                                                AppStrings.showMore(state.selectedLanguage, hiddenPinnedCount)
                                                            },
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = headerAccentColor
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Icon(
                                                            imageVector = Icons.Default.KeyboardArrowDown,
                                                            contentDescription = null,
                                                            tint = headerAccentColor,
                                                            modifier = Modifier
                                                                .size(16.dp)
                                                                .graphicsLayer { rotationZ = showMoreChevronRotation }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Normal Unpinned Items (pinned items only appear in Pinned section while pinned)
                        itemsIndexed(
                            items = unpinnedMatchingItems,
                            key = { _, item -> item.id }, // NEVER use list index
                            contentType = { _, item -> if (item.variants.isNotEmpty()) "variant" else "single" }
                        ) { index, item ->
                            val isSelected = selectedItemIds.contains(item.id)
                            val itemCartQty = cartSnapshot.quantities[item.id]?.quantity ?: 0.0
                            RateItemCard(
                                item = item,
                                rowIndex = index,
                                currencySymbol = state.currencySymbol,
                                isSelected = isSelected,
                                isSelectionMode = isSelectionMode,
                                isCompactView = isCompactView,
                                isCounterMode = isCounterMode || cartSnapshot.quantities.isNotEmpty(),
                                cartQuantity = itemCartQty,
                                variantCartSnapshot = if (item.variants.isNotEmpty()) cartSnapshot else VariantCartSnapshot.Empty,
                                onAdjustCartQty = onAdjustCartQtyStable,
                                isPinned = false,
                                isInPinnedSection = false,
                                isReorderMode = false,
                                onToggleSelect = {
                                    selectedItemIds = if (isSelected) {
                                        selectedItemIds - item.id
                                    } else {
                                        selectedItemIds + item.id
                                    }
                                },
                                onLongClick = {
                                    if (!isSelectionMode) {
                                        selectedItemIds = setOf(item.id)
                                    }
                                },
                                onEdit = {
                                    itemToEdit = item
                                    showAddEditSheet = true
                                },
                                onDelete = {
                                    viewModel.deleteRateItem(item)
                                },
                                onViewHistory = { targetVariantId ->
                                    historyItem = item
                                    selectedVariantIdForHistory = targetVariantId
                                },
                                onUpdateRateClick = { itemForRateUpdate = item },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = AppMotion.fadeInSpec(listReducedMotion),
                                    placementSpec = AppMotion.standardIntOffsetSpec(listReducedMotion),
                                    fadeOutSpec = AppMotion.fadeOutSpec(listReducedMotion)
                                )
                            )
                        }
                    }

                    // Top and Bottom subtle diffused blur overlays for fluid scroll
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

                    // iOS-Style Interactive Scrollbar Pill Overlay
                    IosScrollbarPill(
                        listState = listState,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )

                    // Cart in Select Mode or Quick-Bill Counter Mode Floating Bottom Bar
                    androidx.compose.animation.AnimatedVisibility(
                        visible = hasActiveCart,
                        enter = slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = AppMotion.navigationIntOffsetSpec(listReducedMotion)
                        ) + fadeIn(animationSpec = AppMotion.fadeInSpec(listReducedMotion)),
                        exit = slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = AppMotion.navigationIntOffsetSpec(listReducedMotion)
                        ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(listReducedMotion)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .zIndex(100f)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        val selectedItems = remember(selectedItemIds, state.rateItems) {
                            state.rateItems.filter { selectedItemIds.contains(it.id) }
                        }
                        val combinedInvoiceItems = remember(selectedItems, cartItemsMap) {
                            val list = mutableListOf<com.example.data.InvoiceItem>()
                            list.addAll(cartItemsMap.values)
                            val existingDescs = list.map { it.description.lowercase() }.toSet()
                            selectedItems.forEach { item ->
                                if (!existingDescs.contains(item.name.lowercase())) {
                                    val unitPrice = if (item.sellPrice > 0.0) item.sellPrice
                                    else MoneyMath.parseMoneyFromUserInput(item.sellPriceStr).toRupeesDouble()
                                    list.add(
                                        com.example.data.InvoiceItem(
                                            description = item.name,
                                            quantity = 1.0,
                                            unitPrice = unitPrice
                                        )
                                    )
                                }
                            }
                            list
                        }
                        val totalUnitsCount = remember(combinedInvoiceItems) {
                            combinedInvoiceItems.sumOf { it.quantity }.toInt().coerceAtLeast(combinedInvoiceItems.size)
                        }
                        val totalSellPaise = remember(combinedInvoiceItems) {
                            combinedInvoiceItems.sumOf { invItem ->
                                MoneyMath.fromRupeesDouble(invItem.total).paise
                            }
                        }

                        Surface(
                            shape = AppShapes.XLarge,
                            color = if (isDarkThemeActive) DarkSurfaceVariant else MaterialTheme.colorScheme.surface,
                            shadowElevation = CardElevations.Resting,
                            border = restingCardBorder(isDarkThemeActive),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .softCardShadow(
                                    isDark = isDarkThemeActive,
                                    shape = AppShapes.XLarge,
                                    elevation = CardElevations.Floating
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primaryContainer,
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ShoppingCart,
                                            contentDescription = "Cart",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "${combinedInvoiceItems.size} items ($totalUnitsCount qty)",
                                            style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = Money(totalSellPaise).format(state.currencySymbol),
                                            style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            cartItemsMap = emptyMap()
                                            selectedItemIds = emptySet()
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Clear Cart",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            if (cartItemsMap.isNotEmpty()) {
                                                onCreateInvoiceWithCartItems(combinedInvoiceItems)
                                            } else {
                                                onCreateInvoiceFromItems(selectedItems)
                                            }
                                            cartItemsMap = emptyMap()
                                            selectedItemIds = emptySet()
                                        },
                                        shape = AppShapes.Large,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ReceiptLong,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Make Receipt",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pin / Unpin Bottom Message with Undo Button (iOS Spring Motion)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = pinUndoBanner != null,
                        enter = slideInVertically(
                            initialOffsetY = { it / 2 },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) + fadeIn(tween(180)),
                        exit = slideOutVertically(
                            targetOffsetY = { it / 2 },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        ) + fadeOut(tween(150)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .zIndex(110f)
                            .navigationBarsPadding()
                            .padding(
                                start = 20.dp,
                                end = 20.dp,
                                bottom = if (hasActiveCart) 90.dp else 94.dp
                            )
                    ) {
                        val currentBanner = pinUndoBanner
                        if (currentBanner != null) {
                            com.example.ui.theme.UnifiedToastBanner(
                                message = currentBanner.message,
                                actionLabel = AppStrings.undo(state.selectedLanguage),
                                onActionClick = {
                                    viewModel.setPinnedRateItemsOrder(currentBanner.previousPinnedIds)
                                    pinUndoBanner = null
                                },
                                leadingIcon = Icons.Outlined.PushPin,
                                modifier = Modifier.testTag("pin_undo_snackbar")
                            )
                        }
                    }
                        }
                    }
                }
            }
        }
    }

    // Mass Delete Confirm Sheet
    if (showConfirmMassDeleteDialog) {
        ConfirmActionSheet(
            title = "Delete Items?",
            message = "Delete ${selectedItemIds.size} selected item(s) from your rate list?",
            confirmLabel = "Delete",
            onConfirm = {
                viewModel.deleteRateItems(selectedItemIds)
                selectedItemIds = emptySet()
                showConfirmMassDeleteDialog = false
            },
            onDismiss = { showConfirmMassDeleteDialog = false }
        )
    }

    // Dynamic Vector Icon Search & Category Creator Dialog
    if (showAddCategoryDialog) {
        CategoryIconPickerDialog(
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = { catName, iconKey, iconUrl ->
                viewModel.addRateCategory(catName, iconKey, iconUrl)
                showAddCategoryDialog = false
            }
        )
    }

    // Contextual Category Edit Popover (Triggered on Category Pill Long-Press)
    if (categoryToEdit != null) {
        val currentCat = categoryToEdit!!
        val currentIconKey = state.categoryIconMap[currentCat] ?: VectorIconRegistry.inferIconForCategory(currentCat).key
        CategoryIconPickerDialog(
            initialCategoryName = currentCat,
            initialIconKey = currentIconKey,
            title = "Edit Category & Icon",
            onDismiss = { categoryToEdit = null },
            onDelete = {
                viewModel.deleteRateCategory(currentCat)
                categoryToEdit = null
            },
            onConfirm = { newName, newIconKey, newIconUrl ->
                viewModel.editRateCategory(currentCat, newName, newIconKey, newIconUrl)
                categoryToEdit = null
            }
        )
    }

    // Add / Edit Rate Item Screen (Full-Page 1-Step Fast Entry)
    if (showAddEditSheet) {
        BackHandler {
            showAddEditSheet = false
            itemToEdit = null
        }
        AddEditRateItemSheet(
            existingItem = itemToEdit,
            currencySymbol = state.currencySymbol,
            categories = state.rateCategories.filter { it != "ALL" },
            existingItems = state.rateItems,
            categoryIconMap = state.categoryIconMap,
            initialCategory = state.selectedRateCategory,
            availableUnits = state.availableUnits,
            onDismiss = {
                showAddEditSheet = false
                itemToEdit = null
            },
            onAddCategoryWithIcon = { catName, iconKey, iconUrl ->
                viewModel.addRateCategory(catName, iconKey, iconUrl)
            },
            onSave = { name, category, unit, qty, buyRate, sellPriceStr, hasMultipleVariants, variants ->
                val cleanSell = sellPriceStr.replace("₹", "").replace("$", "").trim()
                val sellPriceNum = if (cleanSell.contains("-")) {
                    cleanSell.split("-").firstOrNull()?.trim()?.toDoubleOrNull() ?: 0.0
                } else {
                    cleanSell.toDoubleOrNull() ?: 0.0
                }
                val encodedVars = if (hasMultipleVariants && variants.isNotEmpty()) RateItemEntity.encodeVariants(variants) else "[]"
                if (itemToEdit == null) {
                    viewModel.addRateItem(name, category, unit, qty, buyRate, sellPriceNum, sellPriceStr, hasMultipleVariants, variants)
                } else {
                    viewModel.updateRateItem(
                        itemToEdit!!.copy(
                            name = name,
                            category = category,
                            unit = unit,
                            qty = qty,
                            buyRate = buyRate,
                            sellPrice = sellPriceNum,
                            sellPriceStr = sellPriceStr,
                            hasMultipleVariants = hasMultipleVariants && variants.isNotEmpty(),
                            variantsJson = encodedVars,
                            lastUpdated = System.currentTimeMillis()
                        )
                    )
                }
                showAddEditSheet = false
                itemToEdit = null
            }
        )
    }

    // Quick Update Rate Dialog
    if (itemForRateUpdate != null) {
        QuickUpdateRateDialog(
            item = itemForRateUpdate!!,
            currencySymbol = state.currencySymbol,
            onDismiss = { itemForRateUpdate = null },
            onSave = { newBuyRate, newSellPriceStr ->
                val target = itemForRateUpdate!!
                val now = System.currentTimeMillis()
                val sellNum = newSellPriceStr.toDoubleOrNull() ?: 0.0
                val existingHistory = parsePriceHistory(target.priceHistoryJson).toMutableList()
                val lastPoint = existingHistory.firstOrNull()
                if (lastPoint == null || Math.abs(now - lastPoint.date) > 3000 || lastPoint.buyRate != newBuyRate || lastPoint.sellPriceStr != newSellPriceStr) {
                    existingHistory.add(
                        0,
                        PricePoint(
                            date = now,
                            buyRate = newBuyRate,
                            sellPrice = sellNum,
                            sellPriceStr = newSellPriceStr,
                            qty = target.qty.takeIf { it > 0.0 }
                        )
                    )
                }
                val dedupedHistory = existingHistory.distinctBy { (it.date / 1000) to (it.sellPriceStr.ifBlank { it.sellPrice.toString() }) }

                val updated = target.copy(
                    buyRate = newBuyRate,
                    sellPrice = sellNum,
                    sellPriceStr = newSellPriceStr,
                    priceHistoryJson = encodePriceHistory(dedupedHistory),
                    lastUpdated = now
                )
                viewModel.updateRateItem(updated)
                itemForRateUpdate = null
            },
            onSaveVariantRate = { variantId, newBuyRate, newSellPriceStr ->
                val target = itemForRateUpdate!!
                val now = System.currentTimeMillis()
                val sellNum = newSellPriceStr.toDoubleOrNull() ?: 0.0
                val updatedVariants = target.getVariants().map { v ->
                    if (v.id == variantId) {
                        v.copy(buyRate = newBuyRate, sellPrice = sellNum, sellPriceStr = newSellPriceStr)
                    } else {
                        v
                    }
                }
                val firstVariant = updatedVariants.firstOrNull()
                val updated = target.copy(
                    hasMultipleVariants = true,
                    variantsJson = RateItemEntity.encodeVariants(updatedVariants),
                    buyRate = firstVariant?.buyRate ?: target.buyRate,
                    sellPrice = firstVariant?.sellPrice ?: target.sellPrice,
                    sellPriceStr = firstVariant?.getDisplaySellPrice() ?: target.sellPriceStr,
                    lastUpdated = now
                )
                viewModel.updateRateItem(updated)
                itemForRateUpdate = null
            }
        )
    }

    // Price History Modal Sheet (Item Detail Popup)
    if (historyItem != null) {
        val currentHistoryItem = historyItem!!
        val isHistoryItemPinned = pinnedSet.contains(currentHistoryItem.id)
        PriceHistorySheet(
            item = currentHistoryItem,
            initialVariantId = selectedVariantIdForHistory,
            currencySymbol = state.currencySymbol,
            isPinned = isHistoryItemPinned,
            onTogglePin = {
                if (isHistoryItemPinned) {
                    triggerUnpinWithUndo(listOf(currentHistoryItem.id))
                } else {
                    triggerPinWithUndo(listOf(currentHistoryItem.id))
                }
            },
            onDismiss = {
                historyItem = null
                selectedVariantIdForHistory = null
            },
            onUpdateHistory = { updatedItem ->
                viewModel.updateRateItem(updatedItem)
                historyItem = updatedItem
            }
        )
    }
}

@Composable
fun SparklineMicroChart(
    dataPoints: List<Double>,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier.size(width = 36.dp, height = 18.dp)
) {
    if (dataPoints.size < 2) return
    Canvas(modifier = modifier) {
        val minVal = dataPoints.minOrNull() ?: 0.0
        val maxVal = dataPoints.maxOrNull() ?: 1.0
        val range = if (maxVal == minVal) 1.0 else maxVal - minVal

        val w = size.width
        val h = size.height
        val stepX = w / (dataPoints.size - 1)

        val path = Path()
        dataPoints.forEachIndexed { i, value ->
            val normY = 1.0f - ((value - minVal) / range).toFloat()
            val x = i * stepX
            val y = (normY * (h - 4.dp.toPx())) + 2.dp.toPx()
            if (i == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }

        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun IOSSelectionCheckmark(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    accentColor: Color = StatusEmerald
) {
    val isDark = isAppInDarkTheme()
    val reducedMotion = com.example.ui.components.LocalReducedMotion.current
    val scaleState = animateFloatAsState(
        targetValue = if (isSelected) 1.0f else 0.95f,
        animationSpec = com.example.ui.components.AppMotion.standardSpec(reducedMotion),
        label = "checkmarkScale"
    )

    Box(
        modifier = modifier
            .size(22.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(if (isSelected) accentColor else Color.Transparent)
            .border(
                width = if (isSelected) 0.dp else 1.5.dp,
                color = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(com.example.ui.components.AppMotion.fadeInSpec(reducedMotion, 150)) + scaleIn(
                initialScale = 0.85f,
                animationSpec = com.example.ui.components.AppMotion.standardSpec(reducedMotion)
            ),
            exit = fadeOut(com.example.ui.components.AppMotion.fadeOutSpec(reducedMotion, 150)) + scaleOut(
                targetScale = 0.85f,
                animationSpec = com.example.ui.components.AppMotion.standardSpec(reducedMotion)
            )
        ) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun QuickCartStepperPill(
    quantity: Double,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val ledgerColors = LocalLedgerColors.current
    if (quantity <= 0.0) {
        Surface(
            onClick = {
                AppHaptics.selection(view)
                onIncrement()
            },
            shape = CircleShape,
            color = ledgerColors.creditContainer,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = modifier.size(26.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Add to Cart",
                    tint = ledgerColors.creditStrong,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    } else {
        Surface(
            shape = AppShapes.Pill,
            color = MaterialTheme.colorScheme.primary,
            modifier = modifier.height(26.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable {
                            AppHaptics.selection(view)
                            onDecrement()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = "Decrease quantity",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = if (quantity % 1.0 == 0.0) quantity.toInt().toString() else String.format(java.util.Locale.US, "%.1f", quantity),
                    style = AmountTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable {
                            AppHaptics.selection(view)
                            onIncrement()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Increase quantity",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@androidx.compose.runtime.Immutable
data class VariantCartSnapshot(
    val quantities: Map<String, com.example.data.InvoiceItem> = emptyMap()
) {
    companion object {
        val Empty = VariantCartSnapshot()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RateItemCard(
    item: RateItemEntity,
    rowIndex: Int = 0,
    currencySymbol: String,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    isCompactView: Boolean = false,
    isCounterMode: Boolean = false,
    cartQuantity: Double = 0.0,
    variantCartSnapshot: VariantCartSnapshot = VariantCartSnapshot.Empty,
    onAdjustCartQty: (key: String, desc: String, unitPrice: Double, delta: Double) -> Unit = { _, _, _, _ -> },
    isPinned: Boolean = false,
    isInPinnedSection: Boolean = false,
    isReorderMode: Boolean = false,
    showBottomDivider: Boolean = true,
    onReorderDragStart: () -> Unit = {},
    onReorderDragDelta: (Float) -> Unit = {},
    onReorderDragEnd: () -> Unit = {},
    onMoveReorder: (deltaIndex: Int) -> Unit = {},
    onToggleSelect: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onViewHistory: (selectedVariantId: String?) -> Unit,
    onUpdateRateClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = isAppInDarkTheme()
    var isExpanded by rememberSaveable(item.id) { mutableStateOf(false) }
    var offsetX by remember(item.id) { mutableFloatStateOf(0f) }
    var reorderDragAccumulator by remember(item.id) { mutableFloatStateOf(0f) }

    val reducedMotion = com.example.ui.components.LocalReducedMotion.current
    val rowInteractionSource = remember(item.id) { MutableInteractionSource() }
    val animatedOffsetX by animateFloatAsState(
        targetValue = offsetX,
        animationSpec = com.example.ui.components.AppMotion.standardSpec(reducedMotion),
        label = "rateSwipeOffset"
    )

    val density = LocalDensity.current
    val minLeftSwipePx = remember(density) { with(density) { 52.dp.toPx() } }
    val editSwipeTriggerPx = remember(density) { with(density) { 74.dp.toPx() } }
    val maxRightSwipePx = remember(density) { with(density) { 96.dp.toPx() } }
    val maxLeftSwipePx = remember(density) { with(density) { 100.dp.toPx() } }
    val openLeftSwipePx = remember(density) { with(density) { -80.dp.toPx() } }
    val reorderRowStepPx = remember(density) { with(density) { 46.dp.toPx() } }
    val currentOnEdit by rememberUpdatedState(onEdit)

    val ledgerColors = LocalLedgerColors.current
    val stripeBg = when {
        isInPinnedSection -> MaterialTheme.colorScheme.primaryContainer
        isCompactView && rowIndex % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surface
    }

    val hasVariants = item.variants.isNotEmpty()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                if (isInPinnedSection) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                }
            )
    ) {
        // Swipe actions background (left-to-right = auto-edit indicator; right-to-left = delete)
        if (!isSelectionMode && !isReorderMode && (offsetX != 0f || animatedOffsetX != 0f)) {
            val editProgress = (animatedOffsetX / editSwipeTriggerPx).coerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (offsetX > 0f || animatedOffsetX > 0f) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f + 0.86f * editProgress)
                            )
                            .testTag("swipe_edit_indicator_${item.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit item",
                            tint = if (editProgress > 0.65f) MaterialTheme.colorScheme.onPrimary else ledgerColors.creditStrong,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(38.dp))
                }

                if (offsetX < 0f || animatedOffsetX < 0f) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ledgerColors.debitContainer)
                            .clickable {
                                AppHaptics.medium(view)
                                offsetX = 0f
                                onDelete()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete item",
                            tint = ledgerColors.debitStrong,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(38.dp))
                }
            }
        }

        // Foreground Row Surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = animatedOffsetX }
                .then(
                    if (!isInPinnedSection) {
                        Modifier.cardPressScale(
                            interactionSource = rowInteractionSource,
                            enabled = !isReorderMode
                        )
                    } else Modifier
                )
                .background(
                    if (isSelected || cartQuantity > 0.0) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        stripeBg
                    }
                )
                .pointerInput(isSelectionMode, isReorderMode, item.id) {
                    if (!isSelectionMode && !isReorderMode) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var totalDx = 0f
                            var totalDy = 0f
                            var lockedHorizontal = false
                            var editTriggered = false

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break

                                if (!change.pressed) {
                                    if (lockedHorizontal && !editTriggered) {
                                        offsetX = when {
                                            offsetX >= editSwipeTriggerPx -> {
                                                AppHaptics.medium(view)
                                                currentOnEdit()
                                                0f
                                            }
                                            offsetX < -minLeftSwipePx -> {
                                                AppHaptics.medium(view)
                                                openLeftSwipePx
                                            }
                                            else -> 0f
                                        }
                                    }
                                    break
                                }

                                val delta = change.positionChange()
                                if (!lockedHorizontal) {
                                    totalDx += delta.x
                                    totalDy += delta.y
                                    val absDx = kotlin.math.abs(totalDx)
                                    val absDy = kotlin.math.abs(totalDy)
                                    if (absDy > touchSlop && absDy * 1.6f >= absDx) {
                                        // Clearly vertical scroll — yield immediately so list scrolls at 60fps
                                        break
                                    }
                                    if (absDx > touchSlop * 1.15f && absDx > absDy * 1.6f) {
                                        lockedHorizontal = true
                                        change.consume()
                                        val next = (offsetX + totalDx).coerceIn(-maxLeftSwipePx, maxRightSwipePx)
                                        if (next >= editSwipeTriggerPx && !editTriggered) {
                                            editTriggered = true
                                            AppHaptics.medium(view)
                                            offsetX = 0f
                                            currentOnEdit()
                                        } else {
                                            offsetX = next
                                        }
                                    }
                                } else {
                                    change.consume()
                                    if (!editTriggered) {
                                        val next = (offsetX + delta.x).coerceIn(-maxLeftSwipePx, maxRightSwipePx)
                                        if (next >= editSwipeTriggerPx) {
                                            editTriggered = true
                                            AppHaptics.medium(view)
                                            offsetX = 0f
                                            currentOnEdit()
                                        } else {
                                            offsetX = next
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                .combinedClickable(
                    interactionSource = rowInteractionSource,
                    indication = null,
                    onClick = {
                        if (offsetX != 0f) {
                            offsetX = 0f
                        } else if (isReorderMode) {
                            // No-op during reorder mode
                        } else if (isSelectionMode) {
                            AppHaptics.selection(view)
                            onToggleSelect()
                        } else if (hasVariants) {
                            isExpanded = !isExpanded
                        } else {
                            onViewHistory(null)
                        }
                    },
                    onLongClick = {
                        if (!isReorderMode) {
                            AppHaptics.medium(view)
                            onLongClick()
                        }
                    }
                )
                .testTag("rate_item_card_${item.id}")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Parent Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isInPinnedSection) 14.dp else 16.dp,
                            vertical = if (isCompactView) 3.dp else 6.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Drag handle when in Reorder mode for Pinned items
                    if (isReorderMode) {
                        Box(
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .size(32.dp)
                                .pointerInput(item.id) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            reorderDragAccumulator = 0f
                                            onReorderDragStart()
                                        },
                                        onDragEnd = {
                                            reorderDragAccumulator = 0f
                                            onReorderDragEnd()
                                        },
                                        onDragCancel = {
                                            reorderDragAccumulator = 0f
                                            onReorderDragEnd()
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            onReorderDragDelta(dragAmount)
                                            reorderDragAccumulator += dragAmount
                                            if (reorderDragAccumulator >= reorderRowStepPx) {
                                                reorderDragAccumulator -= reorderRowStepPx
                                                onMoveReorder(1)
                                            } else if (reorderDragAccumulator <= -reorderRowStepPx) {
                                                reorderDragAccumulator += reorderRowStepPx
                                                onMoveReorder(-1)
                                            }
                                        }
                                    )
                                }
                                .testTag("pinned_drag_handle_${item.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = "Drag to reorder",
                                tint = ledgerColors.creditStrong,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else if (isSelectionMode) {
                        // Left Selection Accent Checkbox
                        IOSSelectionCheckmark(
                            isSelected = isSelected,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }

                    // 1. ITEM NAME (Left aligned)
                    Row(
                        modifier = Modifier.weight(1.5f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = if (isCompactView) 13.5.sp else 15.sp
                            ),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isCompactView && item.category.isNotBlank() && item.category != "General") {
                            Text(
                                text = item.category.take(8),
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (!hasVariants) {
                        // 2. BUY VALUE (Pre-cached on RateItemEntity, zero per-frame String.format)
                        val formattedBuyRate = item.getFormattedBuyRate(currencySymbol)
                        Text(
                            text = formattedBuyRate,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = if (isCompactView) 12.sp else 13.sp
                            ).tabularNumbers(),
                            fontWeight = FontWeight.Normal,
                            textAlign = TextAlign.End,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(0.85f)
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        // 3. SELL VALUE + Optional Counter Pill (Pre-cached on RateItemEntity)
                        val hasSell = item.hasValidSellPrice
                        val displaySell = item.getFormattedSellPrice(currencySymbol)
                        val numericSellPrice = item.numericSellPrice

                        Row(
                            modifier = Modifier.weight(1.05f),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = displaySell,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = if (isCompactView) 13.5.sp else 15.sp
                                ).tabularNumbers(),
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.End,
                                color = if (hasSell) ledgerColors.creditStrong else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (isCounterMode || isCompactView || cartQuantity > 0.0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                QuickCartStepperPill(
                                    quantity = cartQuantity,
                                    onIncrement = {
                                        onAdjustCartQty(item.id, item.name, numericSellPrice, 1.0)
                                    },
                                    onDecrement = {
                                        onAdjustCartQty(item.id, item.name, numericSellPrice, -1.0)
                                    }
                                )
                            }
                        }
                    } else {
                        // Multi-variant parent item header: NO buy/sell prices on top line. iOS chevron toggle & variant chip on right.
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            if (isCompactView) {
                                Text(
                                    text = item.getDisplaySellPrice(),
                                    style = AmountTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                    color = ledgerColors.creditStrong,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    isExpanded = !isExpanded
                                },
                                shape = AppShapes.Medium,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.testTag("variant_accordion_toggle_${item.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "${item.variants.size} sizes",
                                        style = AmountTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = if (isExpanded) "Collapse variants" else "Expand variants",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .graphicsLayer { rotationZ = if (isExpanded) 180f else 0f }
                                    )
                                }
                            }
                        }
                    }
                }

                // Expanded Multi-Variant Accordion Table (Only composed when expanded)
                if (isExpanded && hasVariants) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 1.dp, bottom = 6.dp)
                            .testTag("variant_accordion_table_${item.id}"),
                        shape = AppShapes.Medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = restingCardBorder(isDark)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            item.variants.forEachIndexed { index, v ->
                                if (index > 0) {
                                    HairlineDivider(
                                        startIndent = 12.dp,
                                        endIndent = 12.dp
                                    )
                                }

                                val vBuyStr = v.getFormattedBuyRate(currencySymbol)
                                val vSellStr = v.getFormattedSellPrice(currencySymbol)
                                val variantCartKey = "${item.id}_${v.id}"
                                val variantQty = variantCartSnapshot.quantities[variantCartKey]?.quantity ?: 0.0
                                val vNumericPrice = v.numericSellPrice

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (isSelectionMode) {
                                                onToggleSelect()
                                            } else {
                                                onViewHistory(v.id)
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = v.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1.2f)
                                    )

                                    Text(
                                        text = vBuyStr,
                                        style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                        fontWeight = FontWeight.Normal,
                                        textAlign = TextAlign.End,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(0.95f)
                                    )

                                    Text(
                                        text = vSellStr,
                                        style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.End,
                                        color = if (vSellStr != "-") ledgerColors.creditStrong else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(0.95f)
                                    )

                                    Row(
                                        modifier = Modifier.padding(start = 6.dp),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isCounterMode || isCompactView || variantQty > 0.0) {
                                            QuickCartStepperPill(
                                                quantity = variantQty,
                                                onIncrement = {
                                                    onAdjustCartQty(variantCartKey, "${item.name} (${v.label})", vNumericPrice, 1.0)
                                                },
                                                onDecrement = {
                                                    onAdjustCartQty(variantCartKey, "${item.name} (${v.label})", vNumericPrice, -1.0)
                                                }
                                            )

                                            Spacer(modifier = Modifier.width(4.dp))
                                        }

                                        IconButton(
                                            onClick = { onUpdateRateClick() },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = "Edit rate",
                                                tint = ledgerColors.creditStrong,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { onViewHistory(v.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.History,
                                                contentDescription = "View history",
                                                tint = ledgerColors.creditStrong,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Strict 1px Hairline Divider at bottom of each row
                if (showBottomDivider) {
                    HairlineDivider(
                        color = if (isInPinnedSection) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        } else {
                            hairlineDividerColor(isDark)
                        },
                        startIndent = if (isSelectionMode || isReorderMode) 48.dp else 14.dp,
                        endIndent = if (isInPinnedSection) 14.dp else 0.dp
                    )
                }
            }
        }
    }
}

@Composable
fun QuickUpdateRateDialog(
    item: RateItemEntity,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (newBuyRate: Double, newSellPriceStr: String) -> Unit,
    onSaveVariantRate: (variantId: String, newBuyRate: Double, newSellPriceStr: String) -> Unit = { _, _, _ -> }
) {
    val variants = remember(item) { item.getVariants() }
    var selectedVariantId by remember(item) { mutableStateOf(variants.firstOrNull()?.id ?: "") }
    val currentVariant = variants.find { it.id == selectedVariantId } ?: variants.firstOrNull()

    fun formatCleanDecimal(value: Double): String {
        if (value <= 0.0) return ""
        return if (value % 1.0 == 0.0) value.toLong().toString()
        else String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }

    var buyRateStr by remember(currentVariant) {
        mutableStateOf(
            if (currentVariant != null) formatCleanDecimal(currentVariant.buyRate)
            else formatCleanDecimal(item.buyRate)
        )
    }
    var sellPriceStr by remember(currentVariant) {
        mutableStateOf(
            currentVariant?.getDisplaySellPrice() ?: item.getDisplaySellPrice()
        )
    }
    var isSubmitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = elevatedSurfaceColor(),
        title = {
            Column {
                Text(
                    text = "New Rate Entry",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (item.hasVariants() && variants.isNotEmpty()) {
                    Text(
                        text = "Select Size / Variant to update:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(
                            items = variants,
                            key = { v -> v.id },
                            contentType = { "variant_chip" }
                        ) { v ->
                            val isSel = v.id == selectedVariantId
                            Surface(
                                shape = AppShapes.Medium,
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(0.5.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .clip(AppShapes.Medium)
                                    .clickable {
                                        selectedVariantId = v.id
                                        buyRateStr = formatCleanDecimal(v.buyRate)
                                        sellPriceStr = v.getDisplaySellPrice()
                                    }
                            ) {
                                Text(
                                    text = "${v.label} ($currencySymbol${v.getDisplaySellPrice()})",
                                    style = AmountTextStyle.copy(
                                        fontSize = 12.sp,
                                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = buyRateStr,
                    onValueChange = { buyRateStr = it },
                    textStyle = LocalTextStyle.current.tabularNumbers(),
                    label = { Text("New Buy Cost ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    singleLine = true,
                    shape = AppShapes.Medium,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = MaterialTheme.colorScheme.onSurface, unfocusedTextColor = MaterialTheme.colorScheme.onSurface)
                )

                OutlinedTextField(
                    value = sellPriceStr,
                    onValueChange = { sellPriceStr = it },
                    textStyle = LocalTextStyle.current.tabularNumbers(),
                    label = { Text("New Selling Price ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    singleLine = true,
                    shape = AppShapes.Medium,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = MaterialTheme.colorScheme.onSurface, unfocusedTextColor = MaterialTheme.colorScheme.onSurface)
                )

                // Quick Markup Chips (+5%, +10%, +15%, +20%, +25%)
                val currentBuyVal = buyRateStr.toDoubleOrNull() ?: 0.0
                if (currentBuyVal > 0) {
                    val activeQty = (currentVariant?.qty ?: item.qty).coerceAtLeast(1.0)
                    val unitBuyCost = currentBuyVal / activeQty
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Quick Markup on Buy Cost:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(5, 10, 15, 20, 25).forEach { pct ->
                                Surface(
                                    shape = AppShapes.Small,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(AppShapes.Small)
                                        .clickable {
                                            val calcSell = unitBuyCost * (1.0 + pct / 100.0)
                                            sellPriceStr = formatCleanDecimal(calcSell)
                                        }
                                ) {
                                    Text(
                                        text = "+$pct%",
                                        style = AmountTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting && (buyRateStr.isNotBlank() || sellPriceStr.isNotBlank()),
                onClick = {
                    if (!isSubmitting) {
                        isSubmitting = true
                        val buy = buyRateStr.toDoubleOrNull() ?: 0.0
                        if (item.hasVariants() && currentVariant != null) {
                            onSaveVariantRate(currentVariant.id, buy, sellPriceStr.trim())
                        } else {
                            onSave(buy, sellPriceStr.trim())
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

fun getCategoryIcon(cat: String): androidx.compose.ui.graphics.vector.ImageVector {
    return when (cat) {
        "Pulses & Kirana" -> Icons.Default.ShoppingBag
        "Dry Fruit" -> Icons.Default.Eco
        "Rice" -> Icons.Default.Grass
        "Surf & Soap" -> Icons.Default.CleanHands
        "Tobacco" -> Icons.Default.SmokingRooms
        "Tea" -> Icons.Default.Coffee
        "Namkeen" -> Icons.Default.Fastfood
        "Oil & Ghee" -> Icons.Default.WaterDrop
        "Biscuit" -> Icons.Default.Cookie
        "Others" -> Icons.Default.Category
        else -> {
            val lower = cat.lowercase()
            when {
                lower.contains("pulse") || lower.contains("kirana") -> Icons.Default.ShoppingBag
                lower.contains("dry") || lower.contains("fruit") || lower.contains("nut") -> Icons.Default.Eco
                lower.contains("rice") || lower.contains("grain") -> Icons.Default.Grass
                lower.contains("surf") || lower.contains("soap") || lower.contains("clean") -> Icons.Default.CleanHands
                lower.contains("tobacco") || lower.contains("smoke") -> Icons.Default.SmokingRooms
                lower.contains("tea") || lower.contains("coffee") -> Icons.Default.Coffee
                lower.contains("namkeen") || lower.contains("snack") || lower.contains("food") -> Icons.Default.Fastfood
                lower.contains("oil") || lower.contains("ghee") || lower.contains("liquid") -> Icons.Default.WaterDrop
                lower.contains("biscuit") || lower.contains("cookie") -> Icons.Default.Cookie
                else -> Icons.Default.Category
            }
        }
    }
}

@Composable
private fun ZenOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    testTag: String? = null,
    isFocused: Boolean,
    anyFocused: Boolean,
    onFocusChanged: (Boolean) -> Unit
) {
    val opacity by animateFloatAsState(
        targetValue = if (anyFocused && !isFocused) 0.45f else 1.0f,
        animationSpec = tween(250),
        label = "ZenOpacity"
    )
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.015f else 1.0f,
        animationSpec = tween(250),
        label = "ZenScale"
    )

    var mod = modifier
        .graphicsLayer {
            alpha = opacity
            scaleX = scale
            scaleY = scale
        }
        .onFocusChanged { focusState ->
            onFocusChanged(focusState.isFocused)
        }

    if (testTag != null) {
        mod = mod.testTag(testTag)
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = AppShapes.Large,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = mod
    )
}

fun inferDefaultUnit(category: String): String {
    return when (category.lowercase(java.util.Locale.US)) {
        "pulses & kirana", "rice", "sugar", "flour" -> "Kg"
        "oil & ghee", "milk", "beverages" -> "Ltr"
        "dry fruit" -> "gm"
        "surf & soap", "biscuit", "namkeen", "tobacco", "tea" -> "Pkt"
        else -> "Pcs"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditRateItemSheet(
    existingItem: RateItemEntity?,
    currencySymbol: String,
    categories: List<String>,
    existingItems: List<RateItemEntity> = emptyList(),
    categoryIconMap: Map<String, String> = emptyMap(),
    initialCategory: String = "ALL",
    availableUnits: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onAddCategoryWithIcon: ((String, String, String) -> Unit)? = null,
    onSave: (name: String, category: String, unit: String, qty: Double, buyRate: Double, sellPriceStr: String, hasMultipleVariants: Boolean, variants: List<com.example.data.RateVariant>) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { AppPreferencesManager(context) }
    val effectiveCategories = if (categories.isNotEmpty()) categories else prefs.customCategories
    val activeCategories = remember(effectiveCategories) {
        val filtered = effectiveCategories.filter { it != "ALL" }
        if (filtered.isNotEmpty()) filtered else prefs.customCategories.filter { it != "ALL" }
    }
    val effectiveUnits = if (availableUnits.isNotEmpty()) availableUnits else prefs.customUnits

    AddEditItemSheet(
        currencySymbol = currencySymbol,
        activeCategories = activeCategories,
        existingItem = existingItem,
        existingItems = existingItems,
        initialCategory = initialCategory,
        availableUnits = effectiveUnits,
        onDismiss = onDismiss,
        onAddCategoryWithIcon = onAddCategoryWithIcon,
        onSave = onSave
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VerticalUnitWheelPicker(
    units: List<String>,
    selectedUnit: String,
    onUnitSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val itemHeight = 22.dp
    val pickerHeight = 66.dp // Compact fixed-height wheel picker (~3 visible rows)

    val selectedIndex = remember(units, selectedUnit) {
        val idx = units.indexOf(selectedUnit)
        if (idx >= 0) idx else 0
    }

    val lazyListState = remember(units) {
        androidx.compose.foundation.lazy.LazyListState(firstVisibleItemIndex = selectedIndex)
    }
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = lazyListState)

    LaunchedEffect(units, selectedIndex) {
        if (selectedIndex in units.indices && lazyListState.firstVisibleItemIndex != selectedIndex) {
            lazyListState.scrollToItem(selectedIndex)
        }
    }

    val settledIndex by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex.coerceIn(0, (units.size - 1).coerceAtLeast(0))
        }
    }

    LaunchedEffect(settledIndex) {
        val newUnit = units.getOrNull(settledIndex)
        if (newUnit != null && newUnit != selectedUnit) {
            AppHaptics.selection(view)
            onUnitSelected(newUnit)
        }
    }

    Box(
        modifier = modifier
            .height(pickerHeight)
            .clip(AppShapes.Medium)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
            .border(
                BorderStroke(
                    0.5.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                AppShapes.Medium
            ),
        contentAlignment = Alignment.Center
    ) {
        // Center Active Selection Highlight Bar
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(itemHeight + 2.dp)
                .background(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    AppShapes.Small
                )
        )

        LazyColumn(
            state = lazyListState,
            flingBehavior = snapFlingBehavior,
            contentPadding = PaddingValues(vertical = itemHeight),
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            itemsIndexed(
                items = units,
                key = { _, u -> "unit_wheel_$u" },
                contentType = { _, _ -> "unit_wheel_item" }
            ) { index, u ->
                val isSelected = index == settledIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = u,
                        fontSize = if (isSelected) 13.sp else 10.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
                }
            }
        }

        // Top & Bottom fade gradient masks to reinforce scroll wheel affordance
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        0.28f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1.0f to MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    )
                )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditItemSheet(
    currencySymbol: String,
    activeCategories: List<String>,
    existingItem: RateItemEntity?,
    existingItems: List<RateItemEntity>,
    initialCategory: String,
    availableUnits: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onAddCategoryWithIcon: ((String, String, String) -> Unit)? = null,
    onSave: (name: String, category: String, unit: String, qty: Double, buyRate: Double, sellPriceStr: String, hasMultipleVariants: Boolean, variants: List<com.example.data.RateVariant>) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val prefs = remember(context) { AppPreferencesManager(context) }
    val unitOptions = remember(availableUnits) {
        if (availableUnits.isNotEmpty()) availableUnits else prefs.customUnits
    }

    val defaultInitialCat = when {
        existingItem != null -> existingItem.category
        initialCategory.isNotBlank() && !initialCategory.equals("ALL", ignoreCase = true) -> initialCategory.trim()
        else -> activeCategories.firstOrNull() ?: "Pulses & Kirana"
    }

    var name by remember { mutableStateOf(existingItem?.name ?: "") }
    var category by remember { mutableStateOf(defaultInitialCat) }
    var unit by remember {
        mutableStateOf(
            existingItem?.unit ?: unitOptions.firstOrNull { it.equals(inferDefaultUnit(category), ignoreCase = true) } ?: unitOptions.firstOrNull() ?: "Kg"
        )
    }
    var isUnitManuallySelected by remember { mutableStateOf(existingItem != null) }

    // Multi-Variant Opt-In State
    var hasMultipleVariants by remember { mutableStateOf(existingItem?.hasMultipleVariants ?: false) }
    val variants = remember(existingItem) {
        val initial = existingItem?.getVariants()?.map { v ->
            val cleanStr = if (v.sellPriceStr == "0" || v.sellPriceStr == "0.0" || v.sellPriceStr == "0.00") {
                ""
            } else {
                v.sellPriceStr.ifBlank { v.getDisplaySellPrice() }
            }
            v.copy(sellPriceStr = cleanStr)
        } ?: emptyList()
        mutableStateListOf<com.example.data.RateVariant>().apply { addAll(initial) }
    }

    val initialQtyStr = existingItem?.let {
        if (it.qty % 1.0 == 0.0) it.qty.toLong().toString() else it.qty.toString()
    } ?: "1"

    var qtyStr by remember { mutableStateOf(initialQtyStr) }
    var qtyTextFieldValue by remember {
        mutableStateOf(TextFieldValue(text = initialQtyStr, selection = TextRange(0, initialQtyStr.length)))
    }

    fun formatAutoCalc(value: Double): String {
        if (value <= 0.0 || value.isNaN() || value.isInfinite()) return ""
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", value)
        }
    }

    val initialTotalBuy = existingItem?.buyRate ?: 0.0
    val initialQty = (existingItem?.qty ?: 1.0).coerceAtLeast(0.0001)
    val initialUnitBuy = if (initialQty > 0) initialTotalBuy / initialQty else initialTotalBuy

    var unitBuyStr by remember {
        mutableStateOf(
            if (existingItem != null && initialUnitBuy > 0) formatAutoCalc(initialUnitBuy) else ""
        )
    }
    var totalBuyStr by remember {
        mutableStateOf(
            if (existingItem != null && initialTotalBuy > 0) formatAutoCalc(initialTotalBuy) else ""
        )
    }
    var sellPriceStr by remember { mutableStateOf(existingItem?.getDisplaySellPrice() ?: "") }

    var showCategoryIconPicker by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var showValidationErrors by remember { mutableStateOf(false) }
    var isDiscountMode by remember { mutableStateOf(false) }
    var mrpStr by remember { mutableStateOf("") }
    var buyDiscountStr by remember { mutableStateOf("") }
    var sellDiscountStr by remember { mutableStateOf("") }

    val nameFocusRequester = remember { FocusRequester() }
    val sellPriceFocusRequester = remember { FocusRequester() }
    val qtyFocusRequester = remember { FocusRequester() }
    val unitBuyFocusRequester = remember { FocusRequester() }
    val totalBuyFocusRequester = remember { FocusRequester() }

    // Auto-focus Item Name field when modal opens
    LaunchedEffect(Unit) {
        try {
            nameFocusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    // Composite Uniqueness Validation
    val isDuplicate = remember(name, category, existingItems, existingItem) {
        val trimmedName = name.trim()
        val trimmedCat = category.trim()
        if (trimmedName.isBlank()) false
        else {
            existingItems.any { itm ->
                (existingItem == null || itm.id != existingItem.id) &&
                itm.name.trim().equals(trimmedName, ignoreCase = true) &&
                itm.category.trim().equals(trimmedCat, ignoreCase = true)
            }
        }
    }

    val parsedQty = (qtyStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001)
    val parsedUnitBuy = unitBuyStr.toDoubleOrNull() ?: (totalBuyStr.toDoubleOrNull()?.let { if (parsedQty > 0) it / parsedQty else 0.0 } ?: 0.0)
    val parsedSell = sellPriceStr.toDoubleOrNull() ?: 0.0
    val liveProfit = if (parsedSell > 0 && parsedUnitBuy > 0) parsedSell - parsedUnitBuy else 0.0
    val liveMarginPct = if (parsedUnitBuy > 0 && parsedSell > 0) (liveProfit / parsedUnitBuy) * 100.0 else 0.0

    val isFormValid = name.trim().isNotBlank() && !isDuplicate && (!hasMultipleVariants || variants.isNotEmpty())

    fun handleSave() {
        if (name.trim().isBlank() || isDuplicate) {
            showValidationErrors = true
            AppHaptics.error(view)
            return
        }
        if (isSubmitting) return
        isSubmitting = true
        AppHaptics.success(view)
        focusManager.clearFocus()
        keyboardController?.hide()

        if (hasMultipleVariants && variants.isNotEmpty()) {
            val validVariants = variants.mapIndexed { idx, v ->
                val label = v.label.trim().ifBlank { "Variant ${idx + 1}" }
                v.copy(label = label, unit = v.unit.ifBlank { unit })
            }
            val firstV = validVariants.first()
            val formattedPrices = validVariants.map { it.getDisplaySellPrice() }.joinToString(" / ")
            onSave(
                name.trim(),
                category,
                firstV.unit,
                firstV.qty,
                firstV.buyRate,
                formattedPrices,
                true,
                validVariants
            )
        } else {
            val qty = (qtyStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001)
            val cleanSell = sellPriceStr.replace("₹", "").replace("$", "").trim()
            val finalSellStr = if (cleanSell.isNotBlank()) cleanSell else "0"

            if (isDiscountMode) {
                val mrpVal = mrpStr.toDoubleOrNull() ?: 0.0
                val buyDiscVal = buyDiscountStr.toDoubleOrNull() ?: 0.0
                val sellDiscVal = sellDiscountStr.toDoubleOrNull() ?: 0.0
                val calculatedUnitBuy = if (mrpVal > 0) mrpVal * (1.0 - (buyDiscVal / 100.0)) else 0.0
                val calculatedSell = if (mrpVal > 0) mrpVal * (1.0 - (sellDiscVal / 100.0)) else (cleanSell.toDoubleOrNull() ?: 0.0)
                val discSellStr = if (mrpVal > 0) String.format(java.util.Locale.US, "%.2f", calculatedSell) else finalSellStr
                val finalTotalBuy = calculatedUnitBuy * qty
                onSave(name.trim(), category, unit, qty, finalTotalBuy, discSellStr, false, emptyList())
            } else {
                val totalBuy = totalBuyStr.toDoubleOrNull() ?: (unitBuyStr.toDoubleOrNull()?.times(qty) ?: 0.0)
                onSave(name.trim(), category, unit, qty, totalBuy, finalSellStr, false, emptyList())
            }
        }
        onDismiss()
    }

    com.example.ui.components.LedgerSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = elevatedSurfaceColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header: Title + Neutral Gray Close Button (44x44 touch target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingItem == null) "Add New Item" else "Edit Item",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("close_add_item")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // ============================================================
            // SECTION 1: BASIC INFO
            // ============================================================
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "BASIC INFO",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.5.sp
                )

                // 1. ITEM NAME
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Item Name *",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (showValidationErrors && name.isBlank()) DebitRed else MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (showValidationErrors && it.isNotBlank()) showValidationErrors = false
                        },
                        placeholder = { Text("e.g., Basmati Rice, Toor Dal, Sugar", style = MaterialTheme.typography.bodyMedium) },
                        singleLine = true,
                        shape = AppShapes.Medium,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { sellPriceFocusRequester.requestFocus() }),
                        isError = (showValidationErrors && name.isBlank()) || isDuplicate,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = if ((showValidationErrors && name.isBlank()) || isDuplicate) DebitRed else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(nameFocusRequester)
                            .testTag("rate_item_name_input")
                    )

                    if (showValidationErrors && name.isBlank()) {
                        Text(
                            text = "Please enter an item name",
                            color = DebitRed,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    } else if (isDuplicate) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = DebitRed,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Item already exists in $category",
                                color = DebitRed,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // 2. CATEGORY PILLS
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Category",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(
                            items = activeCategories,
                            key = { cat -> "sheet_cat_$cat" },
                            contentType = { "sheet_category_pill" }
                        ) { cat ->
                            val isSelected = cat == category
                            Surface(
                                shape = AppShapes.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                border = BorderStroke(
                                    0.5.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .clip(AppShapes.Medium)
                                    .clickable {
                                        val prevDefault = inferDefaultUnit(category)
                                        category = cat
                                        if (!isUnitManuallySelected || unit == prevDefault) {
                                            unit = inferDefaultUnit(cat)
                                        }
                                    }
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        item(
                            key = "pick_vector_icon_btn",
                            contentType = "pick_vector_icon_btn"
                        ) {
                            Surface(
                                shape = AppShapes.Medium,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .clip(AppShapes.Medium)
                                    .clickable { showCategoryIconPicker = true }
                            ) {
                                Text(
                                    text = "+ New",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // 3. MULTIPLE SIZES / VARIANTS OPT-IN TICKMARK
                Surface(
                    shape = AppShapes.Medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f),
                    border = BorderStroke(
                        0.5.dp,
                        if (hasMultipleVariants) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AppShapes.Medium)
                        .clickable {
                            hasMultipleVariants = !hasMultipleVariants
                            if (hasMultipleVariants && variants.isEmpty()) {
                                val defaultBuy = unitBuyStr.toDoubleOrNull() ?: 0.0
                                val defaultSell = sellPriceStr.toDoubleOrNull() ?: 0.0
                                variants.add(
                                    com.example.data.RateVariant(
                                        label = "",
                                        unit = unit,
                                        qty = (qtyStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001),
                                        buyRate = defaultBuy,
                                        sellPrice = defaultSell,
                                        sellPriceStr = if (defaultSell > 0.0) sellPriceStr else ""
                                    )
                                )
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(
                            checked = hasMultipleVariants,
                            onCheckedChange = { checked ->
                                hasMultipleVariants = checked
                                if (checked && variants.isEmpty()) {
                                    val defaultBuy = unitBuyStr.toDoubleOrNull() ?: 0.0
                                    val defaultSell = sellPriceStr.toDoubleOrNull() ?: 0.0
                                    variants.add(
                                        com.example.data.RateVariant(
                                            label = "",
                                            unit = unit,
                                            qty = (qtyStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001),
                                            buyRate = defaultBuy,
                                            sellPrice = defaultSell,
                                            sellPriceStr = if (defaultSell > 0.0) sellPriceStr else ""
                                        )
                                    )
                                }
                            },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .size(20.dp)
                                .testTag("toggle_multiple_variants_checkbox")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "This item has multiple sizes/variants",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "e.g. 500mL and 1ltr, or Small/Medium/Large",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HairlineDivider()

            // ============================================================
            // SECTION 2: PRICING & COST
            // ============================================================
            if (!hasMultipleVariants) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PRICING & COST",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.5.sp
                        )

                        // Toggle between Standard Pricing and MRP & Discount % Calculator
                        Surface(
                            shape = AppShapes.Medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Surface(
                                    onClick = { isDiscountMode = false },
                                    shape = AppShapes.Small,
                                    color = if (!isDiscountMode) MaterialTheme.colorScheme.primary else Color.Transparent
                                ) {
                                    Text(
                                        text = "Standard",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (!isDiscountMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    onClick = { isDiscountMode = true },
                                    shape = AppShapes.Small,
                                    color = if (isDiscountMode) MaterialTheme.colorScheme.primary else Color.Transparent
                                ) {
                                    Text(
                                        text = "MRP % Mode",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDiscountMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Optional MRP & Discount % Calculator Card
                    val mrpReducedMotion = LocalReducedMotion.current
                    AnimatedVisibility(
                        visible = isDiscountMode,
                        enter = expandVertically(
                            animationSpec = AppMotion.standardIntSizeSpec(mrpReducedMotion)
                        ) + fadeIn(animationSpec = AppMotion.fadeInSpec(mrpReducedMotion)),
                        exit = shrinkVertically(
                            animationSpec = AppMotion.standardIntSizeSpec(mrpReducedMotion)
                        ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(mrpReducedMotion))
                    ) {
                        Surface(
                            shape = AppShapes.Medium,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "MRP & Discount Calculator (Auto-fills Buy & Sell)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = mrpStr,
                                        onValueChange = { newMrp ->
                                            mrpStr = newMrp
                                            val mrpVal = newMrp.toDoubleOrNull() ?: 0.0
                                            if (mrpVal > 0) {
                                                val bDisc = buyDiscountStr.toDoubleOrNull() ?: 0.0
                                                val sDisc = sellDiscountStr.toDoubleOrNull() ?: 0.0
                                                val calcUnitBuy = mrpVal * (1.0 - bDisc / 100.0)
                                                val calcSell = mrpVal * (1.0 - sDisc / 100.0)
                                                unitBuyStr = formatAutoCalc(calcUnitBuy)
                                                val q = (qtyStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001)
                                                totalBuyStr = formatAutoCalc(calcUnitBuy * q)
                                                sellPriceStr = formatAutoCalc(calcSell)
                                            }
                                        },
                                        textStyle = LocalTextStyle.current.tabularNumbers(),
                                        label = { Text("MRP ($currencySymbol)", fontSize = 11.sp) },
                                        singleLine = true,
                                        shape = AppShapes.Medium,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = buyDiscountStr,
                                        onValueChange = { newBDisc ->
                                            buyDiscountStr = newBDisc
                                            val mrpVal = mrpStr.toDoubleOrNull() ?: 0.0
                                            val bDisc = newBDisc.toDoubleOrNull() ?: 0.0
                                            if (mrpVal > 0) {
                                                val calcUnitBuy = mrpVal * (1.0 - bDisc / 100.0)
                                                unitBuyStr = formatAutoCalc(calcUnitBuy)
                                                val q = (qtyStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001)
                                                totalBuyStr = formatAutoCalc(calcUnitBuy * q)
                                            }
                                        },
                                        textStyle = LocalTextStyle.current.tabularNumbers(),
                                        label = { Text("Buy Disc %", fontSize = 11.sp) },
                                        singleLine = true,
                                        shape = AppShapes.Medium,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = sellDiscountStr,
                                        onValueChange = { newSDisc ->
                                            sellDiscountStr = newSDisc
                                            val mrpVal = mrpStr.toDoubleOrNull() ?: 0.0
                                            val sDisc = newSDisc.toDoubleOrNull() ?: 0.0
                                            if (mrpVal > 0) {
                                                val calcSell = mrpVal * (1.0 - sDisc / 100.0)
                                                sellPriceStr = formatAutoCalc(calcSell)
                                            }
                                        },
                                        textStyle = LocalTextStyle.current.tabularNumbers(),
                                        label = { Text("Sell Disc %", fontSize = 11.sp) },
                                        singleLine = true,
                                        shape = AppShapes.Medium,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Row 1: Selling Price Input + Stock Quantity Input (Aligned Labels & Prefix)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Selling Price Field
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Selling Price ($currencySymbol/$unit)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            OutlinedTextField(
                                value = sellPriceStr,
                                onValueChange = {
                                    sellPriceStr = it.replace("₹", "").replace("$", "")
                                    if (showValidationErrors && it.isNotBlank()) showValidationErrors = false
                                },
                                textStyle = LocalTextStyle.current.tabularNumbers(),
                                placeholder = { Text("0.00", style = MaterialTheme.typography.bodyMedium) },
                                singleLine = true,
                                prefix = {
                                    Text(
                                        text = "$currencySymbol ",
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                shape = AppShapes.Medium,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { qtyFocusRequester.requestFocus() }),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(sellPriceFocusRequester)
                                    .testTag("rate_item_sell_price_input")
                            )
                        }

                        // Stock Quantity Field (#7 grouped with Unit)
                        Column(
                            modifier = Modifier.width(114.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Stock Qty ($unit)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            OutlinedTextField(
                                value = qtyTextFieldValue,
                                onValueChange = { newVal ->
                                    qtyTextFieldValue = newVal
                                    qtyStr = newVal.text
                                    val parsedQ = newVal.text.toDoubleOrNull()
                                    if (parsedQ != null && parsedQ > 0) {
                                        val unitVal = unitBuyStr.toDoubleOrNull()
                                        val totalVal = totalBuyStr.toDoubleOrNull()
                                        if (unitVal != null && unitVal > 0) {
                                            totalBuyStr = formatAutoCalc(unitVal * parsedQ)
                                        } else if (totalVal != null && totalVal > 0) {
                                            unitBuyStr = formatAutoCalc(totalVal / parsedQ)
                                        }
                                    }
                                },
                                textStyle = LocalTextStyle.current.tabularNumbers(),
                                placeholder = { Text("1") },
                                singleLine = true,
                                shape = AppShapes.Medium,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { unitBuyFocusRequester.requestFocus() }),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(qtyFocusRequester)
                                    .onFocusChanged { focusState ->
                                        if (focusState.isFocused && qtyTextFieldValue.text.isNotEmpty()) {
                                            qtyTextFieldValue = qtyTextFieldValue.copy(
                                                selection = TextRange(0, qtyTextFieldValue.text.length)
                                            )
                                        }
                                    }
                                    .testTag("rate_item_qty_input")
                            )
                        }
                    }

                    // Horizontal Segmented Unit Selector (#7 - replaces cramped vertical stack)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Unit of Measure",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(
                                items = unitOptions,
                                key = { u -> "unit_seg_$u" },
                                contentType = { "unit_segment" }
                            ) { u ->
                                val isSelectedUnit = u.equals(unit, ignoreCase = true)
                                Surface(
                                    onClick = {
                                        unit = u
                                        isUnitManuallySelected = true
                                    },
                                    shape = AppShapes.Medium,
                                    color = if (isSelectedUnit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        0.5.dp,
                                        if (isSelectedUnit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.testTag("unit_segment_$u")
                                ) {
                                    Text(
                                        text = u,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelectedUnit) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelectedUnit) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Row 2: Dedicated Purchase Cost Group (#7: Buy Rate per Unit vs Total Purchase Cost)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Purchase Cost (Buy Rate vs Total Cost)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 1. Buy Cost per Unit (₹/Unit)
                            OutlinedTextField(
                                value = unitBuyStr,
                                onValueChange = { newVal ->
                                    unitBuyStr = newVal
                                    val parsedUnit = newVal.toDoubleOrNull()
                                    val parsedQ = (qtyStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001)
                                    if (parsedUnit != null && parsedQ > 0) {
                                        totalBuyStr = formatAutoCalc(parsedUnit * parsedQ)
                                    } else if (newVal.isBlank()) {
                                        totalBuyStr = ""
                                    }
                                },
                                textStyle = LocalTextStyle.current.tabularNumbers(),
                                label = { Text("Buy / $unit ($currencySymbol)", fontSize = 11.5.sp, maxLines = 1) },
                                placeholder = { Text("0.00") },
                                singleLine = true,
                                prefix = {
                                    Text(
                                        text = "$currencySymbol ",
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                shape = AppShapes.Medium,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { totalBuyFocusRequester.requestFocus() }),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(unitBuyFocusRequester)
                                    .testTag("rate_item_unit_buy_price_input")
                            )

                            // 2. Total Purchase Cost (₹ for Qty)
                            OutlinedTextField(
                                value = totalBuyStr,
                                onValueChange = { newVal ->
                                    totalBuyStr = newVal
                                    val parsedTotal = newVal.toDoubleOrNull()
                                    val parsedQ = (qtyStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001)
                                    if (parsedTotal != null && parsedQ > 0) {
                                        unitBuyStr = formatAutoCalc(parsedTotal / parsedQ)
                                    } else if (newVal.isBlank()) {
                                        unitBuyStr = ""
                                    }
                                },
                                textStyle = LocalTextStyle.current.tabularNumbers(),
                                label = { Text("Total Cost ($currencySymbol)", fontSize = 11.5.sp, maxLines = 1) },
                                placeholder = { Text("0.00") },
                                singleLine = true,
                                prefix = {
                                    Text(
                                        text = "$currencySymbol ",
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                shape = AppShapes.Medium,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(totalBuyFocusRequester)
                                    .testTag("rate_item_buy_rate_input")
                            )
                        }

                        // Quick Markup Chips when Unit Buy Cost is entered
                        if (parsedUnitBuy > 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Markup:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                listOf(5, 10, 15, 20, 25).forEach { pct ->
                                    Surface(
                                        onClick = {
                                            val calcSell = parsedUnitBuy * (1.0 + pct / 100.0)
                                            sellPriceStr = formatAutoCalc(calcSell)
                                        },
                                        shape = AppShapes.Small,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "+$pct%",
                                            style = AmountTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Live Profit, Markup & Margin Badge (#7: explicitly labels both Markup and Margin)
                    if (parsedSell > 0 && parsedUnitBuy > 0) {
                        val profitLedgerColors = LocalLedgerColors.current
                        val markupAndMarginLabel = com.example.feature.items.ItemsViewModel.formatMarkupAndMargin(parsedUnitBuy, parsedSell)
                        Surface(
                            shape = AppShapes.Medium,
                            color = if (liveProfit >= 0) profitLedgerColors.creditContainer else profitLedgerColors.debitContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (liveProfit >= 0) Icons.Outlined.TrendingUp else Icons.Outlined.TrendingDown,
                                            contentDescription = null,
                                            tint = if (liveProfit >= 0) profitLedgerColors.creditStrong else profitLedgerColors.debitStrong,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${if (liveProfit >= 0) "Profit" else "Loss"}: ${Formatters.formatCurrency(Math.abs(liveProfit), currencySymbol)}/$unit",
                                            style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (liveProfit >= 0) profitLedgerColors.creditStrong else profitLedgerColors.debitStrong
                                        )
                                    }

                                    TintedBadge(
                                        text = markupAndMarginLabel,
                                        tone = if (liveProfit >= 0) BadgeTone.Credit else BadgeTone.Debit,
                                        tabularDigits = true
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // MULTI-VARIANT REPEATABLE BLOCK STRUCTURE
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SIZES & VARIANTS (${variants.size})",
                            style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.5.sp
                        )
                    }

                    variants.forEachIndexed { vIndex, v ->
                        key(v.id) {
                            // Local text states per variant so decimal points (".") and empty text can be typed smoothly without cursor jumping
                            var vQtyText by remember(v.id) {
                                mutableStateOf(
                                    if (v.qty % 1.0 == 0.0) v.qty.toLong().toString() else formatAutoCalc(v.qty)
                                )
                            }
                            var vUnitBuyText by remember(v.id) {
                                val initUnitBuy = if (v.qty > 0) v.buyRate / v.qty else v.buyRate
                                mutableStateOf(if (initUnitBuy > 0) formatAutoCalc(initUnitBuy) else "")
                            }
                            var vTotalBuyText by remember(v.id) {
                                mutableStateOf(if (v.buyRate > 0) formatAutoCalc(v.buyRate) else "")
                            }

                            Surface(
                                shape = AppShapes.Large,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Variant Header Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = "${vIndex + 1}",
                                                    style = AmountTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = if (v.label.isNotBlank()) v.label else "Size / Variant Block",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        if (variants.size > 1) {
                                            IconButton(
                                                onClick = { variants.removeAt(vIndex) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "Remove Variant",
                                                    tint = DebitRed,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Row 1: Variant Label (Free text) + Selling Price
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = v.label,
                                            onValueChange = { newLabel ->
                                                variants[vIndex] = variants[vIndex].copy(label = newLabel)
                                            },
                                            label = { Text("Size Label (e.g. 500g)") },
                                            singleLine = true,
                                            shape = AppShapes.Medium,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier
                                                .weight(1.1f)
                                                .testTag("variant_label_input_$vIndex")
                                        )

                                        OutlinedTextField(
                                            value = v.sellPriceStr,
                                            onValueChange = { newSell ->
                                                val cleanSell = newSell.replace("₹", "").replace("$", "").trim()
                                                val sellNum = cleanSell.toDoubleOrNull() ?: 0.0
                                                variants[vIndex] = variants[vIndex].copy(sellPrice = sellNum, sellPriceStr = cleanSell)
                                            },
                                            textStyle = LocalTextStyle.current.tabularNumbers(),
                                            label = { Text("Sell ($currencySymbol)") },
                                            singleLine = true,
                                            shape = AppShapes.Medium,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .testTag("variant_sell_price_input_$vIndex")
                                        )
                                    }

                                    // Row 2: Purchase & Inventory Cost inline row (Qty | Buy/Unit | Total Buy) for variant
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = vQtyText,
                                            onValueChange = { newQtyStr ->
                                                vQtyText = newQtyStr
                                                val parsedQ = newQtyStr.toDoubleOrNull()
                                                if (parsedQ != null && parsedQ > 0.0) {
                                                    val unitVal = vUnitBuyText.toDoubleOrNull()
                                                    val totalVal = vTotalBuyText.toDoubleOrNull()
                                                    val newTotal = when {
                                                        unitVal != null && unitVal > 0.0 -> {
                                                            vTotalBuyText = formatAutoCalc(unitVal * parsedQ)
                                                            unitVal * parsedQ
                                                        }
                                                        totalVal != null && totalVal > 0.0 -> {
                                                            vUnitBuyText = formatAutoCalc(totalVal / parsedQ)
                                                            totalVal
                                                        }
                                                        else -> variants[vIndex].buyRate
                                                    }
                                                    variants[vIndex] = variants[vIndex].copy(qty = parsedQ, buyRate = newTotal)
                                                }
                                            },
                                            textStyle = LocalTextStyle.current.tabularNumbers(),
                                            label = { Text("Qty", fontSize = 11.sp) },
                                            placeholder = { Text("1") },
                                            singleLine = true,
                                            shape = AppShapes.Medium,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier.weight(0.8f)
                                        )

                                        OutlinedTextField(
                                            value = vUnitBuyText,
                                            onValueChange = { newBuyStr ->
                                                vUnitBuyText = newBuyStr
                                                val parsedBuy = newBuyStr.toDoubleOrNull()
                                                val activeQ = (vQtyText.toDoubleOrNull() ?: variants[vIndex].qty).coerceAtLeast(0.0001)
                                                if (parsedBuy != null && parsedBuy >= 0.0) {
                                                    val total = parsedBuy * activeQ
                                                    vTotalBuyText = if (total > 0) formatAutoCalc(total) else ""
                                                    variants[vIndex] = variants[vIndex].copy(qty = activeQ, buyRate = total)
                                                } else if (newBuyStr.isBlank()) {
                                                    vTotalBuyText = ""
                                                    variants[vIndex] = variants[vIndex].copy(buyRate = 0.0)
                                                }
                                            },
                                            textStyle = LocalTextStyle.current.tabularNumbers(),
                                            label = { Text("Buy/Unit ($currencySymbol)", fontSize = 11.sp) },
                                            placeholder = { Text("0.00") },
                                            singleLine = true,
                                            shape = AppShapes.Medium,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier.weight(1.1f)
                                        )

                                        OutlinedTextField(
                                            value = vTotalBuyText,
                                            onValueChange = { newTotalStr ->
                                                vTotalBuyText = newTotalStr
                                                val parsedTotal = newTotalStr.toDoubleOrNull()
                                                val activeQ = (vQtyText.toDoubleOrNull() ?: variants[vIndex].qty).coerceAtLeast(0.0001)
                                                if (parsedTotal != null && parsedTotal >= 0.0) {
                                                    val unitCost = parsedTotal / activeQ
                                                    vUnitBuyText = if (unitCost > 0) formatAutoCalc(unitCost) else ""
                                                    variants[vIndex] = variants[vIndex].copy(qty = activeQ, buyRate = parsedTotal)
                                                } else if (newTotalStr.isBlank()) {
                                                    vUnitBuyText = ""
                                                    variants[vIndex] = variants[vIndex].copy(buyRate = 0.0)
                                                }
                                            },
                                            textStyle = LocalTextStyle.current.tabularNumbers(),
                                            label = { Text("Total Buy ($currencySymbol)", fontSize = 11.sp) },
                                            placeholder = { Text("0.00") },
                                            singleLine = true,
                                            shape = AppShapes.Medium,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier.weight(1.1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Add Another Size button
                    OutlinedButton(
                        onClick = {
                            variants.add(
                                com.example.data.RateVariant(
                                    label = "",
                                    unit = unit,
                                    qty = 1.0,
                                    buyRate = 0.0,
                                    sellPrice = 0.0,
                                    sellPriceStr = ""
                                )
                            )
                        },
                        shape = AppShapes.Medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_another_size_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+ Add Another Size", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // ============================================================
            // SECTION 4: BOTTOM ACTION BAR + INLINE DISABLED REASON (#37)
            // ============================================================
            if (!isFormValid) {
                val invalidReason = when {
                    name.trim().isBlank() -> "Enter an item name to enable Save"
                    isDuplicate -> "An item named '${name.trim()}' already exists in $category"
                    hasMultipleVariants && variants.isEmpty() -> "Add at least one size / variant to save"
                    else -> "Please complete required fields to save"
                }
                Text(
                    text = invalidReason,
                    style = MaterialTheme.typography.labelSmall,
                    color = DebitRed,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Ghost / TextButton Cancel (matches iOS convention)
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Solid Full-Accent Primary Action Button (Disabled when name or sell price is invalid)
                Button(
                    onClick = { handleSave() },
                    enabled = isFormValid && !isSubmitting,
                    shape = AppShapes.Large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .padding(start = 16.dp)
                        .weight(1f)
                        .testTag("save_rate_item_button")
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (existingItem == null) "Save & Add" else "Update Item",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }

    // Inline Category Vector Icon Search & Picker Dialog
    if (showCategoryIconPicker) {
        CategoryIconPickerDialog(
            onDismiss = { showCategoryIconPicker = false },
            onConfirm = { catName, iconKey, iconUrl ->
                category = catName
                onAddCategoryWithIcon?.invoke(catName, iconKey, iconUrl)
                showCategoryIconPicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PriceHistorySheet(
    item: RateItemEntity,
    initialVariantId: String? = null,
    currencySymbol: String,
    isPinned: Boolean = false,
    onTogglePin: () -> Unit = {},
    onDismiss: () -> Unit,
    onUpdateHistory: (RateItemEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val variants = remember(item) { item.getVariants() }
    val isMultiVariant = item.hasVariants()

    var selectedVariantId by rememberSaveable(item.id, initialVariantId) {
        mutableStateOf(
            initialVariantId?.takeIf { id -> variants.any { it.id == id } }
                ?: variants.firstOrNull()?.id
                ?: ""
        )
    }

    val selectedVariant = remember(variants, selectedVariantId) {
        variants.firstOrNull { it.id == selectedVariantId } ?: variants.firstOrNull()
    }

    val activeFallbackQty = remember(item, selectedVariant, isMultiVariant) {
        if (isMultiVariant && selectedVariant != null) selectedVariant.qty else item.qty
    }

    val activeHistoryJson = remember(item, selectedVariant, isMultiVariant) {
        if (isMultiVariant && selectedVariant != null) {
            if (selectedVariant.priceHistoryJson.isNotBlank() && selectedVariant.priceHistoryJson != "[]") {
                selectedVariant.priceHistoryJson
            } else {
                val initialPoint = PricePoint(
                    date = if (item.lastUpdated > 0) item.lastUpdated else System.currentTimeMillis(),
                    buyRate = selectedVariant.buyRate,
                    sellPrice = selectedVariant.sellPrice,
                    sellPriceStr = selectedVariant.sellPriceStr,
                    qty = selectedVariant.qty.takeIf { it > 0.0 }
                )
                encodePriceHistory(listOf(initialPoint))
            }
        } else {
            if (item.priceHistoryJson.isNotBlank() && item.priceHistoryJson != "[]") {
                item.priceHistoryJson
            } else {
                val initialPoint = PricePoint(
                    date = if (item.lastUpdated > 0) item.lastUpdated else System.currentTimeMillis(),
                    buyRate = item.buyRate,
                    sellPrice = item.sellPrice,
                    sellPriceStr = item.sellPriceStr,
                    qty = item.qty.takeIf { it > 0.0 }
                )
                encodePriceHistory(listOf(initialPoint))
            }
        }
    }

    var historyList by remember(activeHistoryJson) {
        val raw = parsePriceHistory(activeHistoryJson)
        // Filter out consecutive duplicate/unchanged price points (#36)
        val deduplicated = raw.fold(emptyList<PricePoint>()) { acc, point ->
            val prev = acc.lastOrNull()
            if (prev != null &&
                Math.abs(prev.buyRate - point.buyRate) < 0.005 &&
                Math.abs(prev.sellPrice - point.sellPrice) < 0.005 &&
                prev.sellPriceStr.trim() == point.sellPriceStr.trim()
            ) {
                acc
            } else {
                acc + point
            }
        }
        mutableStateOf(deduplicated)
    }

    // Guarantee starting 1st entry is logged and saved if empty
    LaunchedEffect(item.id, selectedVariantId, historyList.isEmpty()) {
        if (historyList.isEmpty()) {
            val activeBuy = selectedVariant?.buyRate ?: item.buyRate
            val activeSell = selectedVariant?.sellPrice ?: item.sellPrice
            val activeSellStr = selectedVariant?.sellPriceStr ?: item.sellPriceStr
            val activeQtyVal = (selectedVariant?.qty ?: item.qty).takeIf { it > 0.0 }
            val initialPoint = PricePoint(
                date = if (item.lastUpdated > 0) item.lastUpdated else System.currentTimeMillis(),
                buyRate = activeBuy,
                sellPrice = activeSell,
                sellPriceStr = activeSellStr,
                qty = activeQtyVal
            )
            val initialList = listOf(initialPoint)
            historyList = initialList
            if (isMultiVariant && selectedVariant != null) {
                val updatedV = selectedVariant.copy(priceHistoryJson = encodePriceHistory(initialList))
                val newVariants = variants.map { if (it.id == updatedV.id) updatedV else it }
                onUpdateHistory(item.copy(variantsJson = RateItemEntity.encodeVariants(newVariants)))
            } else {
                onUpdateHistory(item.copy(priceHistoryJson = encodePriceHistory(initialList)))
            }
        }
    }

    var showAddPricePointDialog by remember { mutableStateOf(false) }
    var editingPricePointIndex by remember { mutableStateOf<Int?>(null) }
    var isGraphExpanded by remember(item.id, historyList.size) { mutableStateOf(historyList.size >= 2) }
    val view = LocalView.current
    val isDark = isAppInDarkTheme()
    val sheetLedgerColors = LocalLedgerColors.current

    val animatedBgColor by animateColorAsState(
        targetValue = if (isGraphExpanded) MaterialTheme.colorScheme.primary else sheetLedgerColors.creditContainer,
        animationSpec = tween(220),
        label = "graphToggleBg"
    )
    val animatedIconColor by animateColorAsState(
        targetValue = if (isGraphExpanded) MaterialTheme.colorScheme.onPrimary else sheetLedgerColors.creditStrong,
        animationSpec = tween(220),
        label = "graphToggleIcon"
    )
    val reducedMotion = com.example.ui.components.LocalReducedMotion.current
    val buttonScale by animateFloatAsState(
        targetValue = if (isGraphExpanded) 1.05f else 1.0f,
        animationSpec = com.example.ui.components.AppMotion.standardSpec(reducedMotion),
        label = "graphToggleScale"
    )

    com.example.ui.components.LedgerSheet(
        onDismissRequest = onDismiss,
        containerColor = elevatedSurfaceColor(isDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
                .padding(20.dp)
                .animateContentSize(
                    animationSpec = com.example.ui.components.AppMotion.standardIntSizeSpec(reducedMotion)
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val currentSellNumeric = if (isMultiVariant && selectedVariant != null) {
                        selectedVariant.sellPrice
                    } else {
                        item.sellPrice
                    }
                    val currentSellDisplay = if (isMultiVariant && selectedVariant != null) {
                        selectedVariant.getDisplaySellPrice()
                    } else {
                        item.getDisplaySellPrice()
                    }
                    val currentBuyRateRaw = if (isMultiVariant && selectedVariant != null) {
                        selectedVariant.buyRate
                    } else {
                        item.buyRate
                    }
                    val currentPerUnitBuy = com.example.data.RatePricingHelper.computePerUnitBuyPrice(
                        buyRate = currentBuyRateRaw,
                        quantity = activeFallbackQty
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Text(
                            text = "Sell:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        AnimatedRollingText(
                            text = "$currencySymbol$currentSellDisplay",
                            numericValue = currentSellNumeric,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "•  Buy/unit:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        AnimatedRollingText(
                            text = Formatters.formatCurrency(currentPerUnitBuy, currencySymbol),
                            numericValue = currentPerUnitBuy,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Small Pin / Unpin Button inside Item Detail Popup
                    val pinBgColor by animateColorAsState(
                        targetValue = if (isPinned) MaterialTheme.colorScheme.primary else sheetLedgerColors.creditContainer,
                        animationSpec = tween(220),
                        label = "detailPinBg"
                    )
                    val pinIconColor by animateColorAsState(
                        targetValue = if (isPinned) MaterialTheme.colorScheme.onPrimary else sheetLedgerColors.creditStrong,
                        animationSpec = tween(220),
                        label = "detailPinIcon"
                    )
                    Surface(
                        onClick = {
                            AppHaptics.toggle(view, !isPinned)
                            onTogglePin()
                        },
                        shape = CircleShape,
                        color = pinBgColor,
                        border = BorderStroke(
                            0.5.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = if (isPinned) 1f else 0.25f)
                        ),
                        shadowElevation = CardElevations.Resting,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("detail_popup_pin_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (isPinned) "Unpin item" else "Pin item",
                                tint = pinIconColor,
                                modifier = Modifier
                                    .size(19.dp)
                                    .graphicsLayer { rotationZ = if (isPinned) 35f else 0f }
                            )
                        }
                    }

                    // Circular Graph Toggle Button
                    Surface(
                        onClick = {
                            AppHaptics.toggle(view, !isGraphExpanded)
                            isGraphExpanded = !isGraphExpanded
                        },
                        shape = CircleShape,
                        color = animatedBgColor,
                        border = BorderStroke(
                            0.5.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = if (isGraphExpanded) 1f else 0.25f)
                        ),
                        shadowElevation = CardElevations.Resting,
                        modifier = Modifier
                            .size(42.dp)
                            .graphicsLayer {
                                scaleX = buttonScale
                                scaleY = buttonScale
                            }
                            .testTag("toggle_price_history_graph_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.ShowChart,
                                contentDescription = if (isGraphExpanded) "Collapse price history graph" else "Expand price history graph",
                                tint = animatedIconColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("close_price_history_sheet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Centered Horizontal Variant Pill Selector (ONLY when 2+ variants exist)
            if (isMultiVariant) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    variants.forEach { v ->
                        val isSelected = (v.id == selectedVariant?.id)
                        val pillBg = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        val pillText = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        val pillBorder = if (isSelected) null else restingCardBorder(isDark)

                        Surface(
                            onClick = {
                                AppHaptics.light(view)
                                selectedVariantId = v.id
                            },
                            shape = AppShapes.Large,
                            color = pillBg,
                            border = pillBorder,
                            shadowElevation = CardElevations.Resting,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .widthIn(max = 140.dp)
                                .testTag("variant_pill_${v.id}")
                        ) {
                            Text(
                                text = v.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = pillText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Collapsible Price History Graph (Red = Buy, Green = Sell)
            AnimatedVisibility(
                visible = isGraphExpanded,
                enter = expandVertically(
                    animationSpec = com.example.ui.components.AppMotion.standardIntSizeSpec(reducedMotion)
                ) + fadeIn(animationSpec = com.example.ui.components.AppMotion.fadeInSpec(reducedMotion, 180)),
                exit = shrinkVertically(
                    animationSpec = com.example.ui.components.AppMotion.standardIntSizeSpec(reducedMotion)
                ) + fadeOut(animationSpec = com.example.ui.components.AppMotion.fadeOutSpec(reducedMotion, 150))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FluentPriceHistoryChart(
                        history = historyList,
                        currencySymbol = currencySymbol,
                        fallbackQty = activeFallbackQty
                    )

                    HairlineDivider()
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "History (${historyList.size})",
                    style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Button(
                    onClick = { showAddPricePointDialog = true },
                    shape = AppShapes.Medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Price", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                }
            }

            if (historyList.isEmpty()) {
                val historyLang = com.example.ui.i18n.LocalAppLanguage.current
                PremiumEmptyState(
                    type = EmptyStateType.PRICE_HISTORY,
                    title = AppStrings.noPriceHistoryTitle(historyLang),
                    subtitle = AppStrings.noPriceHistorySubtitle(historyLang),
                    actionLabel = "Add Price",
                    onActionClick = { showAddPricePointDialog = true },
                    actionTestTag = "price_history_empty_add_button",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    itemsIndexed(
                        items = historyList,
                        key = { _, point -> "${point.date}_${point.sellPrice}_${point.buyRate}" },
                        contentType = { _, _ -> "price_history_row" }
                    ) { index, point ->

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ),
                            shape = AppShapes.Medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = Formatters.formatDate(point.date),
                                            style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )

                                    }
                                    Text(
                                        text = Formatters.formatTime(point.date),
                                        style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    val sellFormatted = point.sellPrice.takeIf { it > 0 }?.let {
                                        Formatters.formatCurrency(it, currencySymbol)
                                    } ?: "$currencySymbol${point.getDisplaySellPrice()}"
                                    Text(
                                        text = "SELL: $sellFormatted",
                                        style = MaterialTheme.typography.bodyLarge.tabularNumbers(),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val perUnitBuy = com.example.data.RatePricingHelper.computeEntryPerUnitBuyPrice(
                                        buyRate = point.buyRate,
                                        entryQty = point.qty,
                                        fallbackQty = activeFallbackQty
                                    )
                                    Text(
                                        text = "Buy/unit: ${Formatters.formatCurrency(perUnitBuy, currencySymbol)}",
                                        style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Row {
                                    IconButton(
                                        onClick = { editingPricePointIndex = index },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit History Entry", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            val newList = historyList.toMutableList()
                                            newList.removeAt(index)
                                            historyList = newList
                                            val updatedJson = encodePriceHistory(newList)
                                            val latest = newList.firstOrNull()
                                            if (isMultiVariant && selectedVariant != null) {
                                                val updatedV = selectedVariant.copy(
                                                    priceHistoryJson = updatedJson,
                                                    buyRate = latest?.buyRate ?: selectedVariant.buyRate,
                                                    sellPrice = latest?.sellPrice ?: selectedVariant.sellPrice,
                                                    sellPriceStr = latest?.sellPriceStr ?: selectedVariant.sellPriceStr
                                                )
                                                val newVariants = variants.map { if (it.id == updatedV.id) updatedV else it }
                                                onUpdateHistory(item.copy(variantsJson = RateItemEntity.encodeVariants(newVariants)))
                                            } else {
                                                val updatedItem = item.copy(
                                                    priceHistoryJson = updatedJson,
                                                    buyRate = latest?.buyRate ?: item.buyRate,
                                                    sellPrice = latest?.sellPrice ?: item.sellPrice,
                                                    sellPriceStr = latest?.sellPriceStr ?: item.sellPriceStr
                                                )
                                                onUpdateHistory(updatedItem)
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete Entry", tint = DebitRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

        }
    }

    // Add Past Price History Dialog
    if (showAddPricePointDialog) {
        val dialogVariants = remember(item) { item.getVariants() }
        HistoricalPriceRecordDialog(
            title = "Add Price Record",
            itemName = item.name,
            currencySymbol = currencySymbol,
            variants = dialogVariants,
            initialBuyRate = 0.0,
            initialSellPriceStr = "",
            initialTimestamp = System.currentTimeMillis(),
            onDismiss = { showAddPricePointDialog = false },
            onSave = { timestamp, buyNum, sellStr ->
                val sellNum = sellStr.toDoubleOrNull() ?: 0.0
                val newPoint = PricePoint(
                    date = timestamp,
                    buyRate = buyNum,
                    sellPrice = sellNum,
                    sellPriceStr = sellStr,
                    qty = activeFallbackQty.takeIf { it > 0.0 }
                )
                val newList = (historyList + newPoint)
                    .distinctBy { (it.date / 1000) to (it.sellPriceStr.ifBlank { it.sellPrice.toString() }) }
                    .sortedByDescending { it.date }
                historyList = newList
                val updatedJson = encodePriceHistory(newList)
                val latest = newList.firstOrNull()
                if (isMultiVariant && selectedVariant != null) {
                    val updatedV = selectedVariant.copy(
                        priceHistoryJson = updatedJson,
                        buyRate = latest?.buyRate ?: selectedVariant.buyRate,
                        sellPrice = latest?.sellPrice ?: selectedVariant.sellPrice,
                        sellPriceStr = latest?.sellPriceStr ?: selectedVariant.sellPriceStr
                    )
                    val newVariants = variants.map { if (it.id == updatedV.id) updatedV else it }
                    onUpdateHistory(item.copy(variantsJson = RateItemEntity.encodeVariants(newVariants)))
                } else {
                    val updatedItem = item.copy(
                        priceHistoryJson = updatedJson,
                        buyRate = latest?.buyRate ?: item.buyRate,
                        sellPrice = latest?.sellPrice ?: item.sellPrice,
                        sellPriceStr = latest?.sellPriceStr ?: item.sellPriceStr
                    )
                    onUpdateHistory(updatedItem)
                }
                showAddPricePointDialog = false
            },
            onSaveVariantRate = { variantId, timestamp, buyNum, sellStr ->
                val sellNum = sellStr.toDoubleOrNull() ?: 0.0
                val matchedVariantQty = dialogVariants.firstOrNull { it.id == variantId }?.qty?.takeIf { it > 0.0 }
                val updatedVariants = dialogVariants.map { v ->
                    if (v.id == variantId) v.copy(buyRate = buyNum, sellPrice = sellNum, sellPriceStr = sellStr)
                    else v
                }
                val updatedVariantsJson = RateItemEntity.encodeVariants(updatedVariants)
                val newPoint = PricePoint(
                    date = timestamp,
                    buyRate = buyNum,
                    sellPrice = sellNum,
                    sellPriceStr = sellStr,
                    qty = matchedVariantQty ?: activeFallbackQty.takeIf { it > 0.0 }
                )
                val newList = (historyList + newPoint)
                    .distinctBy { (it.date / 1000) to (it.sellPriceStr.ifBlank { it.sellPrice.toString() }) }
                    .sortedByDescending { it.date }
                historyList = newList
                val historyJson = encodePriceHistory(newList)
                val updatedItem = item.copy(
                    variantsJson = updatedVariantsJson,
                    hasMultipleVariants = true,
                    priceHistoryJson = historyJson
                )
                onUpdateHistory(updatedItem)
                showAddPricePointDialog = false
            }
        )
    }

    // Edit Existing Price Point Dialog
    if (editingPricePointIndex != null) {
        val targetPoint = historyList[editingPricePointIndex!!]
        val dialogVariants = remember(item) { item.getVariants() }
        HistoricalPriceRecordDialog(
            title = "Edit Price Record",
            itemName = item.name,
            currencySymbol = currencySymbol,
            variants = dialogVariants,
            initialBuyRate = targetPoint.buyRate,
            initialSellPriceStr = targetPoint.getDisplaySellPrice(),
            initialTimestamp = targetPoint.date,
            onDismiss = { editingPricePointIndex = null },
            onSave = { timestamp, buyNum, sellStr ->
                val sellNum = sellStr.toDoubleOrNull() ?: 0.0
                val updatedPoint = PricePoint(
                    date = timestamp,
                    buyRate = buyNum,
                    sellPrice = sellNum,
                    sellPriceStr = sellStr,
                    qty = targetPoint.qty ?: activeFallbackQty.takeIf { it > 0.0 }
                )
                val newList = historyList.toMutableList()
                newList[editingPricePointIndex!!] = updatedPoint
                val sortedList = newList.sortedByDescending { it.date }
                historyList = sortedList
                val updatedJson = encodePriceHistory(sortedList)
                val latest = sortedList.firstOrNull()
                if (isMultiVariant && selectedVariant != null) {
                    val updatedV = selectedVariant.copy(
                        priceHistoryJson = updatedJson,
                        buyRate = latest?.buyRate ?: selectedVariant.buyRate,
                        sellPrice = latest?.sellPrice ?: selectedVariant.sellPrice,
                        sellPriceStr = latest?.sellPriceStr ?: selectedVariant.sellPriceStr
                    )
                    val newVariants = variants.map { if (it.id == updatedV.id) updatedV else it }
                    onUpdateHistory(item.copy(variantsJson = RateItemEntity.encodeVariants(newVariants)))
                } else {
                    val updatedItem = item.copy(
                        priceHistoryJson = updatedJson,
                        buyRate = latest?.buyRate ?: item.buyRate,
                        sellPrice = latest?.sellPrice ?: item.sellPrice,
                        sellPriceStr = latest?.sellPriceStr ?: item.sellPriceStr
                    )
                    onUpdateHistory(updatedItem)
                }
                editingPricePointIndex = null
            },
            onSaveVariantRate = { variantId, timestamp, buyNum, sellStr ->
                val sellNum = sellStr.toDoubleOrNull() ?: 0.0
                val matchedVariantQty = dialogVariants.firstOrNull { it.id == variantId }?.qty?.takeIf { it > 0.0 }
                val updatedVariants = dialogVariants.map { v ->
                    if (v.id == variantId) v.copy(buyRate = buyNum, sellPrice = sellNum, sellPriceStr = sellStr)
                    else v
                }
                val updatedVariantsJson = RateItemEntity.encodeVariants(updatedVariants)
                val updatedPoint = PricePoint(
                    date = timestamp,
                    buyRate = buyNum,
                    sellPrice = sellNum,
                    sellPriceStr = sellStr,
                    qty = targetPoint.qty ?: matchedVariantQty ?: activeFallbackQty.takeIf { it > 0.0 }
                )
                val newList = historyList.toMutableList()
                if (editingPricePointIndex!! < newList.size) {
                    newList[editingPricePointIndex!!] = updatedPoint
                }
                val sortedList = newList.sortedByDescending { it.date }
                historyList = sortedList
                val historyJson = encodePriceHistory(sortedList)
                val updatedItem = item.copy(
                    variantsJson = updatedVariantsJson,
                    hasMultipleVariants = true,
                    priceHistoryJson = historyJson
                )
                onUpdateHistory(updatedItem)
                editingPricePointIndex = null
            }
        )
    }
}

@Composable
fun VariantPricingTable(
    variants: List<RateVariant>,
    currencySymbol: String,
    modifier: Modifier = Modifier,
    selectedVariantId: String? = null,
    onVariantSelect: ((RateVariant) -> Unit)? = null
) {
    val isDark = isAppInDarkTheme()
    val ledgerColors = LocalLedgerColors.current
    val tableBorderColor = restingCardBorderColor(isDark)
    val headerBgColor = MaterialTheme.colorScheme.surfaceVariant
    val rowBgColor = MaterialTheme.colorScheme.surface
    val selectedRowBgColor = ledgerColors.creditContainer
    val textPrimaryColor = MaterialTheme.colorScheme.onSurface
    val textMutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = AppShapes.Medium,
        color = rowBgColor,
        border = BorderStroke(0.5.dp, tableBorderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Table Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBgColor)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "VARIANT / SIZE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = textMutedColor,
                    modifier = Modifier.weight(1.2f)
                )
                Text(
                    text = "BUY COST",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = textMutedColor,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1.0f)
                )
                Text(
                    text = "SELL PRICE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = textMutedColor,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1.0f)
                )
            }

            HairlineDivider(color = tableBorderColor)

            // Table Body Rows
            variants.forEachIndexed { index, variant ->
                val isSelected = selectedVariantId == variant.id
                val currentBg = if (isSelected) selectedRowBgColor else rowBgColor

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(currentBg)
                        .then(
                            if (onVariantSelect != null) {
                                Modifier.clickable { onVariantSelect(variant) }
                            } else Modifier
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Variant Label
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isSelected) 0.85f else 0.30f),
                            modifier = Modifier.size(6.dp)
                        ) {}
                        Text(
                            text = variant.label.ifBlank { "Standard" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = textPrimaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Buy Cost (per unit)
                    val unitSuffix = if (variant.unit.isNotBlank()) "/${variant.unit.lowercase()}" else ""
                    val buyText = if (variant.buyRate > 0) {
                        val eff = com.example.data.RatePricingHelper.computePerUnitBuyPrice(variant.buyRate, variant.qty)
                        if (eff % 1.0 == 0.0) "$currencySymbol${eff.toLong()}$unitSuffix"
                        else "$currencySymbol${String.format(java.util.Locale.US, "%.2f", eff)}$unitSuffix"
                    } else "—"

                    Text(
                        text = buyText,
                        style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
                        color = textMutedColor,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1.0f)
                    )

                    // Sell Price
                    Text(
                        text = "$currencySymbol${variant.getDisplaySellPrice()}",
                        style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
                        fontWeight = FontWeight.SemiBold,
                        color = ledgerColors.creditStrong,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1.0f)
                    )
                }

                if (index < variants.size - 1) {
                    HairlineDivider(color = tableBorderColor.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoricalPriceRecordDialog(
    title: String = "Add Price Record",
    itemName: String,
    currencySymbol: String,
    variants: List<RateVariant> = emptyList(),
    initialBuyRate: Double = 0.0,
    initialSellPriceStr: String = "",
    initialTimestamp: Long = System.currentTimeMillis(),
    onDismiss: () -> Unit,
    onSave: (timestamp: Long, buyRate: Double, sellPriceStr: String) -> Unit,
    onSaveVariantRate: (variantId: String, timestamp: Long, buyRate: Double, sellPriceStr: String) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current

    var selectedVariantId by remember(variants) { mutableStateOf(variants.firstOrNull()?.id ?: "") }
    val currentVariant = remember(selectedVariantId, variants) { variants.find { it.id == selectedVariantId } ?: variants.firstOrNull() }

    fun formatCleanHistRate(value: Double): String {
        if (value <= 0.0) return ""
        return if (value % 1.0 == 0.0) value.toLong().toString()
        else String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }

    val isEditingHistoryPoint = title.contains("Edit", ignoreCase = true)
    var buyStr by remember(currentVariant, isEditingHistoryPoint, initialBuyRate) {
        mutableStateOf(
            if (isEditingHistoryPoint && initialBuyRate > 0) formatCleanHistRate(initialBuyRate)
            else if (currentVariant != null && currentVariant.buyRate > 0) formatCleanHistRate(currentVariant.buyRate)
            else formatCleanHistRate(initialBuyRate)
        )
    }
    var sellStr by remember(currentVariant, isEditingHistoryPoint, initialSellPriceStr) {
        mutableStateOf(
            if (isEditingHistoryPoint && initialSellPriceStr.isNotBlank()) initialSellPriceStr
            else currentVariant?.getDisplaySellPrice() ?: initialSellPriceStr
        )
    }
    var selectedTimestamp by remember(initialTimestamp) { mutableLongStateOf(initialTimestamp) }
    var isSubmitting by remember { mutableStateOf(false) }

    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isVisible = true
    }

    val isToday = remember(selectedTimestamp) {
        val cal1 = Calendar.getInstance().apply { timeInMillis = selectedTimestamp }
        val cal2 = Calendar.getInstance()
        cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
        cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    val formattedDateText = remember(selectedTimestamp, isToday) {
        if (isToday) "Today, ${Formatters.formatDate(selectedTimestamp)}"
        else Formatters.formatDate(selectedTimestamp)
    }

    val isFormValid = buyStr.isNotBlank() || sellStr.isNotBlank()
    val isDark = isAppInDarkTheme()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            val updateReducedMotion = LocalReducedMotion.current
            AnimatedVisibility(
                visible = isVisible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = AppMotion.navigationIntOffsetSpec(updateReducedMotion)
                ) + fadeIn(animationSpec = AppMotion.fadeInSpec(updateReducedMotion)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = AppMotion.navigationIntOffsetSpec(updateReducedMotion)
                ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(updateReducedMotion))
            ) {
                val dialogLedgerColors = LocalLedgerColors.current
                val fieldBg = if (isDark) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
                Surface(
                    shape = AppShapes.SheetTop,
                    color = elevatedSurfaceColor(isDark),
                    tonalElevation = 0.dp,
                    shadowElevation = CardElevations.Resting,
                    border = restingCardBorder(isDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .softCardShadow(
                            isDark = isDark,
                            shape = AppShapes.SheetTop,
                            elevation = CardElevations.Modal
                        )
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { /* prevent dismiss */ }
                        .imePadding()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Header: Title + Subtitle + 44x44 Touch Target Close Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = if (title.contains("Edit", ignoreCase = true)) "Edit Price Record" else "Add Price Record",
                                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = itemName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (isDark) dialogLedgerColors.surfaceLevel3 else MaterialTheme.colorScheme.surfaceVariant)
                                    .testTag("close_price_record_dialog")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Multi-Variant Pricing Table (if item has variants)
                        if (variants.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "MULTI-VARIANT PRICING TABLE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    letterSpacing = 0.5.sp
                                )
                                VariantPricingTable(
                                    variants = variants,
                                    currencySymbol = currencySymbol,
                                    selectedVariantId = selectedVariantId,
                                    onVariantSelect = { v ->
                                        selectedVariantId = v.id
                                        buyStr = if (v.buyRate > 0) v.buyRate.toString() else ""
                                        sellStr = v.getDisplaySellPrice()
                                    }
                                )
                            }
                        }

                        // Unified Tappable iOS-Style Date Row
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "RECORD DATE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                letterSpacing = 0.5.sp
                            )

                            Surface(
                                shape = AppShapes.Large,
                                color = fieldBg,
                                border = restingCardBorder(isDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(AppShapes.Large)
                                    .clickable {
                                        val cal = Calendar.getInstance().apply { timeInMillis = selectedTimestamp }
                                        DatePickerDialog(
                                            context,
                                            if (isDark) android.R.style.Theme_DeviceDefault_Dialog else android.R.style.Theme_DeviceDefault_Light_Dialog,
                                            { _, y, m, d ->
                                                AppHaptics.selection(view)
                                                val newCal = Calendar.getInstance().apply {
                                                    set(Calendar.YEAR, y)
                                                    set(Calendar.MONTH, m)
                                                    set(Calendar.DAY_OF_MONTH, d)
                                                    set(Calendar.HOUR_OF_DAY, 12)
                                                    set(Calendar.MINUTE, 0)
                                                    set(Calendar.SECOND, 0)
                                                    set(Calendar.MILLISECOND, 0)
                                                }
                                                selectedTimestamp = newCal.timeInMillis
                                            },
                                            cal.get(Calendar.YEAR),
                                            cal.get(Calendar.MONTH),
                                            cal.get(Calendar.DAY_OF_MONTH)
                                        ).show()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarToday,
                                            contentDescription = null,
                                            tint = dialogLedgerColors.creditStrong,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = formattedDateText,
                                            style = MaterialTheme.typography.bodyLarge.tabularNumbers(),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowRight,
                                        contentDescription = "Select date",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Input Fields: Buy Cost & Selling Price
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            // 1. Buy Cost
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (currentVariant != null) "Buy Cost for ${currentVariant.label} ($currencySymbol)" else "Buy Cost ($currencySymbol)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                OutlinedTextField(
                                    value = buyStr,
                                    onValueChange = { buyStr = it },
                                    textStyle = LocalTextStyle.current.tabularNumbers(),
                                    placeholder = { Text("0.00", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                    singleLine = true,
                                    leadingIcon = {
                                        Text(
                                            text = currencySymbol,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp,
                                            color = dialogLedgerColors.creditStrong,
                                            modifier = Modifier.padding(start = 12.dp, end = 2.dp)
                                        )
                                    },
                                    shape = AppShapes.Large,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = restingCardBorderColor(isDark),
                                        focusedContainerColor = fieldBg,
                                        unfocusedContainerColor = fieldBg,
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("historical_buy_cost_input")
                                )
                            }

                            // 2. Selling Price
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (currentVariant != null) "Selling Price for ${currentVariant.label} ($currencySymbol)" else "Selling Price ($currencySymbol)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                OutlinedTextField(
                                    value = sellStr,
                                    onValueChange = { sellStr = it },
                                    textStyle = LocalTextStyle.current.tabularNumbers(),
                                    placeholder = { Text("0.00", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                    singleLine = true,
                                    leadingIcon = {
                                        Text(
                                            text = currencySymbol,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp,
                                            color = dialogLedgerColors.creditStrong,
                                            modifier = Modifier.padding(start = 12.dp, end = 2.dp)
                                        )
                                    },
                                    shape = AppShapes.Large,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = restingCardBorderColor(isDark),
                                        focusedContainerColor = fieldBg,
                                        unfocusedContainerColor = fieldBg,
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("historical_sell_price_input")
                                )
                            }
                        }

                        // Action Buttons (Cancel + Primary Action)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(
                                    text = "Cancel",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Button(
                                enabled = isFormValid && !isSubmitting,
                                onClick = {
                                    if (!isSubmitting) {
                                        isSubmitting = true
                                        AppHaptics.success(view)
                                        val buyNum = buyStr.toDoubleOrNull() ?: 0.0
                                        if (variants.isNotEmpty() && currentVariant != null) {
                                            onSaveVariantRate(currentVariant.id, selectedTimestamp, buyNum, sellStr)
                                        } else {
                                            onSave(selectedTimestamp, buyNum, sellStr)
                                        }
                                    }
                                },
                                shape = AppShapes.Large,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    disabledContainerColor = if (isDark) dialogLedgerColors.surfaceLevel3 else MaterialTheme.colorScheme.outlineVariant,
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .weight(1f)
                                    .padding(start = 16.dp)
                                    .testTag("save_price_record_button")
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (title.contains("Edit", ignoreCase = true)) "Save Changes" else "Add Entry",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
