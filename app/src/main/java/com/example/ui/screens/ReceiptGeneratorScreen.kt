package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomerEntity
import com.example.data.InvoiceItem
import com.example.data.RateItemEntity
import com.example.data.ReceiptDraftManager
import com.example.ui.Formatters
import com.example.ui.LedgerUiState
import com.example.ui.components.AddCustomerDialog
import com.example.ui.components.ConfirmActionSheet
import com.example.ui.components.LedgerOutlinedTextField
import com.example.ui.theme.*
import com.example.ui.utils.ReceiptData
import com.example.ui.utils.ReceiptGenerator
import com.example.ui.utils.ReceiptLineItem
import org.json.JSONArray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptGeneratorScreen(
    state: LedgerUiState,
    preselectedRateItems: List<RateItemEntity> = emptyList(),
    preselectedInvoiceItems: List<InvoiceItem> = emptyList(),
    preselectedCustomerId: String? = null,
    onBackClick: () -> Unit,
    onSaveInvoice: (customerId: String, customerName: String, items: List<InvoiceItem>, dueDays: Int, tax: Double, discount: Double, notes: String, paymentMode: String) -> Unit,
    onAddCustomer: ((name: String, phone: String, businessName: String, partyType: String, notes: String, openingBalance: Double) -> Unit)? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val initialMatchedCustomer = state.customers.find { it.customer.id == preselectedCustomerId }
    val savedDraft = remember { ReceiptDraftManager.loadDraft(context) }

    var selectedCustomerId by remember {
        mutableStateOf<String?>(savedDraft?.customerId ?: initialMatchedCustomer?.customer?.id)
    }
    var customerNameInput by remember {
        mutableStateOf(
            savedDraft?.customerName?.ifBlank { initialMatchedCustomer?.customer?.name ?: "" }
                ?: (initialMatchedCustomer?.customer?.name ?: "")
        )
    }
    var customerMobileInput by remember {
        mutableStateOf(savedDraft?.customerMobile ?: (initialMatchedCustomer?.customer?.phone ?: ""))
    }
    var isCustomerDropdownExpanded by remember { mutableStateOf(false) }
    var showFullCustomerSheet by remember { mutableStateOf(false) }

    var dueDaysText by remember { mutableStateOf(savedDraft?.dueDays ?: "30") }
    var taxText by remember { mutableStateOf(savedDraft?.tax ?: "0") }
    var discountText by remember { mutableStateOf(savedDraft?.discount ?: "0") }
    var notes by remember { mutableStateOf(savedDraft?.notes ?: "") }
    var selectedPaymentMode by remember { mutableStateOf(savedDraft?.paymentMode ?: "UPI") }
    var isMoreOptionsExpanded by remember { mutableStateOf(false) }

    val items = remember {
        val list = mutableStateListOf<InvoiceItem>()
        if (savedDraft != null && savedDraft.items.isNotEmpty() && preselectedInvoiceItems.isEmpty() && preselectedRateItems.isEmpty()) {
            list.addAll(savedDraft.items)
        }
        if (preselectedInvoiceItems.isNotEmpty()) {
            list.addAll(preselectedInvoiceItems)
        }
        if (preselectedRateItems.isNotEmpty()) {
            val existingNames = list.map { it.description.lowercase().trim() }.toSet()
            preselectedRateItems.forEach { r ->
                if (!existingNames.contains(r.name.lowercase().trim())) {
                    val priceNum = if (r.sellPrice > 0) r.sellPrice
                    else r.getDisplaySellPrice().toDoubleOrNull()
                        ?: if (r.minSellPrice > 0) r.minSellPrice
                        else 0.0
                    list.add(InvoiceItem(description = r.name, quantity = 1.0, unitPrice = priceNum))
                }
            }
        }
        list
    }

    // Quick add single-line state
    var itemDesc by remember { mutableStateOf("") }
    var itemPriceText by remember { mutableStateOf("") }
    var itemQuantityText by remember { mutableStateOf("1") }
    var isItemDropdownExpanded by remember { mutableStateOf(false) }
    var itemForVariantPicker by remember { mutableStateOf<RateItemEntity?>(null) }

    // Item edit state (Quantity and Rate adjustment)
    var editingItemIndex by remember { mutableStateOf<Int?>(null) }
    var editItemDesc by remember { mutableStateOf("") }
    var editItemQtyText by remember { mutableStateOf("") }
    var editItemRateText by remember { mutableStateOf("") }

    val itemDescFocusRequester = remember { FocusRequester() }
    val itemPriceFocusRequester = remember { FocusRequester() }

    // Voice recognition handling
    var activeVoiceTarget by remember { mutableStateOf<String?>(null) }
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                when (activeVoiceTarget) {
                    "customer" -> {
                        customerNameInput = spokenText
                        isCustomerDropdownExpanded = true
                    }
                    "item" -> {
                        itemDesc = spokenText
                        isItemDropdownExpanded = true
                    }
                }
            }
        }
    }

    fun startVoiceInput(target: String) {
        activeVoiceTarget = target
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, if (target == "customer") "Speak Customer Name" else "Speak Item Name")
            }
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Voice search is not available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    val cachedItemSuggestions = remember(state.rateItems, state.invoices) {
        val map = linkedMapOf<String, Pair<Double, String>>()
        state.rateItems.forEach { r ->
            if (r.name.isNotBlank()) {
                val price = if (r.sellPrice > 0) r.sellPrice
                else r.getDisplaySellPrice().toDoubleOrNull()
                    ?: if (r.minSellPrice > 0) r.minSellPrice
                    else 0.0
                val info = listOfNotNull(
                    r.category.takeIf { it.isNotBlank() && it != "ALL" },
                    r.unit.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                map[r.name.trim()] = Pair(price, info)
            }
        }
        state.invoices.forEach { inv ->
            inv.getItems().forEach { invItem ->
                val desc = invItem.description.trim()
                if (desc.isNotBlank() && !map.containsKey(desc)) {
                    map[desc] = Pair(invItem.unitPrice, "Previous Item")
                }
            }
        }
        map.map { (name, pair) -> Triple(name, pair.first, pair.second) }
    }

    val filteredItemSuggestions = remember(itemDesc, cachedItemSuggestions) {
        if (itemDesc.isBlank()) cachedItemSuggestions
        else cachedItemSuggestions.filter { it.first.contains(itemDesc, ignoreCase = true) }
    }

    var isSubmitted by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    // Auto-save receipt draft
    LaunchedEffect(
        selectedCustomerId, customerNameInput, customerMobileInput,
        items.size, items.map { "${it.description}_${it.quantity}_${it.unitPrice}" },
        dueDaysText, taxText, discountText, notes, selectedPaymentMode
    ) {
        if (!isSubmitted) {
            ReceiptDraftManager.saveDraft(
                context = context,
                customerId = selectedCustomerId,
                customerName = customerNameInput,
                customerMobile = customerMobileInput,
                items = items.toList(),
                dueDays = dueDaysText,
                tax = taxText,
                discount = discountText,
                notes = notes,
                paymentMode = selectedPaymentMode
            )
        }
    }

    BackHandler { onBackClick() }

    val subtotal = items.sumOf { it.total }
    val taxPercent = taxText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
    val taxAmount = subtotal * (taxPercent / 100.0)
    val discountAmount = discountText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
    val grandTotal = Math.max(0.0, subtotal + taxAmount - discountAmount)

    fun handleClearDraft() {
        focusManager.clearFocus()
        keyboardController?.hide()
        ReceiptDraftManager.clearDraft(context)
        items.clear()
        customerNameInput = ""
        customerMobileInput = ""
        selectedCustomerId = null
        dueDaysText = "30"
        taxText = "0"
        discountText = "0"
        notes = ""
        selectedPaymentMode = "UPI"
        itemDesc = ""
        itemPriceText = ""
        itemQuantityText = "1"
    }

    fun submitAndProcess(andShare: Boolean) {
        if (customerNameInput.isBlank() || items.isEmpty()) return
        focusManager.clearFocus()
        keyboardController?.hide()
        isSubmitted = true
        ReceiptDraftManager.clearDraft(context)

        val finalCustId = selectedCustomerId
            ?: state.customers.find { it.customer.name.equals(customerNameInput.trim(), ignoreCase = true) }?.customer?.id
            ?: ""
        val baseName = customerNameInput.ifBlank { "Counter Customer" }
        val finalCustName = if (customerMobileInput.isNotBlank()) "$baseName (${customerMobileInput.trim()})" else baseName
        val days = dueDaysText.toIntOrNull() ?: 30
        val tax = taxPercent
        val discount = discountAmount

        // 1. Save invoice
        onSaveInvoice(finalCustId, finalCustName, items.toList(), days, tax, discount, notes, selectedPaymentMode)

        // 2. If requested, generate and share receipt
        if (andShare) {
            val receiptLines = items.mapIndexed { idx, itm ->
                ReceiptLineItem(
                    index = idx + 1,
                    name = itm.description,
                    quantity = itm.quantity,
                    unitPrice = itm.unitPrice,
                    unit = ""
                )
            }
            val receiptData = ReceiptData(
                receiptNumber = "REC-${System.currentTimeMillis() % 100000}",
                date = System.currentTimeMillis(),
                businessName = state.businessName.ifBlank { "My Business" },
                businessAddress = state.businessAddress.ifBlank { "Main Bazaar" },
                businessPhone = state.businessPhone,
                upiId = state.upiId.ifBlank { "merchant@upi" },
                customerName = finalCustName,
                customerPhone = customerMobileInput.ifBlank { null },
                items = receiptLines,
                subtotal = subtotal,
                taxAmount = taxAmount,
                discountAmount = discountAmount,
                partialPayment = if (selectedPaymentMode != "DUE") grandTotal else 0.0,
                grandTotal = grandTotal,
                paymentStatus = if (selectedPaymentMode != "DUE") "PAID" else "DUE",
                currencySymbol = state.currencySymbol
            )
            ReceiptGenerator.generateAndShareReceipt(context, receiptData)
        }

        onBackClick()
    }

    fun addCurrentQuickItem() {
        val price = itemPriceText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
        val qty = itemQuantityText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 1.0
        if (itemDesc.isNotBlank() && price > 0 && qty > 0) {
            items.add(InvoiceItem(itemDesc.trim(), qty, price))
            itemDesc = ""
            itemPriceText = ""
            itemQuantityText = "1"
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Generate Receipt",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            if (items.isNotEmpty() || customerNameInput.isNotBlank() || notes.isNotBlank()) {
                                showClearConfirmDialog = true
                            } else {
                                handleClearDraft()
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = LocalLedgerColors.current.debitStrong)
                    ) {
                        Text(
                            text = "CLEAR",
                            fontWeight = FontWeight.SemiBold,
                            color = LocalLedgerColors.current.debitStrong,
                            letterSpacing = 0.5.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            // Pinned action bar with crystal-clear visual hierarchy
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding(),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = CardElevations.Resting
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HairlineDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    // Summary line
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${items.size} ${if (items.size == 1) "item" else "items"} • Subtotal: ${Formatters.formatCurrency(subtotal, state.currencySymbol)}",
                                style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (taxAmount > 0 || discountAmount > 0) {
                                val adjustments = buildList {
                                    if (taxAmount > 0) add("Tax: +${Formatters.formatCurrency(taxAmount, state.currencySymbol)}")
                                    if (discountAmount > 0) add("Disc: -${Formatters.formatCurrency(discountAmount, state.currencySymbol)}")
                                }.joinToString(" • ")
                                Text(
                                    text = adjustments,
                                    style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Total:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                            Text(
                                text = Formatters.formatCurrency(grandTotal, state.currencySymbol),
                                style = MaterialTheme.typography.titleLarge.tabularNumbers(),
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedPaymentMode == "DUE") LocalLedgerColors.current.debitStrong else LocalLedgerColors.current.creditStrong
                            )
                        }
                    }

                    // Inline reason when Save/Share are disabled (#37)
                    if (customerNameInput.isBlank() || items.isEmpty()) {
                        Text(
                            text = when {
                                customerNameInput.isBlank() && items.isEmpty() -> "Select a customer and add at least 1 item to generate receipt"
                                customerNameInput.isBlank() -> "Enter or select a customer name above"
                                else -> "Add at least 1 item to generate receipt"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalLedgerColors.current.debitStrong,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Primary Share CTA vs Secondary Save Only
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Secondary Save Only button (compact outlined/tonal)
                        OutlinedButton(
                            onClick = { submitAndProcess(andShare = false) },
                            enabled = customerNameInput.isNotBlank() && items.isNotEmpty(),
                            shape = AppShapes.Large,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("save_only_receipt_button")
                        ) {
                            Icon(
                                Icons.Outlined.Save,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Only", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }

                        // Sole prominent Primary: Share Receipt
                        Button(
                            onClick = { submitAndProcess(andShare = true) },
                            enabled = customerNameInput.isNotBlank() && items.isNotEmpty(),
                            shape = AppShapes.Large,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_receipt_primary_button")
                        ) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Share Receipt", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                }
            }
        }
    ) { innerPadding ->
        if (showClearConfirmDialog) {
            ConfirmActionSheet(
                title = "Clear Receipt Draft?",
                message = "This will remove all ${items.size} item(s) and customer details from the current receipt.",
                confirmLabel = "Clear Receipt",
                onConfirm = {
                    showClearConfirmDialog = false
                    handleClearDraft()
                },
                onDismiss = { showClearConfirmDialog = false }
            )
        }

        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. CUSTOMER TYPEAHEAD & INLINE ADD
            val filteredCustomers = remember(customerNameInput, state.customers) {
                if (customerNameInput.isBlank()) state.customers
                else state.customers.filter {
                    it.customer.name.contains(customerNameInput, ignoreCase = true) ||
                            it.customer.phone.contains(customerNameInput) ||
                            it.customer.businessName.contains(customerNameInput, ignoreCase = true)
                }
            }
            val hasExactCustomerMatch = remember(customerNameInput, state.customers) {
                state.customers.any { it.customer.name.equals(customerNameInput.trim(), ignoreCase = true) }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), AppShapes.Large)
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), AppShapes.Large)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Icons.Outlined.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Customer *",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (!selectedCustomerId.isNullOrBlank()) {
                        TintedBadge(
                            text = "Linked Ledger",
                            tone = BadgeTone.Credit
                        )
                    } else if (customerNameInput.isNotBlank()) {
                        Text(
                            text = "+ More Details",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(AppShapes.Small)
                                .clickable { showFullCustomerSheet = true }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Typeahead Input with inline add & voice input
                ExposedDropdownMenuBox(
                    expanded = isCustomerDropdownExpanded && (filteredCustomers.isNotEmpty() || (customerNameInput.isNotBlank() && !hasExactCustomerMatch)),
                    onExpandedChange = { isCustomerDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = customerNameInput,
                        onValueChange = { newVal ->
                            customerNameInput = newVal
                            isCustomerDropdownExpanded = true
                            val matched = state.customers.find { it.customer.name.equals(newVal.trim(), ignoreCase = true) }
                            selectedCustomerId = matched?.customer?.id
                            if (matched != null && matched.customer.phone.isNotBlank()) {
                                customerMobileInput = matched.customer.phone
                            }
                        },
                        placeholder = { Text("Search or type customer name...", style = MaterialTheme.typography.bodyMedium) },
                        leadingIcon = {
                            Icon(Icons.Outlined.PersonSearch, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { startVoiceInput("customer") }) {
                                    Icon(Icons.Outlined.Mic, contentDescription = "Voice Input", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                                if (customerNameInput.isNotBlank()) {
                                    IconButton(onClick = {
                                        customerNameInput = ""
                                        selectedCustomerId = null
                                    }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                            .fillMaxWidth(),
                        shape = AppShapes.Medium,
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )

                    ExposedDropdownMenu(
                        expanded = isCustomerDropdownExpanded && (filteredCustomers.isNotEmpty() || (customerNameInput.isNotBlank() && !hasExactCustomerMatch)),
                        onDismissRequest = { isCustomerDropdownExpanded = false }
                    ) {
                        // Existing Matches
                        filteredCustomers.take(5).forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(item.customer.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        val details = listOfNotNull(
                                            item.customer.businessName.takeIf { it.isNotBlank() },
                                            item.customer.phone.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        if (details.isNotBlank()) {
                                            Text(
                                                details,
                                                style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    selectedCustomerId = item.customer.id
                                    customerNameInput = item.customer.name
                                    if (item.customer.phone.isNotBlank()) {
                                        customerMobileInput = item.customer.phone
                                    }
                                    isCustomerDropdownExpanded = false
                                }
                            )
                        }

                        // Inline Quick-Add Customer Option
                        if (customerNameInput.isNotBlank() && !hasExactCustomerMatch) {
                            HairlineDivider(modifier = Modifier.padding(vertical = 4.dp))
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = "+ Add \"${customerNameInput.trim()}\" as customer",
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                text = "Save to ledger instantly",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    val trimmedName = customerNameInput.trim()
                                    if (trimmedName.isNotBlank() && onAddCustomer != null) {
                                        onAddCustomer(trimmedName, customerMobileInput.trim(), "", CustomerEntity.PARTY_TYPE_CUSTOMER, "", 0.0)
                                        Toast.makeText(context, "Added $trimmedName to customers", Toast.LENGTH_SHORT).show()
                                    }
                                    isCustomerDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                // Compact inline phone input
                OutlinedTextField(
                    value = customerMobileInput,
                    onValueChange = { customerMobileInput = it },
                    textStyle = LocalTextStyle.current.tabularNumbers(),
                    placeholder = { Text("Customer mobile (optional)", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = {
                        Icon(Icons.Outlined.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = AppShapes.Medium,
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { itemDescFocusRequester.requestFocus() })
                )
            }

            // 2. PAYMENT STATUS: COMPACT SEGMENTED PILL ROW (No card wrapper, no bloated helper text)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), AppShapes.Medium)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val modeLedgerColors = LocalLedgerColors.current
                listOf("UPI", "CASH", "DUE", "CHEQUE").forEach { mode ->
                    val isSelected = selectedPaymentMode == mode
                    val activeBg = if (mode == "DUE") modeLedgerColors.debit else MaterialTheme.colorScheme.primary
                    val activeFg = if (mode == "DUE") Color.White else MaterialTheme.colorScheme.onPrimary
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clickable { selectedPaymentMode = mode },
                        shape = AppShapes.Small,
                        color = if (isSelected) activeBg else Color.Transparent,
                        contentColor = if (isSelected) activeFg else MaterialTheme.colorScheme.onSurface
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = mode,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // 3. ITEMIZED ENTRY & COMPACT LIST
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), AppShapes.Large)
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), AppShapes.Large)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Items on Receipt",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    TintedBadge(
                        text = "${items.size}",
                        tone = BadgeTone.Primary,
                        tabularDigits = true
                    )
                }

                // Existing items list (compact rows above the quick-add line)
                if (items.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items.forEachIndexed { index, item ->
                            Surface(
                                shape = AppShapes.Medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                            modifier = Modifier.size(20.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "${index + 1}",
                                                    style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.description,
                                                fontWeight = FontWeight.SemiBold,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${if (item.quantity % 1.0 == 0.0) item.quantity.toLong() else item.quantity} × ${Formatters.formatCurrency(item.unitPrice, state.currencySymbol)}",
                                                style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = Formatters.formatCurrency(item.total, state.currencySymbol),
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
                                            color = MaterialTheme.colorScheme.primary
                                        )

                                        IconButton(
                                            onClick = {
                                                editingItemIndex = index
                                                editItemDesc = item.description
                                                editItemQtyText = if (item.quantity % 1.0 == 0.0) item.quantity.toLong().toString() else item.quantity.toString()
                                                editItemRateText = if (item.unitPrice % 1.0 == 0.0) item.unitPrice.toLong().toString() else item.unitPrice.toString()
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = "Edit Item Quantity & Rate",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { items.removeAt(index) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Delete,
                                                contentDescription = "Remove",
                                                tint = LocalLedgerColors.current.debitStrong,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No items yet. Type item name below to quick-add.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                // SINGLE-LINE QUICK-ADD ROW
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface, AppShapes.Medium)
                        .border(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), AppShapes.Medium)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Item Name with autocomplete dropdown & mic
                    ExposedDropdownMenuBox(
                        expanded = isItemDropdownExpanded && filteredItemSuggestions.isNotEmpty(),
                        onExpandedChange = { isItemDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = itemDesc,
                            onValueChange = { newVal ->
                                itemDesc = newVal
                                isItemDropdownExpanded = true
                            },
                            placeholder = { Text("Item Name / Description...", style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { startVoiceInput("item") }) {
                                        Icon(Icons.Outlined.Mic, contentDescription = "Voice Input", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                                .fillMaxWidth()
                                .focusRequester(itemDescFocusRequester),
                            shape = AppShapes.Medium,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { itemPriceFocusRequester.requestFocus() })
                        )

                        ExposedDropdownMenu(
                            expanded = isItemDropdownExpanded && filteredItemSuggestions.isNotEmpty(),
                            onDismissRequest = { isItemDropdownExpanded = false }
                        ) {
                            filteredItemSuggestions.take(6).forEach { suggestion ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                                Text(suggestion.first, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                                if (suggestion.third.isNotBlank()) {
                                                    Text(suggestion.third, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            if (suggestion.second > 0) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = Formatters.formatCurrency(suggestion.second, state.currencySymbol),
                                                    fontWeight = FontWeight.SemiBold,
                                                    style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        val matchedRateItem = state.rateItems.find { it.name.trim().equals(suggestion.first.trim(), ignoreCase = true) }
                                        if (matchedRateItem != null && matchedRateItem.hasVariants()) {
                                            isItemDropdownExpanded = false
                                            itemForVariantPicker = matchedRateItem
                                        } else {
                                            itemDesc = suggestion.first
                                            if (suggestion.second > 0) {
                                                itemPriceText = if (suggestion.second % 1.0 == 0.0) suggestion.second.toLong().toString() else suggestion.second.toString()
                                            }
                                            isItemDropdownExpanded = false
                                            itemPriceFocusRequester.requestFocus()
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Stepper + Rate + Add button in single horizontal row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Compact Qty Stepper
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(44.dp)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, AppShapes.Medium)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), AppShapes.Medium)
                                .padding(horizontal = 2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val curr = itemQuantityText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 1.0
                                    if (curr > 1.0) itemQuantityText = (curr - 1).let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Outlined.Remove, contentDescription = "Decrease", modifier = Modifier.size(14.dp))
                            }

                            BasicTextField(
                                value = itemQuantityText,
                                onValueChange = { newVal ->
                                    if (newVal.all { it.isDigit() || it == '.' }) itemQuantityText = newVal
                                },
                                textStyle = MaterialTheme.typography.bodyMedium.tabularNumbers().copy(
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                singleLine = true,
                                modifier = Modifier.width(32.dp)
                            )

                            IconButton(
                                onClick = {
                                    val curr = itemQuantityText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 1.0
                                    itemQuantityText = (curr + 1).let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Increase", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            }
                        }

                        // Rate field
                        OutlinedTextField(
                            value = itemPriceText,
                            onValueChange = { itemPriceText = it },
                            textStyle = LocalTextStyle.current.tabularNumbers(),
                            placeholder = { Text("Rate (${state.currencySymbol})", style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .focusRequester(itemPriceFocusRequester),
                            shape = AppShapes.Medium,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { addCurrentQuickItem() })
                        )

                        // Add button
                        val canAdd = itemDesc.isNotBlank() && (itemPriceText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0) > 0
                        Button(
                            onClick = { addCurrentQuickItem() },
                            enabled = canAdd,
                            shape = AppShapes.Medium,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add Item", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // 4. TAX, DISCOUNT & DUE DAYS (Progressive Disclosure)
            Surface(
                onClick = { isMoreOptionsExpanded = !isMoreOptionsExpanded },
                shape = AppShapes.Medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Tax, Discount & Due Days",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        if (isMoreOptionsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val moreOptReducedMotion = com.example.ui.components.LocalReducedMotion.current
            AnimatedVisibility(
                visible = isMoreOptionsExpanded,
                enter = expandVertically(
                    animationSpec = com.example.ui.components.AppMotion.standardIntSizeSpec(moreOptReducedMotion)
                ) + fadeIn(animationSpec = com.example.ui.components.AppMotion.fadeInSpec(moreOptReducedMotion)),
                exit = shrinkVertically(
                    animationSpec = com.example.ui.components.AppMotion.standardIntSizeSpec(moreOptReducedMotion)
                ) + fadeOut(animationSpec = com.example.ui.components.AppMotion.fadeOutSpec(moreOptReducedMotion))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f), AppShapes.Medium)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = dueDaysText,
                            onValueChange = { dueDaysText = it },
                            textStyle = LocalTextStyle.current.tabularNumbers(),
                            label = { Text("Due Days", style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.weight(1f),
                            shape = AppShapes.Medium,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
                        )
                        OutlinedTextField(
                            value = taxText,
                            onValueChange = { taxText = it },
                            textStyle = LocalTextStyle.current.tabularNumbers(),
                            label = { Text("Tax %", style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.weight(1f),
                            shape = AppShapes.Medium,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
                        )
                        OutlinedTextField(
                            value = discountText,
                            onValueChange = { discountText = it },
                            textStyle = LocalTextStyle.current.tabularNumbers(),
                            label = { Text("Disc (${state.currencySymbol})", style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.weight(1f),
                            shape = AppShapes.Medium,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = { Text("Notes / payment terms (optional)...", style = MaterialTheme.typography.bodySmall) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppShapes.Medium,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        })
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    // Modal Bottom Sheet for adding customer if requested via "+ More Details"
    if (showFullCustomerSheet) {
        AddCustomerDialog(
            initialPartyType = CustomerEntity.PARTY_TYPE_CUSTOMER,
            currencySymbol = state.currencySymbol,
            onDismiss = { showFullCustomerSheet = false },
            onConfirm = { name, phone, businessName, partyType, notes, openingBalance ->
                if (onAddCustomer != null) {
                    onAddCustomer(name, phone, businessName, partyType, notes, openingBalance)
                }
                customerNameInput = name
                customerMobileInput = phone
                showFullCustomerSheet = false
            }
        )
    }

    // Dialog to edit quantity and rate for an added receipt item
    if (editingItemIndex != null) {
        AlertDialog(
            onDismissRequest = { editingItemIndex = null },
            containerColor = elevatedSurfaceColor(),
            title = {
                Text(
                    text = "Edit Item Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = editItemDesc,
                        onValueChange = { editItemDesc = it },
                        label = { Text("Product / Item Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppShapes.Medium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = editItemQtyText,
                            onValueChange = { editItemQtyText = it },
                            textStyle = LocalTextStyle.current.tabularNumbers(),
                            label = { Text("Quantity") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = AppShapes.Medium
                        )

                        OutlinedTextField(
                            value = editItemRateText,
                            onValueChange = { editItemRateText = it },
                            textStyle = LocalTextStyle.current.tabularNumbers(),
                            label = { Text("Rate (${state.currencySymbol})") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = AppShapes.Medium
                        )
                    }

                    val currentQty = editItemQtyText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
                    val currentRate = editItemRateText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
                    val calculatedTotal = currentQty * currentRate

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), AppShapes.Small)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Calculated Total:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            Formatters.formatCurrency(calculatedTotal, state.currencySymbol),
                            style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idx = editingItemIndex ?: return@Button
                        val q = editItemQtyText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 1.0
                        val r = editItemRateText.replace("[^\\d.]".toRegex(), "").toDoubleOrNull() ?: 0.0
                        if (editItemDesc.isNotBlank() && q > 0 && r >= 0) {
                            items[idx] = InvoiceItem(
                                description = editItemDesc.trim(),
                                quantity = q,
                                unitPrice = r
                            )
                            editingItemIndex = null
                        }
                    },
                    shape = AppShapes.Medium
                ) {
                    Text("Update Item")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingItemIndex = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (itemForVariantPicker != null) {
        val targetItem = itemForVariantPicker!!
        AlertDialog(
            onDismissRequest = { itemForVariantPicker = null },
            containerColor = elevatedSurfaceColor(),
            title = {
                Column {
                    Text(
                        text = "Select Size / Variant",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = targetItem.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            text = {
                val variants = targetItem.getVariants()
                InsetGroup(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ) {
                    variants.forEachIndexed { vIdx, v ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val formattedDesc = "${targetItem.name} (${v.label})"
                                    val price = v.sellPrice
                                    val priceStr = if (price % 1.0 == 0.0) price.toLong().toString() else String.format(java.util.Locale.US, "%.2f", price)
                                    itemDesc = formattedDesc
                                    itemPriceText = priceStr
                                    itemForVariantPicker = null
                                    try { itemPriceFocusRequester.requestFocus() } catch (_: Exception) {}
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SubdirectoryArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = v.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = Formatters.formatCurrency(v.sellPrice, state.currencySymbol),
                                style = MaterialTheme.typography.titleSmall.tabularNumbers(),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (vIdx < variants.lastIndex) {
                            HairlineDivider(startIndent = 38.dp)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { itemForVariantPicker = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
