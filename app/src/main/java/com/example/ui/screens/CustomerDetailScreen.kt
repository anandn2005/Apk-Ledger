package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomerEntity
import com.example.data.CustomerWithBalance
import com.example.data.InvoiceEntity
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import kotlinx.coroutines.launch
import com.example.ui.AppHaptics
import com.example.ui.Formatters
import com.example.ui.components.EditCustomerDialog
import com.example.ui.components.EditTransactionDialog
import com.example.ui.components.PremiumEmptyState
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.components.ScrollEdgeShadow
import com.example.ui.components.rememberCanScrollBack
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.ui.theme.*
import com.example.ui.utils.ReceiptData
import com.example.ui.utils.ReceiptGenerator
import com.example.ui.utils.StatementImageGenerator
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import com.example.ui.components.AnimatedRollingText
import com.example.ui.components.AppMotion
import com.example.ui.components.ConfirmActionSheet
import com.example.ui.components.EmptyStateType
import com.example.ui.components.IOSSegmentedControl
import com.example.ui.components.IOSSwitch
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.SwipeActionItem
import com.example.ui.components.SwipeActionRow
import com.example.ui.components.TransactionListSkeleton
import com.example.ui.components.cardPressScale
import com.example.ui.components.rememberDelayedSkeletonVisible
import com.example.ui.components.rememberSwipeActionController
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.TransactionMergeHelper
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun CustomerDetailScreen(
    customerWithBalance: CustomerWithBalance,
    transactions: List<TransactionEntity>,
    archivedTransactions: List<TransactionEntity> = emptyList(),
    currencySymbol: String,
    businessName: String = "",
    businessPhone: String = "",
    businessAddress: String = "",
    upiId: String = "",
    invoices: List<InvoiceEntity> = emptyList(),
    isLoading: Boolean = false,
    onBackClick: () -> Unit,
    onAddTransactionClick: (String) -> Unit,
    onUpdateTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onUpdateCustomer: (CustomerEntity) -> Unit = {},
    onDeleteSelectedTransactions: (List<TransactionEntity>) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onMergeTransactions: (
        customerId: String,
        transactionsToMerge: List<TransactionEntity>,
        customDescription: String
    ) -> Unit = { _, _, _ -> },
    onUnmergeTransaction: (TransactionEntity) -> Unit = {},
    onClearAndStartFresh: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val customer = customerWithBalance.customer
    val netBalance = customerWithBalance.netBalance
    val context = LocalContext.current
    val view = LocalView.current
    val currentLang = com.example.ui.i18n.LocalAppLanguage.current

    var showDeleteCustomerConfirmDialog by remember { mutableStateOf(false) }
    var showDeleteTxnsConfirmDialog by remember { mutableStateOf(false) }
    var deletingMergedTxn by remember { mutableStateOf<TransactionEntity?>(null) }
    var deletingSingleTxn by remember { mutableStateOf<TransactionEntity?>(null) }
    var showEditCustomerDialog by remember { mutableStateOf(false) }
    var editingTxn by remember { mutableStateOf<TransactionEntity?>(null) }
    var selectedTxnIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var expandedMergedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var previewReceiptData by remember { mutableStateOf<ReceiptData?>(null) }
    var mergeCandidates by remember { mutableStateOf<List<TransactionEntity>?>(null) }
    var mergeDefaultOldOnly by remember { mutableStateOf(false) }
    var showCompactLedgerSheet by remember { mutableStateOf(false) }
    var showPdfOptionsDialog by remember { mutableStateOf(false) }

    val isSelectionMode = selectedTxnIds.isNotEmpty()
    val thirtyDaysAgoMs = remember(transactions.size) {
        System.currentTimeMillis() - (30L * 24L * 3600L * 1000L)
    }
    val oldTransactions = remember(transactions, thirtyDaysAgoMs) {
        transactions.filter { it.date <= thirtyDaysAgoMs }
    }

    val listState = rememberLazyListState()
    val swipeController = rememberSwipeActionController(listState)
    val invoicesMap = remember(invoices) {
        val map = mutableMapOf<String, InvoiceEntity>()
        invoices.forEach { 
            map[it.id] = it
            if (it.invoiceNumber.isNotBlank()) map[it.invoiceNumber] = it
        }
        map
    }
    val canScrollBack = rememberCanScrollBack(listState)
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 78.dp, start = 16.dp, end = 16.dp)
            ) { data ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    UnifiedToastBanner(
                        message = data.visuals.message,
                        actionLabel = data.visuals.actionLabel,
                        onActionClick = if (data.visuals.actionLabel != null) {
                            { data.performAction() }
                        } else null
                    )
                }
            }
        },
        topBar = {
            if (isSelectionMode) {
                TopAppBar(
                    title = {
                        Text("${selectedTxnIds.size} Selected", style = MaterialTheme.typography.titleMedium.tabularNumbers(), fontWeight = FontWeight.SemiBold)
                    },
                    navigationIcon = {
                        IconButton(onClick = { selectedTxnIds = emptySet() }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear selection")
                        }
                    },
                    actions = {
                        if (selectedTxnIds.size >= 2) {
                            IconButton(
                                onClick = {
                                    AppHaptics.light(view)
                                    val selectedList = transactions.filter { selectedTxnIds.contains(it.id) }
                                    if (selectedList.size >= 2) {
                                        mergeDefaultOldOnly = false
                                        mergeCandidates = selectedList
                                    }
                                },
                                modifier = Modifier.testTag("merge_selected_txns_button")
                            ) {
                                Icon(
                                    Icons.Outlined.CallMerge,
                                    contentDescription = "Merge Selected Transactions",
                                    tint = CreditGreen
                                )
                            }
                        }

                        IconButton(onClick = {
                            selectedTxnIds = if (selectedTxnIds.size == transactions.size) {
                                emptySet()
                            } else {
                                transactions.map { it.id }.toSet()
                            }
                        }) {
                            Icon(Icons.Outlined.SelectAll, contentDescription = "Select All")
                        }

                        IconButton(onClick = {
                            AppHaptics.warning(view)
                            showDeleteTxnsConfirmDialog = true
                        }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete Selected", tint = DebitRed)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isDarkTopBar = isAppInDarkTheme()
                        // 1. Perfectly round back button container with calm hairline edge
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(if (isDarkTopBar) DarkSurface else MaterialTheme.colorScheme.surface)
                                .border(restingCardBorder(isDarkTopBar), CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true),
                                    onClick = onBackClick
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Spacer(modifier = Modifier.weight(1f))

                        Spacer(modifier = Modifier.width(8.dp))

                        // 3. Actions on the right with matching soft circular frosted containers
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (customer.phone.isNotBlank()) {
                                SoftCircularActionButton(
                                    icon = Icons.Outlined.Phone,
                                    contentDescription = "Call Customer",
                                    tint = MaterialTheme.colorScheme.primary,
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${customer.phone}"))
                                        context.startActivity(intent)
                                    }
                                )
                            }

                            // Single Combined Receipt Action Button
                            SoftCircularActionButton(
                                icon = Icons.Outlined.ReceiptLong,
                                contentDescription = "Receipt Viewer",
                                tint = MaterialTheme.colorScheme.primary,
                                onClick = {
                                    previewReceiptData = ReceiptGenerator.createCombinedReceiptData(
                                        customer = customer,
                                        transactions = transactions,
                                        invoices = invoices,
                                        businessName = businessName,
                                        businessAddress = businessAddress,
                                        businessPhone = businessPhone,
                                        upiId = upiId,
                                        currencySymbol = currencySymbol,
                                        netBalance = netBalance
                                    )
                                }
                            )

                            // One-tap Customer Statement PDF (#27) — asks whether to include archived history when available
                            SoftCircularActionButton(
                                icon = Icons.Outlined.PictureAsPdf,
                                contentDescription = "Share Statement PDF",
                                tint = CreditGreen,
                                onClick = {
                                    if (archivedTransactions.isNotEmpty()) {
                                        showPdfOptionsDialog = true
                                    } else {
                                        com.example.core.common.CustomerStatementPdfGenerator.generateAndShareStatement(
                                            context = context,
                                            customer = customer,
                                            transactions = transactions,
                                            businessName = businessName,
                                            businessPhone = businessPhone,
                                            businessAddress = businessAddress,
                                            upiId = upiId,
                                            currencySymbol = currencySymbol
                                        )
                                    }
                                }
                            )

                            SoftCircularActionButton(
                                icon = Icons.Outlined.Edit,
                                contentDescription = "Edit Customer",
                                tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = { showEditCustomerDialog = true }
                            )

                            SoftCircularActionButton(
                                icon = Icons.Outlined.Delete,
                                contentDescription = "Delete Customer",
                                tint = DebitRed,
                                onClick = {
                                    AppHaptics.warning(view)
                                    showDeleteCustomerConfirmDialog = true
                                }
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!isSelectionMode) {
                Surface(
                    tonalElevation = 0.dp,
                    shadowElevation = CardElevations.Resting,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HairlineDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Button(
                                onClick = {
                                    onAddTransactionClick(TransactionType.GAVE_CREDIT.name)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DebitRed,
                                    contentColor = Color.White
                                ),
                                shape = AppShapes.Large,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .springPressable {
                                        onAddTransactionClick(TransactionType.GAVE_CREDIT.name)
                                    }
                            ) {
                                Icon(Icons.Outlined.RemoveCircle, contentDescription = "Sale on credit", tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sale on credit", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            Button(
                                onClick = {
                                    onAddTransactionClick(TransactionType.GOT_PAYMENT.name)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CreditGreen,
                                    contentColor = Color.White
                                ),
                                shape = AppShapes.Large,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .springPressable {
                                    onAddTransactionClick(TransactionType.GOT_PAYMENT.name)
                                }
                        ) {
                            Icon(Icons.Outlined.AddCircle, contentDescription = "Payment received", tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Payment received", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val showTxnSkeleton = rememberDelayedSkeletonVisible(
                isLoading = isLoading && transactions.isEmpty()
            )
            val detailReducedMotion = LocalReducedMotion.current

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Top
            ) {
            // Balance Card
            item(key = "customer_balance_header", contentType = "balance_header") {
                Spacer(modifier = Modifier.height(6.dp))
                val isDark = isAppInDarkTheme()
                val ledgerColors = LocalLedgerColors.current
                val cardBg = when {
                    netBalance > 0 -> if (isDark) StatusEmeraldDarkBg else StatusEmeraldLight
                    netBalance < 0 -> if (isDark) StatusRedDarkBg else StatusRedLight
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val cardBorder = when {
                    netBalance > 0 -> ledgerColors.credit.copy(alpha = if (isDark) 0.30f else 0.25f)
                    netBalance < 0 -> ledgerColors.debit.copy(alpha = if (isDark) 0.30f else 0.25f)
                    else -> restingCardBorderColor(isDark)
                }

                val (avatarBg, avatarFg) = remember(customer.name, isDark) {
                    com.example.feature.customers.CustomersViewModel.avatarColorsForName(customer.name, isDark)
                }
                val avatarInitial = remember(customer.name) {
                    customer.name.trim().take(1).uppercase().ifBlank { "C" }
                }

                val cardSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                    with(sharedTransitionScope) {
                        Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "customer_card_${customer.id}"),
                            animatedVisibilityScope = animatedVisibilityScope,
                            boundsTransform = { _, _ -> spring(dampingRatio = 0.82f, stiffness = 380f) }
                        )
                    }
                } else Modifier

                val avatarSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                    with(sharedTransitionScope) {
                        Modifier.sharedElement(
                            state = rememberSharedContentState(key = "customer_avatar_${customer.id}"),
                            animatedVisibilityScope = animatedVisibilityScope,
                            boundsTransform = { _, _ -> spring(dampingRatio = 0.82f, stiffness = 380f) }
                        )
                    }
                } else Modifier

                val nameSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                    with(sharedTransitionScope) {
                        Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "customer_name_${customer.id}"),
                            animatedVisibilityScope = animatedVisibilityScope,
                            boundsTransform = { _, _ -> spring(dampingRatio = 0.82f, stiffness = 380f) }
                        )
                    }
                } else Modifier

                val balanceSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                    with(sharedTransitionScope) {
                        Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "customer_balance_${customer.id}"),
                            animatedVisibilityScope = animatedVisibilityScope,
                            boundsTransform = { _, _ -> spring(dampingRatio = 0.82f, stiffness = 380f) }
                        )
                    }
                } else Modifier

                Card(
                    shape = AppShapes.Large,
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(width = 0.5.dp, color = cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = CardElevations.Resting),
                    modifier = cardSharedModifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(end = 8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = avatarBg,
                                    border = BorderStroke(1.dp, avatarFg.copy(alpha = 0.25f)),
                                    modifier = avatarSharedModifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = avatarInitial,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = avatarFg
                                        )
                                    }
                                }

                                Text(
                                    text = customer.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = nameSharedModifier
                                )
                            }

                            TintedBadge(
                                text = when {
                                    netBalance > 0 -> "Receivable"
                                    netBalance < 0 -> "Payable"
                                    else -> "Settled"
                                },
                                tone = when {
                                    netBalance > 0 -> BadgeTone.Credit
                                    netBalance < 0 -> BadgeTone.Debit
                                    else -> BadgeTone.Neutral
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(Spacing.sm))

                        val formattedNetBalance = remember(netBalance, currencySymbol) {
                            Formatters.formatCurrency(Math.abs(netBalance), currencySymbol)
                        }
                        AnimatedRollingText(
                            text = formattedNetBalance,
                            numericValue = Math.abs(netBalance),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = when {
                                netBalance > 0 -> ledgerColors.creditStrong
                                netBalance < 0 -> ledgerColors.debitStrong
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = balanceSharedModifier
                        )

                        if (customer.area.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Area / Village: ${customer.area}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Quick Action Strip: Statement PDF (#27) & WhatsApp UPI Reminder (#25)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    if (archivedTransactions.isNotEmpty()) {
                                        showPdfOptionsDialog = true
                                    } else {
                                        com.example.core.common.CustomerStatementPdfGenerator.generateAndShareStatement(
                                            context = context,
                                            customer = customer,
                                            transactions = transactions,
                                            businessName = businessName,
                                            businessPhone = businessPhone,
                                            businessAddress = businessAddress,
                                            upiId = upiId,
                                            currencySymbol = currencySymbol
                                        )
                                    }
                                },
                                shape = AppShapes.Medium,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier.testTag("share_statement_pdf_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = CreditGreen, modifier = Modifier.size(14.dp))
                                    Text("PDF Statement", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                }
                            }

                            if (netBalance > 0) {
                                Surface(
                                    onClick = {
                                        val amountFormatted = Formatters.formatCurrency(Math.abs(netBalance), currencySymbol)
                                        val biz = businessName.ifBlank { "Our Store" }
                                        val upiLink = if (upiId.isNotBlank()) {
                                            "\nPay via UPI ($upiId): upi://pay?pa=${Uri.encode(upiId)}&pn=${Uri.encode(biz)}&am=${String.format(java.util.Locale.US, "%.2f", Math.abs(netBalance))}&cu=INR"
                                        } else ""
                                        val msg = "Namaste ${customer.name}, your pending balance with *$biz* is *$amountFormatted*.$upiLink\nThank you!"
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, msg)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Send Payment Reminder"))
                                    },
                                    shape = AppShapes.Medium,
                                    color = LocalLedgerColors.current.creditContainer,
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.testTag("whatsapp_upi_reminder_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.Outlined.Send, contentDescription = null, tint = LocalLedgerColors.current.creditStrong, modifier = Modifier.size(14.dp))
                                        Text("Remind + UPI", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = LocalLedgerColors.current.creditStrong, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "transactions_section_header", contentType = "section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transactions (${transactions.size})",
                        style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                        fontWeight = FontWeight.SemiBold
                    )

                    if (transactions.isNotEmpty() || archivedTransactions.isNotEmpty()) {
                        val hasOld = oldTransactions.isNotEmpty()
                        val hasArchived = archivedTransactions.isNotEmpty()
                        val highlight = hasOld || hasArchived
                        Surface(
                            onClick = {
                                AppHaptics.light(view)
                                showCompactLedgerSheet = true
                            },
                            shape = AppShapes.Pill,
                            color = if (highlight) StatusEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(
                                0.5.dp,
                                if (highlight) StatusEmerald.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.testTag("compact_merge_txns_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ViewAgenda,
                                    contentDescription = com.example.ui.i18n.AppStrings.compactView(currentLang),
                                    tint = if (highlight) StatusEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (hasOld) {
                                        "${com.example.ui.i18n.AppStrings.compactView(currentLang)} (${oldTransactions.size})"
                                    } else {
                                        com.example.ui.i18n.AppStrings.compactView(currentLang)
                                    },
                                    style = AmountTextStyle.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (highlight) CreditGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (showTxnSkeleton) {
                item(key = "transactions_skeleton", contentType = "skeleton") {
                    TransactionListSkeleton(count = 5)
                }
            } else if (transactions.isEmpty()) {
                item(key = "transactions_empty_state", contentType = "empty_state") {
                    PremiumEmptyState(
                        type = EmptyStateType.TRANSACTIONS,
                        title = com.example.ui.i18n.AppStrings.noTransactionsTitle(currentLang),
                        subtitle = com.example.ui.i18n.AppStrings.noTransactionsSubtitle(currentLang),
                        modifier = Modifier.padding(top = Spacing.lg)
                    )
                }
            } else {
                itemsIndexed(
                    items = transactions,
                    key = { _, txn -> txn.id },
                    contentType = { _, txn ->
                        when {
                            txn.isMergedParent() -> "customer_txn_merged"
                            txn.type == TransactionType.GAVE_CREDIT.name || txn.type == TransactionType.INVOICE_BILL.name -> "customer_txn_credit"
                            else -> "customer_txn_payment"
                        }
                    }
                ) { index, txn ->
                    val topGap = if (index == 0) {
                        0.dp
                    } else {
                        val prevTxn = transactions[index - 1]
                        if (Formatters.isSameCalendarDay(prevTxn.date, txn.date)) Spacing.xs else Spacing.md
                    }
                    val isSelected = selectedTxnIds.contains(txn.id)
                    val assocInvoice = invoicesMap[txn.invoiceRef]
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = AppMotion.fadeInSpec(detailReducedMotion),
                                fadeOutSpec = AppMotion.fadeOutSpec(detailReducedMotion),
                                placementSpec = AppMotion.standardIntOffsetSpec(detailReducedMotion)
                            )
                            .padding(top = topGap)
                    ) {
                        if (txn.isMergedParent()) {
                            val isExpanded = expandedMergedIds.contains(txn.id)
                            val ledgerColors = LocalLedgerColors.current
                            val primaryColor = MaterialTheme.colorScheme.primary
                            val mergedSwipeActions = remember(txn.id, primaryColor, ledgerColors.debit) {
                                listOf(
                                    SwipeActionItem(
                                        label = "Unmerge",
                                        icon = Icons.Outlined.CallSplit,
                                        containerColor = primaryColor,
                                        contentColor = Color.White,
                                        onClick = {
                                            AppHaptics.medium(view)
                                            expandedMergedIds = expandedMergedIds - txn.id
                                            onUnmergeTransaction(txn)
                                        },
                                        testTag = "merged_swipe_unmerge_${txn.id}"
                                    ),
                                    SwipeActionItem(
                                        label = "Delete",
                                        icon = Icons.Outlined.Delete,
                                        containerColor = ledgerColors.debit,
                                        contentColor = Color.White,
                                        onClick = { deletingMergedTxn = txn },
                                        testTag = "merged_swipe_delete_${txn.id}"
                                    )
                                )
                            }
                            SwipeActionRow(
                                itemKey = txn.id,
                                controller = swipeController,
                                actions = mergedSwipeActions,
                                enabled = !isSelectionMode,
                                shape = AppShapes.Large
                            ) {
                                MergedTransactionCard(
                                    txn = txn,
                                    currencySymbol = currencySymbol,
                                    isSelected = isSelected,
                                    isExpanded = isExpanded,
                                    onToggleExpand = {
                                        expandedMergedIds = if (isExpanded) {
                                            expandedMergedIds - txn.id
                                        } else {
                                            expandedMergedIds + txn.id
                                        }
                                    },
                                    onClick = {
                                        if (isSelectionMode) {
                                            AppHaptics.selection(view)
                                            selectedTxnIds = if (isSelected) selectedTxnIds - txn.id else selectedTxnIds + txn.id
                                        } else {
                                            expandedMergedIds = if (isExpanded) {
                                                expandedMergedIds - txn.id
                                            } else {
                                                expandedMergedIds + txn.id
                                            }
                                        }
                                    },
                                    onLongClick = {
                                        AppHaptics.medium(view)
                                        selectedTxnIds = if (isSelected) selectedTxnIds - txn.id else selectedTxnIds + txn.id
                                    },
                                    onEditNote = {
                                        editingTxn = txn
                                    },
                                    onUnmerge = {
                                        AppHaptics.medium(view)
                                        expandedMergedIds = expandedMergedIds - txn.id
                                        onUnmergeTransaction(txn)
                                    },
                                    onDelete = {
                                        deletingMergedTxn = txn
                                    }
                                )
                            }
                        } else {
                            val ledgerColors = LocalLedgerColors.current
                            val primaryColor = MaterialTheme.colorScheme.primary
                            val txnSwipeActions = remember(txn.id, primaryColor, ledgerColors.debit) {
                                listOf(
                                    SwipeActionItem(
                                        label = "Edit",
                                        icon = Icons.Outlined.Edit,
                                        containerColor = primaryColor,
                                        contentColor = Color.White,
                                        onClick = { editingTxn = txn },
                                        testTag = "txn_swipe_edit_${txn.id}"
                                    ),
                                    SwipeActionItem(
                                        label = "Delete",
                                        icon = Icons.Outlined.Delete,
                                        containerColor = ledgerColors.debit,
                                        contentColor = Color.White,
                                        onClick = { deletingSingleTxn = txn },
                                        testTag = "txn_swipe_delete_${txn.id}"
                                    )
                                )
                            }
                            SwipeActionRow(
                                itemKey = txn.id,
                                controller = swipeController,
                                actions = txnSwipeActions,
                                enabled = !isSelectionMode,
                                shape = AppShapes.Large
                            ) {
                                SwipeableTransactionItemCard(
                                    txn = txn,
                                    currencySymbol = currencySymbol,
                                    isSelected = isSelected,
                                    isSelectionMode = isSelectionMode,
                                    onClick = {
                                        if (isSelectionMode) {
                                            AppHaptics.selection(view)
                                            selectedTxnIds = if (isSelected) selectedTxnIds - txn.id else selectedTxnIds + txn.id
                                        } else {
                                            previewReceiptData = ReceiptGenerator.createReceiptData(
                                                txn = txn,
                                                customer = customer,
                                                businessName = businessName,
                                                businessAddress = businessAddress,
                                                businessPhone = businessPhone,
                                                upiId = upiId,
                                                currencySymbol = currencySymbol,
                                                associatedInvoice = assocInvoice
                                            )
                                        }
                                    },
                                    onToggleSelect = {
                                        AppHaptics.medium(view)
                                        selectedTxnIds = if (isSelected) selectedTxnIds - txn.id else selectedTxnIds + txn.id
                                    },
                                    onEdit = {
                                        editingTxn = txn
                                    },
                                    onDelete = {
                                        deletingSingleTxn = txn
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item(key = "transactions_bottom_spacer", contentType = "bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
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
    }
}

    if (showEditCustomerDialog) {
        EditCustomerDialog(
            customer = customer,
            onDismiss = { showEditCustomerDialog = false },
            onConfirm = { updated ->
                onUpdateCustomer(updated)
                showEditCustomerDialog = false
            }
        )
    }

    if (showDeleteCustomerConfirmDialog) {
        ConfirmActionSheet(
            title = "Delete Customer?",
            message = "Delete ${customer.name} and all associated records?",
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteCustomerConfirmDialog = false
                onDeleteCustomer(customer.id)
                onBackClick()
            },
            onDismiss = { showDeleteCustomerConfirmDialog = false }
        )
    }

    if (showDeleteTxnsConfirmDialog) {
        val selectedList = transactions.filter { selectedTxnIds.contains(it.id) }
        val underlyingCount = selectedList.sumOf {
            if (it.isMergedParent() && it.mergedChildren.isNotEmpty()) it.mergedChildren.size else 1
        }
        ConfirmActionSheet(
            title = "Delete ${selectedTxnIds.size} Selected?",
            message = if (underlyingCount > selectedList.size) {
                "This will delete ${selectedList.size} selected item(s) including $underlyingCount underlying entries."
            } else {
                "Selected transactions will be moved to trash."
            },
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteSelectedTransactions(selectedList)
                selectedTxnIds = emptySet()
                showDeleteTxnsConfirmDialog = false
            },
            onDismiss = { showDeleteTxnsConfirmDialog = false }
        )
    }

    val singleTxnToDelete = deletingSingleTxn
    if (singleTxnToDelete != null) {
        val amountFormatted = Formatters.formatCurrency(singleTxnToDelete.amount, currencySymbol)
        ConfirmActionSheet(
            title = "Delete Transaction?",
            message = "Remove this $amountFormatted entry from ${customer.name}'s ledger?",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteTransaction(singleTxnToDelete)
                deletingSingleTxn = null
            },
            onDismiss = { deletingSingleTxn = null },
            confirmTestTag = "confirm_delete_txn_button"
        )
    }

    val mergedToDelete = deletingMergedTxn
    if (mergedToDelete != null) {
        val childCount = mergedToDelete.mergedChildren.size
        ConfirmActionSheet(
            title = "Delete Merged Entry?",
            message = if (childCount > 0) {
                "This will delete all $childCount underlying entries inside \"${mergedToDelete.description.ifBlank { "Merged Entry" }}\". You can also use Unmerge to restore them instead."
            } else {
                "Delete this merged entry?"
            },
            confirmLabel = if (childCount > 0) "Delete All ($childCount)" else "Delete",
            onConfirm = {
                onDeleteTransaction(mergedToDelete)
                expandedMergedIds = expandedMergedIds - mergedToDelete.id
                deletingMergedTxn = null
            },
            onDismiss = { deletingMergedTxn = null },
            confirmTestTag = "confirm_delete_merged_button"
        )
    }

    if (editingTxn != null) {
        EditTransactionDialog(
            transaction = editingTxn!!,
            currencySymbol = currencySymbol,
            onDismiss = { editingTxn = null },
            onConfirm = { updated ->
                onUpdateTransaction(updated)
                editingTxn = null
            }
        )
    }

    if (previewReceiptData != null) {
        ReceiptPreviewDialog(
            receipt = previewReceiptData!!,
            onDismiss = { previewReceiptData = null }
        )
    }

    val activeMergeList = mergeCandidates
    if (activeMergeList != null && activeMergeList.size >= 2) {
        MergeTransactionsDialog(
            allCustomerTransactions = transactions,
            initialCandidates = activeMergeList,
            oldTransactionsCount = oldTransactions.size,
            initialOldOnly = mergeDefaultOldOnly,
            currencySymbol = currencySymbol,
            onDismiss = { mergeCandidates = null },
            onConfirmMerge = { txnsToMerge, description ->
                onMergeTransactions(
                    customer.id,
                    txnsToMerge,
                    description
                )
                selectedTxnIds = emptySet()
                mergeCandidates = null
            }
        )
    }

    if (showPdfOptionsDialog) {
        var includeArchivedInStatement by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showPdfOptionsDialog = false },
            title = { Text("PDF Statement", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${customer.name} has ${archivedTransactions.size} archived history entries.",
                        style = MaterialTheme.typography.bodyMedium.tabularNumbers()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppShapes.Medium)
                            .clickable { includeArchivedInStatement = !includeArchivedInStatement }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = includeArchivedInStatement,
                            onCheckedChange = { includeArchivedInStatement = it }
                        )
                        Text(
                            text = com.example.ui.i18n.AppStrings.includeArchivedInPdf(currentLang),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPdfOptionsDialog = false
                        com.example.core.common.CustomerStatementPdfGenerator.generateAndShareStatement(
                            context = context,
                            customer = customer,
                            transactions = transactions,
                            businessName = businessName,
                            businessPhone = businessPhone,
                            businessAddress = businessAddress,
                            upiId = upiId,
                            currencySymbol = currencySymbol,
                            archivedTransactions = archivedTransactions,
                            includeArchived = includeArchivedInStatement
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CreditGreen)
                ) {
                    Text("Share PDF", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPdfOptionsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCompactLedgerSheet) {
        CompactLedgerModalSheet(
            customerName = customer.name,
            activeTransactions = transactions,
            oldTransactions = oldTransactions,
            archivedTransactions = archivedTransactions,
            netBalance = netBalance,
            currencySymbol = currencySymbol,
            onDismiss = { showCompactLedgerSheet = false },
            onClearAndStartFresh = {
                showCompactLedgerSheet = false
                onClearAndStartFresh()
            },
            onShowNonZeroBalanceWarning = {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        com.example.ui.i18n.AppStrings.clearLedgerBalanceNotZeroMessage(currentLang)
                    )
                }
            },
            onSharePdfWithArchived = {
                showCompactLedgerSheet = false
                com.example.core.common.CustomerStatementPdfGenerator.generateAndShareStatement(
                    context = context,
                    customer = customer,
                    transactions = transactions,
                    businessName = businessName,
                    businessPhone = businessPhone,
                    businessAddress = businessAddress,
                    upiId = upiId,
                    currencySymbol = currencySymbol,
                    archivedTransactions = archivedTransactions,
                    includeArchived = true
                )
            }
        )
    }
}

/**
 * Swipeable Entry Card displaying:
 * - 3 Rows: Row 1 = Description (with text blur / overflow handling), Row 2 = Date/Time, Row 3 = Payment Mode Badge.
 * - Right to left gesture reveals Share Receipt, Edit & Delete action buttons.
 * - Clicking anywhere else automatically closes the swipe drag offset.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeableTransactionItemCard(
    txn: TransactionEntity,
    currencySymbol: String,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    onClick: () -> Unit = {},
    onToggleSelect: () -> Unit = {},
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val isGaveCredit = txn.type == TransactionType.GAVE_CREDIT.name || txn.type == TransactionType.INVOICE_BILL.name
    val isDue = txn.status == "DUE" || (isGaveCredit && txn.status != "PAID")
    val isSettledPaid = txn.status == "PAID"
    val isDark = isAppInDarkTheme()
    val ledgerColors = LocalLedgerColors.current
    val view = LocalView.current
    var showContextMenu by remember(txn.id) { mutableStateOf(false) }

    val cardInteractionSource = remember(txn.id) { MutableInteractionSource() }
    Box(modifier = Modifier.fillMaxWidth()) {
        // Clean, direct interaction card with iOS press scale & alpha dim (no Material ripple)
        Card(
            shape = AppShapes.Large,
            colors = CardDefaults.cardColors(
                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface
            ),
            border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                     else restingCardBorder(isDark),
            elevation = CardDefaults.cardElevation(defaultElevation = CardElevations.Resting),
            modifier = Modifier
                .fillMaxWidth()
                .cardPressScale(interactionSource = cardInteractionSource)
                .clip(AppShapes.Large)
                .combinedClickable(
                    interactionSource = cardInteractionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = {
                        if (isSelectionMode) {
                            onToggleSelect()
                        } else {
                            AppHaptics.medium(view)
                            showContextMenu = true
                        }
                    }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Selection or Status Icon
                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (isSettledPaid) CreditGreenLight else if (isGaveCredit) DebitRedLight else CreditGreenLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSettledPaid) Icons.Outlined.CheckCircle else if (isGaveCredit) Icons.Outlined.ArrowOutward else Icons.Outlined.SouthWest,
                            contentDescription = null,
                            tint = if (isSettledPaid) CreditGreen else if (isGaveCredit) DebitRed else CreditGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // 3-Row Content Layout: Description, Date/Time, Payment Mode & Status Badges
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    // Row 1: Description with White/Surface Blur text overflow handling
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val descText = if (txn.description.isNotBlank()) txn.description else if (isGaveCredit) "Sale / Credit Issued" else "Deposit Received"
                        Text(
                            text = descText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (descText.length > 25) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(32.dp)
                                    .fillMaxHeight()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                            )
                                        )
                                    )
                            )
                        }
                    }

                    // Row 2: Date & Time (memoized to prevent per-frame DateFormat allocations)
                    val formattedDateTime = remember(txn.date) {
                        "${Formatters.formatDate(txn.date)} • ${Formatters.formatTime(txn.date)}"
                    }
                    Text(
                        text = formattedDateTime,
                        style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Row 3: Payment Mode Badge + Status Badge (Never show duplicate "DUE DUE" chips #35)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val modeText = if (txn.paymentMethod.isNotBlank()) txn.paymentMethod else "CASH"
                        val showModeBadge = !(modeText.equals("DUE", ignoreCase = true) && isDue)
                        if (showModeBadge) {
                            Surface(
                                shape = AppShapes.Small,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = when (modeText.uppercase()) {
                                            "UPI" -> Icons.Outlined.QrCode
                                            "BANK", "TRANSFER" -> Icons.Outlined.AccountBalance
                                            "CHEQUE" -> Icons.Outlined.Receipt
                                            else -> Icons.Outlined.Payments
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = modeText.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Status Badge (PAID or DUE)
                        if (isSettledPaid) {
                            TintedBadge(
                                text = "PAID",
                                tone = BadgeTone.Credit,
                                icon = Icons.Outlined.CheckCircle,
                                compact = true,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        } else if (isDue) {
                            TintedBadge(
                                text = "DUE",
                                tone = BadgeTone.Warning,
                                icon = Icons.Outlined.Schedule,
                                compact = true,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                // Amount Column (Right side) - Strict Tabular Financial Typography
                Column(horizontalAlignment = Alignment.End) {
                    val displayPrefix = if (isSettledPaid) "" else if (isGaveCredit) "- " else "+ "
                    val formattedAmount = remember(txn.amount, currencySymbol, displayPrefix) {
                        displayPrefix + Formatters.formatCurrency(txn.amount, currencySymbol)
                    }
                    val amountColor = if (isSettledPaid) ledgerColors.creditStrong else if (isGaveCredit) ledgerColors.debitStrong else ledgerColors.creditStrong
                    Text(
                        text = formattedAmount,
                        style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                        fontWeight = FontWeight.SemiBold,
                        color = amountColor
                    )

                    Text(
                        text = if (isSettledPaid) "Settled" else if (isGaveCredit) "Sale on credit" else "Payment received",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = amountColor
                    )
                }
            }
        }

        DropdownMenu(
            expanded = showContextMenu,
            onDismissRequest = { showContextMenu = false },
            containerColor = elevatedSurfaceColor(isDark),
            shape = AppShapes.Large
        ) {
            DropdownMenuItem(
                text = { Text("Edit", fontWeight = FontWeight.Medium) },
                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                onClick = {
                    showContextMenu = false
                    AppHaptics.light(view)
                    onEdit()
                },
                modifier = Modifier.testTag("txn_menu_edit_${txn.id}")
            )
            DropdownMenuItem(
                text = { Text("Select", fontWeight = FontWeight.Medium) },
                leadingIcon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp)) },
                onClick = {
                    showContextMenu = false
                    onToggleSelect()
                },
                modifier = Modifier.testTag("txn_menu_select_${txn.id}")
            )
            DropdownMenuItem(
                text = { Text("Delete", fontWeight = FontWeight.Medium, color = ledgerColors.debitStrong) },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = ledgerColors.debitStrong,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    showContextMenu = false
                    onDelete()
                },
                modifier = Modifier.testTag("txn_menu_delete_${txn.id}")
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MergedTransactionCard(
    txn: TransactionEntity,
    currencySymbol: String,
    isSelected: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEditNote: () -> Unit,
    onUnmerge: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = isAppInDarkTheme()
    val children = remember(txn.mergedChildrenJson, txn.id) {
        txn.mergedChildren.sortedBy { it.date }
    }
    val isZeroSettled = kotlin.math.abs(txn.amount) <= 0.005
    val isNetDebit = !isZeroSettled && txn.isDebitEntry()
    val showDueBadge = isNetDebit && txn.status != "PAID"
    val neutralGray = MaterialTheme.colorScheme.onSurfaceVariant

    val accentColor = when {
        isZeroSettled -> neutralGray
        isNetDebit -> DebitRed
        else -> CreditGreen
    }
    val accentBg = when {
        isZeroSettled -> MaterialTheme.colorScheme.surfaceVariant
        isNetDebit -> DebitRedLight
        else -> CreditGreenLight
    }
    val amountDisplay = remember(txn.amount, currencySymbol, isZeroSettled, isNetDebit) {
        when {
            isZeroSettled -> "${currencySymbol}0"
            isNetDebit -> "\u2212 ${Formatters.formatCurrency(txn.amount, currencySymbol)}"
            else -> "+ ${Formatters.formatCurrency(txn.amount, currencySymbol)}"
        }
    }
    val subtitleText = when {
        isZeroSettled -> "Settled"
        isNetDebit -> "Sale on credit"
        else -> "Payment received"
    }
    val reducedMotion = LocalReducedMotion.current
    val cardInteractionSource = remember(txn.id) { MutableInteractionSource() }
    val chevronRotation = animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = AppMotion.standardSpec(reducedMotion),
        label = "MergedChevronRotation"
    )
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = AppShapes.Large,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                 else restingCardBorder(isDark),
        elevation = CardDefaults.cardElevation(defaultElevation = CardElevations.Resting),
        modifier = Modifier
            .fillMaxWidth()
            .cardPressScale(interactionSource = cardInteractionSource)
            .clip(AppShapes.Large)
            .combinedClickable(
                interactionSource = cardInteractionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("merged_transaction_card_${txn.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Parent Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(accentBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CallMerge,
                            contentDescription = "Merged Transaction",
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val titleText = txn.description.ifBlank {
                        if (children.isNotEmpty()) {
                            Formatters.formatMergedDateRange(children.first().date, children.last().date)
                        } else {
                            Formatters.formatMergedDateRange(txn.date, txn.date)
                        }
                    }
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleSmall.tabularNumbers(),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeLabel = if (children.isNotEmpty()) {
                            "MERGED \u00B7 ${children.size} ${if (children.size == 1) "entry" else "entries"}"
                        } else {
                            "MERGED"
                        }
                        TintedBadge(
                            text = badgeLabel,
                            tone = BadgeTone.Neutral,
                            icon = Icons.Outlined.CallMerge,
                            tabularDigits = true,
                            compact = true
                        )

                        if (showDueBadge) {
                            TintedBadge(
                                text = "DUE",
                                tone = BadgeTone.Warning,
                                icon = Icons.Outlined.Schedule,
                                compact = true
                            )
                        }
                    }
                }

                // Right Column: Signed Net Amount + Subtitle + Chevron & Actions
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = amountDisplay,
                        style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )

                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = accentColor
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("merged_actions_menu_${txn.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "Merged entry actions",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                if (children.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Unmerge (${children.size} entries)") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.CallSplit,
                                                contentDescription = null,
                                                tint = StatusEmerald
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onUnmerge()
                                        },
                                        modifier = Modifier.testTag("unmerge_menu_item_${txn.id}")
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Edit Note") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onEditNote()
                                    },
                                    modifier = Modifier.testTag("edit_note_menu_item_${txn.id}")
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", color = DebitRed) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = null,
                                            tint = DebitRed
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onDelete()
                                    },
                                    modifier = Modifier.testTag("delete_merged_menu_item_${txn.id}")
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleExpand,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("merged_expand_chevron_${txn.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = if (isExpanded) "Collapse merged details" else "Expand merged details",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = chevronRotation.value }
                            )
                        }
                    }
                }
            }

            // Accordion Expandable Children List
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
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                ) {
                    HairlineDivider(modifier = Modifier.padding(bottom = 10.dp))

                    if (children.isEmpty()) {
                        Text(
                            text = "Legacy merged summary — individual child entries were not stored separately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            // Thin vertical connector line
                            Box(
                                modifier = Modifier
                                    .padding(start = 10.dp, top = 4.dp, bottom = 4.dp)
                                    .width(1.5.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                children.forEach { child ->
                                    MergedChildRow(
                                        child = child,
                                        currencySymbol = currencySymbol
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Quick Parent Actions Strip inside expanded view
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onEditNote,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = AppShapes.Medium,
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("expanded_edit_note_button_${txn.id}")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit Note", fontSize = 11.5.sp)
                            }

                            OutlinedButton(
                                onClick = onUnmerge,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = AppShapes.Medium,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CreditGreenDark),
                                border = BorderStroke(0.5.dp, StatusEmerald.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("expanded_unmerge_button_${txn.id}")
                            ) {
                                Icon(Icons.Outlined.CallSplit, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Unmerge", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MergedChildRow(
    child: TransactionEntity,
    currencySymbol: String
) {
    val isChildDebit = child.isDebitEntry()
    val childColor = if (isChildDebit) DebitRed else CreditGreen
    val childAmountText = remember(child.amount, currencySymbol, isChildDebit) {
        val prefix = if (isChildDebit) "\u2212 " else "+ "
        prefix + Formatters.formatCurrency(child.amount, currencySymbol)
    }
    val childDateTime = remember(child.date) {
        "${Formatters.formatDate(child.date)} \u2022 ${Formatters.formatTime(child.date)}"
    }
    val childLabel = child.description.ifBlank {
        if (isChildDebit) "Sale on credit" else "Payment received"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = childLabel,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = childDateTime,
                style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            text = childAmountText,
            style = MaterialTheme.typography.bodySmall.tabularNumbers(),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = childColor
        )
    }
}

/**
 * Soft frosted circular action button replicating the subtle rounded icon containers from the reference design.
 */
@Composable
fun SoftCircularActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    val isDark = isAppInDarkTheme()
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (isDark) DarkSurface else MaterialTheme.colorScheme.surface)
            .border(restingCardBorder(isDark), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

private enum class MergeScopeFilter {
    DEBITS_ONLY,
    ALL_TYPES,
    CREDITS_ONLY
}

@Composable
private fun MergeTransactionsDialog(
    allCustomerTransactions: List<TransactionEntity>,
    initialCandidates: List<TransactionEntity>,
    oldTransactionsCount: Int,
    initialOldOnly: Boolean,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirmMerge: (
        txnsToMerge: List<TransactionEntity>,
        description: String
    ) -> Unit
) {
    val isDark = isAppInDarkTheme()
    val view = LocalView.current
    val thirtyDaysAgoMs = remember { System.currentTimeMillis() - (30L * 24L * 3600L * 1000L) }

    val openedFromAllOrOld = initialCandidates.size == allCustomerTransactions.size ||
        (oldTransactionsCount >= 2 && initialOldOnly)
    var filterOldOnly by remember { mutableStateOf(initialOldOnly) }

    val basePool = remember(filterOldOnly, initialCandidates, allCustomerTransactions, openedFromAllOrOld) {
        if (!openedFromAllOrOld) {
            initialCandidates
        } else if (filterOldOnly) {
            val old = allCustomerTransactions.filter { it.date <= thirtyDaysAgoMs }
            if (old.size >= 2) old else initialCandidates
        } else {
            allCustomerTransactions
        }
    }

    val poolDebits = remember(basePool) {
        basePool.filter { it.isDebitEntry() }
    }
    val poolCredits = remember(basePool) {
        basePool.filter { !it.isDebitEntry() }
    }

    var scopeFilter by remember(basePool) {
        mutableStateOf(MergeScopeFilter.ALL_TYPES)
    }

    val activeList = remember(basePool, poolDebits, poolCredits, scopeFilter) {
        when (scopeFilter) {
            MergeScopeFilter.DEBITS_ONLY -> poolDebits
            MergeScopeFilter.CREDITS_ONLY -> poolCredits
            MergeScopeFilter.ALL_TYPES -> basePool
        }
    }

    val preview = remember(activeList) {
        TransactionMergeHelper.previewMerge(activeList)
    }

    val autoDescription = preview?.defaultTitle ?: ""
    var customDescription by remember(autoDescription) { mutableStateOf(autoDescription) }
    val isValidMerge = activeList.size >= 2 && preview != null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = AppShapes.XLarge,
            color = elevatedSurfaceColor(isDark),
            border = restingCardBorder(isDark),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 500.dp)
                .softCardShadow(
                    isDark = isDark,
                    shape = AppShapes.XLarge,
                    elevation = CardElevations.Modal
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = StatusEmerald.copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.CallMerge,
                                    contentDescription = null,
                                    tint = StatusEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Merge into Single Entry",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "All originals stay viewable inside the merged row",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }

                if (openedFromAllOrOld && oldTransactionsCount >= 2 && allCustomerTransactions.size > oldTransactionsCount) {
                    Surface(
                        onClick = {
                            filterOldOnly = !filterOldOnly
                            AppHaptics.toggle(view, filterOldOnly)
                        },
                        shape = AppShapes.Medium,
                        color = if (filterOldOnly) StatusEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            0.5.dp,
                            if (filterOldOnly) StatusEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = if (filterOldOnly) StatusEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "30+ days old only ($oldTransactionsCount)",
                                    style = AmountTextStyle.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                            IOSSwitch(
                                checked = filterOldOnly,
                                onCheckedChange = { filterOldOnly = it },
                                contentDescription = "30+ days old only"
                            )
                        }
                    }
                }

                // Scope Segmented Control (All / Debits / Credits)
                if (poolDebits.size >= 2 || poolCredits.size >= 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ENTRIES TO INCLUDE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.7.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val scopeOptions = buildList {
                            add(Triple(MergeScopeFilter.ALL_TYPES, "All (${basePool.size})", "merge_scope_all"))
                            if (poolDebits.size >= 2) {
                                add(Triple(MergeScopeFilter.DEBITS_ONLY, "Debits (${poolDebits.size})", "merge_scope_debits"))
                            }
                            if (poolCredits.size >= 2) {
                                add(Triple(MergeScopeFilter.CREDITS_ONLY, "Credits (${poolCredits.size})", "merge_scope_credits"))
                            }
                        }
                        val selectedScopeIdx = scopeOptions.indexOfFirst { it.first == scopeFilter }.coerceAtLeast(0)
                        IOSSegmentedControl(
                            options = scopeOptions.map { it.second },
                            selectedIndex = selectedScopeIdx,
                            onOptionSelected = { idx -> scopeFilter = scopeOptions[idx].first },
                            optionTestTags = scopeOptions.map { it.third }
                        )
                    }
                }

                // Live Before -> After Balance Preview Card
                if (preview != null) {
                    val flatCount = preview.flattenedChildren.size
                    val netDisplayColor = when {
                        preview.isSettled -> MaterialTheme.colorScheme.onSurfaceVariant
                        preview.isNetDebit -> DebitRed
                        else -> CreditGreen
                    }
                    val netDisplayText = when {
                        preview.isSettled -> "${currencySymbol}0 (Settled)"
                        preview.isNetDebit -> "\u2212 ${Formatters.formatCurrency(preview.absNetAmount, currencySymbol)} (Sale on credit)"
                        else -> "+ ${Formatters.formatCurrency(preview.absNetAmount, currencySymbol)} (Payment received)"
                    }

                    val ledgerColors = LocalLedgerColors.current
                    Surface(
                        shape = AppShapes.Large,
                        color = ledgerColors.creditContainer,
                        border = BorderStroke(0.5.dp, ledgerColors.credit.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$flatCount ${if (flatCount == 1) "entry" else "entries"} \u2192 1 entry",
                                    style = AmountTextStyle.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = ledgerColors.creditStrong
                                )
                                TintedBadge(
                                    text = "Exact Balance",
                                    tone = BadgeTone.Credit,
                                    icon = Icons.Outlined.Verified,
                                    compact = true
                                )
                            }

                            if (preview.debitSum > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Debits total",
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "\u2212 ${Formatters.formatCurrency(preview.debitSum, currencySymbol)}",
                                        style = AmountTextStyle.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = DebitRed
                                    )
                                }
                            }

                            if (preview.creditSum > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Credits total",
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "+ ${Formatters.formatCurrency(preview.creditSum, currencySymbol)}",
                                        style = AmountTextStyle.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = CreditGreen
                                    )
                                }
                            }

                            HairlineDivider(color = StatusEmerald.copy(alpha = 0.2f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Net Total",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = netDisplayText,
                                    style = AmountTextStyle.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = netDisplayColor
                                )
                            }
                        }
                    }
                }

                // Editable Label (defaults to formatted date range)
                OutlinedTextField(
                    value = customDescription,
                    onValueChange = { customDescription = it },
                    label = { Text("Title / Date Range") },
                    singleLine = true,
                    shape = AppShapes.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("merge_summary_note_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = AppShapes.Medium,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            AppHaptics.success(view)
                            onConfirmMerge(
                                activeList,
                                customDescription
                            )
                        },
                        enabled = isValidMerge,
                        shape = AppShapes.Medium,
                        colors = ButtonDefaults.buttonColors(containerColor = CreditGreen),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("confirm_merge_transactions_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CallMerge,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val countLabel = preview?.flattenedChildren?.size ?: activeList.size
                        Text(
                            text = "Merge ($countLabel \u2192 1)",
                            style = LocalTextStyle.current.tabularNumbers(),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}


