package com.example.data.firestore

import android.content.Context
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.BillLineItem
import com.example.data.model.Customer
import com.example.data.model.Employee
import com.example.data.model.EmployeeRole
import com.example.data.model.MovementType
import com.example.data.model.Payment
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.ProductCategories
import com.example.data.model.RepairJob
import com.example.data.model.RepairStatus
import com.example.data.model.ShopProfile
import com.example.data.model.SmsChannel
import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.SmsLog
import com.example.data.model.SmsType
import com.example.data.model.StockMovement
import com.example.data.model.normalizePhone
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.max

data class CustomerMatchResult(
    val customer: Customer,
    val existedAlready: Boolean
)

data class BillCreationResult(
    val bill: Bill,
    val customer: Customer,
    val payment: Payment?
)

data class PaymentRecordResult(
    val payment: Payment,
    val updatedBill: Bill,
    val customerName: String,
    val customerPhone: String
)

class ShopRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    companion object {
        fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val dbId = context.applicationContext.getString(R.string.firestore_database_id)
            val instance = FirebaseFirestore.getInstance(dbId)
            try {
                instance.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                }
            } catch (_: IllegalStateException) {
                // Settings already frozen after first Firestore operation; persistent cache is active by default.
            }
            return instance
        }
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Owner must be signed in before accessing cloud shop data.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- Real-time Observers ---

    fun observeShopProfile(userId: String): Flow<ShopProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val docRef = userDoc(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        ShopProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = error.unwrapFirestoreError() as? FirebaseFirestoreException
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomers(userId: String): Flow<List<Customer>> =
        observeSubcollection(userId, "customers", Customer::class.java) { list ->
            list.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeProducts(userId: String): Flow<List<Product>> =
        observeSubcollection(userId, "products", Product::class.java) { list ->
            list.sortedBy { it.name.lowercase() }
        }

    fun observeStockMovements(userId: String): Flow<List<StockMovement>> =
        observeSubcollection(userId, "stock_movements", StockMovement::class.java) { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeBills(userId: String): Flow<List<Bill>> =
        observeSubcollection(userId, "bills", Bill::class.java) { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observePayments(userId: String): Flow<List<Payment>> =
        observeSubcollection(userId, "payments", Payment::class.java) { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeRepairs(userId: String): Flow<List<RepairJob>> =
        observeSubcollection(userId, "repairs", RepairJob::class.java) { list ->
            list.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeSmsLogs(userId: String): Flow<List<SmsLog>> =
        observeSubcollection(userId, "sms_logs", SmsLog::class.java) { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeEmployees(userId: String): Flow<List<Employee>> =
        observeSubcollection(userId, "employees", Employee::class.java) { list ->
            list.sortedBy { it.name.lowercase() }
        }

    private fun <T> observeSubcollection(
        userId: String,
        collectionName: String,
        clazz: Class<T>,
        sorter: (List<T>) -> List<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$userId/$collectionName"
        val colRef = userDoc(userId).collection(collectionName)
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        clazz,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    sorter(items)
                }
                .catch { error ->
                    val fsError = error.unwrapFirestoreError() as? FirebaseFirestoreException
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Shop Profile & Settings ---

    suspend fun ensureShopProfile(
        userId: String,
        defaultPhone: String = "",
        defaultOwnerName: String = ""
    ): Result<ShopProfile> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val ref = userDoc(uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    ShopProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: ShopProfile(userId = uid)
                Result.success(existing)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "shopName" to "R.P Phone Repair",
                    "shopTagline" to "Smart Mobile Care & Accessories",
                    "shopAddress" to "",
                    "shopPhone" to defaultPhone.take(25),
                    "ownerName" to defaultOwnerName.take(100),
                    "gstOrTag" to "",
                    "language" to "en",
                    "smsLanguage" to "hi",
                    "autoDraftSms" to true,
                    "invoiceHeaderNote" to "Genuine Parts & Trusted Service",
                    "invoiceFooterNote" to "Thank you for visiting R.P Phone Repair!",
                    "nextBillNumber" to 1001L,
                    "ownerPinHash" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                Result.success(
                    ShopProfile(
                        id = uid,
                        userId = uid,
                        shopPhone = defaultPhone,
                        ownerName = defaultOwnerName
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateShopProfile(profile: ShopProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid"
        return try {
            val realUid = requireUserId()
            require(profile.shopName.trim().isNotEmpty()) { "Shop name cannot be empty" }
            val lang = if (profile.language in listOf("en", "hi")) profile.language else "en"
            val smsLang = if (profile.smsLanguage in listOf("en", "hi")) profile.smsLanguage else "hi"
            val updates = mapOf(
                "shopName" to profile.shopName.trim().take(100),
                "shopTagline" to profile.shopTagline.trim().take(120),
                "shopAddress" to profile.shopAddress.trim().take(250),
                "shopPhone" to profile.shopPhone.trim().take(25),
                "ownerName" to profile.ownerName.trim().take(100),
                "gstOrTag" to profile.gstOrTag.trim().take(60),
                "language" to lang,
                "smsLanguage" to smsLang,
                "autoDraftSms" to profile.autoDraftSms,
                "invoiceHeaderNote" to profile.invoiceHeaderNote.trim().take(200),
                "invoiceFooterNote" to profile.invoiceFooterNote.trim().take(200),
                "ownerPinHash" to profile.ownerPinHash.take(128),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(realUid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Customers ---

    suspend fun createOrFindCustomer(
        name: String,
        phone: String,
        address: String,
        mohalla: String,
        city: String
    ): Result<CustomerMatchResult> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/customers"
        return try {
            val realUid = requireUserId()
            val cleanName = name.trim().take(100)
            val cleanPhone = phone.trim().take(25)
            val normPhone = normalizePhone(cleanPhone)
            require(cleanName.isNotEmpty()) { "Customer name is required" }
            require(normPhone.length >= 6) { "Enter a valid mobile number (at least 6 digits)" }

            val col = userDoc(realUid).collection("customers")
            // Check duplicate mobile number before creating
            val existingQuery = col.whereEqualTo("phoneNormalized", normPhone).get().await()
            val existingMatch = existingQuery.toObjects(
                Customer::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).firstOrNull()

            if (existingMatch != null) {
                if (existingMatch.deleted) {
                    col.document(existingMatch.id).update(
                        mapOf(
                            "deleted" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(
                    CustomerMatchResult(
                        customer = existingMatch.copy(deleted = false),
                        existedAlready = true
                    )
                )
            }

            val docRef = col.document()
            val payload = mapOf(
                "userId" to realUid,
                "name" to cleanName,
                "phone" to cleanPhone,
                "phoneNormalized" to normPhone,
                "address" to address.trim().take(250),
                "mohalla" to mohalla.trim().take(120),
                "city" to city.trim().take(100),
                "totalBilled" to 0.0,
                "totalPaid" to 0.0,
                "totalDue" to 0.0,
                "billsCount" to 0L,
                "repairsCount" to 0L,
                "deleted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val created = Customer(
                id = docRef.id,
                userId = realUid,
                name = cleanName,
                phone = cleanPhone,
                phoneNormalized = normPhone,
                address = address.trim().take(250),
                mohalla = mohalla.trim().take(120),
                city = city.trim().take(100)
            )
            Result.success(CustomerMatchResult(customer = created, existedAlready = false))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCustomer(
        customerId: String,
        name: String,
        phone: String,
        address: String,
        mohalla: String,
        city: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/customers/$customerId"
        return try {
            val realUid = requireUserId()
            require(customerId.isNotBlank()) { "Customer ID is required" }
            val cleanName = name.trim().take(100)
            val cleanPhone = phone.trim().take(25)
            val normPhone = normalizePhone(cleanPhone)
            require(cleanName.isNotEmpty()) { "Customer name is required" }
            require(normPhone.length >= 6) { "Enter a valid mobile number" }

            userDoc(realUid).collection("customers").document(customerId).update(
                mapOf(
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "phoneNormalized" to normPhone,
                    "address" to address.trim().take(250),
                    "mohalla" to mohalla.trim().take(120),
                    "city" to city.trim().take(100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setCustomerDeleted(customerId: String, deleted: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/customers/$customerId"
        return try {
            val realUid = requireUserId()
            val payload = mutableMapOf<String, Any>(
                "deleted" to deleted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (deleted) {
                payload["deletedAt"] = FieldValue.serverTimestamp()
            }
            userDoc(realUid).collection("customers").document(customerId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Inventory & Products ---

    suspend fun saveProduct(product: Product): Result<String> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/products"
        return try {
            val realUid = requireUserId()
            val cleanName = product.name.trim().take(120)
            require(cleanName.isNotEmpty()) { "Product name is required" }
            require(product.sellingPrice >= 0 && product.purchasePrice >= 0) { "Prices must be non-negative" }
            require(product.stockQuantity >= 0 && product.lowStockThreshold >= 0) { "Stock quantities must be non-negative" }

            val col = userDoc(realUid).collection("products")
            if (product.id.isBlank()) {
                val docRef = col.document()
                val payload = mapOf(
                    "userId" to realUid,
                    "name" to cleanName,
                    "category" to product.category.ifBlank { ProductCategories.ALL.first() }.take(60),
                    "purchasePrice" to product.purchasePrice,
                    "sellingPrice" to product.sellingPrice,
                    "stockQuantity" to product.stockQuantity,
                    "lowStockThreshold" to product.lowStockThreshold,
                    "trackStock" to product.trackStock,
                    "deleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                if (product.trackStock && product.stockQuantity > 0L) {
                    val movRef = userDoc(realUid).collection("stock_movements").document()
                    movRef.set(
                        mapOf(
                            "userId" to realUid,
                            "productId" to docRef.id,
                            "productName" to cleanName,
                            "movementType" to MovementType.STOCK_IN.wireValue,
                            "quantityChange" to product.stockQuantity,
                            "balanceAfter" to product.stockQuantity,
                            "note" to "Opening stock",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                Result.success(docRef.id)
            } else {
                col.document(product.id).update(
                    mapOf(
                        "name" to cleanName,
                        "category" to product.category.ifBlank { ProductCategories.ALL.first() }.take(60),
                        "purchasePrice" to product.purchasePrice,
                        "sellingPrice" to product.sellingPrice,
                        "stockQuantity" to product.stockQuantity,
                        "lowStockThreshold" to product.lowStockThreshold,
                        "trackStock" to product.trackStock,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(product.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustStock(
        productId: String,
        delta: Long,
        movementType: MovementType,
        note: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/products/$productId"
        return try {
            val realUid = requireUserId()
            require(productId.isNotBlank()) { "Product ID required" }
            require(delta != 0L) { "Stock change cannot be zero" }
            val prodRef = userDoc(realUid).collection("products").document(productId)
            val movRef = userDoc(realUid).collection("stock_movements").document()

            db.runTransaction { txn ->
                val prodSnap = txn.get(prodRef)
                if (!prodSnap.exists()) throw IllegalStateException("Product not found")
                val currentQty = prodSnap.getLong("stockQuantity") ?: 0L
                val prodName = prodSnap.getString("name") ?: "Product"
                val newQty = max(0L, currentQty + delta)
                txn.update(
                    prodRef,
                    mapOf(
                        "stockQuantity" to newQty,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    movRef,
                    mapOf(
                        "userId" to realUid,
                        "productId" to productId,
                        "productName" to prodName.take(120),
                        "movementType" to movementType.wireValue,
                        "quantityChange" to delta,
                        "balanceAfter" to newQty,
                        "note" to note.trim().take(250),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setProductDeleted(productId: String, deleted: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/products/$productId"
        return try {
            val realUid = requireUserId()
            val payload = mutableMapOf<String, Any>(
                "deleted" to deleted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (deleted) payload["deletedAt"] = FieldValue.serverTimestamp()
            userDoc(realUid).collection("products").document(productId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun loadStandardShopProducts(): Result<Int> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/products"
        return try {
            val realUid = requireUserId()
            val col = userDoc(realUid).collection("products")
            val existing = col.get().await()
            val existingNames = existing.documents.mapNotNull { it.getString("name")?.lowercase() }.toSet()

            val standardItems = listOf(
                Triple("Mobile Glass", "Mobile Glass", 30.0 to 70.0),
                Triple("11D Tempered Glass", "Tempered Glass", 25.0 to 100.0),
                Triple("Original Mobile Battery", "Mobile Battery", 450.0 to 850.0),
                Triple("Display Folder Replacement", "Mobile Folder", 950.0 to 1650.0),
                Triple("HD+ LCD Display", "Display", 800.0 to 1450.0),
                Triple("Silicone Back Cover", "Mobile Cover", 40.0 to 150.0),
                Triple("Fast USB-C Charger", "Charger", 180.0 to 400.0),
                Triple("Type-C Charging Jack", "Charging Jack", 60.0 to 250.0),
                Triple("Ringer / Ear Speaker", "Speaker", 70.0 to 250.0),
                Triple("Mic Replacement", "Microphone", 50.0 to 200.0),
                Triple("Software Flashing / Unlock", "Software Repair", 0.0 to 300.0),
                Triple("General Mobile Repairing", "Mobile Repairing", 0.0 to 250.0)
            )

            var addedCount = 0
            val batch = db.batch()
            for ((name, category, prices) in standardItems) {
                if (name.lowercase() !in existingNames) {
                    val ref = col.document()
                    val isServiceOnly = category == "Software Repair" || category == "Mobile Repairing"
                    batch.set(
                        ref,
                        mapOf(
                            "userId" to realUid,
                            "name" to name,
                            "category" to category,
                            "purchasePrice" to prices.first,
                            "sellingPrice" to prices.second,
                            "stockQuantity" to if (isServiceOnly) 0L else 10L,
                            "lowStockThreshold" to if (isServiceOnly) 0L else 3L,
                            "trackStock" to !isServiceOnly,
                            "deleted" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    addedCount++
                }
            }
            if (addedCount > 0) batch.commit().await()
            Result.success(addedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Atomic Billing & Payment Ledger ---

    suspend fun createBillAtomic(
        customerId: String,
        items: List<BillLineItem>,
        discount: Double,
        paidAmountInput: Double,
        paymentMethod: PaymentMethod,
        notes: String,
        clientRequestId: String = "bill_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    ): Result<BillCreationResult> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/bills/$clientRequestId"
        return try {
            val realUid = requireUserId()
            require(customerId.isNotBlank()) { "Customer is required" }
            require(items.isNotEmpty()) { "Add at least one product or service" }
            require(discount >= 0.0) { "Discount cannot be negative" }
            require(paidAmountInput >= 0.0) { "Paid amount cannot be negative" }

            val userRef = userDoc(realUid)
            val customerRef = userRef.collection("customers").document(customerId)
            val billRef = userRef.collection("bills").document(clientRequestId)
            val paymentId = "pay_$clientRequestId"
            val paymentRef = userRef.collection("payments").document(paymentId)

            val subtotal = items.sumOf { it.lineTotal }
            val safeDiscount = discount.coerceIn(0.0, subtotal)
            val totalAmount = max(0.0, subtotal - safeDiscount)
            val safePaid = paidAmountInput.coerceIn(0.0, totalAmount)
            val remaining = max(0.0, totalAmount - safePaid)
            val paymentStatus = when {
                remaining <= 0.001 -> PaymentStatus.FULLY_PAID
                safePaid > 0.0 -> PaymentStatus.PARTIAL_PAID
                else -> PaymentStatus.UNPAID
            }

            // Aggregate stock deductions by productId
            val stockDeductions = items
                .filter { it.trackStock && it.productId.isNotBlank() && it.quantity > 0 }
                .groupBy { it.productId }
                .mapValues { (_, list) -> list.sumOf { it.quantity } }

            val result = db.runTransaction { txn ->
                // Idempotency guard: prevent duplicate bills from retries or offline double-taps
                val existingBillSnap = txn.get(billRef)
                if (existingBillSnap.exists()) {
                    val existingBill = existingBillSnap.toObject(
                        Bill::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )!!
                    val custSnap = txn.get(customerRef).toObject(
                        Customer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )!!
                    return@runTransaction BillCreationResult(existingBill, custSnap, null)
                }

                val profileSnap = txn.get(userRef)
                val customerSnap = txn.get(customerRef)
                if (!customerSnap.exists()) throw IllegalStateException("Customer record not found")

                val currentSeq = profileSnap.getLong("nextBillNumber") ?: 1001L
                val generatedBillNumber = "RP-$currentSeq"

                val customer = customerSnap.toObject(
                    Customer::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )!!

                // Read all stock-tracked products before any writes
                val productSnaps = stockDeductions.keys.associateWith { prodId ->
                    txn.get(userRef.collection("products").document(prodId))
                }

                // Update sequence number on ShopProfile
                if (profileSnap.exists()) {
                    txn.update(
                        userRef,
                        mapOf(
                            "nextBillNumber" to currentSeq + 1L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // Deduct inventory & write StockMovements
                for ((prodId, qtySold) in stockDeductions) {
                    val pSnap = productSnaps[prodId] ?: continue
                    if (pSnap.exists()) {
                        val currentStock = pSnap.getLong("stockQuantity") ?: 0L
                        val newStock = max(0L, currentStock - qtySold)
                        val prodName = pSnap.getString("name") ?: "Item"
                        txn.update(
                            pSnap.reference,
                            mapOf(
                                "stockQuantity" to newStock,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        val movRef = userRef.collection("stock_movements").document()
                        txn.set(
                            movRef,
                            mapOf(
                                "userId" to realUid,
                                "productId" to prodId,
                                "productName" to prodName.take(120),
                                "movementType" to MovementType.SALE_DEDUCTION.wireValue,
                                "quantityChange" to -qtySold,
                                "balanceAfter" to newStock,
                                "note" to "Sold on bill $generatedBillNumber",
                                "referenceBillId" to clientRequestId,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                val billPayload = mapOf(
                    "userId" to realUid,
                    "billNumber" to generatedBillNumber,
                    "customerId" to customer.id,
                    "customerName" to customer.name,
                    "customerPhone" to customer.phone,
                    "customerAddress" to customer.address,
                    "customerMohalla" to customer.mohalla,
                    "customerCity" to customer.city,
                    "items" to items.map { it.toMap() },
                    "subtotal" to subtotal,
                    "discount" to safeDiscount,
                    "totalAmount" to totalAmount,
                    "paidAmount" to safePaid,
                    "remainingAmount" to remaining,
                    "paymentStatus" to paymentStatus.wireValue,
                    "notes" to notes.trim().take(300),
                    "clientRequestId" to clientRequestId,
                    "deleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                txn.set(billRef, billPayload)

                var createdPayment: Payment? = null
                if (safePaid > 0.0) {
                    val payPayload = mapOf(
                        "userId" to realUid,
                        "billId" to clientRequestId,
                        "billNumber" to generatedBillNumber,
                        "customerId" to customer.id,
                        "customerName" to customer.name,
                        "customerPhone" to customer.phone,
                        "amount" to safePaid,
                        "paymentMethod" to paymentMethod.wireValue,
                        "note" to "Initial payment on bill $generatedBillNumber",
                        "previousDue" to totalAmount,
                        "remainingAfter" to remaining,
                        "clientRequestId" to paymentId,
                        "deleted" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    txn.set(paymentRef, payPayload)
                    createdPayment = Payment(
                        id = paymentId,
                        userId = realUid,
                        billId = clientRequestId,
                        billNumber = generatedBillNumber,
                        customerId = customer.id,
                        customerName = customer.name,
                        customerPhone = customer.phone,
                        amount = safePaid,
                        paymentMethod = paymentMethod.wireValue,
                        note = "Initial payment on bill $generatedBillNumber",
                        previousDue = totalAmount,
                        remainingAfter = remaining,
                        clientRequestId = paymentId
                    )
                }

                val newBilled = customer.totalBilled + totalAmount
                val newPaid = customer.totalPaid + safePaid
                val newDue = max(0.0, customer.totalDue + remaining)
                txn.update(
                    customerRef,
                    mapOf(
                        "totalBilled" to newBilled,
                        "totalPaid" to newPaid,
                        "totalDue" to newDue,
                        "billsCount" to customer.billsCount + 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val createdBill = Bill(
                    id = clientRequestId,
                    userId = realUid,
                    billNumber = generatedBillNumber,
                    customerId = customer.id,
                    customerName = customer.name,
                    customerPhone = customer.phone,
                    customerAddress = customer.address,
                    customerMohalla = customer.mohalla,
                    customerCity = customer.city,
                    items = items,
                    subtotal = subtotal,
                    discount = safeDiscount,
                    totalAmount = totalAmount,
                    paidAmount = safePaid,
                    remainingAmount = remaining,
                    paymentStatus = paymentStatus.wireValue,
                    notes = notes.trim().take(300),
                    clientRequestId = clientRequestId,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
                BillCreationResult(
                    bill = createdBill,
                    customer = customer.copy(
                        totalBilled = newBilled,
                        totalPaid = newPaid,
                        totalDue = newDue,
                        billsCount = customer.billsCount + 1L
                    ),
                    payment = createdPayment
                )
            }.await()

            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPaymentAtomic(
        billId: String,
        amount: Double,
        paymentMethod: PaymentMethod,
        note: String,
        clientRequestId: String = "pay_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    ): Result<PaymentRecordResult> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/payments/$clientRequestId"
        return try {
            val realUid = requireUserId()
            require(billId.isNotBlank()) { "Bill ID required" }
            require(amount > 0.0) { "Payment amount must be greater than zero" }

            val userRef = userDoc(realUid)
            val billRef = userRef.collection("bills").document(billId)
            val paymentRef = userRef.collection("payments").document(clientRequestId)

            val result = db.runTransaction { txn ->
                val existingPay = txn.get(paymentRef)
                val billSnap = txn.get(billRef)
                if (!billSnap.exists()) throw IllegalStateException("Bill not found")
                val bill = billSnap.toObject(
                    Bill::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )!!
                if (existingPay.exists()) {
                    val payObj = existingPay.toObject(
                        Payment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )!!
                    return@runTransaction PaymentRecordResult(
                        payment = payObj,
                        updatedBill = bill,
                        customerName = bill.customerName,
                        customerPhone = bill.customerPhone
                    )
                }

                if (bill.remainingAmount <= 0.0) {
                    throw IllegalStateException("This bill is already fully paid.")
                }

                val custRef = userRef.collection("customers").document(bill.customerId)
                val custSnap = txn.get(custRef)
                val appliedAmount = amount.coerceAtMost(bill.remainingAmount)
                val newPaid = bill.paidAmount + appliedAmount
                val newRemaining = max(0.0, bill.totalAmount - newPaid)
                val newStatus = when {
                    newRemaining <= 0.001 -> PaymentStatus.FULLY_PAID
                    newPaid > 0.0 -> PaymentStatus.PARTIAL_PAID
                    else -> PaymentStatus.UNPAID
                }

                txn.set(
                    paymentRef,
                    mapOf(
                        "userId" to realUid,
                        "billId" to bill.id,
                        "billNumber" to bill.billNumber,
                        "customerId" to bill.customerId,
                        "customerName" to bill.customerName,
                        "customerPhone" to bill.customerPhone,
                        "amount" to appliedAmount,
                        "paymentMethod" to paymentMethod.wireValue,
                        "note" to note.trim().take(250),
                        "previousDue" to bill.remainingAmount,
                        "remainingAfter" to newRemaining,
                        "clientRequestId" to clientRequestId,
                        "deleted" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                txn.update(
                    billRef,
                    mapOf(
                        "paidAmount" to newPaid,
                        "remainingAmount" to newRemaining,
                        "paymentStatus" to newStatus.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (custSnap.exists()) {
                    val custPaid = (custSnap.getDouble("totalPaid") ?: 0.0) + appliedAmount
                    val custDue = max(0.0, (custSnap.getDouble("totalDue") ?: 0.0) - appliedAmount)
                    txn.update(
                        custRef,
                        mapOf(
                            "totalPaid" to custPaid,
                            "totalDue" to custDue,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val paymentObj = Payment(
                    id = clientRequestId,
                    userId = realUid,
                    billId = bill.id,
                    billNumber = bill.billNumber,
                    customerId = bill.customerId,
                    customerName = bill.customerName,
                    customerPhone = bill.customerPhone,
                    amount = appliedAmount,
                    paymentMethod = paymentMethod.wireValue,
                    note = note.trim().take(250),
                    previousDue = bill.remainingAmount,
                    remainingAfter = newRemaining,
                    clientRequestId = clientRequestId,
                    createdAt = Timestamp.now()
                )
                val updatedBill = bill.copy(
                    paidAmount = newPaid,
                    remainingAmount = newRemaining,
                    paymentStatus = newStatus.wireValue
                )
                PaymentRecordResult(
                    payment = paymentObj,
                    updatedBill = updatedBill,
                    customerName = bill.customerName,
                    customerPhone = bill.customerPhone
                )
            }.await()

            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setBillDeleted(billId: String, deleted: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/bills/$billId"
        return try {
            val realUid = requireUserId()
            val userRef = userDoc(realUid)
            val billRef = userRef.collection("bills").document(billId)

            db.runTransaction { txn ->
                val billSnap = txn.get(billRef)
                if (!billSnap.exists()) throw IllegalStateException("Bill not found")
                val bill = billSnap.toObject(
                    Bill::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )!!
                if (bill.deleted == deleted) return@runTransaction

                val custRef = userRef.collection("customers").document(bill.customerId)
                val custSnap = txn.get(custRef)

                val payload = mutableMapOf<String, Any>(
                    "deleted" to deleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (deleted) payload["deletedAt"] = FieldValue.serverTimestamp()
                txn.update(billRef, payload)

                if (custSnap.exists()) {
                    val currBilled = custSnap.getDouble("totalBilled") ?: 0.0
                    val currPaid = custSnap.getDouble("totalPaid") ?: 0.0
                    val currDue = custSnap.getDouble("totalDue") ?: 0.0
                    val currCount = custSnap.getLong("billsCount") ?: 0L
                    val sign = if (deleted) -1.0 else 1.0
                    val countDelta = if (deleted) -1L else 1L
                    txn.update(
                        custRef,
                        mapOf(
                            "totalBilled" to max(0.0, currBilled + sign * bill.totalAmount),
                            "totalPaid" to max(0.0, currPaid + sign * bill.paidAmount),
                            "totalDue" to max(0.0, currDue + sign * bill.remainingAmount),
                            "billsCount" to max(0L, currCount + countDelta),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Repair Jobs ---

    suspend fun saveRepairJob(
        existingId: String?,
        customer: Customer,
        phoneBrand: String,
        phoneModel: String,
        problemDescription: String,
        repairService: String,
        estimatedCost: Double,
        advancePayment: Double,
        repairStatus: RepairStatus,
        notes: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/repairs"
        return try {
            val realUid = requireUserId()
            require(phoneBrand.trim().isNotEmpty()) { "Phone brand is required" }
            require(phoneModel.trim().isNotEmpty()) { "Phone model is required" }
            require(problemDescription.trim().isNotEmpty()) { "Problem description is required" }
            require(estimatedCost >= 0.0 && advancePayment >= 0.0) { "Amounts must be non-negative" }

            val remaining = max(0.0, estimatedCost - advancePayment)
            val userRef = userDoc(realUid)
            val repairsCol = userRef.collection("repairs")

            if (existingId.isNullOrBlank()) {
                val jobRef = repairsCol.document()
                val jobNum = "JOB-${(System.currentTimeMillis() % 900000L) + 100000L}"
                val custRef = userRef.collection("customers").document(customer.id)

                db.runTransaction { txn ->
                    val custSnap = txn.get(custRef)
                    txn.set(
                        jobRef,
                        mapOf(
                            "userId" to realUid,
                            "jobNumber" to jobNum,
                            "customerId" to customer.id,
                            "customerName" to customer.name,
                            "customerPhone" to customer.phone,
                            "phoneBrand" to phoneBrand.trim().take(60),
                            "phoneModel" to phoneModel.trim().take(80),
                            "problemDescription" to problemDescription.trim().take(400),
                            "repairService" to repairService.ifBlank { "Mobile Repairing" }.trim().take(120),
                            "estimatedCost" to estimatedCost,
                            "advancePayment" to advancePayment,
                            "remainingPayment" to remaining,
                            "repairStatus" to repairStatus.wireValue,
                            "notes" to notes.trim().take(300),
                            "deleted" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (custSnap.exists()) {
                        val repairsCount = (custSnap.getLong("repairsCount") ?: 0L) + 1L
                        txn.update(
                            custRef,
                            mapOf(
                                "repairsCount" to repairsCount,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }.await()
                Result.success(jobRef.id)
            } else {
                repairsCol.document(existingId).update(
                    mapOf(
                        "phoneBrand" to phoneBrand.trim().take(60),
                        "phoneModel" to phoneModel.trim().take(80),
                        "problemDescription" to problemDescription.trim().take(400),
                        "repairService" to repairService.ifBlank { "Mobile Repairing" }.trim().take(120),
                        "estimatedCost" to estimatedCost,
                        "advancePayment" to advancePayment,
                        "remainingPayment" to remaining,
                        "repairStatus" to repairStatus.wireValue,
                        "notes" to notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRepairStatus(
        repairId: String,
        newStatus: RepairStatus,
        linkedBillId: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/repairs/$repairId"
        return try {
            val realUid = requireUserId()
            val payload = mutableMapOf<String, Any>(
                "repairStatus" to newStatus.wireValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!linkedBillId.isNullOrBlank()) {
                payload["linkedBillId"] = linkedBillId
            }
            userDoc(realUid).collection("repairs").document(repairId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setRepairDeleted(repairId: String, deleted: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/repairs/$repairId"
        return try {
            val realUid = requireUserId()
            val payload = mutableMapOf<String, Any>(
                "deleted" to deleted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (deleted) payload["deletedAt"] = FieldValue.serverTimestamp()
            userDoc(realUid).collection("repairs").document(repairId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SMS Logs ---

    suspend fun logSms(
        customerId: String,
        customerName: String,
        customerPhone: String,
        billId: String,
        billNumber: String,
        smsType: SmsType,
        language: String,
        messageBody: String,
        channel: SmsChannel,
        deliveryStatus: SmsDeliveryStatus,
        statusNote: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/sms_logs"
        return try {
            val realUid = requireUserId()
            val docRef = userDoc(realUid).collection("sms_logs").document()
            // Keep optional strings only when non-empty or valid
            val sanitized = buildMap<String, Any> {
                put("userId", realUid)
                put("customerId", customerId)
                put("customerName", customerName.take(100))
                put("customerPhone", customerPhone.take(25))
                if (billId.isNotBlank()) put("billId", billId.take(128))
                if (billNumber.isNotBlank()) put("billNumber", billNumber.take(40))
                put("smsType", smsType.wireValue)
                put("language", if (language == "en") "en" else "hi")
                put("messageBody", messageBody.take(1000))
                put("channel", channel.wireValue)
                put("deliveryStatus", deliveryStatus.wireValue)
                if (statusNote.isNotBlank()) put("statusNote", statusNote.take(250))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(sanitized).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSmsStatus(
        smsId: String,
        status: SmsDeliveryStatus,
        note: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/sms_logs/$smsId"
        return try {
            val realUid = requireUserId()
            userDoc(realUid).collection("sms_logs").document(smsId).update(
                mapOf(
                    "deliveryStatus" to status.wireValue,
                    "statusNote" to note.take(250),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Employees / Restricted Staff Profiles ---

    suspend fun saveEmployee(employee: Employee): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/employees"
        return try {
            val realUid = requireUserId()
            val cleanName = employee.name.trim().take(100)
            val cleanPhone = employee.phone.trim().take(25)
            require(cleanName.isNotEmpty()) { "Employee name is required" }
            require(cleanPhone.length >= 6) { "Valid phone number required" }

            val col = userDoc(realUid).collection("employees")
            if (employee.id.isBlank()) {
                val docRef = col.document()
                docRef.set(
                    mapOf(
                        "userId" to realUid,
                        "name" to cleanName,
                        "phone" to cleanPhone,
                        "role" to EmployeeRole.fromWire(employee.role).wireValue,
                        "active" to employee.active,
                        "canCreateBills" to employee.canCreateBills,
                        "canRecordPayments" to employee.canRecordPayments,
                        "canManageInventory" to employee.canManageInventory,
                        "canViewFinancialReports" to employee.canViewFinancialReports,
                        "canSoftDelete" to employee.canSoftDelete,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                col.document(employee.id).update(
                    mapOf(
                        "name" to cleanName,
                        "phone" to cleanPhone,
                        "role" to EmployeeRole.fromWire(employee.role).wireValue,
                        "active" to employee.active,
                        "canCreateBills" to employee.canCreateBills,
                        "canRecordPayments" to employee.canRecordPayments,
                        "canManageInventory" to employee.canManageInventory,
                        "canViewFinancialReports" to employee.canViewFinancialReports,
                        "canSoftDelete" to employee.canSoftDelete,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEmployee(employeeId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/employees/$employeeId"
        return try {
            val realUid = requireUserId()
            userDoc(realUid).collection("employees").document(employeeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Cloud Backup & Restore (JSON Snapshot) ---

    suspend fun exportCloudBackupJson(userId: String): Result<String> {
        val path = "users/$userId"
        return try {
            val realUid = requireUserId()
            check(realUid == userId) { "User mismatch" }
            val userRef = userDoc(realUid)

            val profileSnap = userRef.get().await()
            val customersSnap = userRef.collection("customers").get().await()
            val productsSnap = userRef.collection("products").get().await()
            val billsSnap = userRef.collection("bills").get().await()
            val paymentsSnap = userRef.collection("payments").get().await()
            val repairsSnap = userRef.collection("repairs").get().await()

            fun docsToArray(docs: List<DocumentSnapshot>): JSONArray {
                val arr = JSONArray()
                for (doc in docs) {
                    val obj = JSONObject()
                    obj.put("_docId", doc.id)
                    val data = doc.data ?: emptyMap()
                    for ((k, v) in data) {
                        when (v) {
                            is Timestamp -> obj.put(k, v.seconds)
                            is List<*> -> {
                                val subArr = JSONArray()
                                for (item in v) {
                                    if (item is Map<*, *>) {
                                        subArr.put(JSONObject(item))
                                    } else {
                                        subArr.put(item)
                                    }
                                }
                                obj.put(k, subArr)
                            }
                            else -> obj.put(k, v)
                        }
                    }
                    arr.put(obj)
                }
                return arr
            }

            val root = JSONObject().apply {
                put("app", "R.P Phone Repair")
                put("backupVersion", 1)
                put("exportedAtEpochSec", Timestamp.now().seconds)
                put("shopName", profileSnap.getString("shopName") ?: "R.P Phone Repair")
                put("customers", docsToArray(customersSnap.documents))
                put("products", docsToArray(productsSnap.documents))
                put("bills", docsToArray(billsSnap.documents))
                put("payments", docsToArray(paymentsSnap.documents))
                put("repairs", docsToArray(repairsSnap.documents))
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun restoreFromBackupJson(jsonText: String): Result<Int> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid"
        return try {
            val realUid = requireUserId()
            val root = JSONObject(jsonText)
            val userRef = userDoc(realUid)
            var restoredCount = 0

            val customersArr = root.optJSONArray("customers") ?: JSONArray()
            for (i in 0 until customersArr.length()) {
                val obj = customersArr.getJSONObject(i)
                val docId = obj.optString("_docId").ifBlank { continue }
                val ref = userRef.collection("customers").document(docId)
                if (!ref.get().await().exists()) {
                    ref.set(
                        mapOf(
                            "userId" to realUid,
                            "name" to obj.optString("name", "Customer").take(100),
                            "phone" to obj.optString("phone", "000000").take(25),
                            "phoneNormalized" to obj.optString("phoneNormalized", "000000").take(20),
                            "address" to obj.optString("address", "").take(250),
                            "mohalla" to obj.optString("mohalla", "").take(120),
                            "city" to obj.optString("city", "").take(100),
                            "totalBilled" to obj.optDouble("totalBilled", 0.0),
                            "totalPaid" to obj.optDouble("totalPaid", 0.0),
                            "totalDue" to obj.optDouble("totalDue", 0.0),
                            "billsCount" to obj.optLong("billsCount", 0L),
                            "repairsCount" to obj.optLong("repairsCount", 0L),
                            "deleted" to obj.optBoolean("deleted", false),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    restoredCount++
                }
            }

            val productsArr = root.optJSONArray("products") ?: JSONArray()
            for (i in 0 until productsArr.length()) {
                val obj = productsArr.getJSONObject(i)
                val docId = obj.optString("_docId").ifBlank { continue }
                val ref = userRef.collection("products").document(docId)
                if (!ref.get().await().exists()) {
                    ref.set(
                        mapOf(
                            "userId" to realUid,
                            "name" to obj.optString("name", "Product").take(120),
                            "category" to obj.optString("category", ProductCategories.ALL.first()).take(60),
                            "purchasePrice" to obj.optDouble("purchasePrice", 0.0),
                            "sellingPrice" to obj.optDouble("sellingPrice", 0.0),
                            "stockQuantity" to obj.optLong("stockQuantity", 0L),
                            "lowStockThreshold" to obj.optLong("lowStockThreshold", 5L),
                            "trackStock" to obj.optBoolean("trackStock", true),
                            "deleted" to obj.optBoolean("deleted", false),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    restoredCount++
                }
            }

            val billsArr = root.optJSONArray("bills") ?: JSONArray()
            for (i in 0 until billsArr.length()) {
                val obj = billsArr.getJSONObject(i)
                val docId = obj.optString("_docId").ifBlank { continue }
                val ref = userRef.collection("bills").document(docId)
                if (!ref.get().await().exists()) {
                    val itemsJson = obj.optJSONArray("items") ?: JSONArray()
                    val itemsList = mutableListOf<Map<String, Any>>()
                    for (j in 0 until itemsJson.length()) {
                        val itemObj = itemsJson.getJSONObject(j)
                        itemsList.add(
                            mapOf(
                                "productId" to itemObj.optString("productId", ""),
                                "productName" to itemObj.optString("productName", "Item"),
                                "category" to itemObj.optString("category", ""),
                                "quantity" to itemObj.optLong("quantity", 1L),
                                "rate" to itemObj.optDouble("rate", 0.0),
                                "purchasePrice" to itemObj.optDouble("purchasePrice", 0.0),
                                "lineTotal" to itemObj.optDouble("lineTotal", 0.0),
                                "trackStock" to itemObj.optBoolean("trackStock", false)
                            )
                        )
                    }
                    if (itemsList.isNotEmpty()) {
                        ref.set(
                            mapOf(
                                "userId" to realUid,
                                "billNumber" to obj.optString("billNumber", "RP-RESTORE").take(40),
                                "customerId" to obj.optString("customerId", "unknown").take(128),
                                "customerName" to obj.optString("customerName", "Customer").take(100),
                                "customerPhone" to obj.optString("customerPhone", "000000").take(25),
                                "customerAddress" to obj.optString("customerAddress", "").take(250),
                                "customerMohalla" to obj.optString("customerMohalla", "").take(120),
                                "customerCity" to obj.optString("customerCity", "").take(100),
                                "items" to itemsList,
                                "subtotal" to obj.optDouble("subtotal", 0.0),
                                "discount" to obj.optDouble("discount", 0.0),
                                "totalAmount" to obj.optDouble("totalAmount", 0.0),
                                "paidAmount" to obj.optDouble("paidAmount", 0.0),
                                "remainingAmount" to obj.optDouble("remainingAmount", 0.0),
                                "paymentStatus" to PaymentStatus.fromWire(obj.optString("paymentStatus")).wireValue,
                                "notes" to obj.optString("notes", "").take(300),
                                "clientRequestId" to obj.optString("clientRequestId", docId).take(128),
                                "deleted" to obj.optBoolean("deleted", false),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        restoredCount++
                    }
                }
            }

            val paymentsArr = root.optJSONArray("payments") ?: JSONArray()
            for (i in 0 until paymentsArr.length()) {
                val obj = paymentsArr.getJSONObject(i)
                val docId = obj.optString("_docId").ifBlank { continue }
                val ref = userRef.collection("payments").document(docId)
                if (!ref.get().await().exists()) {
                    val amt = obj.optDouble("amount", 0.0)
                    if (amt > 0.0) {
                        ref.set(
                            mapOf(
                                "userId" to realUid,
                                "billId" to obj.optString("billId", "restored").take(128),
                                "billNumber" to obj.optString("billNumber", "RP-RESTORE").take(40),
                                "customerId" to obj.optString("customerId", "unknown").take(128),
                                "customerName" to obj.optString("customerName", "Customer").take(100),
                                "customerPhone" to obj.optString("customerPhone", "000000").take(25),
                                "amount" to amt,
                                "paymentMethod" to PaymentMethod.fromWire(obj.optString("paymentMethod")).wireValue,
                                "note" to obj.optString("note", "").take(250),
                                "previousDue" to obj.optDouble("previousDue", amt),
                                "remainingAfter" to obj.optDouble("remainingAfter", 0.0),
                                "clientRequestId" to obj.optString("clientRequestId", docId).take(128),
                                "deleted" to obj.optBoolean("deleted", false),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        restoredCount++
                    }
                }
            }

            val repairsArr = root.optJSONArray("repairs") ?: JSONArray()
            for (i in 0 until repairsArr.length()) {
                val obj = repairsArr.getJSONObject(i)
                val docId = obj.optString("_docId").ifBlank { continue }
                val ref = userRef.collection("repairs").document(docId)
                if (!ref.get().await().exists()) {
                    ref.set(
                        mapOf(
                            "userId" to realUid,
                            "jobNumber" to obj.optString("jobNumber", "JOB-RESTORE").take(40),
                            "customerId" to obj.optString("customerId", "unknown").take(128),
                            "customerName" to obj.optString("customerName", "Customer").take(100),
                            "customerPhone" to obj.optString("customerPhone", "000000").take(25),
                            "phoneBrand" to obj.optString("phoneBrand", "Phone").take(60),
                            "phoneModel" to obj.optString("phoneModel", "Model").take(80),
                            "problemDescription" to obj.optString("problemDescription", "Repair").take(400),
                            "repairService" to obj.optString("repairService", "Mobile Repairing").take(120),
                            "estimatedCost" to obj.optDouble("estimatedCost", 0.0),
                            "advancePayment" to obj.optDouble("advancePayment", 0.0),
                            "remainingPayment" to obj.optDouble("remainingPayment", 0.0),
                            "repairStatus" to RepairStatus.fromWire(obj.optString("repairStatus")).wireValue,
                            "notes" to obj.optString("notes", "").take(300),
                            "deleted" to obj.optBoolean("deleted", false),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    restoredCount++
                }
            }

            Result.success(restoredCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
