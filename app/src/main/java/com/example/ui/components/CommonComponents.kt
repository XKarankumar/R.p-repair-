package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.Customer
import com.example.data.model.Employee
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.RepairStatus
import com.example.data.model.SmsChannel
import com.example.data.model.SmsDeliveryStatus
import com.example.ui.theme.BrandRoyalBlue
import com.example.ui.theme.BrandSkyBlue
import com.example.ui.theme.BrandSkyLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidGreen
import com.example.ui.theme.StatusPartialAmber
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusUnpaidBg
import com.example.ui.theme.StatusUnpaidRed
import com.example.util.LocalAppStrings
import com.example.util.SmsDraft
import com.example.util.SmsHelper
import com.example.util.formatInr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopTopBar(
    shopName: String,
    isOnline: Boolean,
    activeStaff: Employee?,
    isHindi: Boolean,
    onToggleLanguage: () -> Unit,
    onOpenStaffUnlock: () -> Unit
) {
    val strings = LocalAppStrings.current
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = BrandRoyalBlue,
            titleContentColor = Color.White,
            actionIconContentColor = Color.White
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_rp_logo_fg_1796233943474),
                    contentDescription = stringResource(R.string.cd_shop_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column {
                    Text(
                        text = shopName.ifBlank { strings.appTitle },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = if (isOnline) Color(0xFFA7F3D0) else Color(0xFFFDE68A),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isOnline) strings.cloudSynced else strings.offlinePendingSync,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOnline) Color(0xFFD1FAE5) else Color(0xFFFEF3C7)
                        )
                    }
                }
            }
        },
        actions = {
            if (activeStaff != null) {
                Surface(
                    color = StatusPartialAmber,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .clickable { onOpenStaffUnlock() }
                ) {
                    Text(
                        text = activeStaff.name.take(10),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            IconButton(
                onClick = onToggleLanguage,
                modifier = Modifier.testTag("toggle_language_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Translate,
                    contentDescription = if (isHindi) "Switch to English" else "हिन्दी में बदलें"
                )
            }
        }
    )
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable { onClick() } else Modifier
        ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PaymentStatusBadge(status: PaymentStatus) {
    val strings = LocalAppStrings.current
    val (bg, fg, label) = when (status) {
        PaymentStatus.FULLY_PAID -> Triple(StatusPaidBg, StatusPaidGreen, strings.fullyPaid)
        PaymentStatus.PARTIAL_PAID -> Triple(StatusPartialBg, StatusPartialAmber, strings.partialPaid)
        PaymentStatus.UNPAID -> Triple(StatusUnpaidBg, StatusUnpaidRed, strings.unpaid)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RepairStatusBadge(status: RepairStatus) {
    val strings = LocalAppStrings.current
    val (bg, fg, label) = when (status) {
        RepairStatus.RECEIVED -> Triple(BrandSkyLight, BrandRoyalBlue, strings.received)
        RepairStatus.IN_PROGRESS -> Triple(StatusPartialBg, StatusPartialAmber, strings.inProgress)
        RepairStatus.READY -> Triple(StatusPaidBg, StatusPaidGreen, strings.ready)
        RepairStatus.DELIVERED -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            strings.delivered
        )
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(BrandSkyLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = BrandRoyalBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun SmsPreviewDialog(
    draft: SmsDraft,
    defaultLanguage: String,
    onDismiss: () -> Unit,
    onLogSms: (language: String, message: String, channel: SmsChannel, status: SmsDeliveryStatus, note: String) -> Unit
) {
    val context = LocalContext.current
    var selectedLang by remember(draft) { mutableStateOf(if (defaultLanguage == "en") "en" else "hi") }
    var editableBody by remember(draft, selectedLang) {
        mutableStateOf(if (selectedLang == "en") draft.englishMessage else draft.hindiMessage)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Sms, contentDescription = null, tint = BrandRoyalBlue) },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Customer SMS Preview")
                Text(
                    text = "${draft.customerName} (${draft.customerPhone})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedLang == "hi",
                        onClick = {
                            selectedLang = "hi"
                            editableBody = draft.hindiMessage
                        },
                        label = { Text("हिन्दी SMS") }
                    )
                    FilterChip(
                        selected = selectedLang == "en",
                        onClick = {
                            selectedLang = "en"
                            editableBody = draft.englishMessage
                        },
                        label = { Text("English SMS") }
                    )
                }

                OutlinedTextField(
                    value = editableBody,
                    onValueChange = { editableBody = it },
                    label = { Text("SMS Message") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    color = BrandSkyLight.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = BrandRoyalBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Opens your device SMS app (no invasive SMS permission needed). Standard carrier SMS charges apply. Delivery confirmation requires manual check or a gateway API.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = {
                        val launched = SmsHelper.openDeviceSmsApp(
                            context,
                            draft.customerPhone,
                            editableBody
                        )
                        if (launched) {
                            onLogSms(
                                selectedLang,
                                editableBody,
                                SmsChannel.SMS_APP,
                                SmsDeliveryStatus.HANDED_TO_SMS_APP,
                                "Opened in Android SMS app; awaiting carrier send"
                            )
                        } else {
                            onLogSms(
                                selectedLang,
                                editableBody,
                                SmsChannel.SMS_APP,
                                SmsDeliveryStatus.FAILED,
                                "No SMS app found on device"
                            )
                        }
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_sms_app_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Send via SMS App")
                }
                OutlinedButton(
                    onClick = {
                        SmsHelper.shareTextToWhatsAppOrApps(context, draft.customerPhone, editableBody)
                        onLogSms(
                            selectedLang,
                            editableBody,
                            SmsChannel.SMS_APP,
                            SmsDeliveryStatus.HANDED_TO_SMS_APP,
                            "Shared via WhatsApp / Messaging chooser"
                        )
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Share via WhatsApp / Apps")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onLogSms(
                    selectedLang,
                    editableBody,
                    SmsChannel.SMS_APP,
                    SmsDeliveryStatus.DRAFTED,
                    "Saved as draft without sending"
                )
                onDismiss()
            }) {
                Text("Save Draft Only")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReceivePaymentDialog(
    bill: Bill,
    onDismiss: () -> Unit,
    onConfirmPayment: (amount: Double, method: PaymentMethod, note: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var amountText by remember(bill.id) {
        mutableStateOf(
            if (bill.remainingAmount > 0.0) bill.remainingAmount.toInt().toString() else ""
        )
    }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.recordPayment} · ${bill.billNumber}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = BrandSkyLight.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(bill.customerName, fontWeight = FontWeight.Bold)
                        Text(
                            "Total: ${formatInr(bill.totalAmount)}  ·  Paid: ${formatInr(bill.paidAmount)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Remaining Due: ${formatInr(bill.remainingAmount)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = StatusUnpaidRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter { ch -> ch.isDigit() || ch == '.' }
                        errorText = null
                    },
                    label = { Text("Payment Amount (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_amount_input")
                )

                // Quick partial/full chips
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val half = (bill.remainingAmount / 2.0).toInt().coerceAtLeast(1)
                    FilterChip(
                        selected = false,
                        onClick = { amountText = half.toString() },
                        label = { Text("Half (₹$half)") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { amountText = bill.remainingAmount.toInt().toString() },
                        label = { Text("Full (${formatInr(bill.remainingAmount)})") }
                    )
                }

                Text("Payment Mode", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.wireValue.replace('_', ' ')) }
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = StatusUnpaidRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        errorText = "Enter a valid amount greater than ₹0"
                        return@Button
                    }
                    onConfirmPayment(amt, method, note)
                },
                modifier = Modifier.testTag("confirm_payment_button")
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun NewOrEditCustomerDialog(
    initialCustomer: Customer? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, address: String, mohalla: String, city: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initialCustomer?.name ?: "") }
    var phone by remember { mutableStateOf(initialCustomer?.phone ?: "") }
    var address by remember { mutableStateOf(initialCustomer?.address ?: "") }
    var mohalla by remember { mutableStateOf(initialCustomer?.mohalla ?: "") }
    var city by remember { mutableStateOf(initialCustomer?.city ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.PersonAdd, contentDescription = null, tint = BrandRoyalBlue) },
        title = {
            Text(if (initialCustomer == null) strings.addCustomer else "Edit Customer")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("${strings.customerName} *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }; errorMsg = null },
                    label = { Text("${strings.mobileNumber} *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_phone_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.addressOptional) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mohalla,
                    onValueChange = { mohalla = it },
                    label = { Text(strings.mohalla) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text(strings.cityOptional) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = StatusUnpaidRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        errorMsg = "Customer name is required"
                        return@Button
                    }
                    if (phone.filter { it.isDigit() }.length < 6) {
                        errorMsg = "Enter a valid mobile number"
                        return@Button
                    }
                    onSave(name, phone, address, mohalla, city)
                },
                modifier = Modifier.testTag("save_customer_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
