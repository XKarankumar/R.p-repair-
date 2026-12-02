package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.Customer
import com.example.data.model.RepairJob
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.RepairStatusBadge
import com.example.ui.theme.BrandRoyalBlue
import com.example.ui.theme.BrandRoyalBlueDark
import com.example.ui.theme.BrandSkyBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusPaidGreen
import com.example.ui.theme.StatusPartialAmber
import com.example.ui.theme.StatusUnpaidRed
import com.example.util.LocalAppStrings
import com.example.util.formatDateTime
import com.example.util.formatInr
import com.example.viewmodel.GlobalSearchResults
import com.example.viewmodel.ShopDashboardMetrics

@Composable
fun DashboardScreen(
    metrics: ShopDashboardMetrics,
    searchQuery: String,
    searchResults: GlobalSearchResults,
    recentBills: List<Bill>,
    onSearchChange: (String) -> Unit,
    onOpenNewBill: () -> Unit,
    onOpenNewRepair: () -> Unit,
    onOpenReportsLedger: () -> Unit,
    onOpenSmsCenter: () -> Unit,
    onOpenCustomerDetail: (String) -> Unit,
    onReceivePayment: (Bill) -> Unit,
    onOpenBillPdf: (Bill) -> Unit
) {
    val strings = LocalAppStrings.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Global Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        text = strings.searchPlaceholder,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = stringResource(R.string.cd_search))
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.cd_clear_search))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_bar")
            )
        }

        // Global Search Results Overlay Section when typing
        if (searchQuery.isNotBlank()) {
            item {
                Text(
                    text = "Search Results (${searchResults.matchingCustomers.size} customers, ${searchResults.matchingBills.size} bills, ${searchResults.matchingRepairs.size} repairs)",
                    style = MaterialTheme.typography.titleSmall,
                    color = BrandRoyalBlue
                )
            }

            if (searchResults.matchingCustomers.isEmpty() &&
                searchResults.matchingBills.isEmpty() &&
                searchResults.matchingRepairs.isEmpty()
            ) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Search,
                        title = "No matching records",
                        subtitle = "Try customer name, mobile digits, mohalla, bill number, product name, or type 'udhaar'."
                    )
                }
            } else {
                items(searchResults.matchingCustomers, key = { "sc_${it.id}" }) { cust ->
                    CustomerSearchRow(cust = cust, onClick = { onOpenCustomerDetail(cust.id) })
                }
                items(searchResults.matchingBills, key = { "sb_${it.id}" }) { bill ->
                    RecentBillRow(
                        bill = bill,
                        onCustomerClick = { onOpenCustomerDetail(bill.customerId) },
                        onReceivePayment = { onReceivePayment(bill) },
                        onSharePdf = { onOpenBillPdf(bill) }
                    )
                }
                items(searchResults.matchingRepairs, key = { "sr_${it.id}" }) { job ->
                    RepairSearchRow(job = job, onClick = { onOpenCustomerDetail(job.customerId) })
                }
            }
        } else {
            // Hero Financial Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(BrandRoyalBlueDark, BrandRoyalBlue, BrandSkyBlue)
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.todaysSales,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = formatInr(metrics.todaysSales),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = Color.White
                                    )
                                }
                                Image(
                                    painter = painterResource(id = R.drawable.img_shop_hero_1796233944998),
                                    contentDescription = stringResource(R.string.cd_hero_banner),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 104.dp, height = 60.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = strings.todaysCollection,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                        Text(
                                            text = formatInr(metrics.todaysCollection),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color(0xFFA7F3D0)
                                        )
                                    }
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onOpenReportsLedger() }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = strings.totalUdhaar,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                        Text(
                                            text = formatInr(metrics.totalUdhaar),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color(0xFFFDE68A)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions Row
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Button(
                            onClick = onOpenNewBill,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandRoyalBlue),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_new_bill_button")
                        ) {
                            Icon(Icons.Default.AddShoppingCart, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.newCustomerBill)
                        }
                    }
                    item {
                        FilledTonalButton(
                            onClick = onOpenNewRepair,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_new_repair_button")
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.newRepair)
                        }
                    }
                    item {
                        FilledTonalButton(
                            onClick = onOpenReportsLedger,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_reports_button")
                        ) {
                            Icon(Icons.Default.Assessment, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("${strings.udhaarLedger} & ${strings.reports}")
                        }
                    }
                    item {
                        FilledTonalButton(
                            onClick = onOpenSmsCenter,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_sms_button")
                        ) {
                            Icon(Icons.Default.Sms, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.smsCenter)
                        }
                    }
                }
            }

            // KPI Metrics Grid (2-column pairs)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            title = strings.monthlyRevenue,
                            value = formatInr(metrics.monthlyRevenue),
                            icon = Icons.Default.CalendarMonth,
                            accentColor = BrandRoyalBlue,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReportsLedger
                        )
                        KpiMetricCard(
                            title = strings.totalCustomers,
                            value = "${metrics.totalCustomers}",
                            icon = Icons.Default.Group,
                            accentColor = BrandSkyBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            title = strings.totalRepairs,
                            value = "${metrics.activeRepairsCount} / ${metrics.totalRepairsCount}",
                            icon = Icons.Default.Build,
                            accentColor = StatusPaidGreen,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = strings.pendingPayments,
                            value = "${metrics.pendingBillsCount}",
                            icon = Icons.Default.PendingActions,
                            accentColor = StatusUnpaidRed,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReportsLedger
                        )
                    }
                    if (metrics.lowStockCount > 0) {
                        Surface(
                            color = Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, StatusPartialAmber.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = StatusPartialAmber)
                                Text(
                                    text = "${metrics.lowStockCount} inventory item(s) running low on stock",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF92400E),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Recent Transactions Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.recentTransactions,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${recentBills.size} bills",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (recentBills.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.ReceiptLong,
                        title = "No bills recorded yet",
                        subtitle = "Tap 'Customer + Bill' above to create your first bill & automatic udhaar entry.",
                        actionLabel = strings.newCustomerBill,
                        onAction = onOpenNewBill
                    )
                }
            } else {
                items(recentBills.take(12), key = { it.id }) { bill ->
                    RecentBillRow(
                        bill = bill,
                        onCustomerClick = { onOpenCustomerDetail(bill.customerId) },
                        onReceivePayment = { onReceivePayment(bill) },
                        onSharePdf = { onOpenBillPdf(bill) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerSearchRow(cust: Customer, onClick: () -> Unit) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(cust.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "${cust.phone}${if (cust.mohalla.isNotBlank()) " · ${cust.mohalla}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (cust.totalDue > 0.0) "Due: ${formatInr(cust.totalDue)}" else "Settled",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = if (cust.totalDue > 0.0) StatusUnpaidRed else StatusPaidGreen
                )
                Text(
                    text = "${cust.billsCount} bills",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RepairSearchRow(job: RepairJob, onClick: () -> Unit) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${job.jobNumber} · ${job.phoneBrand} ${job.phoneModel}", style = MaterialTheme.typography.titleSmall)
                Text("${job.customerName} · ${job.repairService}", style = MaterialTheme.typography.bodySmall)
            }
            RepairStatusBadge(job.statusEnum)
        }
    }
}

@Composable
fun RecentBillRow(
    bill: Bill,
    onCustomerClick: () -> Unit,
    onReceivePayment: () -> Unit,
    onSharePdf: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCustomerClick() },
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${bill.billNumber} · ${bill.customerName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${bill.summaryProductLabel} · ${formatDateTime(bill.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PaymentStatusBadge(bill.statusEnum)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total ${formatInr(bill.totalAmount)}  ·  Paid ${formatInr(bill.paidAmount)}  ·  Due ${formatInr(bill.remainingAmount)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = if (bill.remainingAmount > 0) StatusUnpaidRed else StatusPaidGreen,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (bill.remainingAmount > 0.001) {
                    FilledTonalButton(
                        onClick = onReceivePayment,
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pay Due", style = MaterialTheme.typography.labelMedium)
                    }
                }
                FilledTonalButton(
                    onClick = onSharePdf,
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF Invoice", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
