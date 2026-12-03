package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.firestore.ShopRepository
import com.example.data.firestore.UiState
import com.example.data.model.Bill
import com.example.data.model.Customer
import com.example.data.model.RepairJob
import com.example.data.model.ShopProfile
import com.example.ui.components.ReceivePaymentDialog
import com.example.ui.components.ShopTopBar
import com.example.ui.components.SmsPreviewDialog
import com.example.ui.screens.BillPdfActionDialog
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.CreateBillDialog
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InventoryRepairsScreen
import com.example.ui.screens.LedgerReportsScreen
import com.example.ui.screens.RepairJobDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmsCenterScreen
import com.example.ui.theme.BrandRoyalBlue
import com.example.ui.theme.BrandRoyalBlueDark
import com.example.ui.theme.RPPhoneRepairTheme
import com.example.util.LocalAppStrings
import com.example.util.NetworkMonitor
import com.example.util.SmsHelper
import com.example.util.stringsForLanguage
import com.example.viewmodel.ShopViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

object ShopRoutes {
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_CUSTOMERS = "customers"
    const val ROUTE_BILLING = "billing"
    const val ROUTE_INVENTORY = "inventory"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_CUSTOMER_DETAIL = "customer_detail/{customerId}"
    const val ROUTE_LEDGER_REPORTS = "ledger_reports"
    const val ROUTE_SMS_CENTER = "sms_center"

    fun customerDetail(customerId: String) = "customer_detail/$customerId"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RPPhoneRepairTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    var showSplash by remember { mutableStateOf(true) }
    var ownerPhoneDraft by remember { mutableStateOf("") }
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        delay(850L)
        showSplash = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                ownerPhoneDraft = ownerPhoneDraft,
                onOwnerPhoneChange = { ownerPhoneDraft = it },
                onAuthSuccess = { /* Reactive authStateFlow updates automatically */ }
            )
        } else {
            val uid = user.uid
            val resolvedPhone = (user.phoneNumber ?: "").ifBlank { ownerPhoneDraft }
            key(uid) {
                ShopMainApp(
                    currentUserId = uid,
                    defaultPhone = resolvedPhone,
                    defaultOwnerName = user.displayName ?: ""
                )
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            BrandSplashOverlay()
        }
    }
}

@Composable
private fun BrandSplashOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(BrandRoyalBlueDark, BrandRoyalBlue))
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_rp_logo_fg_1796233943474),
                contentDescription = stringResource(R.string.cd_shop_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(26.dp))
            )
            Text(
                text = "R.P Phone Repair",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Smart Shop Management & Cloud Ledger",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun ShopMainApp(
    currentUserId: String,
    defaultPhone: String,
    defaultOwnerName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: ShopViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repository = ShopRepository(app)
                val monitor = NetworkMonitor(app)
                ShopViewModel(
                    repository = repository,
                    networkMonitor = monitor,
                    currentUserId = currentUserId,
                    defaultPhone = defaultPhone,
                    defaultOwnerName = defaultOwnerName
                )
            }
        }
    )

    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val customersUi by viewModel.customersState.collectAsStateWithLifecycle()
    val productsUi by viewModel.productsState.collectAsStateWithLifecycle()
    val movementsUi by viewModel.stockMovementsState.collectAsStateWithLifecycle()
    val billsUi by viewModel.billsState.collectAsStateWithLifecycle()
    val paymentsUi by viewModel.paymentsState.collectAsStateWithLifecycle()
    val repairsUi by viewModel.repairsState.collectAsStateWithLifecycle()
    val smsLogsUi by viewModel.smsLogsState.collectAsStateWithLifecycle()
    val employeesUi by viewModel.employeesState.collectAsStateWithLifecycle()

    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.globalSearchResults.collectAsStateWithLifecycle()
    val activeStaff by viewModel.activeStaff.collectAsStateWithLifecycle()
    val pendingSmsDraft by viewModel.pendingSmsDraft.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data
        ?: ShopProfile(id = currentUserId, userId = currentUserId)
    val customers = (customersUi as? UiState.Success)?.data ?: emptyList()
    val products = (productsUi as? UiState.Success)?.data ?: emptyList()
    val movements = (movementsUi as? UiState.Success)?.data ?: emptyList()
    val bills = (billsUi as? UiState.Success)?.data ?: emptyList()
    val payments = (paymentsUi as? UiState.Success)?.data ?: emptyList()
    val repairs = (repairsUi as? UiState.Success)?.data ?: emptyList()
    val smsLogs = (smsLogsUi as? UiState.Success)?.data ?: emptyList()
    val employees = (employeesUi as? UiState.Success)?.data ?: emptyList()

    val strings = remember(profile.language) { stringsForLanguage(profile.language) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Surface Firestore stream errors via snackbar if any
    LaunchedEffect(customersUi, billsUi, repairsUi) {
        listOf(customersUi, billsUi, repairsUi).forEach { state ->
            if (state is UiState.Error) {
                snackbarHostState.showSnackbar(state.message)
            }
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Modal state holders
    var showCreateBillDialog by remember { mutableStateOf(false) }
    var billPreselectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var billPrefillNote by remember { mutableStateOf("") }
    var billPrefillAmount by remember { mutableStateOf<Double?>(null) }

    var showNewRepairDialog by remember { mutableStateOf(false) }
    var repairPreselectedCustomer by remember { mutableStateOf<Customer?>(null) }

    var payingBill by remember { mutableStateOf<Bill?>(null) }
    var pdfBill by remember { mutableStateOf<Bill?>(null) }
    var inventoryInitialTab by remember { mutableIntStateOf(0) }

    val canCreateBills = activeStaff?.canCreateBills ?: true
    val canRecordPayments = activeStaff?.canRecordPayments ?: true
    val canManageInventory = activeStaff?.canManageInventory ?: true
    val canViewReports = activeStaff?.canViewFinancialReports ?: true
    val canSoftDelete = activeStaff?.canSoftDelete ?: true

    val navTabs = remember(strings) {
        listOf(
            BottomNavTab(ShopRoutes.ROUTE_DASHBOARD, strings.navDashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
            BottomNavTab(ShopRoutes.ROUTE_CUSTOMERS, strings.navCustomers, Icons.Filled.Group, Icons.Outlined.Group, "nav_customers"),
            BottomNavTab(ShopRoutes.ROUTE_BILLING, strings.navBilling, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_billing"),
            BottomNavTab(ShopRoutes.ROUTE_INVENTORY, strings.navInventory, Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_inventory"),
            BottomNavTab(ShopRoutes.ROUTE_SETTINGS, strings.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }
    val topLevelRoutes = remember(navTabs) { navTabs.map { it.route }.toSet() }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    if (currentRoute in topLevelRoutes || currentRoute == null) {
                        ShopTopBar(
                            shopName = profile.shopName,
                            isOnline = isOnline,
                            activeStaff = activeStaff,
                            isHindi = profile.language == "hi",
                            onToggleLanguage = {
                                val nextLang = if (profile.language == "hi") "en" else "hi"
                                viewModel.updateShopProfile(profile.copy(language = nextLang))
                            },
                            onOpenStaffUnlock = {
                                navController.navigate(ShopRoutes.ROUTE_SETTINGS) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    if (!useRail && (currentRoute in topLevelRoutes || currentRoute == null)) {
                        NavigationBar {
                            navTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(ShopRoutes.ROUTE_DASHBOARD) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && (currentRoute in topLevelRoutes || currentRoute == null)) {
                        NavigationRail {
                            navTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(ShopRoutes.ROUTE_DASHBOARD) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) }
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ShopRoutes.ROUTE_DASHBOARD,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(ShopRoutes.ROUTE_DASHBOARD) {
                            DashboardScreen(
                                metrics = metrics,
                                searchQuery = searchQuery,
                                searchResults = searchResults,
                                recentBills = bills.filter { !it.deleted },
                                onSearchChange = viewModel::updateSearchQuery,
                                onOpenNewBill = {
                                    billPreselectedCustomer = null
                                    billPrefillNote = ""
                                    billPrefillAmount = null
                                    showCreateBillDialog = true
                                },
                                onOpenNewRepair = {
                                    repairPreselectedCustomer = null
                                    showNewRepairDialog = true
                                },
                                onOpenReportsLedger = {
                                    navController.navigate(ShopRoutes.ROUTE_LEDGER_REPORTS)
                                },
                                onOpenSmsCenter = {
                                    navController.navigate(ShopRoutes.ROUTE_SMS_CENTER)
                                },
                                onOpenCustomerDetail = { custId ->
                                    navController.navigate(ShopRoutes.customerDetail(custId))
                                },
                                onReceivePayment = { bill -> payingBill = bill },
                                onOpenBillPdf = { bill -> pdfBill = bill }
                            )
                        }

                        composable(ShopRoutes.ROUTE_CUSTOMERS) {
                            CustomersScreen(
                                customers = customers,
                                onSelectCustomer = { cust ->
                                    navController.navigate(ShopRoutes.customerDetail(cust.id))
                                },
                                onCreateCustomer = { name, phone, addr, mohalla, city ->
                                    viewModel.saveCustomer(name, phone, addr, mohalla, city) { res ->
                                        res.onSuccess { match ->
                                            navController.navigate(ShopRoutes.customerDetail(match.customer.id))
                                        }
                                    }
                                }
                            )
                        }

                        composable(ShopRoutes.ROUTE_BILLING) {
                            BillingScreen(
                                bills = bills,
                                canCreateBills = canCreateBills,
                                canRecordPayments = canRecordPayments,
                                canSoftDelete = canSoftDelete,
                                onOpenNewBill = {
                                    billPreselectedCustomer = null
                                    billPrefillNote = ""
                                    billPrefillAmount = null
                                    showCreateBillDialog = true
                                },
                                onReceivePayment = { bill -> payingBill = bill },
                                onOpenPdfActions = { bill -> pdfBill = bill },
                                onResendSms = { bill ->
                                    viewModel.openSmsDraft(
                                        SmsHelper.buildBillSmsDraft(bill, profile.shopName.ifBlank { "R.P Phone Repair" })
                                    )
                                },
                                onSoftDeleteBill = { bill -> viewModel.setBillDeleted(bill.id, true) },
                                onOpenCustomer = { custId ->
                                    navController.navigate(ShopRoutes.customerDetail(custId))
                                }
                            )
                        }

                        composable(ShopRoutes.ROUTE_INVENTORY) {
                            InventoryRepairsScreen(
                                products = products,
                                stockMovements = movements,
                                repairs = repairs,
                                customers = customers,
                                canManageInventory = canManageInventory,
                                canSoftDelete = canSoftDelete,
                                initialTab = inventoryInitialTab,
                                onSaveProduct = { prod -> viewModel.saveProduct(prod) },
                                onAdjustStock = { id, delta, type, note ->
                                    viewModel.adjustStock(id, delta, type, note)
                                },
                                onSoftDeleteProduct = { prod -> viewModel.setProductDeleted(prod.id, true) },
                                onLoadStandardCatalog = { viewModel.loadStandardCatalog() },
                                onSaveRepairJob = { existingId, cust, brand, model, prob, svc, est, adv, st, notes ->
                                    viewModel.saveRepairJob(existingId, cust, brand, model, prob, svc, est, adv, st, notes)
                                },
                                onCreateCustomerForRepair = { name, phone, addr, mohalla, city, onReady ->
                                    viewModel.saveCustomer(name, phone, addr, mohalla, city) { res ->
                                        res.onSuccess { onReady(it.customer) }
                                    }
                                },
                                onUpdateRepairStatus = { job, st -> viewModel.updateRepairStatus(job, st) },
                                onConvertRepairToBill = { job ->
                                    val cust = customers.firstOrNull { it.id == job.customerId }
                                        ?: Customer(id = job.customerId, name = job.customerName, phone = job.customerPhone)
                                    billPreselectedCustomer = cust
                                    billPrefillNote = "${job.phoneBrand} ${job.phoneModel} - ${job.repairService} (${job.jobNumber})"
                                    billPrefillAmount = job.estimatedCost
                                    showCreateBillDialog = true
                                },
                                onSoftDeleteRepair = { job -> viewModel.setRepairDeleted(job.id, true) }
                            )
                        }

                        composable(ShopRoutes.ROUTE_SETTINGS) {
                            SettingsScreen(
                                profile = profile,
                                customers = customers,
                                bills = bills,
                                payments = payments,
                                repairs = repairs,
                                products = products,
                                employees = employees,
                                activeStaff = activeStaff,
                                isOnline = isOnline,
                                hashPinFn = viewModel::hashPin,
                                onSaveProfile = { updated -> viewModel.updateShopProfile(updated) },
                                onSaveEmployee = { emp -> viewModel.saveEmployee(emp) },
                                onDeleteEmployee = { id -> viewModel.deleteEmployee(id) },
                                onEnterStaffMode = { emp -> viewModel.enterStaffMode(emp) },
                                onExitStaffMode = { pin -> viewModel.exitStaffMode(pin) },
                                onExportBackupJson = { onReady -> viewModel.exportCloudBackup(onReady) },
                                onRestoreBackupJson = { json -> viewModel.restoreFromBackup(json) },
                                onRestoreCustomer = { id -> viewModel.setCustomerDeleted(id, false) },
                                onRestoreBill = { id -> viewModel.setBillDeleted(id, false) },
                                onRestoreProduct = { id -> viewModel.setProductDeleted(id, false) },
                                onRestoreRepair = { id -> viewModel.setRepairDeleted(id, false) },
                                onOpenSmsCenter = { navController.navigate(ShopRoutes.ROUTE_SMS_CENTER) },
                                onOpenReports = { navController.navigate(ShopRoutes.ROUTE_LEDGER_REPORTS) },
                                onLogout = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                },
                                onNotify = viewModel::notifyMessage
                            )
                        }

                        composable(
                            route = ShopRoutes.ROUTE_CUSTOMER_DETAIL,
                            arguments = listOf(navArgument("customerId") { type = NavType.StringType })
                        ) { entry ->
                            val custId = entry.arguments?.getString("customerId") ?: ""
                            val cust = customers.firstOrNull { it.id == custId }
                            if (cust != null) {
                                CustomerDetailScreen(
                                    customer = cust,
                                    bills = bills.filter { it.customerId == cust.id },
                                    payments = payments.filter { it.customerId == cust.id },
                                    repairs = repairs.filter { it.customerId == cust.id },
                                    smsLogs = smsLogs.filter { it.customerId == cust.id },
                                    canSoftDelete = canSoftDelete,
                                    onBack = { navController.popBackStack() },
                                    onEditCustomer = { name, phone, addr, mohalla, city ->
                                        viewModel.updateCustomer(cust.id, name, phone, addr, mohalla, city)
                                    },
                                    onSoftDeleteCustomer = { viewModel.setCustomerDeleted(cust.id, true) },
                                    onCreateBillForCustomer = {
                                        billPreselectedCustomer = cust
                                        billPrefillNote = ""
                                        billPrefillAmount = null
                                        showCreateBillDialog = true
                                    },
                                    onCreateRepairForCustomer = {
                                        repairPreselectedCustomer = cust
                                        showNewRepairDialog = true
                                    },
                                    onReceivePayment = { bill -> payingBill = bill },
                                    onShareBillPdf = { bill -> pdfBill = bill },
                                    onSendBillSms = { bill ->
                                        viewModel.openSmsDraft(
                                            SmsHelper.buildBillSmsDraft(bill, profile.shopName.ifBlank { "R.P Phone Repair" })
                                        )
                                    }
                                )
                            } else {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Customer record loading or removed.")
                                }
                            }
                        }

                        composable(ShopRoutes.ROUTE_LEDGER_REPORTS) {
                            LedgerReportsScreen(
                                metrics = metrics,
                                customers = customers,
                                bills = bills,
                                payments = payments,
                                repairs = repairs,
                                products = products,
                                canViewReports = canViewReports,
                                canRecordPayments = canRecordPayments,
                                onBack = { navController.popBackStack() },
                                onReceivePayment = { bill -> payingBill = bill },
                                onNotify = viewModel::notifyMessage
                            )
                        }

                        composable(ShopRoutes.ROUTE_SMS_CENTER) {
                            SmsCenterScreen(
                                smsLogs = smsLogs,
                                onBack = { navController.popBackStack() },
                                onUpdateStatus = { id, st, note ->
                                    viewModel.updateSmsDeliveryStatus(id, st, note)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Global Modals
        if (showCreateBillDialog) {
            CreateBillDialog(
                customers = customers,
                products = products,
                preselectedCustomer = billPreselectedCustomer,
                prefillRepairNote = billPrefillNote,
                prefillRepairAmount = billPrefillAmount,
                onDismiss = { showCreateBillDialog = false },
                onCreateCustomerAndBill = { existingId, name, phone, addr, mohalla, city, items, discount, paid, method, notes ->
                    showCreateBillDialog = false
                    if (existingId != null) {
                        viewModel.createBill(existingId, items, discount, paid, method, notes)
                    } else {
                        viewModel.saveCustomer(name, phone, addr, mohalla, city) { res ->
                            res.onSuccess { match ->
                                viewModel.createBill(match.customer.id, items, discount, paid, method, notes)
                            }
                        }
                    }
                }
            )
        }

        if (showNewRepairDialog) {
            RepairJobDialog(
                initialJob = null,
                customers = customers.filter { !it.deleted },
                preselectedCustomer = repairPreselectedCustomer,
                onDismiss = { showNewRepairDialog = false },
                onSaveWithCustomer = { cust, brand, model, prob, svc, est, adv, st, notes ->
                    showNewRepairDialog = false
                    viewModel.saveRepairJob(null, cust, brand, model, prob, svc, est, adv, st, notes)
                },
                onCreateNewCustomerAndSave = { name, phone, addr, mohalla, city, brand, model, prob, svc, est, adv, st, notes ->
                    showNewRepairDialog = false
                    viewModel.saveCustomer(name, phone, addr, mohalla, city) { res ->
                        res.onSuccess { match ->
                            viewModel.saveRepairJob(null, match.customer, brand, model, prob, svc, est, adv, st, notes)
                        }
                    }
                }
            )
        }

        if (payingBill != null) {
            ReceivePaymentDialog(
                bill = payingBill!!,
                onDismiss = { payingBill = null },
                onConfirmPayment = { amt, method, note ->
                    val target = payingBill!!
                    payingBill = null
                    viewModel.recordPayment(target.id, amt, method, note)
                }
            )
        }

        if (pdfBill != null) {
            BillPdfActionDialog(
                bill = pdfBill!!,
                profile = profile,
                onDismiss = { pdfBill = null },
                onError = { msg -> viewModel.notifyMessage(msg) }
            )
        }

        if (pendingSmsDraft != null) {
            SmsPreviewDialog(
                draft = pendingSmsDraft!!,
                defaultLanguage = profile.smsLanguage,
                onDismiss = { viewModel.dismissSmsDraft() },
                onLogSms = { lang, body, channel, status, note ->
                    viewModel.logSms(pendingSmsDraft!!, lang, body, channel, status, note)
                }
            )
        }
    }
}
