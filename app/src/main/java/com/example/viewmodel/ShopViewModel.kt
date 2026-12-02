package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firestore.BillCreationResult
import com.example.data.firestore.CustomerMatchResult
import com.example.data.firestore.PaymentRecordResult
import com.example.data.firestore.ShopRepository
import com.example.data.firestore.UiState
import com.example.data.model.Bill
import com.example.data.model.BillLineItem
import com.example.data.model.Customer
import com.example.data.model.Employee
import com.example.data.model.MovementType
import com.example.data.model.Payment
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.RepairJob
import com.example.data.model.RepairStatus
import com.example.data.model.ShopProfile
import com.example.data.model.SmsChannel
import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.SmsLog
import com.example.data.model.SmsType
import com.example.data.model.StockMovement
import com.example.util.NetworkMonitor
import com.example.util.SmsDraft
import com.example.util.SmsHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.util.Calendar
import kotlin.coroutines.cancellation.CancellationException

data class ShopDashboardMetrics(
    val todaysSales: Double = 0.0,
    val todaysCollection: Double = 0.0,
    val weeklySales: Double = 0.0,
    val weeklyCollection: Double = 0.0,
    val monthlyRevenue: Double = 0.0,
    val monthlyCollection: Double = 0.0,
    val totalUdhaar: Double = 0.0,
    val totalCustomers: Int = 0,
    val activeRepairsCount: Int = 0,
    val totalRepairsCount: Int = 0,
    val pendingBillsCount: Int = 0,
    val lowStockCount: Int = 0,
    val estimatedProfitTotal: Double = 0.0
)

data class GlobalSearchResults(
    val query: String = "",
    val matchingCustomers: List<Customer> = emptyList(),
    val matchingBills: List<Bill> = emptyList(),
    val matchingRepairs: List<RepairJob> = emptyList()
)

class ShopViewModel(
    private val repository: ShopRepository,
    private val networkMonitor: NetworkMonitor,
    val currentUserId: String,
    defaultPhone: String = "",
    defaultOwnerName: String = ""
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val profileState: StateFlow<UiState<ShopProfile>> =
        repository.observeShopProfile(currentUserId)
            .map<ShopProfile?, UiState<ShopProfile>> { profile ->
                UiState.Success(profile ?: ShopProfile(id = currentUserId, userId = currentUserId))
            }
            .catch { error -> handleStreamError("profile", error) { emit(it) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val customersState: StateFlow<UiState<List<Customer>>> =
        wrapStream("customers", repository.observeCustomers(currentUserId))

    val productsState: StateFlow<UiState<List<Product>>> =
        wrapStream("products", repository.observeProducts(currentUserId))

    val stockMovementsState: StateFlow<UiState<List<StockMovement>>> =
        wrapStream("stockMovements", repository.observeStockMovements(currentUserId))

    val billsState: StateFlow<UiState<List<Bill>>> =
        wrapStream("bills", repository.observeBills(currentUserId))

    val paymentsState: StateFlow<UiState<List<Payment>>> =
        wrapStream("payments", repository.observePayments(currentUserId))

    val repairsState: StateFlow<UiState<List<RepairJob>>> =
        wrapStream("repairs", repository.observeRepairs(currentUserId))

    val smsLogsState: StateFlow<UiState<List<SmsLog>>> =
        wrapStream("smsLogs", repository.observeSmsLogs(currentUserId))

    val employeesState: StateFlow<UiState<List<Employee>>> =
        wrapStream("employees", repository.observeEmployees(currentUserId))

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeStaff = MutableStateFlow<Employee?>(null)
    val activeStaff: StateFlow<Employee?> = _activeStaff.asStateFlow()

    private val _pendingSmsDraft = MutableStateFlow<SmsDraft?>(null)
    val pendingSmsDraft: StateFlow<SmsDraft?> = _pendingSmsDraft.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    val dashboardMetrics: StateFlow<ShopDashboardMetrics> = combine(
        customersState,
        billsState,
        paymentsState,
        repairsState,
        productsState
    ) { custUi, billUi, payUi, repUi, prodUi ->
        val customers = (custUi as? UiState.Success)?.data?.filter { !it.deleted } ?: emptyList()
        val bills = (billUi as? UiState.Success)?.data?.filter { !it.deleted } ?: emptyList()
        val payments = (payUi as? UiState.Success)?.data?.filter { !it.deleted } ?: emptyList()
        val repairs = (repUi as? UiState.Success)?.data?.filter { !it.deleted } ?: emptyList()
        val products = (prodUi as? UiState.Success)?.data?.filter { !it.deleted } ?: emptyList()

        val nowCal = Calendar.getInstance()
        val startOfDay = (nowCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val startOfWeek = startOfDay - 6L * 24L * 60L * 60L * 1000L
        val startOfMonth = (nowCal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        var todaysSales = 0.0
        var weeklySales = 0.0
        var monthlyRevenue = 0.0
        var totalUdhaar = 0.0
        var pendingBills = 0
        var totalProfit = 0.0

        for (b in bills) {
            val ms = b.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            if (ms >= startOfDay) todaysSales += b.totalAmount
            if (ms >= startOfWeek) weeklySales += b.totalAmount
            if (ms >= startOfMonth) monthlyRevenue += b.totalAmount
            if (b.remainingAmount > 0.001) {
                totalUdhaar += b.remainingAmount
                pendingBills++
            }
            val costBasis = b.items.sumOf { it.purchasePrice * it.quantity }
            totalProfit += (b.totalAmount - costBasis)
        }

        var todaysCollection = 0.0
        var weeklyCollection = 0.0
        var monthlyCollection = 0.0
        for (p in payments) {
            val ms = p.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            if (ms >= startOfDay) todaysCollection += p.amount
            if (ms >= startOfWeek) weeklyCollection += p.amount
            if (ms >= startOfMonth) monthlyCollection += p.amount
        }

        val activeRepairs = repairs.count { it.statusEnum != RepairStatus.DELIVERED }
        val lowStock = products.count { it.lowStockAlert }

        ShopDashboardMetrics(
            todaysSales = todaysSales,
            todaysCollection = todaysCollection,
            weeklySales = weeklySales,
            weeklyCollection = weeklyCollection,
            monthlyRevenue = monthlyRevenue,
            monthlyCollection = monthlyCollection,
            totalUdhaar = totalUdhaar,
            totalCustomers = customers.size,
            activeRepairsCount = activeRepairs,
            totalRepairsCount = repairs.size,
            pendingBillsCount = pendingBills,
            lowStockCount = lowStock,
            estimatedProfitTotal = totalProfit
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ShopDashboardMetrics())

    val globalSearchResults: StateFlow<GlobalSearchResults> = combine(
        searchQuery,
        customersState,
        billsState,
        repairsState
    ) { rawQuery, custUi, billUi, repUi ->
        val q = rawQuery.trim().lowercase()
        val customers = (custUi as? UiState.Success)?.data?.filter { !it.deleted } ?: emptyList()
        val bills = (billUi as? UiState.Success)?.data?.filter { !it.deleted } ?: emptyList()
        val repairs = (repUi as? UiState.Success)?.data?.filter { !it.deleted } ?: emptyList()

        if (q.isEmpty()) {
            GlobalSearchResults()
        } else {
            val pendingFilter = q == "udhaar" || q == "pending" || q == "due" || q == "unpaid"
            val matchedBills = bills.filter { b ->
                if (pendingFilter) {
                    b.remainingAmount > 0.0
                } else {
                    b.billNumber.lowercase().contains(q) ||
                        b.customerName.lowercase().contains(q) ||
                        b.customerPhone.lowercase().contains(q) ||
                        b.customerAddress.lowercase().contains(q) ||
                        b.customerMohalla.lowercase().contains(q) ||
                        b.items.any { it.productName.lowercase().contains(q) || it.category.lowercase().contains(q) } ||
                        b.paymentStatus.lowercase().contains(q)
                }
            }
            val customerIdsFromBills = matchedBills.map { it.customerId }.toSet()
            val matchedCustomers = customers.filter { c ->
                if (pendingFilter) {
                    c.totalDue > 0.0
                } else {
                    c.name.lowercase().contains(q) ||
                        c.phone.lowercase().contains(q) ||
                        c.address.lowercase().contains(q) ||
                        c.mohalla.lowercase().contains(q) ||
                        c.city.lowercase().contains(q) ||
                        c.id in customerIdsFromBills
                }
            }
            val matchedRepairs = repairs.filter { r ->
                r.jobNumber.lowercase().contains(q) ||
                    r.customerName.lowercase().contains(q) ||
                    r.customerPhone.lowercase().contains(q) ||
                    r.phoneBrand.lowercase().contains(q) ||
                    r.phoneModel.lowercase().contains(q) ||
                    r.repairService.lowercase().contains(q)
            }
            GlobalSearchResults(
                query = rawQuery,
                matchingCustomers = matchedCustomers,
                matchingBills = matchedBills,
                matchingRepairs = matchedRepairs
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GlobalSearchResults())

    init {
        viewModelScope.launch {
            repository.ensureShopProfile(
                userId = currentUserId,
                defaultPhone = defaultPhone,
                defaultOwnerName = defaultOwnerName
            )
        }
    }

    private fun <T> wrapStream(name: String, upstream: Flow<List<T>>): StateFlow<UiState<List<T>>> {
        return upstream
            .map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(name, error) { emit(it) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    private suspend fun <T> handleStreamError(
        name: String,
        error: Throwable,
        emitFn: suspend (UiState<T>) -> Unit
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $name", rootError)
        emitFn(UiState.Error(rootError.localizedMessage ?: "Failed to sync $name"))
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun dismissSmsDraft() {
        _pendingSmsDraft.value = null
    }

    fun openSmsDraft(draft: SmsDraft) {
        _pendingSmsDraft.value = draft
    }

    fun currentProfile(): ShopProfile {
        return (profileState.value as? UiState.Success)?.data
            ?: ShopProfile(id = currentUserId, userId = currentUserId)
    }

    // --- Staff Mode Security ---

    fun enterStaffMode(employee: Employee) {
        _activeStaff.value = employee
        _snackbarEvents.tryEmit("Switched to restricted staff mode: ${employee.name}")
    }

    fun exitStaffMode(enteredPin: String): Boolean {
        val storedHash = currentProfile().ownerPinHash
        if (storedHash.isBlank() || hashPin(enteredPin) == storedHash) {
            _activeStaff.value = null
            _snackbarEvents.tryEmit("Owner access restored")
            return true
        }
        return false
    }

    fun hashPin(pin: String): String {
        if (pin.isBlank()) return ""
        val digest = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    // --- Actions ---

    fun saveCustomer(
        name: String,
        phone: String,
        address: String,
        mohalla: String,
        city: String,
        onResult: (Result<CustomerMatchResult>) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createOrFindCustomer(name, phone, address, mohalla, city)
            _isBusy.value = false
            res.onSuccess { match ->
                if (match.existedAlready) {
                    _snackbarEvents.tryEmit("Existing customer found for $phone — opened ${match.customer.name}")
                } else {
                    _snackbarEvents.tryEmit("Customer ${match.customer.name} saved to cloud")
                }
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not save customer")
            }
            onResult(res)
        }
    }

    fun updateCustomer(
        customerId: String,
        name: String,
        phone: String,
        address: String,
        mohalla: String,
        city: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateCustomer(customerId, name, phone, address, mohalla, city)
            _isBusy.value = false
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Customer updated")
                onDone()
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Update failed")
            }
        }
    }

    fun setCustomerDeleted(customerId: String, deleted: Boolean) {
        viewModelScope.launch {
            val res = repository.setCustomerDeleted(customerId, deleted)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) {
                    if (deleted) "Customer moved to Recycle Bin" else "Customer restored"
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "Operation failed"
                }
            )
        }
    }

    fun createBill(
        customerId: String,
        items: List<BillLineItem>,
        discount: Double,
        paidAmount: Double,
        paymentMethod: PaymentMethod,
        notes: String,
        onCreated: (BillCreationResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createBillAtomic(
                customerId = customerId,
                items = items,
                discount = discount,
                paidAmountInput = paidAmount,
                paymentMethod = paymentMethod,
                notes = notes
            )
            _isBusy.value = false
            res.onSuccess { created ->
                val profile = currentProfile()
                if (profile.autoDraftSms) {
                    _pendingSmsDraft.value = SmsHelper.buildBillSmsDraft(
                        bill = created.bill,
                        shopName = profile.shopName.ifBlank { "R.P Phone Repair" }
                    )
                }
                _snackbarEvents.tryEmit("Bill ${created.bill.billNumber} saved")
                onCreated(created)
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to create bill")
            }
        }
    }

    fun recordPayment(
        billId: String,
        amount: Double,
        method: PaymentMethod,
        note: String,
        onDone: (PaymentRecordResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.recordPaymentAtomic(billId, amount, method, note)
            _isBusy.value = false
            res.onSuccess { payResult ->
                val profile = currentProfile()
                if (profile.autoDraftSms) {
                    _pendingSmsDraft.value = SmsHelper.buildPaymentSmsDraft(
                        bill = payResult.updatedBill,
                        payment = payResult.payment,
                        shopName = profile.shopName.ifBlank { "R.P Phone Repair" }
                    )
                }
                _snackbarEvents.tryEmit("Payment recorded for ${payResult.updatedBill.billNumber}")
                onDone(payResult)
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: "Payment failed")
            }
        }
    }

    fun setBillDeleted(billId: String, deleted: Boolean) {
        viewModelScope.launch {
            val res = repository.setBillDeleted(billId, deleted)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) {
                    if (deleted) "Bill moved to Recycle Bin (financial history preserved)" else "Bill restored"
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "Failed"
                }
            )
        }
    }

    fun saveProduct(product: Product, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveProduct(product)
            _isBusy.value = false
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Product ${product.name} saved")
                onDone()
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not save product")
            }
        }
    }

    fun adjustStock(productId: String, delta: Long, type: MovementType, note: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adjustStock(productId, delta, type, note)
            _isBusy.value = false
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Stock updated")
                onDone()
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Stock update failed")
            }
        }
    }

    fun setProductDeleted(productId: String, deleted: Boolean) {
        viewModelScope.launch {
            val res = repository.setProductDeleted(productId, deleted)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) {
                    if (deleted) "Product moved to Recycle Bin" else "Product restored"
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "Operation failed"
                }
            )
        }
    }

    fun loadStandardCatalog() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.loadStandardShopProducts()
            _isBusy.value = false
            res.onSuccess { count ->
                _snackbarEvents.tryEmit(
                    if (count > 0) "Added $count standard mobile shop items"
                    else "Standard shop catalog items are already present"
                )
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to load catalog")
            }
        }
    }

    fun saveRepairJob(
        existingId: String?,
        customer: Customer,
        phoneBrand: String,
        phoneModel: String,
        problemDescription: String,
        repairService: String,
        estimatedCost: Double,
        advancePayment: Double,
        repairStatus: RepairStatus,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveRepairJob(
                existingId, customer, phoneBrand, phoneModel,
                problemDescription, repairService, estimatedCost,
                advancePayment, repairStatus, notes
            )
            _isBusy.value = false
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Repair job saved")
                onDone()
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save repair job")
            }
        }
    }

    fun updateRepairStatus(repair: RepairJob, newStatus: RepairStatus) {
        viewModelScope.launch {
            val res = repository.updateRepairStatus(repair.id, newStatus)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Job ${repair.jobNumber} marked ${newStatus.wireValue}")
                if (newStatus == RepairStatus.READY && currentProfile().autoDraftSms) {
                    _pendingSmsDraft.value = SmsHelper.buildRepairSmsDraft(
                        job = repair.copy(repairStatus = newStatus.wireValue),
                        shopName = currentProfile().shopName.ifBlank { "R.P Phone Repair" }
                    )
                }
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Status update failed")
            }
        }
    }

    fun setRepairDeleted(repairId: String, deleted: Boolean) {
        viewModelScope.launch {
            val res = repository.setRepairDeleted(repairId, deleted)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) {
                    if (deleted) "Repair job moved to Recycle Bin" else "Repair job restored"
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "Failed"
                }
            )
        }
    }

    fun logSms(
        draft: SmsDraft,
        language: String,
        messageBody: String,
        channel: SmsChannel,
        deliveryStatus: SmsDeliveryStatus,
        statusNote: String
    ) {
        viewModelScope.launch {
            repository.logSms(
                customerId = draft.customerId,
                customerName = draft.customerName,
                customerPhone = draft.customerPhone,
                billId = draft.billId,
                billNumber = draft.billNumber,
                smsType = draft.smsType,
                language = language,
                messageBody = messageBody,
                channel = channel,
                deliveryStatus = deliveryStatus,
                statusNote = statusNote
            )
        }
    }

    fun updateSmsDeliveryStatus(smsId: String, status: SmsDeliveryStatus, note: String) {
        viewModelScope.launch {
            val res = repository.updateSmsStatus(smsId, status, note)
            if (res.isSuccess) _snackbarEvents.tryEmit("SMS status updated to ${status.wireValue}")
        }
    }

    fun updateShopProfile(profile: ShopProfile, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateShopProfile(profile)
            _isBusy.value = false
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Settings saved to cloud")
                onDone()
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not save settings")
            }
        }
    }

    fun saveEmployee(employee: Employee, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.saveEmployee(employee)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Staff member saved")
                onDone()
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not save staff")
            }
        }
    }

    fun deleteEmployee(employeeId: String) {
        viewModelScope.launch {
            val res = repository.deleteEmployee(employeeId)
            if (res.isSuccess) _snackbarEvents.tryEmit("Staff removed")
        }
    }

    fun exportCloudBackup(onReady: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.exportCloudBackupJson(currentUserId)
            _isBusy.value = false
            res.onSuccess { onReady(it) }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Backup export failed") }
        }
    }

    fun restoreFromBackup(jsonText: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.restoreFromBackupJson(jsonText)
            _isBusy.value = false
            res.onSuccess { count ->
                _snackbarEvents.tryEmit("Restored $count missing records to cloud")
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: "Restore failed: invalid backup JSON")
            }
        }
    }

    fun notifyMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    override fun onCleared() {
        super.onCleared()
        networkMonitor.unregister()
    }

    private companion object {
        const val TAG = "ShopViewModel"
    }
}
