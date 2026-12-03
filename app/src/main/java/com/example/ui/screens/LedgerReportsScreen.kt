package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.Customer
import com.example.data.model.Payment
import com.example.data.model.Product
import com.example.data.model.RepairJob
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.theme.BrandRoyalBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusPaidGreen
import com.example.ui.theme.StatusUnpaidRed
import com.example.util.ExcelCsvExporter
import com.example.util.LocalAppStrings
import com.example.util.formatDateTime
import com.example.util.formatInr
import com.example.viewmodel.ShopDashboardMetrics
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerReportsScreen(
    metrics: ShopDashboardMetrics,
    customers: List<Customer>,
    bills: List<Bill>,
    payments: List<Payment>,
    repairs: List<RepairJob>,
    products: List<Product>,
    canViewReports: Boolean,
    canRecordPayments: Boolean,
    onBack: () -> Unit,
    onReceivePayment: (Bill) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Udhaar, 1=Payments, 2=Reports
    var dateRangeFilter by remember { mutableIntStateOf(0) } // 0=Daily, 1=Weekly, 2=Monthly, 3=All

    val pendingBills = remember(bills) {
        bills.filter { !it.deleted && it.remainingAmount > 0.001 }
    }
    val activePayments = remember(payments, dateRangeFilter) {
        val nowCal = Calendar.getInstance()
        val startDay = (nowCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val cutoff = when (dateRangeFilter) {
            0 -> startDay
            1 -> startDay - 6L * 24L * 60L * 60L * 1000L
            2 -> (nowCal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            else -> 0L
        }
        payments.filter { !it.deleted && (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= cutoff }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = BrandRoyalBlue,
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White
            ),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
            },
            title = { Text("${strings.udhaarLedger} & ${strings.reports}") }
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Udhaar (${pendingBills.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Payments") })
            if (canViewReports) {
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings.reports) })
            }
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        KpiMetricCard(
                            title = strings.totalUdhaar,
                            value = formatInr(metrics.totalUdhaar),
                            icon = Icons.Default.AccountBalanceWallet,
                            accentColor = StatusUnpaidRed
                        )
                    }
                    if (pendingBills.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.AccountBalanceWallet,
                                title = "No pending udhaar!",
                                subtitle = "All active bills are currently settled."
                            )
                        }
                    } else {
                        items(pendingBills, key = { it.id }) { bill ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${bill.customerName} (${bill.billNumber})", fontWeight = FontWeight.Bold)
                                            Text(bill.customerPhone, style = MaterialTheme.typography.bodySmall)
                                        }
                                        PaymentStatusBadge(bill.statusEnum)
                                    }
                                    Text(
                                        "Total ${formatInr(bill.totalAmount)} · Paid ${formatInr(bill.paidAmount)} · Due ${formatInr(bill.remainingAmount)}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = StatusUnpaidRed
                                    )
                                    if (canRecordPayments) {
                                        Button(
                                            onClick = { onReceivePayment(bill) },
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.recordPayment)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(selected = dateRangeFilter == 0, onClick = { dateRangeFilter = 0 }, label = { Text(strings.daily) })
                        FilterChip(selected = dateRangeFilter == 1, onClick = { dateRangeFilter = 1 }, label = { Text(strings.weekly) })
                        FilterChip(selected = dateRangeFilter == 2, onClick = { dateRangeFilter = 2 }, label = { Text(strings.monthly) })
                        FilterChip(selected = dateRangeFilter == 3, onClick = { dateRangeFilter = 3 }, label = { Text("All") })
                    }

                    if (activePayments.isEmpty()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                icon = Icons.Default.Payments,
                                title = "No payments in this period",
                                subtitle = "Every partial and full payment is logged separately without overwriting history."
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                            Text("${pay.customerName} · ${pay.billNumber}", fontWeight = FontWeight.Bold)
                                            Text("${pay.paymentMethod} · ${formatDateTime(pay.createdAt)}", style = MaterialTheme.typography.bodySmall)
                                            if (pay.note.isNotBlank()) {
                                                Text(pay.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                "+ ${formatInr(pay.amount)}",
                                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                                color = StatusPaidGreen
                                            )
                                            Text(
                                                "Due left: ${formatInr(pay.remainingAfter)}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        ReportPeriodCard(
                            title = "${strings.daily} Summary",
                            sales = metrics.todaysSales,
                            collected = metrics.todaysCollection
                        )
                    }
                    item {
                        ReportPeriodCard(
                            title = "${strings.weekly} Summary (7 Days)",
                            sales = metrics.weeklySales,
                            collected = metrics.weeklyCollection
                        )
                    }
                    item {
                        ReportPeriodCard(
                            title = "${strings.monthly} Summary",
                            sales = metrics.monthlyRevenue,
                            collected = metrics.monthlyCollection
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiMetricCard(
                                title = "Total Udhaar",
                                value = formatInr(metrics.totalUdhaar),
                                icon = Icons.Default.AccountBalanceWallet,
                                accentColor = StatusUnpaidRed,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                title = "Est. Gross Profit",
                                value = formatInr(metrics.estimatedProfitTotal),
                                icon = Icons.AutoMirrored.Filled.TrendingUp,
                                accentColor = StatusPaidGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                val res = ExcelCsvExporter.exportAllRecordsCsv(
                                    context, customers, bills, payments, repairs, products
                                )
                                res.onSuccess { file ->
                                    ExcelCsvExporter.shareFile(
                                        context, file, "text/csv", "Export R.P Phone Repair Records (CSV)"
                                    )
                                }.onFailure {
                                    onNotify(it.localizedMessage ?: "Export failed")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("export_excel_csv_button")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.exportExcel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportPeriodCard(title: String, sales: Double, collected: Double) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = BrandRoyalBlue, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Total Sales", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        formatInr(sales),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Received Payments", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        formatInr(collected),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                        color = StatusPaidGreen
                    )
                }
            }
        }
    }
}
