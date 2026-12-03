package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.Customer
import com.example.data.model.Payment
import com.example.data.model.RepairJob
import com.example.data.model.SmsLog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NewOrEditCustomerDialog
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.RepairStatusBadge
import com.example.ui.theme.BrandRoyalBlue
import com.example.ui.theme.BrandSkyLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusPaidGreen
import com.example.ui.theme.StatusUnpaidRed
import com.example.util.LocalAppStrings
import com.example.util.formatDateTime
import com.example.util.formatInr

@Composable
fun CustomersScreen(
    customers: List<Customer>,
    onSelectCustomer: (Customer) -> Unit,
    onCreateCustomer: (name: String, phone: String, address: String, mohalla: String, city: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) } // 0=All, 1=Due, 2=Settled
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(customers, query, filterMode) {
        val q = query.trim().lowercase()
        customers.filter { !it.deleted }.filter { c ->
            val matchesFilter = when (filterMode) {
                1 -> c.totalDue > 0.001
                2 -> c.totalDue <= 0.001
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                c.name.lowercase().contains(q) ||
                c.phone.lowercase().contains(q) ||
                c.address.lowercase().contains(q) ||
                c.mohalla.lowercase().contains(q) ||
                c.city.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = BrandRoyalBlue,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_customer_fab")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = strings.addCustomer)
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
                placeholder = { Text("Search name, phone, address, mohalla...") },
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filterMode == 0,
                    onClick = { filterMode = 0 },
                    label = { Text("All (${customers.count { !it.deleted }})") }
                )
                FilterChip(
                    selected = filterMode == 1,
                    onClick = { filterMode = 1 },
                    label = { Text("Udhaar Due (${customers.count { !it.deleted && it.totalDue > 0.001 }})") }
                )
                FilterChip(
                    selected = filterMode == 2,
                    onClick = { filterMode = 2 },
                    label = { Text("Settled") }
                )
            }

            Spacer(Modifier.height(8.dp))
            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Group,
                    title = "No customers found",
                    subtitle = "Add your first customer. Duplicate mobile numbers are detected automatically.",
                    actionLabel = strings.addCustomer,
                    onAction = { showAddDialog = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filtered, key = { it.id }) { customer ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCustomer(customer) }
                                .testTag("customer_card_${customer.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = customer.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = BrandRoyalBlue)
                                        Text(customer.phone, style = MaterialTheme.typography.bodySmall)
                                    }
                                    val loc = listOf(customer.mohalla, customer.address, customer.city)
                                        .filter { it.isNotBlank() }
                                        .joinToString(", ")
                                    if (loc.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(loc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (customer.totalDue > 0.001) formatInr(customer.totalDue) else "₹0",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (customer.totalDue > 0.001) StatusUnpaidRed else StatusPaidGreen
                                    )
                                    Text(
                                        text = if (customer.totalDue > 0.001) "Udhaar Due" else "Clear",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (customer.totalDue > 0.001) StatusUnpaidRed else StatusPaidGreen
                                    )
                                    Text(
                                        text = "${customer.billsCount} bills · ${customer.repairsCount} jobs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        NewOrEditCustomerDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, addr, mohalla, city ->
                showAddDialog = false
                onCreateCustomer(name, phone, addr, mohalla, city)
            }
        )
    }
}

@Composable
fun CustomerDetailScreen(
    customer: Customer,
    bills: List<Bill>,
    payments: List<Payment>,
    repairs: List<RepairJob>,
    smsLogs: List<SmsLog>,
    canSoftDelete: Boolean,
    onBack: () -> Unit,
    onEditCustomer: (name: String, phone: String, address: String, mohalla: String, city: String) -> Unit,
    onSoftDeleteCustomer: () -> Unit,
    onCreateBillForCustomer: () -> Unit,
    onCreateRepairForCustomer: () -> Unit,
    onReceivePayment: (Bill) -> Unit,
    onShareBillPdf: (Bill) -> Unit,
    onSendBillSms: (Bill) -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val activeBills = remember(bills) { bills.filter { !it.deleted } }
    val activePayments = remember(payments) { payments.filter { !it.deleted } }
    val activeRepairs = remember(repairs) { repairs.filter { !it.deleted } }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header bar
        Surface(color = BrandRoyalBlue, contentColor = Color.White) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                        }
                        Column {
                            Text(customer.name, style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text(customer.phone, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                    Row {
                        IconButton(onClick = { showEditDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Customer", tint = Color.White)
                        }
                        if (canSoftDelete) {
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Move to Recycle Bin", tint = Color.White)
                            }
                        }
                    }
                }

                val fullAddr = listOf(customer.address, customer.mohalla, customer.city)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                if (fullAddr.isNotBlank()) {
                    Text(fullAddr, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryChip("Billed", formatInr(customer.totalBilled), Modifier.weight(1f))
                    SummaryChip("Paid", formatInr(customer.totalPaid), Modifier.weight(1f))
                    SummaryChip("Udhaar", formatInr(customer.totalDue), Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onCreateBillForCustomer,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.newBill)
                    }
                    FilledTonalButton(
                        onClick = onCreateRepairForCustomer,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.newRepair)
                    }
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Bills (${activeBills.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Payments (${activePayments.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Repairs (${activeRepairs.size})") })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("SMS (${smsLogs.size})") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    if (activeBills.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                title = "No bills yet",
                                subtitle = "Create a bill for ${customer.name}.",
                                actionLabel = strings.newBill,
                                onAction = onCreateBillForCustomer
                            )
                        }
                    } else {
                        items(activeBills, key = { it.id }) { bill ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(bill.billNumber, fontWeight = FontWeight.Bold)
                                        PaymentStatusBadge(bill.statusEnum)
                                    }
                                    Text(formatDateTime(bill.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    bill.items.forEach { item ->
                                        Text(
                                            "• ${item.productName} x${item.quantity} @ ${formatInr(item.rate)} = ${formatInr(item.lineTotal)}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Text(
                                        "Total: ${formatInr(bill.totalAmount)} | Paid: ${formatInr(bill.paidAmount)} | Due: ${formatInr(bill.remainingAmount)}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (bill.remainingAmount > 0) StatusUnpaidRed else StatusPaidGreen
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (bill.remainingAmount > 0.001) {
                                            Button(onClick = { onReceivePayment(bill) }, modifier = Modifier.height(38.dp)) {
                                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Pay")
                                            }
                                        }
                                        FilledTonalButton(onClick = { onShareBillPdf(bill) }, modifier = Modifier.height(38.dp)) {
                                            Text("PDF")
                                        }
                                        FilledTonalButton(onClick = { onSendBillSms(bill) }, modifier = Modifier.height(38.dp)) {
                                            Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("SMS")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (activePayments.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Payments,
                                title = "No payments recorded",
                                subtitle = "Individual payments never overwrite old records and appear chronologically here."
                            )
                        }
                    } else {
                        items(activePayments, key = { it.id }) { pay ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${pay.billNumber} · ${pay.paymentMethod}", fontWeight = FontWeight.SemiBold)
                                        Text(formatDateTime(pay.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (pay.note.isNotBlank()) {
                                            Text(pay.note, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "+ ${formatInr(pay.amount)}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                            color = StatusPaidGreen
                                        )
                                        Text("Bal: ${formatInr(pay.remainingAfter)}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (activeRepairs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Build,
                                title = "No repair jobs",
                                subtitle = "Log a repair job for ${customer.name}.",
                                actionLabel = strings.newRepair,
                                onAction = onCreateRepairForCustomer
                            )
                        }
                    } else {
                        items(activeRepairs, key = { it.id }) { job ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${job.jobNumber} · ${job.phoneBrand} ${job.phoneModel}", fontWeight = FontWeight.Bold)
                                        RepairStatusBadge(job.statusEnum)
                                    }
                                    Text("${job.repairService}: ${job.problemDescription}", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "Est: ${formatInr(job.estimatedCost)} | Adv: ${formatInr(job.advancePayment)} | Rem: ${formatInr(job.remainingPayment)}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (smsLogs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Sms,
                                title = "No SMS logs yet",
                                subtitle = "SMS drafts & dispatches for ${customer.name} will be tracked here."
                            )
                        }
                    } else {
                        items(smsLogs, key = { it.id }) { log ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${log.smsType} · ${log.language.uppercase()}", fontWeight = FontWeight.Bold)
                                        Surface(color = BrandSkyLight, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                log.deliveryStatus,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrandRoyalBlue,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(log.messageBody, style = MaterialTheme.typography.bodySmall)
                                    Text(formatDateTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        NewOrEditCustomerDialog(
            initialCustomer = customer,
            onDismiss = { showEditDialog = false },
            onSave = { name, phone, addr, mohalla, city ->
                showEditDialog = false
                onEditCustomer(name, phone, addr, mohalla, city)
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Move Customer to Recycle Bin?") },
            text = {
                Text("This uses Soft Delete. Historical bills and payment records remain permanently preserved and you can restore this customer anytime from Settings -> Recycle Bin.")
            },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onSoftDeleteCustomer()
                    onBack()
                }) {
                    Text("Move to Bin")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SummaryChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
            Text(
                value,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}
