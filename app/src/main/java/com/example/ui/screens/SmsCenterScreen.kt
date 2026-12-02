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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.SmsLog
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.BrandRoyalBlue
import com.example.ui.theme.BrandSkyLight
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPaidGreen
import com.example.ui.theme.StatusPartialAmber
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusUnpaidBg
import com.example.ui.theme.StatusUnpaidRed
import com.example.util.LocalAppStrings
import com.example.util.SmsHelper
import com.example.util.formatDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsCenterScreen(
    smsLogs: List<SmsLog>,
    onBack: () -> Unit,
    onUpdateStatus: (smsId: String, status: SmsDeliveryStatus, note: String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val strings = LocalAppStrings.current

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
            title = { Text(strings.smsCenter) }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    color = BrandSkyLight.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = BrandRoyalBlue)
                        Text(
                            text = "SMS alerts open in your device SMS app (or WhatsApp) with zero dangerous permissions. Standard carrier SMS charges apply. Never assumes carrier delivery unless you confirm below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (smsLogs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Sms,
                        title = "No SMS messages logged yet",
                        subtitle = "Create a bill or record a payment to automatically preview and send Hindi/English SMS alerts."
                    )
                }
            } else {
                items(smsLogs, key = { it.id }) { log ->
                    val status = SmsDeliveryStatus.fromWire(log.deliveryStatus)
                    val (badgeBg, badgeFg) = when (status) {
                        SmsDeliveryStatus.DELIVERED, SmsDeliveryStatus.SENT -> StatusPaidBg to StatusPaidGreen
                        SmsDeliveryStatus.FAILED -> StatusUnpaidBg to StatusUnpaidRed
                        SmsDeliveryStatus.HANDED_TO_SMS_APP -> BrandSkyLight to BrandRoyalBlue
                        SmsDeliveryStatus.DRAFTED -> StatusPartialBg to StatusPartialAmber
                    }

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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${log.customerName} (${log.customerPhone})", fontWeight = FontWeight.Bold)
                                    Text(
                                        "${log.smsType} · ${log.language.uppercase()} · ${formatDateTime(log.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = status.wireValue.replace('_', ' '),
                                        color = badgeFg,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(log.messageBody, style = MaterialTheme.typography.bodySmall)

                            if (log.statusNote.isNotBlank()) {
                                Text(
                                    log.statusNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        val ok = SmsHelper.openDeviceSmsApp(context, log.customerPhone, log.messageBody)
                                        onUpdateStatus(
                                            log.id,
                                            if (ok) SmsDeliveryStatus.HANDED_TO_SMS_APP else SmsDeliveryStatus.FAILED,
                                            if (ok) "Resent to device SMS app" else "Could not open SMS app"
                                        )
                                    },
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Resend")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onUpdateStatus(log.id, SmsDeliveryStatus.SENT, "Confirmed sent by shop owner")
                                    },
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Mark Sent")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
