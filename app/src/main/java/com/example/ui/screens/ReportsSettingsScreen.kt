package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.example.data.AppPreferencesManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalView
import com.example.ui.AppHaptics
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.data.AuditLogEntity
import com.example.sync.SyncStatus
import com.example.ui.Formatters
import com.example.ui.LedgerUiState
import com.example.ui.components.AnimatedRollingText
import com.example.ui.components.AppMotion
import com.example.ui.components.ConfirmActionSheet
import com.example.ui.components.EmptyStateType
import com.example.ui.components.IOSSwitch
import com.example.ui.components.IosCompactTopBar
import com.example.ui.components.IosCompactTopBarHeight
import com.example.ui.components.IosLargeTitleRow
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.PremiumEmptyState
import com.example.ui.components.ReportsSummarySkeleton
import com.example.ui.components.ScrollEdgeShadow
import com.example.ui.components.getGlassSurfaceColor
import com.example.ui.components.pressScale
import com.example.ui.components.rememberCanScrollBack
import com.example.ui.components.rememberDelayedSkeletonVisible
import com.example.ui.components.rememberIosCollapseProgress
import com.example.ui.theme.*
import com.example.utils.ExportUtils
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.example.ui.components.CategoryIconPickerDialog
import com.example.ui.components.VectorIconRegistry
import com.example.BuildConfig
import com.example.ui.components.PrivacyPolicyAndTermsDialog
import com.example.ui.components.VectorIconView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsSettingsScreen(
    state: LedgerUiState,
    onUpdateBusinessDetails: (name: String, phone: String, address: String, currency: String, upiId: String, gstin: String) -> Unit,
    onSetPasscode: (pin: String, enable: Boolean) -> Unit,
    onRestoreAuditLog: (AuditLogEntity) -> Unit = {},
    onDeleteAuditLog: (String) -> Unit = {},
    onClearAuditLogs: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onSignInWithGoogle: (android.content.Context) -> Unit = {},
    onSignInWithEmail: (String, String) -> Unit = { _, _ -> },
    onSignUpWithEmail: (String, String, String) -> Unit = { _, _, _ -> },
    onTriggerCloudSync: () -> Unit = {},
    onToggleDarkMode: (Boolean) -> Unit = {},
    onSetLanguage: (AppLanguage) -> Unit = {},
    onAddUnit: (String) -> Unit = {},
    onDeleteUnit: (String) -> Unit = {},
    onMoveUnitUp: (Int) -> Unit = {},
    onMoveUnitDown: (Int) -> Unit = {},
    onReorderUnits: (List<String>) -> Unit = {},
    onToggleCategoryVisibility: (String) -> Unit = {},
    onRenameCategory: (String, String) -> Unit = { _, _ -> },
    onAddCategory: (String) -> Unit = {},
    onDeleteCategory: (String) -> Unit = {},
    onReorderCategories: (List<String>) -> Unit = {},
    onSetCategoryIcon: (String, String) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit = {},
    onImportBackupData: (String) -> Unit = {},
    onExportJson: suspend () -> String = { "{}" },
    onVerifyCurrentPin: (String) -> Boolean = { true },
    onDeleteAccountAndData: (onComplete: (Boolean, String) -> Unit) -> Unit = { it(true, "") }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val prefs = remember { AppPreferencesManager(context) }

    // Storage Access Framework (SAF) Launchers for Real File-Picker Backup & Restore (.json / .csv)
    val saveJsonBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val jsonContent = onExportJson()
                val ok = ExportUtils.writeContentToUri(context, uri, jsonContent)
                onShowMessage(if (ok) "Full JSON backup saved to device" else "Failed to save JSON backup file")
            }
        }
    }

    val saveCsvBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            val fullCsv = ExportUtils.generateCompleteDatabaseCsv(
                state.customers.map { it.customer },
                state.allTransactions,
                state.invoices,
                state.rateItems
            )
            val ok = ExportUtils.writeContentToUri(context, uri, fullCsv)
            onShowMessage(if (ok) "Complete CSV backup saved to device" else "Failed to save CSV backup file")
        }
    }

    val openBackupFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val content = ExportUtils.readTextFromUri(context, uri)
            if (!content.isNullOrBlank()) {
                onImportBackupData(content.trim())
            } else {
                onShowMessage("Selected backup file is empty or unreadable")
            }
        }
    }

    // Dynamically derive theme state: responds instantly to the global dark mode toggle
    val isDark = state.isDarkMode

    // LedgerMate Theme-Aware Color Tokens (iOS grouped inset canvas + crisp white/dark surfaces)
    val ledgerColors = LocalLedgerColors.current
    val pageBackground = groupedCanvasColor(isDark)
    val cardBackground = MaterialTheme.colorScheme.surface
    val dialogBackground = elevatedSurfaceColor(isDark)
    val cardBorder = restingCardBorderColor(isDark)
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = hairlineDividerColor(isDark)
    val accentGreen = MaterialTheme.colorScheme.primary
    val accentGreenStrong = ledgerColors.creditStrong
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val accentGreenLight = ledgerColors.creditContainer
    val surfaceVariantBg = MaterialTheme.colorScheme.surfaceVariant
    val switchUncheckedTrack = if (isDark) ledgerColors.surfaceLevel3 else MaterialTheme.colorScheme.outlineVariant

    var showBusinessDetailsDialog by remember { mutableStateOf(false) }
    var showPasscodeDialog by remember { mutableStateOf(false) }
    var showAuditHistoryDialog by remember { mutableStateOf(false) }
    var showConfirmClearAllDialog by remember { mutableStateOf(false) }
    var showAutoSyncDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showReminderTemplateDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showManageUnitsDialog by remember { mutableStateOf(false) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }
    var showEmailAuthDialog by remember { mutableStateOf(false) }
    var showPrivacyTermsDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }

    val view = LocalView.current

    var isHapticEnabled by remember { mutableStateOf(prefs.isHapticFeedbackEnabled) }
    var isBiometricEnabled by remember { mutableStateOf(prefs.isBiometricEnabled) }
    var autoSyncFrequency by remember {
        mutableStateOf(
            prefs.autoSyncFrequency.ifBlank { "Every change (Instant)" }
        )
    }
    var reminderTemplateText by remember {
        mutableStateOf(
            prefs.reminderTemplate.ifBlank {
                "Dear {CUSTOMER_NAME}, gentle reminder regarding balance payment of {AMOUNT} to {BUSINESS_NAME}. Thank you!"
            }
        )
    }

    val listState = rememberLazyListState()
    val canScrollBack = rememberCanScrollBack(listState)
    val collapseProgress = rememberIosCollapseProgress(listState)
    val settingsTitle = AppStrings.navSettings(state.selectedLanguage)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBackground)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Spacing.lg),
            contentPadding = PaddingValues(top = IosCompactTopBarHeight),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxl)
        ) {
            item(key = "settings_large_title", contentType = "large_title") {
                IosLargeTitleRow(
                    title = settingsTitle,
                    collapseProgress = collapseProgress,
                    color = textPrimary,
                    horizontalPadding = 0.dp
                )
            }

            // ============================================================
            // 1) ACCOUNT & CLOUD SYNC
            // ============================================================
            item {
                InsetGroup(
                    header = "ACCOUNT",
                    containerColor = cardBackground,
                    border = restingCardBorder(isDark),
                    contentPadding = PaddingValues(Spacing.lg)
                ) {
                        if (state.authUser != null) {
                            // Signed in User Profile Card
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Flat Brand Accent Avatar Circle ("A")
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(accentGreen),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = (state.authUser.displayName?.firstOrNull() ?: state.authUser.email?.firstOrNull() ?: 'G').uppercase(),
                                        color = onAccent,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 18.sp
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = state.authUser.displayName ?: "Google Account",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp
                                        ),
                                        color = textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = state.authUser.email ?: "",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.sp
                                        ),
                                        color = textSecondary
                                    )
                                    if (state.syncState.lastSyncTimestamp > 0) {
                                        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Synced: ${sdf.format(Date(state.syncState.lastSyncTimestamp))}",
                                            style = AmountTextStyle.copy(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = textSecondary
                                        )
                                    }
                                }

                                // Synced Status Badge (Soft Tinted)
                                TintedBadge(
                                    text = when (state.syncState.status) {
                                        SyncStatus.SYNCING -> "Syncing"
                                        SyncStatus.SYNCED -> "Synced"
                                        SyncStatus.OFFLINE -> "Offline"
                                        else -> "Idle"
                                    },
                                    tone = when (state.syncState.status) {
                                        SyncStatus.OFFLINE -> BadgeTone.Warning
                                        else -> BadgeTone.Primary
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            HairlineDivider(color = dividerColor)
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Sync Now Solid Accent Green Button
                                Button(
                                    onClick = onTriggerCloudSync,
                                    modifier = Modifier.weight(1f),
                                    shape = AppShapes.Medium,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentGreen,
                                        contentColor = onAccent
                                    ),
                                    contentPadding = PaddingValues(vertical = 12.dp)
                                ) {
                                    Icon(imageVector = Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sync Now", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }

                                // Sign Out Neutral Ghost Button
                                OutlinedButton(
                                    onClick = onSignOut,
                                    modifier = Modifier.weight(1f),
                                    shape = AppShapes.Medium,
                                    border = BorderStroke(0.5.dp, cardBorder),
                                    contentPadding = PaddingValues(vertical = 12.dp)
                                ) {
                                    Icon(imageVector = Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp), tint = textPrimary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sign Out", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = {
                                    AppHaptics.warning(view)
                                    showDeleteAccountDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_delete_account_button"),
                                shape = AppShapes.Medium,
                                border = BorderStroke(0.5.dp, ledgerColors.debit.copy(alpha = 0.4f)),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = ledgerColors.debitStrong
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Delete Account & Cloud Data",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ledgerColors.debitStrong
                                )
                            }
                        } else {
                            // Signed out / Offline mode with 1-tap Google Sign-In
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = accentGreenLight,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.CloudSync,
                                                contentDescription = null,
                                                tint = accentGreen,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Cloud Sync & Backup",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 16.sp
                                            ),
                                            color = textPrimary
                                        )
                                        Text(
                                            text = "Sign in with Google to sync with Firebase (ledger--mate)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = textSecondary
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        AppHaptics.light(view)
                                        onSignInWithGoogle(context)
                                    },
                                    enabled = !state.isSigningIn,
                                    shape = AppShapes.Medium,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentGreen,
                                        contentColor = onAccent
                                    ),
                                    contentPadding = PaddingValues(vertical = 12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pressScale(targetScale = 0.96f)
                                        .testTag("settings_google_sign_in_button")
                                ) {
                                    if (state.isSigningIn) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = onAccent
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Signing in...", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                com.example.ui.components.GoogleLogoIcon(modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("Sign in with Google", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedButton(
                                    onClick = {
                                        showEmailAuthDialog = true
                                    },
                                    enabled = !state.isSigningIn,
                                    shape = AppShapes.Medium,
                                    border = BorderStroke(0.5.dp, cardBorder),
                                    contentPadding = PaddingValues(vertical = 11.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pressScale(targetScale = 0.96f)
                                        .testTag("settings_email_sign_in_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Email,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = textPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Sign in with Email", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                                }

                                OutlinedButton(
                                    onClick = {
                                        AppHaptics.warning(view)
                                        showDeleteAccountDialog = true
                                    },
                                    shape = AppShapes.Medium,
                                    border = BorderStroke(0.5.dp, ledgerColors.debit.copy(alpha = 0.35f)),
                                    contentPadding = PaddingValues(vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_erase_local_data_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = ledgerColors.debitStrong
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Erase Local App Data",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ledgerColors.debitStrong
                                    )
                                }
                            }
                        }
                    }
                }

                // ============================================================
                // 2) SUMMARY OVERVIEW
                // ============================================================
                item {
                    val summaryReducedMotion = LocalReducedMotion.current
                    val showSummarySkeleton = rememberDelayedSkeletonVisible(
                        isLoading = (state.syncState.status == SyncStatus.SYNCING || state.isCheckingAuth) &&
                            state.customers.isEmpty() &&
                            state.invoices.isEmpty()
                    )
                    Crossfade(
                        targetState = showSummarySkeleton,
                        animationSpec = AppMotion.fadeInSpec(summaryReducedMotion, AppMotion.FADE_IN_MS),
                        label = "reports_summary_crossfade"
                    ) { isSkeleton ->
                        if (isSkeleton) {
                            ReportsSummarySkeleton()
                        } else {
                            InsetGroup(
                                header = "SUMMARY",
                                containerColor = cardBackground,
                                border = restingCardBorder(isDark),
                                contentPadding = PaddingValues(vertical = Spacing.xs)
                            ) {
                                // Customers Row
                                Box(modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)) {
                                    SummaryRowItem(
                                        icon = Icons.Outlined.People,
                                        iconBg = accentGreenLight,
                                        iconTint = accentGreen,
                                        label = "Customers",
                                        value = "${state.summary.customerCount}",
                                        numericValue = state.summary.customerCount.toDouble(),
                                        textColor = textPrimary,
                                        valueColor = textPrimary
                                    )
                                }

                                HairlineDivider(startIndent = 60.dp, color = dividerColor)

                                // Receivables Row
                                Box(modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)) {
                                    SummaryRowItem(
                                        icon = Icons.Outlined.ArrowUpward,
                                        iconBg = accentGreenLight,
                                        iconTint = accentGreenStrong,
                                        label = "Receivables",
                                        value = Formatters.formatCurrency(state.summary.totalReceivable, state.currencySymbol),
                                        numericValue = state.summary.totalReceivable,
                                        textColor = textPrimary,
                                        valueColor = accentGreenStrong
                                    )
                                }

                                HairlineDivider(startIndent = 60.dp, color = dividerColor)

                                // Payables Row
                                Box(modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)) {
                                    SummaryRowItem(
                                        icon = Icons.Outlined.ArrowDownward,
                                        iconBg = ledgerColors.debitContainer,
                                        iconTint = ledgerColors.debitStrong,
                                        label = "Payables",
                                        value = Formatters.formatCurrency(state.summary.totalPayable, state.currencySymbol),
                                        numericValue = state.summary.totalPayable,
                                        textColor = textPrimary,
                                        valueColor = ledgerColors.debitStrong
                                    )
                                }

                                HairlineDivider(startIndent = 60.dp, color = dividerColor)

                                // Unpaid Invoices Row
                                Box(modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)) {
                                    SummaryRowItem(
                                        icon = Icons.Outlined.Description,
                                        iconBg = ledgerColors.warningContainer,
                                        iconTint = ledgerColors.warningStrong,
                                        label = "Unpaid Invoices",
                                        value = "${state.summary.unpaidInvoiceCount}",
                                        numericValue = state.summary.unpaidInvoiceCount.toDouble(),
                                        textColor = textPrimary,
                                        valueColor = ledgerColors.warningStrong
                                    )
                                }
                            }
                        }
                    }
                }

                // ============================================================
                // 3) HISTORY & DATA BACKUP
                // ============================================================
                item {
                    InsetGroup(
                        header = AppStrings.historyAndData(state.selectedLanguage),
                        containerColor = cardBackground,
                        border = restingCardBorder(isDark),
                        contentPadding = PaddingValues(Spacing.lg)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.Top
                        ) {
                            CircularSettingsActionButton(
                                customIcon = { TrashWithClockIcon(isDark) },
                                label = AppStrings.actionTrash(state.selectedLanguage),
                                isDark = isDark,
                                onClick = {
                                    showAuditHistoryDialog = true
                                }
                            )

                            CircularSettingsActionButton(
                                icon = Icons.AutoMirrored.Outlined.DriveFileMove,
                                label = AppStrings.actionExport(state.selectedLanguage),
                                isDark = isDark,
                                onClick = {
                                    showExportDialog = true
                                }
                            )

                            CircularSettingsActionButton(
                                icon = Icons.Outlined.CloudSync,
                                label = AppStrings.actionSync(state.selectedLanguage),
                                isDark = isDark,
                                onClick = {
                                    showAutoSyncDialog = true
                                }
                            )
                        }
                    }
                }

                // ============================================================
                // 4) SECURITY
                // ============================================================
                item {
                    InsetGroup(
                        header = AppStrings.security(state.selectedLanguage),
                        containerColor = cardBackground,
                        border = restingCardBorder(isDark),
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            CircularSettingsActionButton(
                                icon = if (state.isPasscodeEnabled) Icons.Filled.Lock else Icons.Outlined.Lock,
                                label = if (state.isPasscodeEnabled) "${AppStrings.actionPasscode(state.selectedLanguage)}\n(Active)" else AppStrings.actionPasscode(state.selectedLanguage),
                                isDark = isDark,
                                onClick = {
                                    showPasscodeDialog = true
                                }
                            )

                            CircularSettingsActionButton(
                                icon = Icons.Outlined.Chat,
                                label = AppStrings.actionReminder(state.selectedLanguage),
                                isDark = isDark,
                                onClick = {
                                    showReminderTemplateDialog = true
                                }
                            )
                        }
                    }
                }

                // ============================================================
                // 5) PREFERENCES & LOCALIZATION
                // ============================================================
                item {
                    InsetGroup(
                        header = AppStrings.preferencesAndLocalization(state.selectedLanguage),
                        containerColor = cardBackground,
                        border = restingCardBorder(isDark),
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.Top
                        ) {
                            CircularSettingsActionButton(
                                icon = Icons.Outlined.Language,
                                label = "${AppStrings.actionLanguage(state.selectedLanguage)}\n(${state.selectedLanguage.name.take(3)})",
                                isDark = isDark,
                                onClick = {
                                    showLanguageDialog = true
                                }
                            )

                            CircularSettingsActionButton(
                                icon = Icons.Outlined.Straighten,
                                label = "${AppStrings.actionUnits(state.selectedLanguage)}\n(${state.availableUnits.size})",
                                isDark = isDark,
                                onClick = {
                                    showManageUnitsDialog = true
                                }
                            )

                            CircularSettingsActionButton(
                                icon = Icons.Outlined.ViewColumn,
                                label = AppStrings.actionCategories(state.selectedLanguage),
                                isDark = isDark,
                                onClick = {
                                    showManageCategoriesDialog = true
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HairlineDivider(color = dividerColor)
                        Spacer(modifier = Modifier.height(10.dp))

                        // Ordinary Dark Mode Switch Row (#19)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val nextDark = !isDark
                                    AppHaptics.toggle(view, nextDark)
                                    onToggleDarkMode(nextDark)
                                }
                                .padding(vertical = 4.dp)
                                .testTag("settings_dark_mode_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accentGreenLight,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                            contentDescription = null,
                                            tint = accentGreen,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Dark Theme",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    )
                                    Text(
                                        text = if (isDark) "Dark mode is active" else "Light mode is active",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textSecondary
                                    )
                                }
                            }
                            IOSSwitch(
                                checked = isDark,
                                onCheckedChange = { onToggleDarkMode(it) },
                                contentDescription = "Dark Theme"
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HairlineDivider(startIndent = 50.dp, color = dividerColor)
                        Spacer(modifier = Modifier.height(10.dp))

                        // Haptic Feedback Switch Row
                        val updateHapticSetting: (Boolean) -> Unit = { enabled ->
                            isHapticEnabled = enabled
                            prefs.isHapticFeedbackEnabled = enabled
                            AppHaptics.isEnabled = enabled
                            if (enabled) {
                                AppHaptics.toggleOn(view)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    updateHapticSetting(!isHapticEnabled)
                                }
                                .padding(vertical = 4.dp)
                                .testTag("settings_haptic_feedback_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accentGreenLight,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Vibration,
                                            contentDescription = null,
                                            tint = accentGreen,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = AppStrings.hapticFeedback(state.selectedLanguage),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    )
                                    Text(
                                        text = AppStrings.hapticFeedbackSubtitle(isHapticEnabled, state.selectedLanguage),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textSecondary
                                    )
                                }
                            }
                            IOSSwitch(
                                checked = isHapticEnabled,
                                onCheckedChange = updateHapticSetting,
                                modifier = Modifier.testTag("settings_haptic_feedback_switch"),
                                contentDescription = AppStrings.hapticFeedback(state.selectedLanguage),
                                playHaptic = false
                            )
                        }
                    }
                }

                // ============================================================
                // 6) BUSINESS & RECEIPT SETTINGS
                // ============================================================
                item {
                    InsetGroup(
                        header = AppStrings.businessAndReceiptSettings(state.selectedLanguage),
                        containerColor = cardBackground,
                        border = restingCardBorder(isDark),
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = accentGreenLight,
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Receipt,
                                                contentDescription = null,
                                                tint = accentGreen,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = state.businessName.ifBlank { "Anand Provision Store" },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textPrimary
                                        )
                                        Text(
                                            text = "Receipt Header & Payment QR Config",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = textSecondary
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        showBusinessDetailsDialog = true
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("edit_receipt_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit Business Details",
                                        tint = accentGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            HairlineDivider(color = dividerColor)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DetailRow("Business Name", state.businessName.ifBlank { "Not set" }, textSecondary, textPrimary)
                                DetailRow("Business Address", state.businessAddress.ifBlank { "Not set" }, textSecondary, textPrimary)
                                DetailRow("Contact Number", state.businessPhone.ifBlank { "Not set" }, textSecondary, textPrimary)
                                DetailRow("GSTIN", state.businessGstin.ifBlank { "Not set" }, textSecondary, textPrimary)

                                // UPI ID row with copy icon
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("UPI ID (for QR Code)", style = MaterialTheme.typography.bodySmall, color = textSecondary)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.clickable {
                                            if (state.upiId.isNotBlank()) {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("UPI ID", state.upiId))
                                                onShowMessage("UPI ID copied to clipboard")
                                            }
                                        }
                                    ) {
                                        Text(
                                            text = state.upiId.ifBlank { "Not set" },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textPrimary
                                        )
                                        if (state.upiId.isNotBlank()) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = "Copy UPI ID",
                                                tint = accentGreen,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ============================================================
                // 7) ABOUT & LEGAL
                // ============================================================
                item {
                    InsetGroup(
                        header = "ABOUT & LEGAL",
                        containerColor = cardBackground,
                        border = restingCardBorder(isDark),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "App Version",
                                style = MaterialTheme.typography.bodyMedium,
                                color = textSecondary
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary
                            )
                        }

                        HairlineDivider(startIndent = 18.dp, color = dividerColor)

                        val privacyInteraction = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale(interactionSource = privacyInteraction, targetScale = 0.985f, pressedAlpha = 0.85f)
                                .clickable(
                                    interactionSource = privacyInteraction,
                                    indication = null
                                ) {
                                    showPrivacyTermsDialog = true
                                }
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                                .testTag("settings_privacy_terms_button"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PrivacyTip,
                                    contentDescription = null,
                                    tint = accentGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Privacy Policy & Terms of Use",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    )
                                    Text(
                                        text = "Data handling, exports & account deletion",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = textSecondary
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = "Open Privacy Policy and Terms",
                                tint = textSecondary
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(145.dp)) }
            }

        ScrollEdgeShadow(
            isScrolled = canScrollBack,
            isTop = true,
            shadowHeight = 20.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = IosCompactTopBarHeight)
        )

        ScrollEdgeShadow(
            isScrolled = true,
            isTop = false,
            shadowHeight = 24.dp,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        IosCompactTopBar(
            title = settingsTitle,
            collapseProgress = collapseProgress,
            backgroundColor = getGlassSurfaceColor(isDark, pageBackground),
            titleColor = textPrimary,
            dividerColor = dividerColor,
            titleHorizontalPadding = 16.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(2f)
        )
    }

    // ============================================================
    // DIALOG 0: EMAIL AUTH (SIGN IN / CREATE ACCOUNT)
    // ============================================================
    if (showEmailAuthDialog) {
        var emailAuthMode by remember { mutableStateOf("SIGN_IN") }
        var emailText by remember { mutableStateOf("") }
        var passText by remember { mutableStateOf("") }
        var nameText by remember { mutableStateOf("") }
        var passVisible by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showEmailAuthDialog = false },
            containerColor = dialogBackground,
            title = {
                Text(
                    text = if (emailAuthMode == "SIGN_IN") "Sign In with Email" else "Create Account",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = textPrimary
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(AppShapes.Small)
                            .background(if (isDark) cardBackground else surfaceVariantBg)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val isSignIn = emailAuthMode == "SIGN_IN"
                        val activeTabBg = if (isDark) ledgerColors.surfaceLevel3 else cardBackground
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(AppShapes.Small)
                                .background(if (isSignIn) activeTabBg else Color.Transparent)
                                .clickable { emailAuthMode = "SIGN_IN" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sign In",
                                fontSize = 12.5.sp,
                                fontWeight = if (isSignIn) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSignIn) accentGreenStrong else textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(AppShapes.Small)
                                .background(if (!isSignIn) activeTabBg else Color.Transparent)
                                .clickable { emailAuthMode = "SIGN_UP" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Create Account",
                                fontSize = 12.5.sp,
                                fontWeight = if (!isSignIn) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (!isSignIn) accentGreenStrong else textSecondary
                            )
                        }
                    }

                    if (emailAuthMode == "SIGN_UP") {
                        OutlinedTextField(
                            value = nameText,
                            onValueChange = { nameText = it },
                            label = { Text("Your Name (optional)") },
                            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null, tint = textSecondary) },
                            singleLine = true,
                            shape = AppShapes.Medium,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = emailText,
                        onValueChange = { emailText = it },
                        label = { Text("Email Address") },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, tint = textSecondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = AppShapes.Medium,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = passText,
                        onValueChange = { passText = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = textSecondary) },
                        trailingIcon = {
                            IconButton(onClick = { passVisible = !passVisible }) {
                                Icon(
                                    imageVector = if (passVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (passVisible) "Hide password" else "Show password",
                                    tint = textSecondary
                                )
                            }
                        },
                        visualTransformation = if (passVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = AppShapes.Medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (emailAuthMode == "SIGN_IN") {
                            onSignInWithEmail(emailText.trim(), passText)
                        } else {
                            onSignUpWithEmail(emailText.trim(), passText, nameText.trim())
                        }
                        showEmailAuthDialog = false
                    },
                    enabled = emailText.isNotBlank() && passText.isNotBlank() && !state.isSigningIn,
                    colors = ButtonDefaults.buttonColors(containerColor = accentGreen, contentColor = onAccent)
                ) {
                    Text(if (emailAuthMode == "SIGN_IN") "Sign In" else "Create Account")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmailAuthDialog = false }) {
                    Text("Cancel", color = textSecondary)
                }
            }
        )
    }

    if (showPrivacyTermsDialog) {
        PrivacyPolicyAndTermsDialog(
            onDismiss = { showPrivacyTermsDialog = false },
            isDark = isDark
        )
    }

    if (showDeleteAccountDialog) {
        var confirmDeleteText by remember { mutableStateOf("") }
        val isSignedIn = state.authUser != null
        AlertDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeleteAccountDialog = false },
            containerColor = dialogBackground,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Warning,
                    contentDescription = null,
                    tint = ledgerColors.debitStrong
                )
            },
            title = {
                Text(
                    text = if (isSignedIn) "Delete Account & Cloud Data?" else "Erase Local App Data?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isSignedIn) {
                            "This permanently deletes your Firebase account, synced cloud records, and all local ledgers, items, invoices, and notes. Export a JSON/CSV backup first if you want a copy."
                        } else {
                            "This permanently erases all local ledgers, customers, rate items, invoices, notes, and preferences on this device."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary
                    )
                    OutlinedTextField(
                        value = confirmDeleteText,
                        onValueChange = { confirmDeleteText = it },
                        label = { Text("Type DELETE to confirm") },
                        singleLine = true,
                        enabled = !isDeletingAccount,
                        shape = AppShapes.Medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_delete_account_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isDeletingAccount = true
                        onDeleteAccountAndData { success, msg ->
                            isDeletingAccount = false
                            if (success) {
                                AppHaptics.medium(view)
                                showDeleteAccountDialog = false
                            } else {
                                AppHaptics.error(view)
                            }
                            if (msg.isNotBlank()) {
                                onShowMessage(msg)
                            }
                        }
                    },
                    enabled = confirmDeleteText.trim().equals("DELETE", ignoreCase = true) && !isDeletingAccount,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ledgerColors.debit,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    if (isDeletingAccount) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Deleting...")
                    } else {
                        Text("Delete Forever", fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAccountDialog = false },
                    enabled = !isDeletingAccount
                ) {
                    Text("Cancel", color = textSecondary)
                }
            }
        )
    }

    // ============================================================
    // DIALOG 1: BUSINESS DETAILS EDIT DIALOG
    // ============================================================
    if (showBusinessDetailsDialog) {
        var name by remember { mutableStateOf(state.businessName) }
        var phone by remember { mutableStateOf(state.businessPhone) }
        var address by remember { mutableStateOf(state.businessAddress) }
        var upiId by remember { mutableStateOf(state.upiId) }
        var gstin by remember { mutableStateOf(state.businessGstin) }
        var selectedCurrency by remember { mutableStateOf(state.currencySymbol) }

        AlertDialog(
            onDismissRequest = { showBusinessDetailsDialog = false },
            containerColor = dialogBackground,
            title = {
                Text(
                    "Business & Receipt Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = textPrimary
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        "These details populate receipt headers and payment QR codes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Business Name") },
                        placeholder = { Text("e.g. Anand Provision Store") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_business_name"),
                        singleLine = true,
                        shape = AppShapes.Medium,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentGreen,
                            unfocusedBorderColor = cardBorder,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedContainerColor = cardBackground,
                            unfocusedContainerColor = cardBackground
                        )
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Business Address") },
                        placeholder = { Text("e.g. 124 Main Market, Pune") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_business_address"),
                        singleLine = true,
                        shape = AppShapes.Medium,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentGreen,
                            unfocusedBorderColor = cardBorder,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedContainerColor = cardBackground,
                            unfocusedContainerColor = cardBackground
                        )
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' || ch == '-' } },
                        textStyle = LocalTextStyle.current.tabularNumbers(),
                        label = { Text("Contact Number") },
                        placeholder = { Text("e.g. +91 98765 43210") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_contact_number"),
                        singleLine = true,
                        shape = AppShapes.Medium,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentGreen,
                            unfocusedBorderColor = cardBorder,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedContainerColor = cardBackground,
                            unfocusedContainerColor = cardBackground
                        )
                    )
                    OutlinedTextField(
                        value = gstin,
                        onValueChange = { gstin = it.uppercase().trim().take(15) },
                        textStyle = LocalTextStyle.current.tabularNumbers(),
                        label = { Text("GSTIN (Tax ID)") },
                        placeholder = { Text("e.g. 27AAAAA0000A1Z5") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_gstin"),
                        singleLine = true,
                        shape = AppShapes.Medium,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentGreen,
                            unfocusedBorderColor = cardBorder,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedContainerColor = cardBackground,
                            unfocusedContainerColor = cardBackground
                        )
                    )
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it.replace(" ", "") },
                        label = { Text("UPI ID (for Payment QR)") },
                        placeholder = { Text("e.g. merchant@upi") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_upi_id"),
                        singleLine = true,
                        shape = AppShapes.Medium,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentGreen,
                            unfocusedBorderColor = cardBorder,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedContainerColor = cardBackground,
                            unfocusedContainerColor = cardBackground
                        )
                    )

                    Text("Currency Symbol:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = textPrimary)

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("₹", "$", "€", "£", "A$", "C$").forEach { symbol ->
                            FilterChip(
                                selected = selectedCurrency == symbol,
                                onClick = { selectedCurrency = symbol },
                                label = { Text(symbol, fontWeight = FontWeight.SemiBold) },
                                shape = AppShapes.Small,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accentGreen,
                                    selectedLabelColor = onAccent,
                                    containerColor = surfaceVariantBg,
                                    labelColor = textSecondary
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = selectedCurrency,
                        onValueChange = { if (it.length <= 4) selectedCurrency = it.trim() },
                        label = { Text("Custom Currency Symbol") },
                        placeholder = { Text("₹") },
                        singleLine = true,
                        shape = AppShapes.Medium,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentGreen,
                            unfocusedBorderColor = cardBorder,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedContainerColor = cardBackground,
                            unfocusedContainerColor = cardBackground
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.success(view)
                        onUpdateBusinessDetails(
                            name.trim(),
                            phone.trim(),
                            address.trim(),
                            selectedCurrency.ifBlank { "₹" },
                            upiId.trim(),
                            gstin.trim()
                        )
                        showBusinessDetailsDialog = false
                    },
                    shape = AppShapes.Medium,
                    colors = ButtonDefaults.buttonColors(containerColor = accentGreen, contentColor = onAccent),
                    modifier = Modifier.testTag("settings_save_business")
                ) {
                    Text("Save Changes", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBusinessDetailsDialog = false }) { Text("Cancel", color = textSecondary) }
            }
        )
    }

    // ============================================================
    // DIALOG 2: PASSCODE CONFIGURATION MODAL
    // ============================================================
    if (showPasscodeDialog) {
        var pin: String by remember { mutableStateOf("") }
        var isEditingPin by remember { mutableStateOf(!state.isPasscodeEnabled) }
        var currentPinInput: String by remember { mutableStateOf("") }
        var currentPinError: String? by remember { mutableStateOf(null) }
        var isCurrentPinVerified: Boolean by remember { mutableStateOf(!state.isPasscodeEnabled) }

        FrostedIosModal(
            onDismissRequest = { showPasscodeDialog = false },
            title = "Passcode & Security",
            icon = if (state.isPasscodeEnabled) Icons.Filled.Lock else Icons.Outlined.Lock,
            isDark = isDark
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.isPasscodeEnabled && !isCurrentPinVerified) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Verify your current 4-digit PIN before changing security settings:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary
                        )
                        OutlinedTextField(
                            value = currentPinInput,
                            onValueChange = { input: String ->
                                if (input.length <= 4 && input.all { char -> char.isDigit() }) {
                                    currentPinInput = input
                                    currentPinError = null
                                }
                            },
                            textStyle = LocalTextStyle.current.tabularNumbers(),
                            placeholder = { Text("Current 4-digit PIN") },
                            isError = currentPinError != null,
                            supportingText = currentPinError?.let { err ->
                                { Text(err, color = ledgerColors.debitStrong, fontSize = 11.sp) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("verify_current_pin_input"),
                            singleLine = true,
                            shape = AppShapes.Medium,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (currentPinInput.length == 4) {
                                        if (onVerifyCurrentPin(currentPinInput)) {
                                            AppHaptics.success(view)
                                            isCurrentPinVerified = true
                                            currentPinError = null
                                        } else {
                                            AppHaptics.error(view)
                                            currentPinError = "Incorrect current PIN"
                                            currentPinInput = ""
                                        }
                                    }
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentGreen,
                                unfocusedBorderColor = cardBorder,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedContainerColor = surfaceVariantBg,
                                unfocusedContainerColor = surfaceVariantBg
                            )
                        )
                        Button(
                            onClick = {
                                if (onVerifyCurrentPin(currentPinInput)) {
                                    AppHaptics.success(view)
                                    isCurrentPinVerified = true
                                    currentPinError = null
                                } else {
                                    AppHaptics.error(view)
                                    currentPinError = "Incorrect current PIN"
                                    currentPinInput = ""
                                }
                            },
                            enabled = currentPinInput.length == 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("verify_current_pin_button"),
                            shape = AppShapes.Medium,
                            colors = ButtonDefaults.buttonColors(containerColor = accentGreen, contentColor = Color.White)
                        ) {
                            Text("Verify Current PIN", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                } else {
                    // Passcode Toggle Card
                    Surface(
                        shape = AppShapes.Large,
                        color = surfaceVariantBg,
                        border = restingCardBorder(isDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Require Passcode on Startup",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = textPrimary
                                )
                                Text(
                                    text = if (state.isPasscodeEnabled) "PIN lock active" else "Require 4-digit PIN to open LedgerMate",
                                    fontSize = 12.sp,
                                    color = textSecondary
                                )
                            }
                            IOSSwitch(
                                checked = state.isPasscodeEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        isEditingPin = true
                                    } else {
                                        onSetPasscode("", false)
                                        isEditingPin = false
                                        onShowMessage("Passcode lock disabled")
                                    }
                                },
                                contentDescription = "Require Passcode on Startup"
                            )
                        }
                    }

                    if (state.isPasscodeEnabled || isEditingPin) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (state.isPasscodeEnabled) "Change 4-Digit PIN:" else "Enter 4-Digit PIN:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary
                            )
                            OutlinedTextField(
                                value = pin,
                                onValueChange = { input: String ->
                                    if (input.length <= 4 && input.all { char -> char.isDigit() }) {
                                        pin = input
                                    }
                                },
                                textStyle = LocalTextStyle.current.tabularNumbers(),
                                placeholder = { Text("••••") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = AppShapes.Medium,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (pin.length == 4) {
                                            AppHaptics.success(view)
                                            onSetPasscode(pin, true)
                                            showPasscodeDialog = false
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accentGreen,
                                    unfocusedBorderColor = cardBorder,
                                    focusedTextColor = textPrimary,
                                    unfocusedTextColor = textPrimary,
                                    focusedContainerColor = surfaceVariantBg,
                                    unfocusedContainerColor = surfaceVariantBg
                                )
                            )
                            Button(
                                onClick = {
                                    if (pin.length == 4) {
                                        AppHaptics.success(view)
                                        onSetPasscode(pin, true)
                                        showPasscodeDialog = false
                                    }
                                },
                                enabled = pin.length == 4,
                                modifier = Modifier.fillMaxWidth(),
                                shape = AppShapes.Medium,
                                colors = ButtonDefaults.buttonColors(containerColor = accentGreen, contentColor = Color.White)
                            ) {
                                Text("Save PIN", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }

                        if (state.isPasscodeEnabled) {
                            HairlineDivider(color = dividerColor)

                            Surface(
                                shape = AppShapes.Medium,
                                color = surfaceVariantBg,
                                border = restingCardBorder(isDark),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Outlined.Fingerprint, contentDescription = null, tint = accentGreen, modifier = Modifier.size(24.dp))
                                        Column {
                                            Text("Biometric Unlock", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = textPrimary)
                                            Text("Fingerprint or Face unlock", fontSize = 11.sp, color = textSecondary)
                                        }
                                    }
                                    IOSSwitch(
                                        checked = isBiometricEnabled,
                                        onCheckedChange = {
                                            isBiometricEnabled = it
                                            prefs.isBiometricEnabled = it
                                            onShowMessage(if (it) "Biometric unlock enabled" else "Biometric unlock disabled")
                                        },
                                        contentDescription = "Biometric Unlock"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ============================================================
    // DIALOG 3: AUTO-SYNC FREQUENCY MODAL
    // ============================================================
    if (showAutoSyncDialog) {
        FrostedIosModal(
            onDismissRequest = { showAutoSyncDialog = false },
            title = "Auto-Sync Frequency",
            icon = Icons.Outlined.CloudSync,
            isDark = isDark
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Choose how frequently LedgerMate synchronizes local records with cloud backup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary
                )

                val options = listOf(
                    "Every change (Instant)",
                    "Every 15 minutes",
                    "Hourly",
                    "Daily",
                    "Manual only"
                )
                InsetGroup(
                    containerColor = surfaceVariantBg,
                    border = restingCardBorder(isDark)
                ) {
                    options.forEachIndexed { index, opt ->
                        val isSelected = autoSyncFrequency == opt
                        val rowInteraction = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSelected) accentGreenLight else Color.Transparent)
                                .pressScale(interactionSource = rowInteraction, targetScale = 0.985f, pressedAlpha = 0.85f)
                                .clickable(
                                    interactionSource = rowInteraction,
                                    indication = null
                                ) {
                                    AppHaptics.selection(view)
                                    autoSyncFrequency = opt
                                    prefs.autoSyncFrequency = opt
                                    prefs.isAutoSyncEnabled = opt != "Manual only"
                                    showAutoSyncDialog = false
                                    onShowMessage("Auto-sync set to $opt")
                                }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = opt,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) accentGreen else textPrimary
                            )
                            if (isSelected) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = accentGreen, modifier = Modifier.size(20.dp))
                            }
                        }
                        if (index < options.lastIndex) {
                            HairlineDivider(startIndent = 16.dp, color = dividerColor)
                        }
                    }
                }
            }
        }
    }

    // ============================================================
    // DIALOG: EXPORT & BACKUP LEDGER DATA MODAL (SAF + FILEPROVIDER)
    // ============================================================
    if (showExportDialog) {
        var showPasteRestoreField by remember { mutableStateOf(false) }
        var backupCsvInput by remember { mutableStateOf("") }
        val dateStamp = remember { SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) }

        FrostedIosModal(
            onDismissRequest = { showExportDialog = false },
            title = "Export & Backup Data",
            icon = Icons.AutoMirrored.Outlined.DriveFileMove,
            isDark = isDark
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Save or restore full .json / .csv backup files on your device, or share file attachments via WhatsApp, Drive, or Email.",
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary
                )

                Card(
                    shape = AppShapes.Large,
                    colors = CardDefaults.cardColors(containerColor = surfaceVariantBg),
                    border = restingCardBorder(isDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Customers:", fontSize = 13.sp, color = textSecondary)
                            Text("${state.customers.size}", style = AmountTextStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = textPrimary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Rate List Items:", fontSize = 13.sp, color = textSecondary)
                            Text("${state.rateItems.size}", style = AmountTextStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = textPrimary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Customers with Dues:", fontSize = 13.sp, color = textSecondary)
                            Text("${state.customers.count { it.netBalance > 0 }}", style = AmountTextStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = DebitRed)
                        }
                        HairlineDivider(color = dividerColor)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Outstanding:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                            Text(
                                Formatters.formatCurrency(state.summary.totalReceivable, state.currencySymbol),
                                style = AmountTextStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                                color = DebitRed
                            )
                        }
                    }
                }

                // 1. Save Full Backup (.json) to Device via SAF CreateDocument
                Button(
                    onClick = {
                        showExportDialog = false
                        saveJsonBackupLauncher.launch("LedgerMate_Backup_$dateStamp.json")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppShapes.Medium,
                    colors = ButtonDefaults.buttonColors(containerColor = accentGreen, contentColor = Color.White),
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Full Backup (.json) to Device", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }

                // 2. Save Complete Database (.csv) to Device via SAF CreateDocument
                OutlinedButton(
                    onClick = {
                        showExportDialog = false
                        saveCsvBackupLauncher.launch("LedgerMate_Backup_$dateStamp.csv")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppShapes.Medium,
                    border = BorderStroke(0.5.dp, accentGreen),
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    Icon(Icons.Outlined.TableChart, contentDescription = null, tint = accentGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Complete Backup (.csv) to Device", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = accentGreen)
                }

                // 3. Restore from File (.json / .csv) via SAF OpenDocument
                OutlinedButton(
                    onClick = {
                        showExportDialog = false
                        openBackupFileLauncher.launch(arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppShapes.Medium,
                    border = BorderStroke(0.5.dp, cardBorder),
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, tint = textPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Restore from Backup File (.json / .csv)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = textPrimary)
                }

                // 4. Share File Attachments via FileProvider (.json & .csv)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            scope.launch {
                                val jsonContent = onExportJson()
                                ExportUtils.shareBackupFile(
                                    context = context,
                                    fileName = "LedgerMate_Backup_$dateStamp.json",
                                    content = jsonContent,
                                    mimeType = "application/json",
                                    title = "Share JSON Backup File"
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = AppShapes.Medium,
                        border = BorderStroke(0.5.dp, cardBorder),
                        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, tint = textSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share .JSON", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = textPrimary)
                    }

                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            val fullCsv = ExportUtils.generateCompleteDatabaseCsv(
                                state.customers.map { it.customer },
                                state.allTransactions,
                                state.invoices,
                                state.rateItems
                            )
                            ExportUtils.shareBackupFile(
                                context = context,
                                fileName = "LedgerMate_Backup_$dateStamp.csv",
                                content = fullCsv,
                                mimeType = "text/csv",
                                title = "Share CSV Backup File"
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = AppShapes.Medium,
                        border = BorderStroke(0.5.dp, cardBorder),
                        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, tint = textSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share .CSV", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = textPrimary)
                    }
                }

                // 5. Optional Paste Restore Input
                TextButton(
                    onClick = { showPasteRestoreField = !showPasteRestoreField },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (showPasteRestoreField) "Hide Paste Restore Input" else "Or Paste Backup Text Manually",
                        color = textSecondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }

                if (showPasteRestoreField) {
                    OutlinedTextField(
                        value = backupCsvInput,
                        onValueChange = { backupCsvInput = it },
                        placeholder = { Text("Paste exported LedgerMate JSON / CSV content here...", fontSize = 12.sp) },
                        minLines = 3,
                        maxLines = 5,
                        shape = AppShapes.Medium,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentGreen,
                            unfocusedBorderColor = cardBorder,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedContainerColor = surfaceVariantBg,
                            unfocusedContainerColor = surfaceVariantBg
                        )
                    )
                    Button(
                        onClick = {
                            if (backupCsvInput.isNotBlank()) {
                                onImportBackupData(backupCsvInput.trim())
                                showExportDialog = false
                            }
                        },
                        enabled = backupCsvInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppShapes.Medium,
                        colors = ButtonDefaults.buttonColors(containerColor = accentGreen, contentColor = Color.White)
                    ) {
                        Text("Import & Restore Data", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    // ============================================================
    // DIALOG 4: REMINDER TEMPLATE EDITOR MODAL
    // ============================================================
    if (showReminderTemplateDialog) {
        var tempText by remember { mutableStateOf(reminderTemplateText) }

        FrostedIosModal(
            onDismissRequest = { showReminderTemplateDialog = false },
            title = "WhatsApp Reminder",
            icon = Icons.Outlined.Chat,
            isDark = isDark
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Customize the automated reminder message sent to customers. Tap a variable chip to insert it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary
                )

                // Variable Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val variables = listOf("{CUSTOMER_NAME}", "{AMOUNT}", "{BUSINESS_NAME}")
                    variables.forEach { v ->
                        Surface(
                            shape = AppShapes.Small,
                            color = accentGreenLight,
                            modifier = Modifier
                                .clip(AppShapes.Small)
                                .clickable {
                                    tempText = if (tempText.isBlank()) v else "$tempText $v"
                                }
                        ) {
                            Text(
                                text = v,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = accentGreen,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = tempText,
                    onValueChange = { tempText = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    shape = AppShapes.Medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentGreen,
                        unfocusedBorderColor = cardBorder,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary,
                        focusedContainerColor = surfaceVariantBg,
                        unfocusedContainerColor = surfaceVariantBg
                    )
                )

                // Live Preview Bubble (Intentional WhatsApp chat bubble tint)
                Card(
                    shape = AppShapes.Medium,
                    colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF142E1F) else Color(0xFFDCF8C6)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "PREVIEW",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentGreenStrong
                        )
                        val sampleMsg = tempText
                            .replace("{CUSTOMER_NAME}", "Rahul Sharma")
                            .replace("{AMOUNT}", "${state.currencySymbol}1,250")
                            .replace("{BUSINESS_NAME}", state.businessName.ifBlank { "Anand Provision Store" })
                        Text(
                            text = sampleMsg,
                            style = AmountTextStyle.copy(fontSize = 12.sp),
                            color = if (isDark) textPrimary else Color(0xFF111B21)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            tempText = "Dear {CUSTOMER_NAME}, gentle reminder regarding balance payment of {AMOUNT} to {BUSINESS_NAME}. Thank you!"
                        },
                        modifier = Modifier.weight(1f),
                        shape = AppShapes.Medium,
                        border = BorderStroke(0.5.dp, cardBorder)
                    ) {
                        Text("Reset", color = textPrimary, fontSize = 13.sp)
                    }

                    Button(
                        onClick = {
                            reminderTemplateText = tempText
                            prefs.reminderTemplate = tempText
                            showReminderTemplateDialog = false
                            onShowMessage("WhatsApp reminder template saved")
                        },
                        modifier = Modifier.weight(1f),
                        shape = AppShapes.Medium,
                        colors = ButtonDefaults.buttonColors(containerColor = accentGreen, contentColor = onAccent)
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    // ============================================================
    // DIALOG 5: DELETED HISTORY & TRASH DIALOG
    // ============================================================
    if (showConfirmClearAllDialog) {
        val deletedCount = state.auditLogs.size

        ConfirmActionSheet(
            title = "Empty Trash History?",
            message = "Permanently delete all $deletedCount item(s) in Trash? This cannot be undone.",
            confirmLabel = "Delete All",
            onConfirm = {
                onClearAuditLogs()
                showConfirmClearAllDialog = false
            },
            onDismiss = { showConfirmClearAllDialog = false },
            confirmTestTag = "confirm_delete_all_history_btn"
        )
    }

    if (showAuditHistoryDialog) {
        var selectedTrashFilter by remember { mutableStateOf("ALL") }
        val filteredAuditLogs = remember(state.auditLogs, selectedTrashFilter) {
            when (selectedTrashFilter) {
                "RECEIPTS" -> state.auditLogs.filter {
                    it.actionType.contains("INVOICE", ignoreCase = true) ||
                    it.actionType.contains("RECEIPT", ignoreCase = true) ||
                    it.title.contains("Invoice", ignoreCase = true) ||
                    it.title.contains("Receipt", ignoreCase = true)
                }
                "CUSTOMERS" -> state.auditLogs.filter {
                    it.actionType.contains("CUSTOMER", ignoreCase = true) ||
                    it.title.contains("Customer", ignoreCase = true)
                }
                "ITEMS" -> state.auditLogs.filter {
                    it.actionType.contains("RATE", ignoreCase = true) ||
                    it.actionType.contains("ITEM", ignoreCase = true) ||
                    it.title.contains("Item", ignoreCase = true)
                }
                "TRANSACTIONS" -> state.auditLogs.filter {
                    it.actionType.contains("TRANSACTION", ignoreCase = true) ||
                    it.title.contains("Transaction", ignoreCase = true) ||
                    it.title.contains("Sale", ignoreCase = true) ||
                    it.title.contains("Payment", ignoreCase = true)
                }
                else -> state.auditLogs
            }
        }

        FrostedIosModal(
            onDismissRequest = { showAuditHistoryDialog = false },
            title = "Event History & Trash",
            icon = Icons.Outlined.Delete,
            isDark = isDark,
            actionButton = {
                if (state.auditLogs.isNotEmpty()) {
                    Button(
                        onClick = {
                            AppHaptics.warning(view)
                            showConfirmClearAllDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DebitRed, contentColor = Color.White),
                        shape = AppShapes.Small,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("empty_trash_button")
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = "Delete All", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Empty All", fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Filter Chips for All, Receipts, Customers, Items, Transactions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ALL" to "All (${state.auditLogs.size})",
                        "RECEIPTS" to "Bills",
                        "CUSTOMERS" to "Parties",
                        "ITEMS" to "Items",
                        "TRANSACTIONS" to "Entries"
                    ).forEach { (key, label) ->
                        val isSel = selectedTrashFilter == key
                        Surface(
                            shape = AppShapes.Small,
                            color = if (isSel) accentGreen else surfaceVariantBg,
                            border = BorderStroke(0.5.dp, if (isSel) accentGreen else cardBorder),
                            modifier = Modifier
                                .clip(AppShapes.Small)
                                .clickable { selectedTrashFilter = key }
                        ) {
                            Text(
                                text = label,
                                style = AmountTextStyle.copy(
                                    fontSize = 11.sp,
                                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isSel) Color.White else textSecondary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                if (filteredAuditLogs.isEmpty()) {
                    val hasFilter = selectedTrashFilter != "ALL"
                    val lang = state.selectedLanguage
                    PremiumEmptyState(
                        type = if (hasFilter) EmptyStateType.FILTER else EmptyStateType.TRASH,
                        title = if (hasFilter) AppStrings.noMatchesTitle(lang) else AppStrings.trashEmptyTitle(lang),
                        subtitle = if (hasFilter) AppStrings.noMatchesSubtitle(lang) else AppStrings.trashEmptySubtitle(lang),
                        actionLabel = if (hasFilter) AppStrings.clearFilters(lang) else null,
                        onActionClick = if (hasFilter) { { selectedTrashFilter = "ALL" } } else null,
                        actionTestTag = if (hasFilter) "trash_clear_filters_button" else null
                    )
                } else {
                    Text(
                        text = "${filteredAuditLogs.size} recoverable record(s)",
                        style = AmountTextStyle.copy(fontSize = 12.sp),
                        color = textSecondary
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredAuditLogs, key = { it.id }) { log ->
                            Card(
                                shape = AppShapes.Large,
                                colors = CardDefaults.cardColors(containerColor = if (isDark) cardBackground else surfaceVariantBg),
                                border = restingCardBorder(isDark),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = AppShapes.Small,
                                            color = accentGreenLight,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.RestoreFromTrash,
                                                    contentDescription = null,
                                                    tint = accentGreenStrong,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = log.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (log.description.isNotBlank()) {
                                                Text(
                                                    text = log.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = Formatters.formatDate(log.timestamp) + " • " + Formatters.formatTime(log.timestamp),
                                                style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                                color = textSecondary
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = { onRestoreAuditLog(log) },
                                            shape = AppShapes.Small,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accentGreenLight,
                                                contentColor = accentGreenStrong
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Outlined.Restore, contentDescription = "Restore", modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Restore", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }

                                        IconButton(
                                            onClick = {
                                                AppHaptics.medium(view)
                                                onDeleteAuditLog(log.id)
                                            },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(AppShapes.Small)
                                                .background(ledgerColors.debitContainer)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = "Permanently delete",
                                                tint = ledgerColors.debitStrong,
                                                modifier = Modifier.size(16.dp)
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
    }

    // ============================================================
    // DIALOG: LANGUAGE SELECTION MODAL
    // ============================================================
    if (showLanguageDialog) {
        FrostedIosModal(
            onDismissRequest = { showLanguageDialog = false },
            title = "Select Language",
            icon = Icons.Outlined.Language,
            isDark = isDark
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Changes take effect immediately across all screens and bills.",
                    fontSize = 13.sp,
                    color = textSecondary
                )

                val languages = AppLanguage.entries
                InsetGroup(
                    containerColor = surfaceVariantBg,
                    border = restingCardBorder(isDark)
                ) {
                    languages.forEachIndexed { index, lang ->
                        val isSelected = state.selectedLanguage == lang
                        val rowInteraction = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSelected) accentGreenLight else Color.Transparent)
                                .pressScale(interactionSource = rowInteraction, targetScale = 0.985f, pressedAlpha = 0.85f)
                                .clickable(
                                    interactionSource = rowInteraction,
                                    indication = null
                                ) {
                                    AppHaptics.selection(view)
                                    onSetLanguage(lang)
                                    showLanguageDialog = false
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = lang.nativeName,
                                    fontSize = 16.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) accentGreen else textPrimary
                                )
                                if (lang != AppLanguage.ENGLISH) {
                                    Text(
                                        text = lang.displayName,
                                        fontSize = 12.sp,
                                        color = textSecondary
                                    )
                                }
                            }

                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    AppHaptics.selection(view)
                                    onSetLanguage(lang)
                                    showLanguageDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = accentGreen,
                                    unselectedColor = textSecondary
                                )
                            )
                        }
                        if (index < languages.lastIndex) {
                            HairlineDivider(startIndent = 16.dp, color = dividerColor)
                        }
                    }
                }
            }
        }
    }

    // ============================================================
    // DIALOG: MANAGE UNITS & REORDERING MODAL
    // ============================================================
    if (showManageUnitsDialog) {
        var newUnitText by remember { mutableStateOf("") }
        var unitToDelete by remember { mutableStateOf<String?>(null) }

        FrostedIosModal(
            onDismissRequest = { showManageUnitsDialog = false },
            title = "Manage Units",
            icon = Icons.Outlined.Straighten,
            isDark = isDark
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Reorder units to control their sequence in rate items and bill selectors.",
                    fontSize = 13.sp,
                    color = textSecondary
                )

                // Add New Unit Inline Form
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newUnitText,
                        onValueChange = { newUnitText = it },
                        placeholder = { Text("e.g. Dozen, Roll, Bdl", fontSize = 13.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = AppShapes.Medium,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (newUnitText.isNotBlank()) {
                                    onAddUnit(newUnitText.trim())
                                    onShowMessage("Unit '${newUnitText.trim()}' added")
                                    newUnitText = ""
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentGreen,
                            unfocusedBorderColor = cardBorder,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedContainerColor = surfaceVariantBg,
                            unfocusedContainerColor = surfaceVariantBg
                        )
                    )

                    Button(
                        onClick = {
                            if (newUnitText.isNotBlank()) {
                                AppHaptics.success(view)
                                onAddUnit(newUnitText.trim())
                                onShowMessage("Unit '${newUnitText.trim()}' added")
                                newUnitText = ""
                            }
                        },
                        shape = AppShapes.Medium,
                        colors = ButtonDefaults.buttonColors(containerColor = accentGreen, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        enabled = newUnitText.isNotBlank()
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Unit", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }

                HairlineDivider(color = dividerColor)

                // Units List with reorder arrows and delete
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(
                        items = state.availableUnits,
                        key = { _, unit -> "unit_item_$unit" }
                    ) { index, unit ->
                        val isDefault = AppPreferencesManager.defaultSystemUnits.contains(unit)
                        Surface(
                            shape = AppShapes.Medium,
                            color = surfaceVariantBg,
                            border = restingCardBorder(isDark),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Dedicated Drag Handle Icon on far left edge
                                    Icon(
                                        imageVector = Icons.Outlined.DragIndicator,
                                        contentDescription = "Drag to reorder",
                                        tint = textSecondary.copy(alpha = 0.7f),
                                        modifier = Modifier
                                            .size(24.dp)
                                            .pointerInput(unit, state.availableUnits) {
                                                var accumulatedY = 0f
                                                detectDragGestures(
                                                    onDragStart = {
                                                        accumulatedY = 0f
                                                        AppHaptics.medium(view)
                                                    },
                                                    onDragEnd = { AppHaptics.medium(view) },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        accumulatedY += dragAmount.y
                                                        val threshold = 36.dp.toPx()
                                                        val currentIndex = state.availableUnits.indexOf(unit)
                                                        if (accumulatedY > threshold && currentIndex < state.availableUnits.size - 1) {
                                                            accumulatedY = 0f
                                                            AppHaptics.selection(view)
                                                            val mutable = state.availableUnits.toMutableList()
                                                            val item = mutable.removeAt(currentIndex)
                                                            mutable.add(currentIndex + 1, item)
                                                            onReorderUnits(mutable)
                                                        } else if (accumulatedY < -threshold && currentIndex > 0) {
                                                            accumulatedY = 0f
                                                            AppHaptics.selection(view)
                                                            val mutable = state.availableUnits.toMutableList()
                                                            val item = mutable.removeAt(currentIndex)
                                                            mutable.add(currentIndex - 1, item)
                                                            onReorderUnits(mutable)
                                                        }
                                                    }
                                                )
                                            }
                                    )

                                    Text(
                                        text = "${index + 1}.",
                                        style = AmountTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                                        color = textSecondary
                                    )
                                    Text(
                                        text = unit,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    )
                                    if (isDefault) {
                                        Surface(
                                            shape = AppShapes.Small,
                                            color = accentGreenLight
                                        ) {
                                            Text(
                                                text = "Default",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = accentGreen,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    // Move Up Button
                                    IconButton(
                                        onClick = {
                                            AppHaptics.selection(view)
                                            onMoveUnitUp(index)
                                        },
                                        enabled = index > 0,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.KeyboardArrowUp,
                                            contentDescription = "Move Up",
                                            tint = if (index > 0) accentGreen else textSecondary.copy(alpha = 0.25f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // Move Down Button
                                    IconButton(
                                        onClick = {
                                            AppHaptics.selection(view)
                                            onMoveUnitDown(index)
                                        },
                                        enabled = index < state.availableUnits.size - 1,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.KeyboardArrowDown,
                                            contentDescription = "Move Down",
                                            tint = if (index < state.availableUnits.size - 1) accentGreen else textSecondary.copy(alpha = 0.25f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // Delete button (allowed for custom units or with confirmation)
                                    IconButton(
                                        onClick = {
                                            AppHaptics.warning(view)
                                            unitToDelete = unit
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Delete Unit",
                                            tint = if (isDefault) textSecondary.copy(alpha = 0.4f) else DebitRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Delete Unit Confirmation Dialog
        if (unitToDelete != null) {
            ConfirmActionSheet(
                title = "Delete '$unitToDelete'?",
                message = "Items using '$unitToDelete' will keep it, but it will no longer appear in the unit picker.",
                confirmLabel = "Delete",
                onConfirm = {
                    onDeleteUnit(unitToDelete!!)
                    unitToDelete = null
                },
                onDismiss = { unitToDelete = null }
            )
        }
    }

    // ============================================================
    // DIALOG: MANAGE CATEGORIES & TABLE HEADERS
    // ============================================================
    if (showManageCategoriesDialog) {
        var newCatName by remember { mutableStateOf("") }
        var categoryToRename by remember { mutableStateOf<String?>(null) }
        var renameText by remember { mutableStateOf("") }
        var categoryForIconPicker by remember { mutableStateOf<String?>(null) }

        val activeCategories = state.rateCategories.filter { it != "ALL" }

        FrostedIosModal(
            onDismissRequest = { showManageCategoriesDialog = false },
            title = "Categories & Headers",
            icon = Icons.Outlined.ViewColumn,
            isDark = isDark
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Tap icon to change vector, drag (≡) to reorder, or edit names.",
                    fontSize = 13.sp,
                    color = textSecondary
                )

                // Add Category Inline Form
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newCatName,
                        onValueChange = { newCatName = it },
                        placeholder = { Text("e.g. Spices, Dairy", fontSize = 13.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = AppShapes.Medium,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (newCatName.isNotBlank()) {
                                    onAddCategory(newCatName.trim())
                                    newCatName = ""
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentGreen,
                            unfocusedBorderColor = cardBorder,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedContainerColor = surfaceVariantBg,
                            unfocusedContainerColor = surfaceVariantBg
                        )
                    )

                    Button(
                        onClick = {
                            if (newCatName.isNotBlank()) {
                                AppHaptics.success(view)
                                onAddCategory(newCatName.trim())
                                newCatName = ""
                            }
                        },
                        shape = AppShapes.Medium,
                        colors = ButtonDefaults.buttonColors(containerColor = accentGreen, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        enabled = newCatName.isNotBlank()
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Category", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }

                HairlineDivider(color = dividerColor)

                // Categories List with Drag Handle & Interactive Icon Preview Button
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(
                        items = activeCategories,
                        key = { "cat_item_$it" }
                    ) { category ->
                        val isHidden = state.hiddenCategories.contains(category)
                        val iconKey = state.categoryIconMap[category] ?: VectorIconRegistry.inferIconForCategory(category).key
                        val catIndex = activeCategories.indexOf(category)

                        Surface(
                            shape = AppShapes.Medium,
                            color = if (isHidden) surfaceVariantBg.copy(alpha = 0.5f) else surfaceVariantBg,
                            border = restingCardBorder(isDark),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // 1. Dedicated Drag Handle Icon on far left edge
                                    Icon(
                                        imageVector = Icons.Outlined.DragIndicator,
                                        contentDescription = "Drag to reorder",
                                        tint = textSecondary.copy(alpha = 0.7f),
                                        modifier = Modifier
                                            .size(24.dp)
                                            .pointerInput(category, activeCategories) {
                                                var accumulatedY = 0f
                                                detectDragGestures(
                                                    onDragStart = {
                                                        accumulatedY = 0f
                                                        AppHaptics.medium(view)
                                                    },
                                                    onDragEnd = { AppHaptics.medium(view) },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        accumulatedY += dragAmount.y
                                                        val threshold = 36.dp.toPx()
                                                        val currentIndex = activeCategories.indexOf(category)
                                                        if (accumulatedY > threshold && currentIndex < activeCategories.size - 1) {
                                                            accumulatedY = 0f
                                                            AppHaptics.selection(view)
                                                            val mutable = activeCategories.toMutableList()
                                                            val item = mutable.removeAt(currentIndex)
                                                            mutable.add(currentIndex + 1, item)
                                                            onReorderCategories(mutable)
                                                        } else if (accumulatedY < -threshold && currentIndex > 0) {
                                                            accumulatedY = 0f
                                                            AppHaptics.selection(view)
                                                            val mutable = activeCategories.toMutableList()
                                                            val item = mutable.removeAt(currentIndex)
                                                            mutable.add(currentIndex - 1, item)
                                                            onReorderCategories(mutable)
                                                        }
                                                    }
                                                )
                                            }
                                    )

                                    // 2. Interactive Per-Category Icon Preview Button
                                    Surface(
                                        shape = AppShapes.Small,
                                        color = accentGreenLight,
                                        border = BorderStroke(0.5.dp, accentGreen.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(AppShapes.Small)
                                            .clickable {
                                                categoryForIconPicker = category
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            VectorIconView(
                                                iconKey = iconKey,
                                                tint = accentGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    // 3. Category Name
                                    Text(
                                        text = category,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isHidden) textSecondary else textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    // Move Up
                                    IconButton(
                                        onClick = {
                                            if (catIndex > 0) {
                                                AppHaptics.selection(view)
                                                val mutable = activeCategories.toMutableList()
                                                val item = mutable.removeAt(catIndex)
                                                mutable.add(catIndex - 1, item)
                                                onReorderCategories(mutable)
                                            }
                                        },
                                        enabled = catIndex > 0,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.KeyboardArrowUp,
                                            contentDescription = "Move Up",
                                            tint = if (catIndex > 0) accentGreen else textSecondary.copy(alpha = 0.25f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    // Move Down
                                    IconButton(
                                        onClick = {
                                            if (catIndex < activeCategories.size - 1) {
                                                AppHaptics.selection(view)
                                                val mutable = activeCategories.toMutableList()
                                                val item = mutable.removeAt(catIndex)
                                                mutable.add(catIndex + 1, item)
                                                onReorderCategories(mutable)
                                            }
                                        },
                                        enabled = catIndex < activeCategories.size - 1,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.KeyboardArrowDown,
                                            contentDescription = "Move Down",
                                            tint = if (catIndex < activeCategories.size - 1) accentGreen else textSecondary.copy(alpha = 0.25f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    // Visibility Toggle
                                    IconButton(
                                        onClick = {
                                            AppHaptics.toggle(view, isHidden)
                                            onToggleCategoryVisibility(category)
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = "Toggle Visibility",
                                            tint = if (isHidden) textSecondary else accentGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    // Rename Button
                                    IconButton(
                                        onClick = {
                                            categoryToRename = category
                                            renameText = category
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Rename Category",
                                            tint = textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    // Delete Category
                                    IconButton(
                                        onClick = {
                                            AppHaptics.medium(view)
                                            onDeleteCategory(category)
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Delete Category",
                                            tint = DebitRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Icon Picker Dialog
        if (categoryForIconPicker != null) {
            val cat = categoryForIconPicker!!
            val currentKey = state.categoryIconMap[cat] ?: VectorIconRegistry.inferIconForCategory(cat).key
            CategoryIconPickerDialog(
                initialCategoryName = cat,
                initialIconKey = currentKey,
                title = "Select Icon for $cat",
                onDismiss = { categoryForIconPicker = null },
                onConfirm = { _, iconKey, _ ->
                    AppHaptics.success(view)
                    onSetCategoryIcon(cat, iconKey)
                    categoryForIconPicker = null
                }
            )
        }

        // Rename Category Prompt Dialog
        if (categoryToRename != null) {
            AlertDialog(
                onDismissRequest = { categoryToRename = null },
                containerColor = dialogBackground,
                title = { Text("Rename Category", fontWeight = FontWeight.SemiBold, color = textPrimary) },
                text = {
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        label = { Text("Category Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppShapes.Medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentGreen,
                            unfocusedBorderColor = cardBorder,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (renameText.isNotBlank()) {
                                AppHaptics.success(view)
                                onRenameCategory(categoryToRename!!, renameText.trim())
                                categoryToRename = null
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accentGreen, contentColor = onAccent),
                        enabled = renameText.isNotBlank()
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { categoryToRename = null }) { Text("Cancel", color = textSecondary) }
                }
            )
        }
    }
}

// ============================================================
// HELPER COMPONENTS FOR SETTINGS SCREEN
// ============================================================

@Composable
private fun SummaryRowItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    value: String,
    textColor: Color,
    valueColor: Color,
    numericValue: Double? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Surface(
                shape = CircleShape,
                color = iconBg,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = textColor
            )
        }
        AnimatedRollingText(
            text = value,
            numericValue = numericValue,
            style = AmountTextStyle.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = valueColor
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String, labelColor: Color, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = labelColor)
        Text(value, style = MaterialTheme.typography.bodySmall.tabularNumbers(), fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}

@Composable
fun ListSettingItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    iconBg: Color,
    iconTint: Color,
    textColor: Color,
    subtitleColor: Color,
    chevronColor: Color = subtitleColor,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(),
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = iconBg,
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                ),
                color = textColor
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp
                    ),
                    color = subtitleColor
                )
            }
        }

        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        } else {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = chevronColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun CircularSettingsActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    customIcon: (@Composable () -> Unit)? = null,
    isDark: Boolean = false,
    badgeContent: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1.0f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
        ),
        label = "circular_btn_scale"
    )

    val ledgerColors = LocalLedgerColors.current
    val circleBg = ledgerColors.creditContainer
    val circleBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    val iconTint = ledgerColors.creditStrong
    val textColor = MaterialTheme.colorScheme.onSurface

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .widthIn(min = 74.dp, max = 108.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = CircleShape,
                color = circleBg,
                border = BorderStroke(0.5.dp, circleBorder)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (customIcon != null) {
                        customIcon()
                    } else if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = iconTint,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            if (badgeContent != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 2.dp, top = 2.dp)
                ) {
                    badgeContent()
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = label,
            style = AmountTextStyle.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 14.sp
            ),
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TrashWithClockIcon(isDark: Boolean = false) {
    val ledgerColors = LocalLedgerColors.current
    val tint = ledgerColors.creditStrong
    val bg = ledgerColors.creditContainer
    Box(
        modifier = Modifier.size(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Delete,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(26.dp)
        )
        Surface(
            shape = CircleShape,
            color = bg,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(13.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.padding(1.dp)
            )
        }
    }
}

@Composable
fun FrostedIosModal(
    onDismissRequest: () -> Unit,
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    isDark: Boolean,
    actionButton: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val reducedMotion = com.example.ui.components.LocalReducedMotion.current
        var animateIn by remember { mutableStateOf(reducedMotion) }
        LaunchedEffect(Unit) {
            animateIn = true
        }

        val scaleState = androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (animateIn) 1.0f else 0.94f,
            animationSpec = com.example.ui.components.AppMotion.navigationSpec(reducedMotion),
            label = "frostedModalScale"
        )
        val alphaState = androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (animateIn) 1.0f else 0.0f,
            animationSpec = com.example.ui.components.AppMotion.fadeInSpec(reducedMotion, 180),
            label = "frostedModalAlpha"
        )
        val scrimAlpha by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (animateIn) (if (isDark) 0.65f else 0.55f) else 0.0f,
            animationSpec = com.example.ui.components.AppMotion.fadeInSpec(reducedMotion, 180),
            label = "frostedScrimAlpha"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                ),
            contentAlignment = Alignment.Center
        ) {
            val ledgerColors = LocalLedgerColors.current
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 520.dp)
                    .graphicsLayer {
                        val s = scaleState.value
                        scaleX = s
                        scaleY = s
                        this.alpha = alphaState.value
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {} // prevent closing when clicking inside modal
                    )
                    .softCardShadow(
                        isDark = isDark,
                        shape = AppShapes.XLarge,
                        elevation = CardElevations.Modal
                    ),
                shape = AppShapes.XLarge,
                color = elevatedSurfaceColor(isDark),
                border = restingCardBorder(isDark)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (icon != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = ledgerColors.creditContainer,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = ledgerColors.creditStrong,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (actionButton != null) {
                                actionButton()
                            }

                            IconButton(
                                onClick = onDismissRequest,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (isDark) ledgerColors.surfaceLevel3 else MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    content()
                }
            }
        }
    }
}

