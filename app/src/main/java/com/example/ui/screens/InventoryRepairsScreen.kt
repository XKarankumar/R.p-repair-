package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Customer
import com.example.data.model.MovementType
import com.example.data.model.Product
import com.example.data.model.ProductCategories
import com.example.data.model.RepairJob
import com.example.data.model.RepairStatus
import com.example.data.model.StockMovement
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RepairStatusBadge
import com.example.ui.theme.BrandRoyalBlue
import com.example.ui.theme.BrandSkyLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusPaidGreen
import com.example.ui.theme.StatusPartialAmber
import com.example.ui.theme.StatusUnpaidRed
import com.example.util.LocalAppStrings
import com.example.util.formatDateTime
import com.example.util.formatInr

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InventoryRepairsScreen(
    products: List<Product>,
    stockMovements: List<StockMovement>,
    repairs: List<RepairJob>,
    customers: List<Customer>,
    canManageInventory: Boolean,
    canSoftDelete: Boolean,
    initialTab: Int = 0,
    onSaveProduct: (Product) -> Unit,
    onAdjustStock: (productId: String, delta: Long, type: MovementType, note: String) -> Unit,
    onSoftDeleteProduct: (Product) -> Unit,
    onLoadStandardCatalog: () -> Unit,
    onSaveRepairJob: (
        existingId: String?,
        customer: Customer,
        brand: String,
        model: String,
        problem: String,
        service: String,
        estCost: Double,
        advance: Double,
        status: RepairStatus,
        notes: String
    ) -> Unit,
    onCreateCustomerForRepair: (
        name: String, phone: String, address: String, mohalla: String, city: String,
        onReady: (Customer) -> Unit
    ) -> Unit,
    onUpdateRepairStatus: (RepairJob, RepairStatus) -> Unit,
    onConvertRepairToBill: (RepairJob) -> Unit,
    onSoftDeleteRepair: (RepairJob) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0=Inventory, 1=Repairs

    var showProductDialog by remember { mutableStateOf<Product?>(null) }
    var showNewProductDialog by remember { mutableStateOf(false) }
    var stockAdjustProduct by remember { mutableStateOf<Product?>(null) }

    var showRepairDialog by remember { mutableStateOf(false) }
    var editingRepair by remember { mutableStateOf<RepairJob?>(null) }
    var repairStatusFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Active, 2=Ready, 3=Delivered

    val activeProducts = remember(products) { products.filter { !it.deleted } }
    val activeRepairs = remember(repairs, repairStatusFilter) {
        repairs.filter { !it.deleted }.filter { r ->
            when (repairStatusFilter) {
                1 -> r.statusEnum == RepairStatus.RECEIVED || r.statusEnum == RepairStatus.IN_PROGRESS
                2 -> r.statusEnum == RepairStatus.READY
                3 -> r.statusEnum == RepairStatus.DELIVERED
                else -> true
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (selectedTab == 0 && canManageInventory) {
                FloatingActionButton(
                    onClick = { showNewProductDialog = true },
                    containerColor = BrandRoyalBlue,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_product_fab")
                ) {
                    Icon(Icons.Default.AddBox, contentDescription = "Add Product")
                }
            } else if (selectedTab == 1) {
                FloatingActionButton(
                    onClick = { editingRepair = null; showRepairDialog = true },
                    containerColor = BrandRoyalBlue,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_repair_fab")
                ) {
                    Icon(Icons.Default.Build, contentDescription = strings.newRepair)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("${strings.inventory} (${activeProducts.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("${strings.repairs} (${repairs.count { !it.deleted }})") }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 84.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (canManageInventory) {
                        item {
                            OutlinedButton(
                                onClick = onLoadStandardCatalog,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("load_catalog_button")
                            ) {
                                Icon(Icons.Default.LibraryAdd, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Load Standard Mobile Repair & Accessory Catalog")
                            }
                        }
                    }

                    if (activeProducts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Inventory2,
                                title = "Inventory is empty",
                                subtitle = "Add your products or load the standard 12-item mobile shop catalog above.",
                                actionLabel = if (canManageInventory) "Add Product" else null,
                                onAction = if (canManageInventory) { { showNewProductDialog = true } } else null
                            )
                        }
                    } else {
                        items(activeProducts, key = { it.id }) { product ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    1.dp,
                                    if (product.lowStockAlert) StatusPartialAmber else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(product.name, fontWeight = FontWeight.Bold)
                                            Text(
                                                product.category,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (product.lowStockAlert) {
                                            Surface(color = Color(0xFFFEF3C7), shape = RoundedCornerShape(8.dp)) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = StatusPartialAmber, modifier = Modifier.size(14.dp))
                                                    Text(strings.lowStock, style = MaterialTheme.typography.labelSmall, color = Color(0xFF92400E))
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Buy: ${formatInr(product.purchasePrice)}  ·  Sell: ${formatInr(product.sellingPrice)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                        Text(
                                            "Profit: ${formatInr(product.unitProfit)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = StatusPaidGreen
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            if (product.trackStock) "Available Stock: ${product.stockQuantity}" else "Service Item (No Stock Limit)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = BrandRoyalBlue
                                        )
                                        if (canManageInventory) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (product.trackStock) {
                                                    FilledTonalButton(
                                                        onClick = { stockAdjustProduct = product },
                                                        modifier = Modifier.height(36.dp)
                                                    ) {
                                                        Text("In / Out", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                                IconButton(onClick = { showProductDialog = product }) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit Product")
                                                }
                                                if (canSoftDelete) {
                                                    IconButton(onClick = { onSoftDeleteProduct(product) }) {
                                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Product", tint = StatusUnpaidRed)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (stockMovements.isNotEmpty()) {
                            item {
                                Text(
                                    "Recent Stock Movements",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BrandRoyalBlue,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            items(stockMovements.take(10), key = { it.id }) { mov ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${mov.productName} · ${mov.movementType}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                            if (mov.note.isNotBlank()) {
                                                Text(mov.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Text(
                                            "${if (mov.quantityChange >= 0) "+" else ""}${mov.quantityChange} (Bal ${mov.balanceAfter})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = if (mov.quantityChange >= 0) StatusPaidGreen else StatusUnpaidRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(selected = repairStatusFilter == 0, onClick = { repairStatusFilter = 0 }, label = { Text("All") })
                        FilterChip(selected = repairStatusFilter == 1, onClick = { repairStatusFilter = 1 }, label = { Text("Active") })
                        FilterChip(selected = repairStatusFilter == 2, onClick = { repairStatusFilter = 2 }, label = { Text("Ready") })
                        FilterChip(selected = repairStatusFilter == 3, onClick = { repairStatusFilter = 3 }, label = { Text("Delivered") })
                    }

                    if (activeRepairs.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                icon = Icons.Default.Build,
                                title = "No repair jobs",
                                subtitle = "Log customer phone brand/model, issue, estimate & advance payment.",
                                actionLabel = strings.newRepair,
                                onAction = { editingRepair = null; showRepairDialog = true }
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 84.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(activeRepairs, key = { it.id }) { job ->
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
                                                Text("${job.jobNumber} · ${job.phoneBrand} ${job.phoneModel}", fontWeight = FontWeight.Bold)
                                                Text("${job.customerName} (${job.customerPhone})", style = MaterialTheme.typography.bodySmall)
                                            }
                                            RepairStatusBadge(job.statusEnum)
                                        }
                                        Text("${job.repairService}: ${job.problemDescription}", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "Est: ${formatInr(job.estimatedCost)} | Adv: ${formatInr(job.advancePayment)} | Rem: ${formatInr(job.remainingPayment)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                        Text(formatDateTime(job.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                        // Status workflow chips
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            RepairStatus.entries.forEach { st ->
                                                FilterChip(
                                                    selected = job.statusEnum == st,
                                                    onClick = {
                                                        if (job.statusEnum != st) onUpdateRepairStatus(job, st)
                                                    },
                                                    label = { Text(st.wireValue.replace('_', ' '), style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilledTonalButton(
                                                onClick = { onConvertRepairToBill(job) },
                                                modifier = Modifier.height(36.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Make Bill", style = MaterialTheme.typography.labelMedium)
                                            }
                                            OutlinedButton(
                                                onClick = { editingRepair = job; showRepairDialog = true },
                                                modifier = Modifier.height(36.dp)
                                            ) {
                                                Text("Edit", style = MaterialTheme.typography.labelMedium)
                                            }
                                            if (canSoftDelete) {
                                                IconButton(onClick = { onSoftDeleteRepair(job) }) {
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
        }
    }

    if (showNewProductDialog || showProductDialog != null) {
        ProductEditorDialog(
            initialProduct = showProductDialog,
            onDismiss = { showNewProductDialog = false; showProductDialog = null },
            onSave = { prod ->
                showNewProductDialog = false
                showProductDialog = null
                onSaveProduct(prod)
            }
        )
    }

    if (stockAdjustProduct != null) {
        StockAdjustDialog(
            product = stockAdjustProduct!!,
            onDismiss = { stockAdjustProduct = null },
            onApply = { delta, type, note ->
                val target = stockAdjustProduct!!
                stockAdjustProduct = null
                onAdjustStock(target.id, delta, type, note)
            }
        )
    }

    if (showRepairDialog) {
        RepairJobDialog(
            initialJob = editingRepair,
            customers = customers.filter { !it.deleted },
            onDismiss = { showRepairDialog = false; editingRepair = null },
            onSaveWithCustomer = { cust, brand, model, problem, service, est, adv, status, notes ->
                showRepairDialog = false
                val editId = editingRepair?.id
                editingRepair = null
                onSaveRepairJob(editId, cust, brand, model, problem, service, est, adv, status, notes)
            },
            onCreateNewCustomerAndSave = { name, phone, addr, mohalla, city, brand, model, problem, service, est, adv, status, notes ->
                showRepairDialog = false
                val editId = editingRepair?.id
                editingRepair = null
                onCreateCustomerForRepair(name, phone, addr, mohalla, city) { cust ->
                    onSaveRepairJob(editId, cust, brand, model, problem, service, est, adv, status, notes)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorDialog(
    initialProduct: Product?,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var name by remember { mutableStateOf(initialProduct?.name ?: "") }
    var category by remember { mutableStateOf(initialProduct?.category ?: ProductCategories.ALL.first()) }
    var catExpanded by remember { mutableStateOf(false) }
    var buyText by remember { mutableStateOf(initialProduct?.purchasePrice?.toInt()?.toString() ?: "0") }
    var sellText by remember { mutableStateOf(initialProduct?.sellingPrice?.toInt()?.toString() ?: "0") }
    var stockText by remember { mutableStateOf(initialProduct?.stockQuantity?.toString() ?: "0") }
    var lowText by remember { mutableStateOf(initialProduct?.lowStockThreshold?.toString() ?: "5") }
    var trackStock by remember { mutableStateOf(initialProduct?.trackStock ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialProduct == null) "Add Product / Service" else "Edit Product") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Product / Service Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = !catExpanded }
                ) {
                    OutlinedTextField(
                        value = category,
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
                                onClick = { category = cat; catExpanded = false }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = buyText,
                        onValueChange = { buyText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Purchase ₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sellText,
                        onValueChange = { sellText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Selling ₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Track Stock Quantity")
                    Switch(checked = trackStock, onCheckedChange = { trackStock = it })
                }
                if (trackStock) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stockText,
                            onValueChange = { stockText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Available Qty") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lowText,
                            onValueChange = { lowText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Low Stock Alert") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = StatusUnpaidRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.trim().isEmpty()) {
                    errorMsg = "Product name is required"
                    return@Button
                }
                onSave(
                    (initialProduct ?: Product()).copy(
                        name = name.trim(),
                        category = category,
                        purchasePrice = buyText.toDoubleOrNull() ?: 0.0,
                        sellingPrice = sellText.toDoubleOrNull() ?: 0.0,
                        stockQuantity = if (trackStock) (stockText.toLongOrNull() ?: 0L) else 0L,
                        lowStockThreshold = if (trackStock) (lowText.toLongOrNull() ?: 5L) else 0L,
                        trackStock = trackStock
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun StockAdjustDialog(
    product: Product,
    onDismiss: () -> Unit,
    onApply: (delta: Long, type: MovementType, note: String) -> Unit
) {
    var isStockIn by remember { mutableStateOf(true) }
    var qtyText by remember { mutableStateOf("1") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Stock In / Out · ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Current Available: ${product.stockQuantity}", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isStockIn,
                        onClick = { isStockIn = true },
                        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Stock In (+)") }
                    )
                    FilterChip(
                        selected = !isStockIn,
                        onClick = { isStockIn = false },
                        leadingIcon = { Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Stock Out (-)") }
                    )
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Quantity") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Reason / Supplier Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val qty = (qtyText.toLongOrNull() ?: 0L).coerceAtLeast(1L)
                val delta = if (isStockIn) qty else -qty
                val type = if (isStockIn) MovementType.STOCK_IN else MovementType.STOCK_OUT
                onApply(delta, type, note.ifBlank { if (isStockIn) "Manual Stock In" else "Manual Stock Out" })
            }) { Text("Update Stock") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RepairJobDialog(
    initialJob: RepairJob?,
    customers: List<Customer>,
    preselectedCustomer: Customer? = null,
    onDismiss: () -> Unit,
    onSaveWithCustomer: (
        customer: Customer,
        brand: String, model: String, problem: String, service: String,
        estCost: Double, advance: Double, status: RepairStatus, notes: String
    ) -> Unit,
    onCreateNewCustomerAndSave: (
        name: String, phone: String, address: String, mohalla: String, city: String,
        brand: String, model: String, problem: String, service: String,
        estCost: Double, advance: Double, status: RepairStatus, notes: String
    ) -> Unit
) {
    var useExisting by remember { mutableStateOf(initialJob != null || preselectedCustomer != null || customers.isNotEmpty()) }
    var selectedCustomer by remember {
        mutableStateOf(
            preselectedCustomer ?: customers.firstOrNull { it.id == initialJob?.customerId }
        )
    }
    var custName by remember { mutableStateOf(initialJob?.customerName ?: "") }
    var custPhone by remember { mutableStateOf(initialJob?.customerPhone ?: "") }
    var custMohalla by remember { mutableStateOf("") }

    var brand by remember { mutableStateOf(initialJob?.phoneBrand ?: "") }
    var model by remember { mutableStateOf(initialJob?.phoneModel ?: "") }
    var problem by remember { mutableStateOf(initialJob?.problemDescription ?: "") }
    var service by remember { mutableStateOf(initialJob?.repairService ?: "Mobile Repairing") }
    var estText by remember { mutableStateOf(initialJob?.estimatedCost?.toInt()?.toString() ?: "0") }
    var advText by remember { mutableStateOf(initialJob?.advancePayment?.toInt()?.toString() ?: "0") }
    var status by remember { mutableStateOf(initialJob?.statusEnum ?: RepairStatus.RECEIVED) }
    var notes by remember { mutableStateOf(initialJob?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialJob == null) "New Repair Job" else "Edit ${initialJob.jobNumber}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (initialJob == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !useExisting, onClick = { useExisting = false }, label = { Text("New Customer") })
                        FilterChip(selected = useExisting, onClick = { useExisting = true }, label = { Text("Existing") })
                    }
                    if (useExisting) {
                        customers.take(5).forEach { c ->
                            Surface(
                                color = if (selectedCustomer?.id == c.id) BrandSkyLight else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedCustomer = c }
                            ) {
                                Text("${c.name} (${c.phone})", modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = custName,
                            onValueChange = { custName = it },
                            label = { Text("Customer Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = custPhone,
                            onValueChange = { custPhone = it.filter { ch -> ch.isDigit() || ch == '+' } },
                            label = { Text("Mobile Number *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = custMohalla,
                            onValueChange = { custMohalla = it },
                            label = { Text("Mohalla (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it; errorMsg = null },
                        label = { Text("Phone Brand *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it; errorMsg = null },
                        label = { Text("Model *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = service,
                    onValueChange = { service = it },
                    label = { Text("Repair Service") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = problem,
                    onValueChange = { problem = it; errorMsg = null },
                    label = { Text("Problem Description *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = estText,
                        onValueChange = { estText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Est. Cost ₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = advText,
                        onValueChange = { advText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Advance ₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RepairStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.wireValue.replace('_', ' '), style = MaterialTheme.typography.labelSmall) }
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
                if (errorMsg != null) {
                    Text(errorMsg!!, color = StatusUnpaidRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (brand.trim().isEmpty() || model.trim().isEmpty() || problem.trim().isEmpty()) {
                    errorMsg = "Brand, model, and problem description are required"
                    return@Button
                }
                val est = estText.toDoubleOrNull() ?: 0.0
                val adv = advText.toDoubleOrNull() ?: 0.0
                if (initialJob != null) {
                    val cust = selectedCustomer ?: Customer(
                        id = initialJob.customerId,
                        name = initialJob.customerName,
                        phone = initialJob.customerPhone
                    )
                    onSaveWithCustomer(cust, brand, model, problem, service, est, adv, status, notes)
                } else if (useExisting) {
                    val cust = selectedCustomer
                    if (cust == null) {
                        errorMsg = "Select a customer or switch to New Customer"
                        return@Button
                    }
                    onSaveWithCustomer(cust, brand, model, problem, service, est, adv, status, notes)
                } else {
                    if (custName.trim().isEmpty() || custPhone.filter { it.isDigit() }.length < 6) {
                        errorMsg = "Customer name and valid mobile required"
                        return@Button
                    }
                    onCreateNewCustomerAndSave(
                        custName, custPhone, "", custMohalla, "",
                        brand, model, problem, service, est, adv, status, notes
                    )
                }
            }) { Text("Save Job") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
