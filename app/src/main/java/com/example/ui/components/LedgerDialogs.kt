package com.example.ui.components
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.platform.testTag

import androidx.compose.animation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.CustomerEntity
import com.example.data.InvoiceItem
import com.example.data.TransactionType
import com.example.ui.Formatters
import com.example.ui.AppHaptics
import com.example.ui.theme.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import com.example.data.ReceiptDraftManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun rememberIsolatedNestedScrollConnection(): NestedScrollConnection {
    return remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Intercept downward drag when at the top so it never bubbles to parent bottom sheet drag
                return if (available.y > 0f) Offset(0f, available.y) else Offset.Zero
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // Completely isolate internal modal scrolling: consume remaining vertical delta so parent sheet never closes
                return Offset(0f, available.y)
            }
            override suspend fun onPreFling(available: Velocity): Velocity = Velocity.Zero
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                // Consume vertical velocity so flinging never auto-closes the sheet
                return Velocity(0f, available.y)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)


@Composable
fun LedgerOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    prefix: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    shape: androidx.compose.ui.graphics.Shape = AppShapes.Large,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
        unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = MaterialTheme.colorScheme.primary
    )
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        prefix = prefix,
        suffix = suffix,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        interactionSource = interactionSource,
        shape = shape,
        colors = colors
    )
}


@Composable
fun LedgerLedgerOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    prefix: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    shape: androidx.compose.ui.graphics.Shape = AppShapes.Large,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
        unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = MaterialTheme.colorScheme.primary
    )
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        prefix = prefix,
        suffix = suffix,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        interactionSource = interactionSource,
        shape = shape,
        colors = colors
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomerDialog(
    initialPartyType: String = CustomerEntity.PARTY_TYPE_CUSTOMER,
    currencySymbol: String = "₹",
    onDismiss: () -> Unit,
    onConfirmWithArea: ((name: String, phone: String, businessName: String, partyType: String, notes: String, openingBalance: Double, area: String) -> Unit)? = null,
    onConfirm: (name: String, phone: String, businessName: String, partyType: String, notes: String, openingBalance: Double) -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val view = LocalView.current

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { true }
    )

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("") }
    var partyType by remember { mutableStateOf(initialPartyType) }
    var openingBalanceText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isMoreDetailsExpanded by remember { mutableStateOf(false) }
    var isSubmitted by remember { mutableStateOf(false) }

    val nameFocusRequester = remember { FocusRequester() }
    val phoneFocusRequester = remember { FocusRequester() }

    // Voice recognition launcher for customer name
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                name = spokenText
            }
        }
    }

    fun startVoiceInput() {
        try {
            val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Speak Customer Name")
            }
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            android.widget.Toast.makeText(context, "Voice search is not available on this device", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        try {
            nameFocusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    fun handleSave() {
        if (name.isBlank() && businessName.isBlank()) {
            AppHaptics.error(view)
            return
        }
        AppHaptics.success(view)
        focusManager.clearFocus()
        keyboardController?.hide()
        val parsedBal = openingBalanceText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
        if (onConfirmWithArea != null) {
            onConfirmWithArea(name.trim(), phone.trim(), businessName.trim(), partyType, notes.trim(), parsedBal, area.trim())
        } else {
            onConfirm(name.trim(), phone.trim(), businessName.trim(), partyType, notes.trim(), parsedBal)
        }
        onDismiss()
    }

    LedgerSheet(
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: Title & Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Add Customer",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp).testTag("close_add_customer")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // PRIMARY ROW: Name (with mic voice input)
            LedgerOutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Customer Name *") },
                placeholder = { Text("e.g. Ramesh Kumar, Sunita Verma") },
                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                trailingIcon = {
                    IconButton(onClick = { startVoiceInput() }) {
                        Icon(Icons.Outlined.Mic, contentDescription = "Voice Input", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(nameFocusRequester),
                shape = AppShapes.Large,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { phoneFocusRequester.requestFocus() })
            )

            // COMPACT INLINE PHONE
            LedgerOutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                textStyle = LocalTextStyle.current.tabularNumbers(),
                label = { Text("Phone Number (Optional)") },
                placeholder = { Text("10-digit mobile number") },
                leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(phoneFocusRequester),
                shape = AppShapes.Large,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { handleSave() })
            )

            // PROGRESSIVE DISCLOSURE: Add more details toggle
            Surface(
                onClick = { isMoreDetailsExpanded = !isMoreDetailsExpanded },
                shape = AppShapes.Medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Add more details (Opening balance, Shop, Notes)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(
                        imageVector = if (isMoreDetailsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val detailsReducedMotion = LocalReducedMotion.current
            AnimatedVisibility(
                visible = isMoreDetailsExpanded,
                enter = expandVertically(
                    animationSpec = AppMotion.standardIntSizeSpec(detailsReducedMotion)
                ) + fadeIn(animationSpec = AppMotion.fadeInSpec(detailsReducedMotion)),
                exit = shrinkVertically(
                    animationSpec = AppMotion.standardIntSizeSpec(detailsReducedMotion)
                ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(detailsReducedMotion))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f), AppShapes.Large)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Opening Balance
                    LedgerOutlinedTextField(
                        value = openingBalanceText,
                        onValueChange = { openingBalanceText = it },
                        textStyle = LocalTextStyle.current.tabularNumbers(),
                        label = { Text("Opening Balance ($currencySymbol)") },
                        leadingIcon = { Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppShapes.Medium,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
                    )

                    // Area / Village (#26)
                    LedgerOutlinedTextField(
                        value = area,
                        onValueChange = { area = it },
                        label = { Text("Area / Village (e.g. Hisampur, Kekri)") },
                        leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppShapes.Medium,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )

                    // Shop Name
                    LedgerOutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it },
                        label = { Text("Shop / Business Name") },
                        leadingIcon = { Icon(Icons.Outlined.Store, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppShapes.Medium,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )

                    // Notes / Address
                    LedgerOutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes / Address") },
                        leadingIcon = { Icon(Icons.Outlined.Notes, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppShapes.Medium,
                        maxLines = 2,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { handleSave() })
                    )
                }
            }

            // Inline validation explanation when Save is disabled (#37)
            if (name.isBlank() && businessName.isBlank()) {
                Text(
                    text = "Enter a customer name to enable Save Customer",
                    style = MaterialTheme.typography.labelSmall,
                    color = DebitRed,
                    fontWeight = FontWeight.Medium
                )
            }

            // PRIMARY ACTION BUTTON
            Button(
                onClick = { handleSave() },
                enabled = name.isNotBlank() || businessName.isNotBlank(),
                shape = AppShapes.Large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreditGreen,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_customer_button")
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save Customer",
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionDialog(
    initialCustomerId: String? = null,
    initialType: String = TransactionType.GAVE_CREDIT.name,
    initialDateTimestamp: Long? = null,
    customers: List<com.example.data.CustomerWithBalance>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onAddCustomerInline: ((String) -> String)? = null,
    onConfirm: (customerId: String, amount: Double, type: String, description: String, paymentMethod: String, invoiceRef: String, dateTimestamp: Long) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isVisible by remember { mutableStateOf(false) }

    val dismissWithAnimation: () -> Unit = {
        isVisible = false
        onDismiss()
    }

    BackHandler { dismissWithAnimation() }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val view = LocalView.current

    val initialCustomer = customers.find { it.customer.id == initialCustomerId }
    var customerSearchQuery by remember { mutableStateOf(initialCustomer?.customer?.name ?: "") }
    var selectedCustomerId by remember { mutableStateOf(initialCustomerId ?: customers.firstOrNull()?.customer?.id ?: "") }
    var isCustomerDropdownExpanded by remember { mutableStateOf(false) }

    val filteredCustomers = remember(customerSearchQuery, customers) {
        if (customerSearchQuery.isBlank()) customers
        else customers.filter {
            it.customer.name.contains(customerSearchQuery, ignoreCase = true) ||
            it.customer.phone.contains(customerSearchQuery) ||
            it.customer.businessName.contains(customerSearchQuery, ignoreCase = true)
        }
    }

    var selectedType by remember { mutableStateOf(initialType) }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var saleStatusOption by remember { mutableStateOf("DUE") } // Option 1: DUE (default), Option 2: PAID
    var selectedMethod by remember { mutableStateOf("UPI") } // Option 1: UPI, Option 2: CASH
    var invoiceRef by remember { mutableStateOf("") }
    var dateText by remember(initialDateTimestamp) {
        mutableStateOf(Formatters.formatDate(initialDateTimestamp ?: System.currentTimeMillis()))
    }
    
    var showSuccessFlash by remember { mutableStateOf(false) }
    var successFlashMessage by remember { mutableStateOf("") }

    val amountFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            amountFocusRequester.requestFocus()
            keyboardController?.show()
        } catch (_: Exception) {}
    }

    val isSale = selectedType == TransactionType.GAVE_CREDIT.name
    val saleLabel = "SALE"
    val depositLabel = "DEPOSIT"

    val handleSaveTransaction: () -> Unit = {
        val amt = amountText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
        val effectiveCustId = if (selectedCustomerId.isNotBlank()) selectedCustomerId else customers.firstOrNull()?.customer?.id ?: ""
        if (effectiveCustId.isNotBlank() && amt > 0) {
            AppHaptics.success(view)

            val parsedTs = Formatters.parseDate(dateText) ?: System.currentTimeMillis()
            val custName = customers.find { it.customer.id == effectiveCustId }?.customer?.name
                ?: customerSearchQuery.ifBlank { "Customer" }
            val effectiveMethod = if (isSale) {
                if (saleStatusOption == "PAID") selectedMethod else "DUE"
            } else {
                selectedMethod
            }
            onConfirm(effectiveCustId, amt, selectedType, description, effectiveMethod, invoiceRef, parsedTs)

            successFlashMessage = "Saved $currencySymbol$amountText for $custName"
            showSuccessFlash = true

            // Continuous Entry Loop: Clear 'Amount' and 'Customer Name', retain 'Date' and 'Payment Mode'
            amountText = ""
            customerSearchQuery = ""
            selectedCustomerId = ""
            description = ""
            invoiceRef = ""

            // Keep numeric keyboard open for back-to-back entries
            coroutineScope.launch {
                try {
                    amountFocusRequester.requestFocus()
                    keyboardController?.show()
                } catch (_: Exception) {}
                delay(2200)
                showSuccessFlash = false
            }
        }
    }

    val isDark = isAppInDarkTheme()

    androidx.compose.ui.window.Dialog(
        onDismissRequest = dismissWithAnimation,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        LedgerMateTheme(darkTheme = isDark) {
            val specularBorderBrush = getGlassSpecularBorderBrush(isDark)
            val glassBg = MaterialTheme.colorScheme.surface

            val reducedMotion = LocalReducedMotion.current
            AnimatedVisibility(
                visible = isVisible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                ) + fadeIn(animationSpec = AppMotion.fadeInSpec(reducedMotion, 180)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(reducedMotion, 150))
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        Surface(
                            color = glassBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .border(BorderStroke(1.dp, if (isDark) specularBorderBrush else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (isSale) (if (isDark) StatusRedDarkBg else StatusRedLight) else (if (isDark) StatusEmeraldDarkBg else StatusEmeraldLight)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSale) Icons.Outlined.RemoveCircle else Icons.Outlined.AddCircle,
                                            contentDescription = null,
                                            tint = if (isSale) DebitRed else CreditGreen,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isSale) "Record Sale" else "Record Deposit",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                IconButton(
                                    onClick = dismissWithAnimation,
                                    modifier = Modifier.testTag("close_add_transaction")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Close",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        Surface(
                            color = glassBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .imePadding()
                                .navigationBarsPadding()
                                .border(BorderStroke(1.dp, if (isDark) specularBorderBrush else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))))
                        ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    dismissWithAnimation()
                                },
                                shape = AppShapes.Large,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Text("Done / Close")
                            }

                            Button(
                                onClick = {
                                    handleSaveTransaction()
                                },
                                enabled = (customerSearchQuery.isNotBlank() || selectedCustomerId.isNotBlank()) && (amountText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0) > 0,
                                shape = AppShapes.Large,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSale) DebitRed else CreditGreen,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(52.dp)
                                    .testTag("save_transaction_button")
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isSale) "Save Sale" else "Save Deposit",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Continuous Entry Flash Banner
                    AnimatedVisibility(
                        visible = showSuccessFlash,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Surface(
                            color = if (isDark) StatusEmeraldDarkBg else StatusEmeraldLight,
                            shape = AppShapes.Large,
                            border = BorderStroke(1.dp, CreditGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = CreditGreen, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "✓ $successFlashMessage — Ready for next entry",
                                    style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) StatusEmerald else CreditGreenDark
                                )
                            }
                        }
                    }

                    // Sale / Deposit Toggle Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, AppShapes.Large)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedType = TransactionType.GAVE_CREDIT.name },
                            shape = AppShapes.Medium,
                            color = if (isSale) DebitRed else Color.Transparent,
                            contentColor = if (isSale) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                                Text(saleLabel, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedType = TransactionType.GOT_PAYMENT.name },
                            shape = AppShapes.Medium,
                            color = if (!isSale) CreditGreen else Color.Transparent,
                            contentColor = if (!isSale) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                                Text(depositLabel, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    // Party Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Customer *",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        ExposedDropdownMenuBox(
                            expanded = isCustomerDropdownExpanded && filteredCustomers.isNotEmpty(),
                            onExpandedChange = { isCustomerDropdownExpanded = it }
                        ) {
                            LedgerOutlinedTextField(
                                value = customerSearchQuery,
                                onValueChange = { newVal ->
                                    customerSearchQuery = newVal
                                    isCustomerDropdownExpanded = true
                                    val matched = customers.find { it.customer.name.equals(newVal.trim(), ignoreCase = true) }
                                    if (matched != null) {
                                        selectedCustomerId = matched.customer.id
                                    }
                                },
                                placeholder = { Text("Search customer by name or phone...") },
                                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                                trailingIcon = {
                                    if (selectedCustomerId.isNotBlank()) {
                                        Surface(
                                            shape = AppShapes.Small,
                                            color = CreditGreen.copy(alpha = 0.15f),
                                            modifier = Modifier.padding(end = 4.dp)
                                        ) {
                                            Text(
                                                "Selected",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = CreditGreen,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    } else {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = isCustomerDropdownExpanded)
                                    }
                                },
                                modifier = Modifier
                                    .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable, true)
                                    .fillMaxWidth(),
                                shape = AppShapes.Large,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(
                                    onNext = { amountFocusRequester.requestFocus() }
                                )
                            )

                            val hasExactMatch = remember(customerSearchQuery, customers) {
                                val q = customerSearchQuery.trim()
                                q.isNotBlank() && customers.any { it.customer.name.equals(q, ignoreCase = true) }
                            }

                            ExposedDropdownMenu(
                                expanded = isCustomerDropdownExpanded && (filteredCustomers.isNotEmpty() || (customerSearchQuery.isNotBlank() && !hasExactMatch)),
                                onDismissRequest = { isCustomerDropdownExpanded = false }
                            ) {
                                filteredCustomers.take(8).forEach { item ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(item.customer.name, fontWeight = FontWeight.SemiBold)
                                                val details = listOfNotNull(
                                                    item.customer.businessName.takeIf { it.isNotBlank() },
                                                    item.customer.phone.takeIf { it.isNotBlank() },
                                                    "Bal: " + Formatters.formatCurrency(item.netBalance, currencySymbol)
                                                ).joinToString(" • ")
                                                Text(
                                                    details,
                                                    style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedCustomerId = item.customer.id
                                            customerSearchQuery = item.customer.name
                                            isCustomerDropdownExpanded = false
                                            amountFocusRequester.requestFocus()
                                        }
                                    )
                                }

                                if (customerSearchQuery.isNotBlank() && !hasExactMatch) {
                                    if (filteredCustomers.isNotEmpty()) {
                                        HairlineDivider()
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.AddCircleOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "+ Add \"${customerSearchQuery.trim()}\" as new customer",
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        },
                                        onClick = {
                                            val typedName = customerSearchQuery.trim()
                                            if (typedName.isNotBlank()) {
                                                val createdId = onAddCustomerInline?.invoke(typedName) ?: ""
                                                if (createdId.isNotBlank()) {
                                                    selectedCustomerId = createdId
                                                }
                                                isCustomerDropdownExpanded = false
                                                amountFocusRequester.requestFocus()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Amount and Date Inputs
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LedgerOutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            textStyle = LocalTextStyle.current.tabularNumbers(),
                            label = { Text("Amount ($currencySymbol) *") },
                            leadingIcon = { Icon(Icons.Outlined.AttachMoney, contentDescription = null) },
                            modifier = Modifier
                                .weight(1.05f)
                                .focusRequester(amountFocusRequester),
                            shape = AppShapes.Large,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Right) }
                            )
                        )

                        FluentDateInputField(
                            value = dateText,
                            onValueChange = { dateText = it },
                            label = "Date (DD/MM/YYYY)",
                            modifier = Modifier.weight(1.15f),
                            imeAction = ImeAction.Next,
                            onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
                        )
                    }

                    // Description / Item Notes
                    LedgerOutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description / Item Notes (Optional)") },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppShapes.Large,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                handleSaveTransaction()
                            }
                        )
                    )

                    // Payment Status & Method Selection (2-Pill System for Sale)
                    if (isSale) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Sale Payment Status:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // 2-Pill System: Due (1st Option) | Paid (2nd Option)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant, AppShapes.Medium)
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val options = listOf("DUE" to "Due (Credit)", "PAID" to "Paid (Immediate)")
                                options.forEach { (key, label) ->
                                    val isSelected = saleStatusOption == key
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { saleStatusOption = key },
                                        shape = AppShapes.Small,
                                        color = if (isSelected) (if (key == "DUE") DebitRed else CreditGreen) else Color.Transparent,
                                        contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                                            Text(
                                                text = label,
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // Payment Method reveals from behind 2-pill system when PAID
                            AnimatedVisibility(
                                visible = saleStatusOption == "PAID",
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Payment Method:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceVariant, AppShapes.Medium)
                                            .padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val methods = listOf("UPI", "CASH")
                                        methods.forEach { method ->
                                            val isSelected = selectedMethod == method
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { selectedMethod = method },
                                                shape = AppShapes.Small,
                                                color = if (isSelected) CreditGreen else Color.Transparent,
                                                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                                    Text(
                                                        text = method,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Payment Method Chips for Deposit
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Payment Mode:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val depositMethods = listOf(
                                "UPI" to "UPI",
                                "CASH" to "Cash",
                                "BANK_TRANSFER" to "Bank",
                                "CHEQUE" to "Cheque"
                            )
                            val selectedMethodIdx = depositMethods.indexOfFirst { it.first == selectedMethod }.coerceAtLeast(0)
                            IOSSegmentedControl(
                                options = depositMethods.map { it.second },
                                selectedIndex = selectedMethodIdx,
                                onOptionSelected = { idx -> selectedMethod = depositMethods[idx].first }
                            )
                        }
                    }
                }
            }
        }
    }
}
}

// CreateInvoiceDialog has been migrated to full-screen ReceiptGeneratorScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionDialog(
    transaction: com.example.data.TransactionEntity,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (updatedTransaction: com.example.data.TransactionEntity) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isVisible by remember { mutableStateOf(false) }

    val dismissWithAnimation: () -> Unit = {
        isVisible = false
        onDismiss()
    }

    BackHandler { dismissWithAnimation() }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val isMergedParent = transaction.isMergedParent()
    var selectedType by remember { mutableStateOf(transaction.type) }
    var amountText by remember { mutableStateOf(transaction.amount.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }) }
    var description by remember { mutableStateOf(transaction.description) }
    var selectedMethod by remember { mutableStateOf(transaction.paymentMethod.ifBlank { "CASH" }) }
    var dateText by remember { mutableStateOf(Formatters.formatDate(transaction.date)) }
    var isSubmitted by remember { mutableStateOf(false) }

    if (isSubmitted) {
        LaunchedEffect(Unit) {
            if (isMergedParent) {
                onConfirm(
                    transaction.copy(
                        description = description.trim()
                    )
                )
            } else {
                val amt = amountText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
                val parsedTs = Formatters.parseDate(dateText) ?: transaction.date
                onConfirm(
                    transaction.copy(
                        amount = amt,
                        type = selectedType,
                        description = description,
                        paymentMethod = selectedMethod,
                        date = parsedTs
                    )
                )
            }
            onDismiss()
        }
    }

    val isDark = isAppInDarkTheme()

    androidx.compose.ui.window.Dialog(
        onDismissRequest = dismissWithAnimation,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        LedgerMateTheme(darkTheme = isDark) {
            val specularBorderBrush = getGlassSpecularBorderBrush(isDark)
            val glassBg = MaterialTheme.colorScheme.surface

            val reducedMotion = LocalReducedMotion.current
            AnimatedVisibility(
                visible = isVisible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                ) + fadeIn(animationSpec = AppMotion.fadeInSpec(reducedMotion, 180)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(reducedMotion, 150))
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        Surface(
                            color = glassBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .border(BorderStroke(1.dp, if (isDark) specularBorderBrush else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(
                                        text = "Edit Transaction",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                IconButton(
                                    onClick = dismissWithAnimation,
                                    modifier = Modifier.testTag("close_edit_transaction")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Close",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        Surface(
                            color = glassBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .imePadding()
                                .navigationBarsPadding()
                                .border(BorderStroke(1.dp, if (isDark) specularBorderBrush else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))))
                        ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    dismissWithAnimation()
                                },
                                shape = AppShapes.Large,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Text("Cancel")
                            }

                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    if (isMergedParent || (amountText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0) > 0) {
                                        isSubmitted = true
                                    }
                                },
                                enabled = isMergedParent || (amountText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0) > 0,
                                shape = AppShapes.Large,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(52.dp)
                                    .testTag("save_edit_transaction_button")
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Changes", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (isSubmitted) {
                        SuccessCheckmarkOverlay(title = "Transaction Updated!")
                    } else if (isMergedParent) {
                        Surface(
                            shape = AppShapes.Large,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Merged entry amount (${Formatters.formatCurrency(transaction.amount, currencySymbol)}) is locked to match its ${transaction.mergedChildren.size.coerceAtLeast(1)} underlying entries. Only the label can be edited.",
                                    style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        LedgerOutlinedTextField(
                            value = amountText,
                            onValueChange = {},
                            enabled = false,
                            readOnly = true,
                            textStyle = LocalTextStyle.current.tabularNumbers(),
                            label = { Text("Net Amount ($currencySymbol) — Locked") },
                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_txn_locked_amount"),
                            shape = AppShapes.Large,
                            singleLine = true
                        )

                        LedgerOutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Note / Label") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_txn_description_input"),
                            shape = AppShapes.Large,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    isSubmitted = true
                                }
                            )
                        )
                    } else {
                        // Type Selector (SALE / DEPOSIT)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, AppShapes.Large)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val isSale = selectedType == TransactionType.GAVE_CREDIT.name
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedType = TransactionType.GAVE_CREDIT.name },
                                shape = AppShapes.Medium,
                                color = if (isSale) DebitRed else Color.Transparent,
                                contentColor = if (isSale) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                                    Text("SALE", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            val isDeposit = selectedType == TransactionType.GOT_PAYMENT.name
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedType = TransactionType.GOT_PAYMENT.name },
                                shape = AppShapes.Medium,
                                color = if (isDeposit) CreditGreen else Color.Transparent,
                                contentColor = if (isDeposit) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                                    Text("DEPOSIT", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        // Amount and Date Inputs
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LedgerOutlinedTextField(
                                value = amountText,
                                onValueChange = { amountText = it },
                                textStyle = LocalTextStyle.current.tabularNumbers(),
                                label = { Text("Amount ($currencySymbol) *") },
                                leadingIcon = { Icon(Icons.Outlined.AttachMoney, contentDescription = null) },
                                modifier = Modifier.weight(1f),
                                shape = AppShapes.Large,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Right) }
                                )
                            )

                            FluentDateInputField(
                                value = dateText,
                                onValueChange = { dateText = it },
                                label = "Date (DD/MM/YYYY)",
                                modifier = Modifier.weight(1.15f),
                                imeAction = ImeAction.Next,
                                onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
                            )
                        }

                        // Description Field
                        LedgerOutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Description / Item Notes") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = AppShapes.Large,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val amt = amountText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
                                    if (amt > 0) {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        isSubmitted = true
                                    }
                                }
                            )
                        )

                        // Payment Mode
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Payment Mode:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                listOf("CASH", "UPI", "DUE", "BANK_TRANSFER", "CHEQUE").forEach { method ->
                                    FilterChip(
                                        selected = selectedMethod == method,
                                        onClick = { selectedMethod = method },
                                        label = { Text(method, fontWeight = if (selectedMethod == method) FontWeight.SemiBold else FontWeight.Normal) },
                                        shape = AppShapes.Medium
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

@Composable
fun EditInvoiceDialog(
    invoice: com.example.data.InvoiceEntity,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (updatedInvoice: com.example.data.InvoiceEntity) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isVisible by remember { mutableStateOf(false) }

    val dismissWithAnimation: () -> Unit = {
        isVisible = false
        onDismiss()
    }

    BackHandler { dismissWithAnimation() }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDark = isAppInDarkTheme()

    var taxText by remember { mutableStateOf(invoice.taxAmount.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }) }
    var discountText by remember { mutableStateOf(invoice.discountAmount.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }) }
    var notes by remember { mutableStateOf(invoice.notes) }

    val initialItems = remember(invoice.itemsJson) {
        invoice.getItems()
    }

    val items = remember { mutableStateListOf<InvoiceItem>().apply { addAll(initialItems) } }
    var itemDesc by remember { mutableStateOf("") }
    var itemPriceText by remember { mutableStateOf("") }
    val subtotal = items.sumOf { it.total }
    var isSubmitted by remember { mutableStateOf(false) }

    if (isSubmitted) {
        LaunchedEffect(Unit) {
            val taxVal = taxText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
            val discVal = discountText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
            val finalTotal = Math.max(0.0, subtotal + taxVal - discVal)

            val jsonArr = JSONArray()
            items.forEach { item ->
                val obj = JSONObject()
                obj.put("description", item.description)
                obj.put("quantity", item.quantity)
                obj.put("unitPrice", item.unitPrice)
                jsonArr.put(obj)
            }

            val updatedStatus = if (invoice.paidAmount >= finalTotal && finalTotal > 0) {
                com.example.data.InvoiceEntity.STATUS_PAID
            } else if (invoice.paidAmount > 0) {
                com.example.data.InvoiceEntity.STATUS_PARTIAL
            } else {
                com.example.data.InvoiceEntity.STATUS_UNPAID
            }

            onConfirm(
                invoice.copy(
                    itemsJson = jsonArr.toString(),
                    subtotal = subtotal,
                    taxAmount = taxVal,
                    discountAmount = discVal,
                    totalAmount = finalTotal,
                    status = updatedStatus,
                    notes = notes
                )
            )
            onDismiss()
        }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = dismissWithAnimation,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        LedgerMateTheme(darkTheme = isDark) {
            val specularBorderBrush = getGlassSpecularBorderBrush(isDark)
            val glassBg = MaterialTheme.colorScheme.surface

            val reducedMotion = LocalReducedMotion.current
            AnimatedVisibility(
                visible = isVisible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                ) + fadeIn(animationSpec = AppMotion.fadeInSpec(reducedMotion, 180)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(reducedMotion, 150))
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        Surface(
                            color = glassBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (isDark) specularBorderBrush else androidx.compose.ui.graphics.SolidColor(
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        )
                                    )
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Edit Receipt #${invoice.invoiceNumber}",
                                            style = MaterialTheme.typography.titleLarge.tabularNumbers(),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Party: ${invoice.customerName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = dismissWithAnimation,
                                    modifier = Modifier.testTag("close_edit_invoice")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Close",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        Surface(
                            color = glassBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .imePadding()
                                .navigationBarsPadding()
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (isDark) specularBorderBrush else androidx.compose.ui.graphics.SolidColor(
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        )
                                    )
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        dismissWithAnimation()
                                    },
                                    shape = AppShapes.Large,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                ) {
                                    Text("Cancel")
                                }

                                Button(
                                    onClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        if (items.isNotEmpty()) {
                                            isSubmitted = true
                                        }
                                    },
                                    enabled = items.isNotEmpty(),
                                    shape = AppShapes.Large,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(52.dp)
                                ) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save Changes", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (isSubmitted) {
                            SuccessCheckmarkOverlay(title = "Receipt Changes Saved!")
                        } else {
                            // Quick Add Line Item Card
                            Card(
                                shape = AppShapes.Large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Add Item to Receipt",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    LedgerOutlinedTextField(
                                        value = itemDesc,
                                        onValueChange = { itemDesc = it },
                                        label = { Text("Item Name / Description") },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = AppShapes.Medium,
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        LedgerOutlinedTextField(
                                            value = itemPriceText,
                                            onValueChange = { itemPriceText = it },
                                            textStyle = LocalTextStyle.current.tabularNumbers(),
                                            label = { Text("Price ($currencySymbol)") },
                                            modifier = Modifier.weight(1f),
                                            shape = AppShapes.Medium,
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Decimal,
                                                imeAction = ImeAction.Done
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onDone = {
                                                    val price = itemPriceText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
                                                    if (itemDesc.isNotBlank() && price > 0) {
                                                        items.add(InvoiceItem(itemDesc.trim(), 1.0, price))
                                                        itemDesc = ""
                                                        itemPriceText = ""
                                                    }
                                                    focusManager.clearFocus()
                                                    keyboardController?.hide()
                                                }
                                            )
                                        )

                                        Button(
                                            onClick = {
                                                focusManager.clearFocus()
                                                keyboardController?.hide()
                                                val price = itemPriceText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
                                                if (itemDesc.isNotBlank() && price > 0) {
                                                    items.add(InvoiceItem(itemDesc.trim(), 1.0, price))
                                                    itemDesc = ""
                                                    itemPriceText = ""
                                                }
                                            },
                                            enabled = itemDesc.isNotBlank() && (itemPriceText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0) > 0,
                                            shape = AppShapes.Medium,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier.height(52.dp)
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = "Add Item")
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Add", fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }

                            // Items List Header
                            Text(
                                text = "Itemized Breakdown (${items.size} items)",
                                style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // Items List
                            items.forEachIndexed { index, item ->
                                Card(
                                    shape = AppShapes.Large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.description,
                                                    fontWeight = FontWeight.SemiBold,
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = "Item Total: ${Formatters.formatCurrency(item.total, currencySymbol)}",
                                                    style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }

                                            IconButton(
                                                onClick = { items.removeAt(index) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Delete,
                                                    contentDescription = "Remove",
                                                    tint = DebitRed,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            var priceInput by remember(item.unitPrice) {
                                                mutableStateOf(if (item.unitPrice % 1.0 == 0.0) item.unitPrice.toLong().toString() else item.unitPrice.toString())
                                            }

                                            LedgerOutlinedTextField(
                                                value = priceInput,
                                                onValueChange = { newVal ->
                                                    priceInput = newVal
                                                    val parsedPrice = newVal.toDoubleOrNull() ?: 0.0
                                                    items[index] = item.copy(unitPrice = parsedPrice)
                                                },
                                                textStyle = LocalTextStyle.current.tabularNumbers(),
                                                label = { Text("Rate ($currencySymbol)") },
                                                modifier = Modifier.weight(1.2f),
                                                shape = AppShapes.Medium,
                                                singleLine = true,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                                )
                                            )

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .background(MaterialTheme.colorScheme.surface, AppShapes.Medium)
                                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        if (item.quantity > 1.0) {
                                                            items[index] = item.copy(quantity = item.quantity - 1.0)
                                                        } else {
                                                            items.removeAt(index)
                                                        }
                                                    },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease", modifier = Modifier.size(18.dp))
                                                }

                                                Text(
                                                    text = "${item.quantity}",
                                                    style = AmountTextStyle.copy(fontWeight = FontWeight.SemiBold),
                                                    modifier = Modifier.padding(horizontal = 10.dp)
                                                )

                                                IconButton(
                                                    onClick = {
                                                        items[index] = item.copy(quantity = item.quantity + 1.0)
                                                    },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.Outlined.Add, contentDescription = "Increase", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Tax & Discount Row
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                LedgerOutlinedTextField(
                                    value = taxText,
                                    onValueChange = { taxText = it },
                                    textStyle = LocalTextStyle.current.tabularNumbers(),
                                    label = { Text("Tax ($currencySymbol)") },
                                    modifier = Modifier.weight(1f),
                                    shape = AppShapes.Large,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)
                                )
                                LedgerOutlinedTextField(
                                    value = discountText,
                                    onValueChange = { discountText = it },
                                    textStyle = LocalTextStyle.current.tabularNumbers(),
                                    label = { Text("Discount ($currencySymbol)") },
                                    modifier = Modifier.weight(1f),
                                    shape = AppShapes.Large,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)
                                )
                            }

                            // Notes
                            LedgerOutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("Notes / Payment Terms") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = AppShapes.Large,
                                maxLines = 3,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                )
                            )

                            // Total Summary Card
                            Surface(
                                shape = AppShapes.Large,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Subtotal: ${Formatters.formatCurrency(subtotal, currencySymbol)}", style = MaterialTheme.typography.bodySmall.tabularNumbers(), color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        Text("Updated Total:", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                    val taxVal = taxText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
                                    val discVal = discountText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
                                    val finalTotal = Math.max(0.0, subtotal + taxVal - discVal)
                                    Text(
                                        Formatters.formatCurrency(finalTotal, currencySymbol),
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.headlineSmall.tabularNumbers(),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentDialog(
    invoice: com.example.data.InvoiceEntity,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (paidAmount: Double, paymentMethod: String) -> Unit
) {
    BackHandler { onDismiss() }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    val remainingBalance = Math.max(0.0, invoice.totalAmount - invoice.paidAmount)
    var payAmountText by remember { mutableStateOf(remainingBalance.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }) }
    var selectedMethod by remember { mutableStateOf("UPI") }
    var isSubmitted by remember { mutableStateOf(false) }

    if (isSubmitted) {
        LaunchedEffect(Unit) {
            val amt = payAmountText.toDoubleOrNull() ?: 0.0
            if (amt > 0) {
                onConfirm(amt, selectedMethod)
            }
            onDismiss()
        }
    }

    LedgerSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = elevatedSurfaceColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isSubmitted) {
                SuccessCheckmarkOverlay(title = "Payment Recorded!")
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(CreditGreenLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Payments,
                            contentDescription = null,
                            tint = CreditGreen,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Record Payment",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Invoice #${invoice.invoiceNumber} • ${invoice.customerName}",
                            style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = AppShapes.Large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Outstanding Balance:", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            Formatters.formatCurrency(remainingBalance, currencySymbol),
                            style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                            fontWeight = FontWeight.SemiBold,
                            color = DebitRed
                        )
                    }
                }

                LedgerOutlinedTextField(
                    value = payAmountText,
                    onValueChange = { payAmountText = it },
                    textStyle = LocalTextStyle.current.tabularNumbers(),
                    label = { Text("Received Amount ($currencySymbol) *") },
                    leadingIcon = { Icon(Icons.Outlined.AttachMoney, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppShapes.Large,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    )
                )

                Column {
                    Text("Payment Mode:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    val settleMethods = listOf(
                        "UPI" to "UPI",
                        "CASH" to "Cash",
                        "BANK_TRANSFER" to "Bank",
                        "CHEQUE" to "Cheque"
                    )
                    val settleMethodIdx = settleMethods.indexOfFirst { it.first == selectedMethod }.coerceAtLeast(0)
                    IOSSegmentedControl(
                        options = settleMethods.map { it.second },
                        selectedIndex = settleMethodIdx,
                        onOptionSelected = { idx -> selectedMethod = settleMethods[idx].first }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onDismiss()
                        },
                        shape = AppShapes.Large,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            val amt = payAmountText.toDoubleOrNull() ?: 0.0
                            if (amt > 0) {
                                isSubmitted = true
                            }
                        },
                        enabled = (payAmountText.toDoubleOrNull() ?: 0.0) > 0,
                        shape = AppShapes.Large,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CreditGreen,
                            contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(50.dp)
                    ) {
                        Text("Confirm", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceViewDialog(
    invoice: com.example.data.InvoiceEntity,
    currencySymbol: String,
    businessName: String,
    businessPhone: String,
    businessAddress: String,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    val itemsList = remember(invoice.itemsJson) {
        invoice.getItems()
    }

    LedgerSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = elevatedSurfaceColor()
    ) {
        val isolatedScroll = rememberIsolatedNestedScrollConnection()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .nestedScroll(isolatedScroll)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Invoice #${invoice.invoiceNumber}",
                        style = MaterialTheme.typography.titleLarge.tabularNumbers(),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Issued on ${Formatters.formatDate(invoice.issueDate)}",
                        style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val statusTone = when (invoice.status) {
                    com.example.data.InvoiceEntity.STATUS_PAID -> BadgeTone.Credit
                    com.example.data.InvoiceEntity.STATUS_PARTIAL -> BadgeTone.Warning
                    else -> BadgeTone.Debit
                }

                TintedBadge(
                    text = invoice.status,
                    tone = statusTone
                )
            }

            HairlineDivider()

            Card(
                shape = AppShapes.Large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Billed To:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(invoice.customerName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                    if (invoice.dueDate > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Due Date: ${Formatters.formatDate(invoice.dueDate)}", style = MaterialTheme.typography.bodySmall.tabularNumbers())
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(itemsList) { _, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(item.description, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${item.quantity} x ${Formatters.formatCurrency(item.unitPrice, currencySymbol)}",
                                style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            Formatters.formatCurrency(item.total, currencySymbol),
                            style = AmountTextStyle.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    HairlineDivider(modifier = Modifier.padding(top = 4.dp))
                }
            }

            Surface(
                shape = AppShapes.Large,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtotal:")
                        Text(Formatters.formatCurrency(invoice.subtotal, currencySymbol), style = AmountTextStyle.copy(fontWeight = FontWeight.SemiBold))
                    }
                    if (invoice.taxAmount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Tax:")
                            Text("+ ${Formatters.formatCurrency(invoice.taxAmount, currencySymbol)}", style = AmountTextStyle)
                        }
                    }
                    if (invoice.discountAmount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Discount:")
                            Text("- ${Formatters.formatCurrency(invoice.discountAmount, currencySymbol)}", style = AmountTextStyle)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HairlineDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Amount:", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                        Text(
                            Formatters.formatCurrency(invoice.totalAmount, currencySymbol),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Button(
                onClick = onDismiss,
                shape = AppShapes.Large,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Close")
            }
        }
    }
}

@Composable
fun EditCustomerDialog(
    customer: CustomerEntity,
    onDismiss: () -> Unit,
    onConfirm: (updated: CustomerEntity) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isVisible by remember { mutableStateOf(false) }

    val dismissWithAnimation: () -> Unit = {
        isVisible = false
        onDismiss()
    }

    BackHandler { dismissWithAnimation() }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDark = isAppInDarkTheme()

    var name by remember { mutableStateOf(customer.name) }
    var phone by remember { mutableStateOf(customer.phone) }
    var area by remember { mutableStateOf(customer.area) }
    var businessName by remember { mutableStateOf(customer.businessName) }
    var notes by remember { mutableStateOf(customer.notes) }
    var isSubmitted by remember { mutableStateOf(false) }

    if (isSubmitted) {
        LaunchedEffect(Unit) {
            val updated = customer.copy(
                name = name.ifBlank { businessName },
                phone = phone,
                area = area.trim(),
                businessName = businessName,
                notes = notes
            )
            onConfirm(updated)
            onDismiss()
        }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = dismissWithAnimation,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        LedgerMateTheme(darkTheme = isDark) {
            val specularBorderBrush = getGlassSpecularBorderBrush(isDark)
            val glassBg = MaterialTheme.colorScheme.surface

            val reducedMotion = LocalReducedMotion.current
            AnimatedVisibility(
                visible = isVisible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                ) + fadeIn(animationSpec = AppMotion.fadeInSpec(reducedMotion, 180)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = AppMotion.navigationIntOffsetSpec(reducedMotion)
                ) + fadeOut(animationSpec = AppMotion.fadeOutSpec(reducedMotion, 150))
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        Surface(
                            color = glassBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .border(BorderStroke(1.dp, if (isDark) specularBorderBrush else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(
                                        text = if (customer.partyType == CustomerEntity.PARTY_TYPE_SUPPLIER) "Edit Supplier" else "Edit Customer",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                IconButton(
                                    onClick = dismissWithAnimation,
                                    modifier = Modifier.testTag("close_edit_customer")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Close",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        Surface(
                            color = glassBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .imePadding()
                                .navigationBarsPadding()
                                .border(BorderStroke(1.dp, if (isDark) specularBorderBrush else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))))
                        ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    dismissWithAnimation()
                                },
                                shape = AppShapes.Large,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Text("Cancel")
                            }

                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    if (name.isNotBlank() || businessName.isNotBlank()) {
                                        isSubmitted = true
                                    }
                                },
                                enabled = name.isNotBlank() || businessName.isNotBlank(),
                                shape = AppShapes.Large,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(52.dp)
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Changes", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (isSubmitted) {
                        SuccessCheckmarkOverlay(title = "Profile Updated!")
                    } else {
                        LedgerOutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Party / Contact Name *") },
                            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                        )

                        LedgerOutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            textStyle = LocalTextStyle.current.tabularNumbers(),
                            label = { Text("Phone Number") },
                            leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next)
                        )

                        LedgerOutlinedTextField(
                            value = area,
                            onValueChange = { area = it },
                            label = { Text("Area / Village (e.g. Hisampur, Kekri)") },
                            leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                        )

                        LedgerOutlinedTextField(
                            value = businessName,
                            onValueChange = { businessName = it },
                            label = { Text("Shop / Business Name") },
                            leadingIcon = { Icon(Icons.Outlined.Store, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                        )

                        LedgerOutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes / Address") },
                            leadingIcon = { Icon(Icons.Outlined.Notes, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    if (name.isNotBlank() || businessName.isNotBlank()) {
                                        isSubmitted = true
                                    }
                                }
                            )
                        )
                    }
                }
            }
        }
    }
}
}

@Composable
fun SuccessCheckmarkOverlay(title: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(CreditGreen),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = "Success",
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
