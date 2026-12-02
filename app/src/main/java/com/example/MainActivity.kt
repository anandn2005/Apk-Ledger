package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomerEntity
import com.example.data.CustomerWithBalance
import com.example.data.TransactionType
import com.example.ui.LedgerUiState
import com.example.ui.LedgerViewModel
import com.example.ui.components.AddCustomerDialog
import com.example.ui.components.AddQuickSaleDepositSheet
import com.example.ui.components.AddTransactionDialog
import com.example.ui.components.AddTransactionOrPersonSheet
import com.example.ui.components.AppMotion
import com.example.ui.components.ExpandableSpeedDialFab
import com.example.ui.components.FloatingPillNavigation
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.ProvideReducedMotion
import com.example.ui.screens.*
import com.example.ui.theme.LedgerMateTheme
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    private val viewModel: LedgerViewModel by viewModels()
    private var pendingShortcutAction by mutableStateOf<String?>(null)
    private var pendingNoteIdToOpen by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingShortcutAction = intent.action
        if (intent.action == com.example.notes.NoteReminderScheduler.ACTION_OPEN_NOTE) {
            pendingNoteIdToOpen = intent.getStringExtra(com.example.notes.NoteReminderScheduler.EXTRA_NOTE_ID)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.ui.AppHaptics.isEnabled = com.example.data.AppPreferencesManager(this).isHapticFeedbackEnabled
        com.example.auth.configureAppCheck(this, intent)
        window.decorView.setBackgroundColor(android.graphics.Color.parseColor("#FAFCF9"))
        enableEdgeToEdge()
        pendingShortcutAction = intent?.action
        if (intent?.action == com.example.notes.NoteReminderScheduler.ACTION_OPEN_NOTE) {
            pendingNoteIdToOpen = intent?.getStringExtra(com.example.notes.NoteReminderScheduler.EXTRA_NOTE_ID)
        }

        // Cold-Start Acceleration: Pre-warm Firebase Auth and core configs on background IO dispatcher concurrently
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
            } catch (e: Exception) {
                // Ignore silent initialization errors if offline/not configured yet
            }
        }

        setContent {
            val state by viewModel.uiState.collectAsState()
            ProvideReducedMotion {
                com.example.ui.i18n.ProvideAppLanguage(language = state.selectedLanguage) {
                    LedgerMateTheme(darkTheme = state.isDarkMode) {
                    var isBypassAuth by remember { mutableStateOf(false) }

                    val isAuthenticated = state.authUser != null
                    if (!isAuthenticated && !isBypassAuth) {
                        LoginScreen(
                            isCheckingAuth = state.isCheckingAuth,
                            isSigningIn = state.isSigningIn,
                            onSignInWithGoogle = { ctx ->
                                viewModel.signInWithGoogle(ctx)
                            },
                            onSignInWithEmail = { email, pass ->
                                viewModel.signInWithEmail(email, pass)
                            },
                            onSignUpWithEmail = { email, pass, name ->
                                viewModel.signUpWithEmail(email, pass, name)
                            },
                            onSendPasswordReset = { email ->
                                viewModel.sendPasswordReset(email)
                            },
                            onContinueOffline = {
                                isBypassAuth = true
                            },
                            userMessage = state.userMessage,
                            currentLang = state.selectedLanguage
                        )
                    } else {
                        LedgerApp(
                            viewModel = viewModel,
                            shortcutAction = pendingShortcutAction,
                            pendingNoteIdToOpen = pendingNoteIdToOpen,
                            onClearShortcutAction = { pendingShortcutAction = null },
                            onClearPendingNoteId = { pendingNoteIdToOpen = null }
                        )
                    }
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun LedgerApp(
    viewModel: LedgerViewModel,
    shortcutAction: String? = null,
    pendingNoteIdToOpen: String? = null,
    onClearShortcutAction: () -> Unit = {},
    onClearPendingNoteId: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }

    // Dialog States
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var partyTypeToAdd by remember { mutableStateOf(CustomerEntity.PARTY_TYPE_CUSTOMER) }
    var showAddTransactionDialog by remember { mutableStateOf(false) }
    var initialTxnType by remember { mutableStateOf(TransactionType.GAVE_CREDIT.name) }
    var preselectedRateItemsForInvoice by remember { mutableStateOf<List<com.example.data.RateItemEntity>>(emptyList()) }
    var preselectedInvoiceItemsForInvoice by remember { mutableStateOf<List<com.example.data.InvoiceItem>>(emptyList()) }
    var preselectedCustomerIdForQuickEntry by remember { mutableStateOf<String?>(null) }
    var showAddRateItemSheet by remember { mutableStateOf(false) }
    var showAddTransactionOrPersonSheet by remember { mutableStateOf(false) }

    // Expandable Speed-Dial & Quick Sale/Deposit Modal States
    var isSpeedDialExpanded by remember { mutableStateOf(false) }
    var showQuickSaleDepositSheet by remember { mutableStateOf(false) }
    var quickEntryType by remember { mutableStateOf(TransactionType.GAVE_CREDIT.name) }
    var activeDateForQuickEntry by remember { mutableStateOf<Long?>(null) }
    var isRateItemSelectionMode by remember { mutableStateOf(false) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var targetNoteIdForEditor by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()

    LaunchedEffect(pendingNoteIdToOpen) {
        val requestedId = pendingNoteIdToOpen
        if (!requestedId.isNullOrBlank()) {
            if (viewModel.noteExists(requestedId)) {
                targetNoteIdForEditor = requestedId
                showNotesSheet = true
            }
            onClearPendingNoteId()
        }
    }

    // User Snackbar notification with consolidated Undo action
    LaunchedEffect(state.userMessage) {
        state.userMessage?.let { msg ->
            scope.launch {
                val hasUndo = viewModel.canUndo()
                val result = snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = if (hasUndo) "Undo" else null,
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.undoLastDelete()
                }
            }
            viewModel.clearUserMessage()
        }
    }

    // Home Screen Quick Actions / App Shortcuts dispatch
    LaunchedEffect(shortcutAction) {
        if (shortcutAction != null) {
            when (shortcutAction) {
                "com.example.ACTION_ADD_SALE" -> {
                    selectedTab = 1
                    quickEntryType = TransactionType.GAVE_CREDIT.name
                    showQuickSaleDepositSheet = true
                    onClearShortcutAction()
                }
                "com.example.ACTION_ADD_DEPOSIT" -> {
                    selectedTab = 1
                    quickEntryType = TransactionType.GOT_PAYMENT.name
                    showQuickSaleDepositSheet = true
                    onClearShortcutAction()
                }
                "com.example.ACTION_VIEW_TODAY" -> {
                    selectedTab = 1
                    activeDateForQuickEntry = System.currentTimeMillis()
                    onClearShortcutAction()
                }
                com.example.notes.NoteReminderScheduler.ACTION_OPEN_NOTE -> {
                    showNotesSheet = true
                    onClearShortcutAction()
                }
            }
        }
    }

    // Security Passcode Lock Screen Overlay
    if (!state.isUnlocked) {
        val appPrefs = remember { com.example.data.AppPreferencesManager(context) }
        PasscodeLockScreen(
            onVerifyPin = { pin -> viewModel.verifyPasscode(pin) },
            isBiometricEnabled = appPrefs.isBiometricEnabled,
            onBiometricSuccess = { viewModel.unlockWithBiometric() },
            isLockedOut = state.isLockedOut,
            getRemainingLockoutSeconds = { viewModel.getPinLockoutRemainingSeconds() },
            title = "Enter PIN",
            subtitle = if (appPrefs.isBiometricEnabled) "Enter 4-digit PIN or use Biometric Unlock" else ""
        )
    } else {
        NavHost(
            navController = navController,
            startDestination = "main_screen"
        ) {
            composable("main_screen") {
                val reducedMotion = LocalReducedMotion.current
                val density = LocalDensity.current
                val edgeSwipeWidthPx = remember(density) { with(density) { 26.dp.toPx() } }
                val dismissVelocityThresholdPx = remember(density) { with(density) { 850.dp.toPx() } }

                var containerWidthPx by remember { mutableFloatStateOf(0f) }
                val isDetailSelected = state.selectedCustomerWithBalance != null
                var retainedCustomer by remember { mutableStateOf<CustomerWithBalance?>(state.selectedCustomerWithBalance) }
                if (state.selectedCustomerWithBalance != null) {
                    retainedCustomer = state.selectedCustomerWithBalance
                }

                // 0f = main tabs visible, 1f = customer detail fully pushed in
                val detailProgress = remember { Animatable(if (isDetailSelected) 1f else 0f) }
                var isInteractiveBackActive by remember { mutableStateOf(false) }

                LaunchedEffect(isDetailSelected, reducedMotion) {
                    if (isDetailSelected) {
                        if (!isInteractiveBackActive) {
                            if (reducedMotion) {
                                detailProgress.snapTo(1f)
                            } else {
                                detailProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = AppMotion.navigationSpec(reducedMotion = false)
                                )
                            }
                        }
                    } else {
                        if (detailProgress.value > 0f) {
                            if (reducedMotion) {
                                detailProgress.snapTo(0f)
                            } else {
                                detailProgress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = AppMotion.navigationSpec(reducedMotion = false)
                                )
                            }
                        }
                        retainedCustomer = null
                    }
                }

                val hasBlockingModalOverlay = isSpeedDialExpanded ||
                    showQuickSaleDepositSheet ||
                    showAddTransactionOrPersonSheet ||
                    showAddRateItemSheet ||
                    showAddTransactionDialog ||
                    showAddCustomerDialog ||
                    showNotesSheet

                // Native Android 14+ Predictive Back + 3-button back for Customer Detail
                PredictiveBackHandler(enabled = isDetailSelected && !hasBlockingModalOverlay) { backEvents ->
                    try {
                        isInteractiveBackActive = true
                        backEvents.collect { backEvent ->
                            detailProgress.snapTo((1f - backEvent.progress).coerceIn(0f, 1f))
                        }
                        isInteractiveBackActive = false
                        if (reducedMotion) {
                            detailProgress.snapTo(0f)
                        } else {
                            detailProgress.animateTo(
                                targetValue = 0f,
                                animationSpec = AppMotion.navigationSpec(reducedMotion = false)
                            )
                        }
                        viewModel.selectCustomer(null)
                    } catch (_: CancellationException) {
                        isInteractiveBackActive = false
                        if (reducedMotion) {
                            detailProgress.snapTo(1f)
                        } else {
                            detailProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = AppMotion.navigationSpec(reducedMotion = false)
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.surface,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(
                                    bottom = when {
                                        state.selectedCustomerWithBalance != null -> 88.dp
                                        !isRateItemSelectionMode -> 94.dp
                                        else -> 22.dp
                                    },
                                    start = 20.dp,
                                    end = 20.dp
                                )
                                .zIndex(150f)
                        ) { data ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                com.example.ui.theme.UnifiedToastBanner(
                                    message = data.visuals.message,
                                    actionLabel = data.visuals.actionLabel,
                                    onActionClick = if (data.visuals.actionLabel != null) {
                                        { data.performAction() }
                                    } else null
                                )
                            }
                        }
                    },
                    bottomBar = {}
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .onSizeChanged { containerWidthPx = it.width.toFloat() }
                    ) {
                        // BASE LAYER: Main Tabs + Speed-Dial + Floating Pill Navigation
                        // Parallax shifts left by 28% with an 8% black dim overlay as Customer Detail enters
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val width = if (containerWidthPx > 0f) containerWidthPx else size.width
                                    translationX = -width * 0.28f * detailProgress.value
                                }
                        ) {
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    if (targetState > initialState) {
                                        (slideInHorizontally(
                                            initialOffsetX = { width -> width / 3 },
                                            animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                                        ) + fadeIn(animationSpec = AppMotion.fadeInSpec(reducedMotion, 180))).togetherWith(
                                            slideOutHorizontally(
                                                targetOffsetX = { width -> -width / 3 },
                                                animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                                            ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(reducedMotion, 150))
                                        )
                                    } else {
                                        (slideInHorizontally(
                                            initialOffsetX = { width -> -width / 3 },
                                            animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                                        ) + fadeIn(animationSpec = AppMotion.fadeInSpec(reducedMotion, 180))).togetherWith(
                                            slideOutHorizontally(
                                                targetOffsetX = { width -> width / 3 },
                                                animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                                            ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(reducedMotion, 150))
                                        )
                                    }
                                },
                                label = "TabSlideTransition"
                            ) { tab ->
                                when (tab) {
                                    0 -> ItemRateListScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        onOpenSettings = { selectedTab = 3 },
                                        onOpenNotes = { showNotesSheet = true },
                                        onSelectionModeChange = { isRateItemSelectionMode = it },
                                        onCreateInvoiceFromItems = { items ->
                                            preselectedInvoiceItemsForInvoice = emptyList()
                                            preselectedRateItemsForInvoice = items
                                            navController.navigate("receipt_generator_screen")
                                        },
                                        onCreateInvoiceWithCartItems = { cartItems ->
                                            preselectedRateItemsForInvoice = emptyList()
                                            preselectedInvoiceItemsForInvoice = cartItems
                                            navController.navigate("receipt_generator_screen")
                                        }
                                    )

                                    1 -> CustomersScreen(
                                        state = state,
                                        onSearchQueryChange = { query -> viewModel.setSearchQuery(query) },
                                        onFilterChange = { filter -> viewModel.setCustomerFilter(filter) },
                                        onSelectCustomer = { id -> viewModel.selectCustomer(id) },
                                        onAddCustomerClick = {
                                            partyTypeToAdd = CustomerEntity.PARTY_TYPE_CUSTOMER
                                            showAddCustomerDialog = true
                                        },
                                        onAddEntryForDateClick = { dateTs ->
                                            preselectedCustomerIdForQuickEntry = null
                                            activeDateForQuickEntry = dateTs
                                            quickEntryType = TransactionType.GAVE_CREDIT.name
                                            showQuickSaleDepositSheet = true
                                        },
                                        onActiveDateChange = { dateTs ->
                                            activeDateForQuickEntry = dateTs
                                        },
                                        onDeleteSelectedCustomers = { ids -> viewModel.deleteSelectedCustomers(ids) },
                                        onTriggerCloudSync = { viewModel.triggerCloudSync() },
                                        onShowMessage = { msg -> viewModel.showUserMessage(msg) },
                                        onDailyClosingClick = { viewModel.shareDailyClosing(context) },
                                        onOpenSettings = { selectedTab = 3 },
                                        onOpenNotes = { showNotesSheet = true },
                                        onTogglePinCustomer = { id -> viewModel.togglePinCustomer(id) },
                                        onQuickEntryForCustomer = { custId, txnType ->
                                            preselectedCustomerIdForQuickEntry = custId
                                            quickEntryType = txnType
                                            showQuickSaleDepositSheet = true
                                        }
                                    )

                                    2 -> InvoicesScreen(
                                        state = state,
                                        onFilterChange = { filter -> viewModel.setInvoiceFilter(filter) },
                                        onCreateInvoiceClick = { navController.navigate("receipt_generator_screen") },
                                        onRecordPayment = { inv, amount, method ->
                                            viewModel.recordInvoicePayment(inv, amount, method)
                                        },
                                        onDeleteInvoice = { inv -> viewModel.deleteInvoice(inv) },
                                        onUpdateInvoice = { inv -> viewModel.updateInvoice(inv) },
                                        onDeleteSelectedInvoices = { invoices -> viewModel.deleteSelectedInvoices(invoices) },
                                        onTriggerCloudSync = { viewModel.triggerCloudSync() },
                                        onShowMessage = { msg -> viewModel.showUserMessage(msg) }
                                    )

                                    3 -> ReportsSettingsScreen(
                                        state = state,
                                        onUpdateBusinessDetails = { name, phone, address, currency, upi, gstin ->
                                            viewModel.updateSettings(name, phone, address, currency, upi, gstin)
                                        },
                                        onSetPasscode = { pin, enable ->
                                            viewModel.setPasscode(pin, enable)
                                        },
                                        onRestoreAuditLog = { log -> viewModel.restoreAuditLog(log) },
                                        onDeleteAuditLog = { logId -> viewModel.deleteAuditLog(logId) },
                                        onClearAuditLogs = { viewModel.clearAuditHistory() },
                                        onSignOut = { viewModel.signOut() },
                                        onSignInWithGoogle = { ctx -> viewModel.signInWithGoogle(ctx) },
                                        onSignInWithEmail = { email, pass -> viewModel.signInWithEmail(email, pass) },
                                        onSignUpWithEmail = { email, pass, name -> viewModel.signUpWithEmail(email, pass, name) },
                                        onTriggerCloudSync = { viewModel.triggerCloudSync() },
                                        onToggleDarkMode = { enabled -> viewModel.setDarkMode(enabled) },
                                        onSetLanguage = { lang -> viewModel.setLanguage(lang) },
                                        onAddUnit = { unit -> viewModel.addUnit(unit) },
                                        onDeleteUnit = { unit -> viewModel.deleteUnit(unit) },
                                        onMoveUnitUp = { idx -> viewModel.moveUnitUp(idx) },
                                        onMoveUnitDown = { idx -> viewModel.moveUnitDown(idx) },
                                        onReorderUnits = { units -> viewModel.setUnits(units) },
                                        onToggleCategoryVisibility = { cat -> viewModel.toggleCategoryVisibility(cat) },
                                        onRenameCategory = { oldName, newName -> viewModel.renameRateCategory(oldName, newName) },
                                        onAddCategory = { cat -> viewModel.addRateCategory(cat) },
                                        onDeleteCategory = { cat -> viewModel.deleteRateCategory(cat) },
                                        onReorderCategories = { cats -> viewModel.setCategories(cats) },
                                        onSetCategoryIcon = { cat, iconKey -> viewModel.setCategoryIcon(cat, iconKey) },
                                        onShowMessage = { msg -> viewModel.showUserMessage(msg) },
                                        onImportBackupData = { jsonStr -> viewModel.importBackupData(jsonStr) {} },
                                        onExportJson = { viewModel.getExportJson() },
                                        onVerifyCurrentPin = { pin -> viewModel.verifyCurrentPasscodeOnly(pin) },
                                        onDeleteAccountAndData = { onComplete -> viewModel.deleteAccountAndData(onComplete) }
                                    )
                                }
                            }

                            // Expandable Speed-Dial FAB Menu (Visible on Tab 1 / Ledger)
                            if (selectedTab == 1 && !isDetailSelected) {
                                ExpandableSpeedDialFab(
                                    isExpanded = isSpeedDialExpanded,
                                    onToggleExpand = { isSpeedDialExpanded = !isSpeedDialExpanded },
                                    onAddCustomerClick = {
                                        partyTypeToAdd = CustomerEntity.PARTY_TYPE_CUSTOMER
                                        showAddCustomerDialog = true
                                    },
                                    onAddSaleClick = {
                                        quickEntryType = TransactionType.GAVE_CREDIT.name
                                        showQuickSaleDepositSheet = true
                                    },
                                    onAddDepositClick = {
                                        quickEntryType = TransactionType.GOT_PAYMENT.name
                                        showQuickSaleDepositSheet = true
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Floating Glassmorphic Pill Navigation Bar + FAB (Smoothly hidden while viewing a customer's history or in multi-selection mode)
                            androidx.compose.animation.AnimatedVisibility(
                                visible = !isRateItemSelectionMode && !isDetailSelected,
                                enter = slideInVertically(
                                    initialOffsetY = { it },
                                    animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                                ) + fadeIn(animationSpec = AppMotion.fadeInSpec(reducedMotion, 180)),
                                exit = slideOutVertically(
                                    targetOffsetY = { it },
                                    animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                                ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(reducedMotion, 150)),
                                modifier = Modifier.align(Alignment.BottomCenter)
                            ) {
                                FloatingPillNavigation(
                                    selectedTab = selectedTab,
                                    onTabSelected = { newTab ->
                                        if (isSpeedDialExpanded) isSpeedDialExpanded = false
                                        selectedTab = newTab
                                    },
                                    isDarkMode = state.isDarkMode,
                                    isExpanded = isSpeedDialExpanded && selectedTab == 1,
                                    onFabClick = {
                                        when (selectedTab) {
                                            0 -> showAddRateItemSheet = true
                                            1 -> {
                                                isSpeedDialExpanded = !isSpeedDialExpanded
                                            }
                                            2 -> navController.navigate("receipt_generator_screen")
                                            3 -> showAddTransactionOrPersonSheet = true
                                        }
                                    }
                                )
                            }

                            // Subtle 8% black dim overlay over underlying screen during Customer Detail presentation
                            if (isDetailSelected || detailProgress.value > 0.001f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = 0.08f * detailProgress.value }
                                        .background(Color.Black)
                                )
                            }
                        }

                        // FOREGROUND LAYER: iOS-style full-width slide-in Customer Detail + Left-Edge Interactive Swipe-Back
                        val activeCustomerWithBalance = state.selectedCustomerWithBalance ?: retainedCustomer
                        if (activeCustomerWithBalance != null && (isDetailSelected || detailProgress.value > 0.001f)) {
                            val selCustTransactions by viewModel.selectedCustomerTransactions.collectAsState(initial = emptyList())
                            val selCustArchivedTransactions by viewModel.selectedCustomerArchivedTransactions.collectAsState(initial = emptyList())

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(10f)
                                    .graphicsLayer {
                                        val width = if (containerWidthPx > 0f) containerWidthPx else size.width
                                        translationX = width * (1f - detailProgress.value)
                                    }
                                    .pointerInput(isDetailSelected, containerWidthPx, reducedMotion) {
                                        if (!isDetailSelected) return@pointerInput
                                        val touchSlop = viewConfiguration.touchSlop
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            // Strictly gate swipe-back to left edge so row gestures never conflict
                                            if (down.position.x > edgeSwipeWidthPx) return@awaitEachGesture

                                            val velocityTracker = VelocityTracker()
                                            velocityTracker.addPosition(down.uptimeMillis, down.position)
                                            var totalDx = 0f
                                            var totalDy = 0f
                                            var lockedBackSwipe = false

                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                    ?: event.changes.firstOrNull()
                                                    ?: break

                                                if (!change.pressed) {
                                                    if (lockedBackSwipe) {
                                                        val velocityX = velocityTracker.calculateVelocity().x
                                                        val draggedFraction = 1f - detailProgress.value
                                                        val shouldDismiss = draggedFraction > 0.35f || velocityX > dismissVelocityThresholdPx
                                                        isInteractiveBackActive = false
                                                        scope.launch {
                                                            if (shouldDismiss) {
                                                                if (reducedMotion) {
                                                                    detailProgress.snapTo(0f)
                                                                } else {
                                                                    detailProgress.animateTo(
                                                                        targetValue = 0f,
                                                                        animationSpec = AppMotion.navigationSpec(reducedMotion = false)
                                                                    )
                                                                }
                                                                viewModel.selectCustomer(null)
                                                            } else {
                                                                if (reducedMotion) {
                                                                    detailProgress.snapTo(1f)
                                                                } else {
                                                                    detailProgress.animateTo(
                                                                        targetValue = 1f,
                                                                        animationSpec = AppMotion.navigationSpec(reducedMotion = false)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    break
                                                }

                                                val delta = change.positionChange()
                                                velocityTracker.addPosition(change.uptimeMillis, change.position)

                                                if (!lockedBackSwipe) {
                                                    totalDx += delta.x
                                                    totalDy += delta.y
                                                    val absDx = abs(totalDx)
                                                    val absDy = abs(totalDy)
                                                    if (absDy > touchSlop && absDy >= absDx) {
                                                        break
                                                    }
                                                    if (totalDx < -touchSlop) {
                                                        break
                                                    }
                                                    if (totalDx > touchSlop && totalDx > absDy * 1.4f) {
                                                        lockedBackSwipe = true
                                                        isInteractiveBackActive = true
                                                        change.consume()
                                                        val width = containerWidthPx.coerceAtLeast(1f)
                                                        val fraction = (totalDx / width).coerceIn(0f, 1f)
                                                        scope.launch { detailProgress.snapTo(1f - fraction) }
                                                    }
                                                } else {
                                                    change.consume()
                                                    totalDx = (totalDx + delta.x).coerceAtLeast(0f)
                                                    val width = containerWidthPx.coerceAtLeast(1f)
                                                    val fraction = (totalDx / width).coerceIn(0f, 1f)
                                                    scope.launch { detailProgress.snapTo(1f - fraction) }
                                                }
                                            }
                                        }
                                    }
                            ) {
                                CustomerDetailScreen(
                                    customerWithBalance = activeCustomerWithBalance,
                                    transactions = selCustTransactions,
                                    archivedTransactions = selCustArchivedTransactions,
                                    currencySymbol = state.currencySymbol,
                                    businessName = state.businessName,
                                    businessPhone = state.businessPhone,
                                    businessAddress = state.businessAddress,
                                    upiId = state.upiId,
                                    invoices = state.invoices,
                                    isLoading = state.syncState.status == com.example.sync.SyncStatus.SYNCING || state.isCheckingAuth,
                                    onBackClick = { viewModel.selectCustomer(null) },
                                    onAddTransactionClick = { type ->
                                        initialTxnType = type
                                        showAddTransactionDialog = true
                                    },
                                    onDeleteTransaction = { txn -> viewModel.deleteTransaction(txn) },
                                    onUpdateTransaction = { txn -> viewModel.updateTransaction(txn) },
                                    onUpdateCustomer = { cust -> viewModel.updateCustomer(cust) },
                                    onDeleteCustomer = { id -> viewModel.deleteCustomer(id) },
                                    onDeleteSelectedTransactions = { txns -> viewModel.deleteSelectedTransactions(txns) },
                                    onMergeTransactions = { custId, txnsToMerge, desc ->
                                        viewModel.mergeCustomerTransactions(
                                            customerId = custId,
                                            transactionsToMerge = txnsToMerge,
                                            customDescription = desc
                                        )
                                    },
                                    onUnmergeTransaction = { txn ->
                                        viewModel.unmergeCustomerTransaction(txn)
                                    },
                                    onClearAndStartFresh = {
                                        viewModel.clearAndStartFreshCustomerLedger(activeCustomerWithBalance.customer.id)
                                    }
                                )

                                // Subtle iOS left-edge separation shadow while in transit
                                if (detailProgress.value in 0.001f..0.999f) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .fillMaxHeight()
                                            .width(12.dp)
                                            .graphicsLayer { translationX = -size.width }
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.12f)
                                                    )
                                                )
                                            )
                                    )
                                }
                            }
                        }
                    }
                }

                // --- HARDWARE BACK BUTTON INTERCEPTION ---
                // Intercept back gesture so modals or subtabs are dismissed without exiting the app
                // (Customer detail back is handled by PredictiveBackHandler above)
                if (isSpeedDialExpanded) {
                    BackHandler { isSpeedDialExpanded = false }
                } else if (showQuickSaleDepositSheet) {
                    BackHandler { showQuickSaleDepositSheet = false }
                } else if (showAddTransactionOrPersonSheet) {
                    BackHandler { showAddTransactionOrPersonSheet = false }
                } else if (showAddRateItemSheet) {
                    BackHandler { showAddRateItemSheet = false }
                } else if (showAddTransactionDialog) {
                    BackHandler { showAddTransactionDialog = false }
                } else if (showAddCustomerDialog) {
                    BackHandler { showAddCustomerDialog = false }
                } else if (!isDetailSelected && selectedTab != 0) {
                    BackHandler { selectedTab = 0 }
                }

                // --- GLOBAL OPERATION DIALOGS ---
                if (showQuickSaleDepositSheet) {
                    AddQuickSaleDepositSheet(
                        initialType = quickEntryType,
                        initialCustomerId = preselectedCustomerIdForQuickEntry,
                        initialDateTimestamp = activeDateForQuickEntry,
                        customers = state.customers,
                        currencySymbol = state.currencySymbol,
                        onDismiss = {
                            showQuickSaleDepositSheet = false
                            preselectedCustomerIdForQuickEntry = null
                        },
                        onAddCustomerInline = { typedName ->
                            viewModel.addCustomerInline(typedName)
                        },
                        onConfirm = { custId, amount, type, desc, method, dateTs ->
                            viewModel.addTransaction(
                                customerId = custId,
                                amount = amount,
                                type = type,
                                description = desc,
                                paymentMethod = method,
                                invoiceRef = "",
                                dateTimestamp = dateTs
                            )
                        }
                    )
                }

                if (showAddTransactionOrPersonSheet) {
                    AddTransactionOrPersonSheet(
                        onDismiss = { showAddTransactionOrPersonSheet = false },
                        onAddTransaction = {
                            initialTxnType = TransactionType.GAVE_CREDIT.name
                            showAddTransactionDialog = true
                        },
                        onAddPerson = {
                            showAddCustomerDialog = true
                        },
                        onGenerateReceipt = {
                            navController.navigate("receipt_generator_screen")
                        }
                    )
                }

                if (showAddRateItemSheet) {
                    AddEditRateItemSheet(
                        existingItem = null,
                        currencySymbol = state.currencySymbol,
                        categories = state.rateCategories.filter { it != "ALL" },
                        existingItems = state.rateItems,
                        categoryIconMap = state.categoryIconMap,
                        initialCategory = state.selectedRateCategory,
                        availableUnits = state.availableUnits,
                        onDismiss = { showAddRateItemSheet = false },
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
                            viewModel.addRateItem(name, category, unit, qty, buyRate, sellPriceNum, sellPriceStr, hasMultipleVariants, variants)
                            showAddRateItemSheet = false
                        }
                    )
                }

                if (showAddCustomerDialog) {
                    AddCustomerDialog(
                        initialPartyType = partyTypeToAdd,
                        currencySymbol = state.currencySymbol,
                        onDismiss = { showAddCustomerDialog = false },
                        onConfirmWithArea = { name, phone, businessName, partyType, notes, openingBalance, area ->
                            viewModel.addCustomer(name, phone, businessName, partyType, notes, openingBalance, area)
                            showAddCustomerDialog = false
                        },
                        onConfirm = { name, phone, businessName, partyType, notes, openingBalance ->
                            viewModel.addCustomer(name, phone, businessName, partyType, notes, openingBalance)
                            showAddCustomerDialog = false
                        }
                    )
                }

                if (showAddTransactionDialog) {
                    AddTransactionDialog(
                        initialCustomerId = state.selectedCustomerWithBalance?.customer?.id,
                        initialType = initialTxnType,
                        customers = state.customers,
                        currencySymbol = state.currencySymbol,
                        onDismiss = { showAddTransactionDialog = false },
                        onConfirm = { custId, amount, type, description, method, invoiceRef, dateTimestamp ->
                            viewModel.addTransaction(custId, amount, type, description, method, invoiceRef, dateTimestamp)
                        }
                    )
                }

                // iOS-style full-screen Notes sheet sliding up from the bottom
                androidx.compose.animation.AnimatedVisibility(
                    visible = showNotesSheet,
                    enter = slideInVertically(
                        initialOffsetY = { fullHeight -> fullHeight },
                        animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                    ) + fadeIn(animationSpec = AppMotion.fadeInSpec(reducedMotion, 180)),
                    exit = slideOutVertically(
                        targetOffsetY = { fullHeight -> fullHeight },
                        animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                    ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(reducedMotion, 150)),
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(200f)
                ) {
                    NotesSheetScreen(
                        notes = state.notes,
                        customLabels = state.customNoteLabels,
                        customers = state.customers,
                        initialNoteIdToOpen = targetNoteIdForEditor,
                        isLoading = state.syncState.status == com.example.sync.SyncStatus.SYNCING || state.isCheckingAuth,
                        onConsumeInitialNoteId = { targetNoteIdForEditor = null },
                        onSaveNote = { note -> viewModel.saveNote(note) },
                        onDeleteNotes = { notesToDelete -> viewModel.deleteNotesPermanently(notesToDelete) },
                        onRestoreNotes = { notesToRestore -> viewModel.restoreDeletedNotes(notesToRestore) },
                        onSetNotesPinned = { ids, pinned -> viewModel.setNotesPinned(ids, pinned) },
                        onSetNotesDone = { ids, done -> viewModel.setNotesDone(ids, done) },
                        onAddCustomLabel = { labelName -> viewModel.addCustomNoteLabel(labelName) },
                        onDeleteCustomLabel = { labelName -> viewModel.deleteCustomNoteLabel(labelName) },
                        onClose = {
                            targetNoteIdForEditor = null
                            showNotesSheet = false
                        }
                    )
                }
            }

            composable("receipt_generator_screen") {
                ReceiptGeneratorScreen(
                    state = state,
                    preselectedRateItems = preselectedRateItemsForInvoice,
                    preselectedInvoiceItems = preselectedInvoiceItemsForInvoice,
                    onBackClick = {
                        preselectedRateItemsForInvoice = emptyList()
                        preselectedInvoiceItemsForInvoice = emptyList()
                        navController.popBackStack()
                    },
                    onSaveInvoice = { custId, custName, items, dueDays, tax, discount, notes, paymentMode ->
                        viewModel.createInvoice(custId, custName, items, dueDays, tax, discount, notes, paymentMode)
                    },
                    onAddCustomer = { name, phone, businessName, partyType, notes, openingBalance ->
                        viewModel.addCustomer(name, phone, businessName, partyType, notes, openingBalance)
                    }
                )
            }
        }
    }
}
