package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.Customer
import com.example.data.model.Employee
import com.example.data.model.EmployeeRole
import com.example.data.model.Payment
import com.example.data.model.Product
import com.example.data.model.RepairJob
import com.example.data.model.ShopProfile
import com.example.ui.theme.BrandRoyalBlue
import com.example.ui.theme.BrandSkyLight
import com.example.ui.theme.StatusPaidGreen
import com.example.ui.theme.StatusUnpaidRed
import com.example.util.ExcelCsvExporter
import com.example.util.LocalAppStrings
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun SettingsScreen(
    profile: ShopProfile,
    customers: List<Customer>,
    bills: List<Bill>,
    payments: List<Payment>,
    repairs: List<RepairJob>,
    products: List<Product>,
    employees: List<Employee>,
    activeStaff: Employee?,
    isOnline: Boolean,
    hashPinFn: (String) -> String,
    onSaveProfile: (ShopProfile) -> Unit,
    onSaveEmployee: (Employee) -> Unit,
    onDeleteEmployee: (String) -> Unit,
    onEnterStaffMode: (Employee) -> Unit,
    onExitStaffMode: (String) -> Boolean,
    onExportBackupJson: ((String) -> Unit) -> Unit,
    onRestoreBackupJson: (String) -> Unit,
    onRestoreCustomer: (String) -> Unit,
    onRestoreBill: (String) -> Unit,
    onRestoreProduct: (String) -> Unit,
    onRestoreRepair: (String) -> Unit,
    onOpenSmsCenter: () -> Unit,
    onOpenReports: () -> Unit,
    onLogout: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val authUser = Firebase.auth.currentUser

    var shopName by remember(profile) { mutableStateOf(profile.shopName) }
    var shopTagline by remember(profile) { mutableStateOf(profile.shopTagline) }
    var shopAddress by remember(profile) { mutableStateOf(profile.shopAddress) }
    var shopPhone by remember(profile) { mutableStateOf(profile.shopPhone) }
    var ownerName by remember(profile) { mutableStateOf(profile.ownerName) }
    var gstOrTag by remember(profile) { mutableStateOf(profile.gstOrTag) }
    var invoiceHeader by remember(profile) { mutableStateOf(profile.invoiceHeaderNote) }
    var invoiceFooter by remember(profile) { mutableStateOf(profile.invoiceFooterNote) }
    var language by remember(profile) { mutableStateOf(profile.language) }
    var smsLanguage by remember(profile) { mutableStateOf(profile.smsLanguage) }
    var autoDraftSms by remember(profile) { mutableStateOf(profile.autoDraftSms) }
    var newPin by remember { mutableStateOf("") }

    var showRestoreDialog by remember { mutableStateOf(false) }
    var restoreJsonText by remember { mutableStateOf("") }
    var showRecycleBin by remember { mutableStateOf(false) }
    var showAddStaffDialog by remember { mutableStateOf(false) }
    var showPinUnlockDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val isStaffRestricted = activeStaff != null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isStaffRestricted) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Restricted Staff Mode Active: ${activeStaff?.name.orEmpty()} (${activeStaff?.role.orEmpty()})",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF92400E)
                        )
                        Text(
                            "Shop settings, backup restore, and restricted actions require Owner access.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(onClick = { showPinUnlockDialog = true }) {
                            Icon(Icons.Default.Lock, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Unlock Owner Mode")
                        }
                    }
                }
            }
        }

        // Shop Branding Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_rp_logo_fg_1796233943474),
                            contentDescription = stringResource(R.string.cd_shop_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Column {
                            Text(profile.shopName.ifBlank { "R.P Phone Repair" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = authUser?.phoneNumber ?: authUser?.email ?: "Owner UID: ${profile.userId.take(10)}...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!isStaffRestricted) {
                        OutlinedTextField(
                            value = shopName,
                            onValueChange = { shopName = it },
                            label = { Text("Shop Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = shopTagline,
                            onValueChange = { shopTagline = it },
                            label = { Text("Tagline") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = shopAddress,
                            onValueChange = { shopAddress = it },
                            label = { Text("Shop Address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = shopPhone,
                                onValueChange = { shopPhone = it },
                                label = { Text("Shop Phone") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = ownerName,
                                onValueChange = { ownerName = it },
                                label = { Text("Owner Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = gstOrTag,
                            onValueChange = { gstOrTag = it },
                            label = { Text("GST / Registration Tag (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = invoiceHeader,
                            onValueChange = { invoiceHeader = it },
                            label = { Text("Invoice Header Note") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = invoiceFooter,
                            onValueChange = { invoiceFooter = it },
                            label = { Text("Invoice Footer Note") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("App Language / भाषा", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = language == "en", onClick = { language = "en" }, label = { Text("English") })
                            FilterChip(selected = language == "hi", onClick = { language = "hi" }, label = { Text("हिन्दी") })
                        }

                        Text("Default SMS Template Language", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = smsLanguage == "hi", onClick = { smsLanguage = "hi" }, label = { Text("हिन्दी SMS") })
                            FilterChip(selected = smsLanguage == "en", onClick = { smsLanguage = "en" }, label = { Text("English SMS") })
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-draft SMS after Bill / Payment", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = autoDraftSms, onCheckedChange = { autoDraftSms = it })
                        }

                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { newPin = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("Owner Unlock PIN (4 digits, optional)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                val updatedPinHash = if (newPin.length == 4) hashPinFn(newPin) else profile.ownerPinHash
                                onSaveProfile(
                                    profile.copy(
                                        shopName = shopName.ifBlank { "R.P Phone Repair" },
                                        shopTagline = shopTagline,
                                        shopAddress = shopAddress,
                                        shopPhone = shopPhone,
                                        ownerName = ownerName,
                                        gstOrTag = gstOrTag,
                                        invoiceHeaderNote = invoiceHeader,
                                        invoiceFooterNote = invoiceFooter,
                                        language = language,
                                        smsLanguage = smsLanguage,
                                        autoDraftSms = autoDraftSms,
                                        ownerPinHash = updatedPinHash
                                    )
                                )
                                newPin = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_settings_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save Shop Settings")
                        }
                    }
                }
            }
        }

        // Cloud Backup, Export, Recycle Bin
        if (!isStaffRestricted) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CloudSync, contentDescription = null, tint = BrandRoyalBlue)
                            Text("Permanent Cloud Backup & Recovery", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = if (isOnline) "Connected to Cloud Firestore. Every customer, bill, payment, and repair is synced automatically and survives unlimited reinstalls."
                            else "Offline Mode: Changes are saved locally in Firestore disk cache and will sync automatically when internet returns.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    onExportBackupJson { json ->
                                        val res = ExcelCsvExporter.exportJsonBackupFile(context, json)
                                        res.onSuccess { file ->
                                            ExcelCsvExporter.shareFile(context, file, "application/json", "Save R.P Phone Repair Backup")
                                        }.onFailure {
                                            onNotify(it.localizedMessage ?: "Export failed")
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.backupCloud)
                            }
                            OutlinedButton(
                                onClick = { showRestoreDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.restoreBackup)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val res = ExcelCsvExporter.exportAllRecordsCsv(
                                        context, customers, bills, payments, repairs, products
                                    )
                                    res.onSuccess { file ->
                                        ExcelCsvExporter.shareFile(context, file, "text/csv", "Export Excel CSV")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Excel CSV")
                            }
                            OutlinedButton(
                                onClick = { showRecycleBin = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.recycleBin)
                            }
                        }
                    }
                }
            }

            // Quick shortcuts to SMS Center & Reports
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(onClick = onOpenSmsCenter, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.smsCenter)
                    }
                    FilledTonalButton(onClick = onOpenReports, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Store, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${strings.udhaarLedger} & ${strings.reports}")
                    }
                }
            }

            // Employee Accounts & Restricted Staff Mode
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.ManageAccounts, contentDescription = null, tint = BrandRoyalBlue)
                                Text("Employee Accounts (Restricted)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            FilledTonalButton(onClick = { showAddStaffDialog = true }) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add")
                            }
                        }

                        if (employees.isEmpty()) {
                            Text(
                                "Add shop technicians or cashiers with restricted permissions when handing over the shop phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            employees.forEach { emp ->
                                Surface(
                                    color = BrandSkyLight.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${emp.name} (${emp.role})", fontWeight = FontWeight.SemiBold)
                                            Text(emp.phone, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(onClick = { onEnterStaffMode(emp) }) {
                                                Text("Switch")
                                            }
                                            TextButton(onClick = { onDeleteEmployee(emp.id) }) {
                                                Text("Remove", color = StatusUnpaidRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Account Security & Recovery
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = BrandRoyalBlue)
                            Text("Account Security & Recovery", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Owner Account: ${authUser?.email ?: "Verified Google Account"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Signed in UID: ${profile.userId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider()
                        Button(
                            onClick = { showLogoutConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusUnpaidRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("secure_logout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.logout)
                        }
                    }
                }
            }
        }
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Restore From Cloud Backup JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paste exported JSON backup content to restore any missing customers, products, bills, payments, or repair jobs without creating duplicates.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = restoreJsonText,
                        onValueChange = { restoreJsonText = it },
                        label = { Text("Backup JSON") },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val txt = restoreJsonText
                    showRestoreDialog = false
                    restoreJsonText = ""
                    if (txt.isNotBlank()) onRestoreBackupJson(txt)
                }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showRecycleBin) {
        val delCustomers = customers.filter { it.deleted }
        val delBills = bills.filter { it.deleted }
        val delProducts = products.filter { it.deleted }
        val delRepairs = repairs.filter { it.deleted }

        AlertDialog(
            onDismissRequest = { showRecycleBin = false },
            title = { Text("Recycle Bin (Soft-Deleted Records)") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (delCustomers.isEmpty() && delBills.isEmpty() && delProducts.isEmpty() && delRepairs.isEmpty()) {
                        Text("Recycle Bin is empty. Deleted records can be recovered here anytime.")
                    } else {
                        delCustomers.forEach { c ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Customer: ${c.name}", modifier = Modifier.weight(1f))
                                TextButton(onClick = { onRestoreCustomer(c.id) }) { Text("Restore") }
                            }
                        }
                        delBills.forEach { b ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Bill: ${b.billNumber} (${b.customerName})", modifier = Modifier.weight(1f))
                                TextButton(onClick = { onRestoreBill(b.id) }) { Text("Restore") }
                            }
                        }
                        delProducts.forEach { p ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Product: ${p.name}", modifier = Modifier.weight(1f))
                                TextButton(onClick = { onRestoreProduct(p.id) }) { Text("Restore") }
                            }
                        }
                        delRepairs.forEach { r ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Repair: ${r.jobNumber}", modifier = Modifier.weight(1f))
                                TextButton(onClick = { onRestoreRepair(r.id) }) { Text("Restore") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecycleBin = false }) { Text("Close") }
            }
        )
    }

    if (showAddStaffDialog) {
        var empName by remember { mutableStateOf("") }
        var empPhone by remember { mutableStateOf("") }
        var empRole by remember { mutableStateOf(EmployeeRole.TECHNICIAN) }
        var canBills by remember { mutableStateOf(true) }
        var canPay by remember { mutableStateOf(true) }
        var canInv by remember { mutableStateOf(false) }
        var canReports by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddStaffDialog = false },
            title = { Text("Add Restricted Employee") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = empName, onValueChange = { empName = it }, label = { Text("Staff Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = empPhone, onValueChange = { empPhone = it.filter { c -> c.isDigit() } }, label = { Text("Mobile") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EmployeeRole.entries.forEach { r ->
                            FilterChip(selected = empRole == r, onClick = { empRole = r }, label = { Text(r.wireValue) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Create Bills"); Switch(checked = canBills, onCheckedChange = { canBills = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Record Payments"); Switch(checked = canPay, onCheckedChange = { canPay = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Manage Inventory"); Switch(checked = canInv, onCheckedChange = { canInv = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("View Profit Reports"); Switch(checked = canReports, onCheckedChange = { canReports = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (empName.isNotBlank() && empPhone.length >= 6) {
                        showAddStaffDialog = false
                        onSaveEmployee(
                            Employee(
                                name = empName,
                                phone = empPhone,
                                role = empRole.wireValue,
                                active = true,
                                canCreateBills = canBills,
                                canRecordPayments = canPay,
                                canManageInventory = canInv,
                                canViewFinancialReports = canReports,
                                canSoftDelete = false
                            )
                        )
                    }
                }) { Text("Save Staff") }
            },
            dismissButton = {
                TextButton(onClick = { showAddStaffDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPinUnlockDialog) {
        var pinInput by remember { mutableStateOf("") }
        var pinErr by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinUnlockDialog = false },
            title = { Text("Unlock Owner Mode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (profile.ownerPinHash.isBlank()) "No Owner PIN set yet. Tap Unlock to restore owner access."
                        else "Enter your 4-digit Owner PIN to exit restricted staff mode."
                    )
                    if (profile.ownerPinHash.isNotBlank()) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(4); pinErr = null },
                            label = { Text("4-Digit PIN") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (pinErr != null) Text(pinErr!!, color = StatusUnpaidRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (onExitStaffMode(pinInput)) {
                        showPinUnlockDialog = false
                    } else {
                        pinErr = "Incorrect PIN"
                    }
                }) { Text("Unlock") }
            },
            dismissButton = {
                TextButton(onClick = { showPinUnlockDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Secure Logout?") },
            text = { Text("Your data remains safely stored in Cloud Firestore and will restore automatically whenever you log back in.") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusUnpaidRed)
                ) { Text(strings.logout) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
