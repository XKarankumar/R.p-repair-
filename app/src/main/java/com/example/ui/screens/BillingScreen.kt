package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.BillLineItem
import com.example.data.model.Customer
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.ProductCategories
import com.example.data.model.ShopProfile
import com.example.data.model.normalizePhone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.theme.BrandRoyalBlue
import com.example.ui.theme.BrandSkyLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusPaidGreen
import com.example.ui.theme.StatusUnpaidRed
import com.example.util.LocalAppStrings
import com.example.util.PdfInvoiceGenerator
import com.example.util.formatDateTime
import com.example.util.formatInr
import kotlin.math.max

@Composable
fun BillingScreen(
    bills: List<Bill>,
    canCreateBills: Boolean,
    canRecordPayments: Boolean,
    canSoftDelete: Boolean,
    onOpenNewBill: () -> Unit,
    onReceivePayment: (Bill) -> Unit,
    onOpenPdfActions: (Bill) -> Unit,
    onResendSms: (Bill) -> Unit,
    onSoftDeleteBill: (Bill) -> Unit,
    onOpenCustomer: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Unpaid, 2=Partial, 3=Paid
    var billToDelete by remember { mutableStateOf<Bill?>(null) }

    val filtered = remember(bills, query, statusFilter) {
        val q = query.trim().lowercase()
        bills.filter { !it.deleted }.filter { b ->
            val matchStatus = when (statusFilter) {
                1 -> b.statusEnum == PaymentStatus.UNPAID
                2 -> b.statusEnum == PaymentStatus.PARTIAL_PAID
                3 -> b.statusEnum == PaymentStatus.FULLY_PAID
                else -> true
            }
            val matchQuery = q.isEmpty() ||
                b.billNumber.lowercase().contains(q) ||
                b.customerName.lowercase().contains(q) ||
                b.customerPhone.lowercase().contains(q) ||
                b.items.any { it.productName.lowercase().contains(q) }
            matchStatus && matchQuery
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (canCreateBills) {
                FloatingActionButton(
                    onClick = onOpenNewBill,
                    containerColor = BrandRoyalBlue,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("billing_new_bill_fab")
                ) {
                    Icon(Icons.Default.AddShoppingCart, contentDescription = strings.newBill)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search bill#, customer, phone, product...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.cd_clear_search))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = statusFilter == 0, onClick = { statusFilter = 0 }, label = { Text("All") })
                FilterChip(selected = statusFilter == 1, onClick = { statusFilter = 1 }, label = { Text("Unpaid") })
                FilterChip(selected = statusFilter == 2, onClick = { statusFilter = 2 }, label = { Text("Partial") })
                FilterChip(selected = statusFilter == 3, onClick = { statusFilter = 3 }, label = { Text("Paid") })
            }

            Spacer(Modifier.height(8.dp))
            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "No bills found",
                    subtitle = "Create a new bill to generate invoice number, udhaar balance, and SMS alert.",
                    actionLabel = if (canCreateBills) strings.newBill else null,
                    onAction = if (canCreateBills) onOpenNewBill else null
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filtered, key = { it.id }) { bill ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onOpenCustomer(bill.customerId) }
                                    ) {
                                        Text("${bill.billNumber} · ${bill.customerName}", fontWeight = FontWeight.Bold)
                                        Text(
                                            "${bill.customerPhone} · ${formatDateTime(bill.createdAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    PaymentStatusBadge(bill.statusEnum)
                                }

                                bill.items.forEach { item ->
                                    Text(
                                        "• ${item.productName} (${item.category}) × ${item.quantity} @ ${formatInr(item.rate)} = ${formatInr(item.lineTotal)}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Total: ${formatInr(bill.totalAmount)}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                                    )
                                    Text(
                                        "Paid: ${formatInr(bill.paidAmount)}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = StatusPaidGreen
                                    )
                                    Text(
                                        "Due: ${formatInr(bill.remainingAmount)}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (bill.remainingAmount > 0.001) StatusUnpaidRed else StatusPaidGreen
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (canRecordPayments && bill.remainingAmount > 0.001) {
                                        Button(
                                            onClick = { onReceivePayment(bill) },
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Pay")
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = { onOpenPdfActions(bill) },
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("PDF / Print")
                                    }
                                    IconButton(onClick = { onResendSms(bill) }) {
                                        Icon(Icons.Default.Sms, contentDescription = "Send / Resend SMS", tint = BrandRoyalBlue)
                                    }
                                    if (canSoftDelete) {
                                        IconButton(onClick = { billToDelete = bill }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Move to Recycle Bin", tint = StatusUnpaidRed)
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

    if (billToDelete != null) {
        AlertDialog(
            onDismissRequest = { billToDelete = null },
            title = { Text("Move Bill ${billToDelete!!.billNumber} to Recycle Bin?") },
            text = {
                Text("Financial records are never permanently destroyed. Soft-deleting removes this bill from active totals and can be restored anytime from Settings -> Recycle Bin.")
            },
            confirmButton = {
                Button(onClick = {
                    val target = billToDelete!!
                    billToDelete = null
                    onSoftDeleteBill(target)
                }) { Text("Move to Bin") }
            },
            dismissButton = {
                TextButton(onClick = { billToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateBillDialog(
    customers: List<Customer>,
    products: List<Product>,
    preselectedCustomer: Customer? = null,
    prefillRepairNote: String = "",
    prefillRepairAmount: Double? = null,
    onDismiss: () -> Unit,
    onCreateCustomerAndBill: (
        existingCustomerId: String?,
        name: String,
        phone: String,
        address: String,
        mohalla: String,
        city: String,
        items: List<BillLineItem>,
        discount: Double,
        paidAmount: Double,
        paymentMethod: PaymentMethod,
        notes: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val activeCustomers = remember(customers) { customers.filter { !it.deleted } }
    val activeProducts = remember(products) { products.filter { !it.deleted } }

    var useExistingCustomer by remember { mutableStateOf(preselectedCustomer != null) }
    var selectedCustomer by remember { mutableStateOf(preselectedCustomer) }
    var customerSearch by remember { mutableStateOf("") }

    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newAddress by remember { mutableStateOf("") }
    var newMohalla by remember { mutableStateOf("") }
    var newCity by remember { mutableStateOf("") }

    // Detect existing customer by mobile number automatically
    val matchedExistingByPhone = remember(newPhone, activeCustomers) {
        val norm = normalizePhone(newPhone)
        if (norm.length >= 6) activeCustomers.firstOrNull { it.phoneNormalized == norm } else null
    }

    val lineItems = remember {
        mutableStateListOf<BillLineItem>().apply {
            if (prefillRepairAmount != null && prefillRepairAmount > 0) {
                add(
                    BillLineItem(
                        productId = "",
                        productName = prefillRepairNote.ifBlank { "Mobile Repairing" },
                        category = "Mobile Repairing",
                        quantity = 1L,
                        rate = prefillRepairAmount,
                        purchasePrice = 0.0,
                        lineTotal = prefillRepairAmount,
                        trackStock = false
                    )
                )
            }
        }
    }

    var itemCategory by remember { mutableStateOf(ProductCategories.ALL.first()) }
    var catExpanded by remember { mutableStateOf(false) }
    var itemName by remember { mutableStateOf("Mobile Glass") }
    var itemQtyText by remember { mutableStateOf("1") }
    var itemRateText by remember { mutableStateOf("70") }
    var selectedProductId by remember { mutableStateOf("") }
    var selectedPurchasePrice by remember { mutableStateOf(0.0) }
    var selectedTrackStock by remember { mutableStateOf(false) }

    var discountText by remember { mutableStateOf("0") }
    var paidText by remember { mutableStateOf("0") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf(prefillRepairNote) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val subtotal = lineItems.sumOf { it.lineTotal }
    val discount = (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    val totalAmount = max(0.0, subtotal - discount)
    val paidAmount = (paidText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, totalAmount)
    val remaining = max(0.0, totalAmount - paidAmount)
    val status = when {
        totalAmount <= 0.0 && lineItems.isEmpty() -> PaymentStatus.UNPAID
        remaining <= 0.001 -> PaymentStatus.FULLY_PAID
        paidAmount > 0.0 -> PaymentStatus.PARTIAL_PAID
        else -> PaymentStatus.UNPAID
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.newCustomerBill) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Toggle Existing vs New Customer
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !useExistingCustomer,
                        onClick = { useExistingCustomer = false },
                        label = { Text("New Customer") }
                    )
                    FilterChip(
                        selected = useExistingCustomer,
                        onClick = { useExistingCustomer = true },
                        label = { Text("Existing (${activeCustomers.size})") }
                    )
                }

                if (useExistingCustomer) {
                    OutlinedTextField(
                        value = customerSearch,
                        onValueChange = { customerSearch = it },
                        label = { Text("Filter customer by name/mobile") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val matching = activeCustomers.filter {
                        customerSearch.isBlank() ||
                            it.name.lowercase().contains(customerSearch.lowercase()) ||
                            it.phone.contains(customerSearch)
                    }.take(5)
                    matching.forEach { c ->
                        Surface(
                            color = if (selectedCustomer?.id == c.id) BrandSkyLight else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCustomer = c }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${c.name} (${c.phone})", fontWeight = FontWeight.SemiBold)
                                Text("Due ${formatInr(c.totalDue)}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it; errorMessage = null },
                        label = { Text("${strings.customerName} *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bill_customer_name")
                    )
                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = { newPhone = it.filter { ch -> ch.isDigit() || ch == '+' }; errorMessage = null },
                        label = { Text("${strings.mobileNumber} *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bill_customer_phone")
                    )
                    if (matchedExistingByPhone != null) {
                        Surface(
                            color = Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCustomer = matchedExistingByPhone
                                    useExistingCustomer = true
                                }
                        ) {
                            Text(
                                text = "Existing customer '${matchedExistingByPhone.name}' found for this mobile! Tap to use existing account (prevents duplicate).",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF92400E),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newMohalla,
                            onValueChange = { newMohalla = it },
                            label = { Text(strings.mohalla) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newCity,
                            onValueChange = { newCity = it },
                            label = { Text(strings.cityOptional) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = newAddress,
                        onValueChange = { newAddress = it },
                        label = { Text(strings.addressOptional) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider()
                Text("Add Products / Services", style = MaterialTheme.typography.titleSmall, color = BrandRoyalBlue)

                if (activeProducts.isNotEmpty()) {
                    Text("Quick Pick from Inventory:", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeProducts.take(8).forEach { prod ->
                            FilterChip(
                                selected = selectedProductId == prod.id,
                                onClick = {
                                    selectedProductId = prod.id
                                    itemName = prod.name
                                    itemCategory = prod.category
                                    itemRateText = prod.sellingPrice.toInt().toString()
                                    selectedPurchasePrice = prod.purchasePrice
                                    selectedTrackStock = prod.trackStock
                                },
                                label = { Text("${prod.name} (₹${prod.sellingPrice.toInt()})") }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = !catExpanded }
                ) {
                    OutlinedTextField(
                        value = itemCategory,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false }
                    ) {
                        ProductCategories.ALL.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    itemCategory = cat
                                    if (selectedProductId.isBlank()) itemName = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = itemName,
                    onValueChange = {
                        itemName = it
                        selectedProductId = ""
                        selectedTrackStock = false
                    },
                    label = { Text("Product / Service Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = itemQtyText,
                        onValueChange = { itemQtyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Qty") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = itemRateText,
                        onValueChange = { itemRateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Rate (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            val q = (itemQtyText.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                            val r = itemRateText.toDoubleOrNull() ?: 0.0
                            if (itemName.trim().isEmpty() || r < 0.0) {
                                errorMessage = "Enter valid item name and rate"
                                return@FilledTonalButton
                            }
                            lineItems.add(
                                BillLineItem(
                                    productId = selectedProductId,
                                    productName = itemName.trim(),
                                    category = itemCategory,
                                    quantity = q,
                                    rate = r,
                                    purchasePrice = selectedPurchasePrice,
                                    lineTotal = q * r,
                                    trackStock = selectedTrackStock
                                )
                            )
                            selectedProductId = ""
                            selectedPurchasePrice = 0.0
                            selectedTrackStock = false
                            errorMessage = null
                        },
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .height(52.dp)
                            .testTag("add_bill_item_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Item")
                    }
                }

                if (lineItems.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        lineItems.forEachIndexed { idx, item ->
                            Surface(
                                color = BrandSkyLight.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${item.productName} × ${item.quantity} @ ${formatInr(item.rate)} = ${formatInr(item.lineTotal)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { lineItems.removeAt(idx) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Clear, contentDescription = "Remove item", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("${strings.discount} (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("${strings.paid} (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bill_paid_input")
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        FilterChip(
                            selected = paymentMethod == m,
                            onClick = { paymentMethod = m },
                            label = { Text(m.wireValue.replace('_', ' ')) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    color = BrandSkyLight.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Bill:", fontWeight = FontWeight.Bold)
                            Text(formatInr(totalAmount), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Paid Now:")
                            Text(formatInr(paidAmount), fontFamily = JetBrainsMonoFontFamily, color = StatusPaidGreen)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Remaining Udhaar:", fontWeight = FontWeight.Bold)
                            Text(
                                formatInr(remaining),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (remaining > 0.001) StatusUnpaidRed else StatusPaidGreen
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Status:")
                            PaymentStatusBadge(status)
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(errorMessage!!, color = StatusUnpaidRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalItems = if (lineItems.isEmpty()) {
                        val q = (itemQtyText.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                        val r = itemRateText.toDoubleOrNull() ?: 0.0
                        if (itemName.trim().isEmpty() || r < 0.0) {
                            errorMessage = "Add at least one product or service"
                            return@Button
                        }
                        listOf(
                            BillLineItem(
                                productId = selectedProductId,
                                productName = itemName.trim(),
                                category = itemCategory,
                                quantity = q,
                                rate = r,
                                purchasePrice = selectedPurchasePrice,
                                lineTotal = q * r,
                                trackStock = selectedTrackStock
                            )
                        )
                    } else {
                        lineItems.toList()
                    }

                    if (useExistingCustomer) {
                        val cust = selectedCustomer
                        if (cust == null) {
                            errorMessage = "Please select an existing customer"
                            return@Button
                        }
                        onCreateCustomerAndBill(
                            cust.id, cust.name, cust.phone, cust.address, cust.mohalla, cust.city,
                            finalItems, discount, paidAmount, paymentMethod, notes
                        )
                    } else {
                        if (newName.trim().isEmpty()) {
                            errorMessage = "Customer name is required"
                            return@Button
                        }
                        if (newPhone.filter { it.isDigit() }.length < 6) {
                            errorMessage = "Valid mobile number is required"
                            return@Button
                        }
                        onCreateCustomerAndBill(
                            matchedExistingByPhone?.id,
                            newName, newPhone, newAddress, newMohalla, newCity,
                            finalItems, discount, paidAmount, paymentMethod, notes
                        )
                    }
                },
                modifier = Modifier.testTag("save_bill_button")
            ) {
                Text("Save Bill")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun BillPdfActionDialog(
    bill: Bill,
    profile: ShopProfile,
    onDismiss: () -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = BrandRoyalBlue) },
        title = { Text("Invoice ${bill.billNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${bill.customerName} (${bill.customerPhone})", fontWeight = FontWeight.Bold)
                Text("Total: ${formatInr(bill.totalAmount)} · Paid: ${formatInr(bill.paidAmount)} · Due: ${formatInr(bill.remainingAmount)}")
                Text(
                    "Generate a branded A4 PDF invoice for R.P Phone Repair to share via WhatsApp or print directly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val res = PdfInvoiceGenerator.generateBillPdf(context, bill, profile)
                        res.onSuccess { file ->
                            PdfInvoiceGenerator.sharePdf(context, file, "Share ${bill.billNumber} PDF")
                            onDismiss()
                        }.onFailure {
                            onError(it.localizedMessage ?: "PDF generation failed")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_pdf_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.sharePdf)
                }
                OutlinedButton(
                    onClick = {
                        val res = PdfInvoiceGenerator.generateBillPdf(context, bill, profile)
                        res.onSuccess { file ->
                            PdfInvoiceGenerator.printPdf(context, file, "Invoice_${bill.billNumber}")
                            onDismiss()
                        }.onFailure {
                            onError(it.localizedMessage ?: "Print failed")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("print_pdf_button")
                ) {
                    Icon(Icons.Default.Print, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.printInvoice)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
