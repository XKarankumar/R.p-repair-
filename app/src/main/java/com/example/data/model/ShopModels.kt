package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object ProductCategories {
    val ALL = listOf(
        "Mobile Glass",
        "Tempered Glass",
        "Mobile Battery",
        "Mobile Folder",
        "Display",
        "Mobile Cover",
        "Charger",
        "Charging Jack",
        "Speaker",
        "Microphone",
        "Software Repair",
        "Mobile Repairing",
        "Other Accessories",
        "Custom Services"
    )
}

enum class PaymentStatus(val wireValue: String) {
    UNPAID("UNPAID"),
    PARTIAL_PAID("PARTIAL_PAID"),
    FULLY_PAID("FULLY_PAID");

    companion object {
        fun fromWire(raw: String?): PaymentStatus =
            entries.firstOrNull { it.wireValue == raw } ?: UNPAID
    }
}

enum class PaymentMethod(val wireValue: String) {
    CASH("CASH"),
    UPI("UPI"),
    CARD("CARD"),
    BANK_TRANSFER("BANK_TRANSFER");

    companion object {
        fun fromWire(raw: String?): PaymentMethod =
            entries.firstOrNull { it.wireValue == raw } ?: CASH
    }
}

enum class RepairStatus(val wireValue: String) {
    RECEIVED("RECEIVED"),
    IN_PROGRESS("IN_PROGRESS"),
    READY("READY"),
    DELIVERED("DELIVERED");

    companion object {
        fun fromWire(raw: String?): RepairStatus =
            entries.firstOrNull { it.wireValue == raw } ?: RECEIVED
    }
}

enum class MovementType(val wireValue: String) {
    STOCK_IN("STOCK_IN"),
    STOCK_OUT("STOCK_OUT"),
    SALE_DEDUCTION("SALE_DEDUCTION"),
    ADJUSTMENT("ADJUSTMENT");

    companion object {
        fun fromWire(raw: String?): MovementType =
            entries.firstOrNull { it.wireValue == raw } ?: ADJUSTMENT
    }
}

enum class SmsType(val wireValue: String) {
    NEW_UDHAAR("NEW_UDHAAR"),
    PARTIAL_PAYMENT("PARTIAL_PAYMENT"),
    FULL_PAYMENT("FULL_PAYMENT"),
    REPAIR_UPDATE("REPAIR_UPDATE"),
    CUSTOM("CUSTOM");

    companion object {
        fun fromWire(raw: String?): SmsType =
            entries.firstOrNull { it.wireValue == raw } ?: CUSTOM
    }
}

enum class SmsChannel(val wireValue: String) {
    SMS_APP("SMS_APP"),
    SMS_GATEWAY("SMS_GATEWAY");

    companion object {
        fun fromWire(raw: String?): SmsChannel =
            entries.firstOrNull { it.wireValue == raw } ?: SMS_APP
    }
}

enum class SmsDeliveryStatus(val wireValue: String) {
    DRAFTED("DRAFTED"),
    HANDED_TO_SMS_APP("HANDED_TO_SMS_APP"),
    SENT("SENT"),
    DELIVERED("DELIVERED"),
    FAILED("FAILED");

    companion object {
        fun fromWire(raw: String?): SmsDeliveryStatus =
            entries.firstOrNull { it.wireValue == raw } ?: DRAFTED
    }
}

enum class EmployeeRole(val wireValue: String) {
    TECHNICIAN("TECHNICIAN"),
    CASHIER("CASHIER"),
    MANAGER("MANAGER");

    companion object {
        fun fromWire(raw: String?): EmployeeRole =
            entries.firstOrNull { it.wireValue == raw } ?: TECHNICIAN
    }
}

@Keep
@IgnoreExtraProperties
data class ShopProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopName: String = "R.P Phone Repair",
    val shopTagline: String = "Smart Mobile Care & Accessories",
    val shopAddress: String = "",
    val shopPhone: String = "",
    val ownerName: String = "",
    val gstOrTag: String = "",
    val language: String = "en",
    val smsLanguage: String = "hi",
    val autoDraftSms: Boolean = true,
    val invoiceHeaderNote: String = "Genuine Parts & Trusted Service",
    val invoiceFooterNote: String = "Thank you for visiting R.P Phone Repair!",
    val nextBillNumber: Long = 1001L,
    val ownerPinHash: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val phoneNormalized: String = "",
    val address: String = "",
    val mohalla: String = "",
    val city: String = "",
    val totalBilled: Double = 0.0,
    val totalPaid: Double = 0.0,
    val totalDue: Double = 0.0,
    val billsCount: Long = 0L,
    val repairsCount: Long = 0L,
    val deleted: Boolean = false,
    val deletedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = ProductCategories.ALL.first(),
    val purchasePrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val stockQuantity: Long = 0L,
    val lowStockThreshold: Long = 5L,
    val trackStock: Boolean = true,
    val deleted: Boolean = false,
    val deletedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val unitProfit: Double get() = sellingPrice - purchasePrice
    val lowStockAlert: Boolean get() = trackStock && stockQuantity <= lowStockThreshold
}

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val movementType: String = MovementType.ADJUSTMENT.wireValue,
    val quantityChange: Long = 0L,
    val balanceAfter: Long = 0L,
    val note: String = "",
    val referenceBillId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BillLineItem(
    val productId: String = "",
    val productName: String = "",
    val category: String = "",
    val quantity: Long = 1L,
    val rate: Double = 0.0,
    val purchasePrice: Double = 0.0,
    val lineTotal: Double = 0.0,
    val trackStock: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "productName" to productName,
        "category" to category,
        "quantity" to quantity,
        "rate" to rate,
        "purchasePrice" to purchasePrice,
        "lineTotal" to lineTotal,
        "trackStock" to trackStock
    )
}

@Keep
@IgnoreExtraProperties
data class Bill(
    @DocumentId val id: String = "",
    val userId: String = "",
    val billNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val customerMohalla: String = "",
    val customerCity: String = "",
    val items: List<BillLineItem> = emptyList(),
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val paymentStatus: String = PaymentStatus.UNPAID.wireValue,
    val notes: String = "",
    val clientRequestId: String = "",
    val deleted: Boolean = false,
    val deletedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: PaymentStatus get() = PaymentStatus.fromWire(paymentStatus)
    val summaryProductLabel: String
        get() = when {
            items.isEmpty() -> "Service"
            items.size == 1 -> items.first().productName
            else -> "${items.first().productName} +${items.size - 1}"
        }
}

@Keep
@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val billId: String = "",
    val billNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val amount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.wireValue,
    val note: String = "",
    val previousDue: Double = 0.0,
    val remainingAfter: Double = 0.0,
    val clientRequestId: String = "",
    val deleted: Boolean = false,
    val deletedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RepairJob(
    @DocumentId val id: String = "",
    val userId: String = "",
    val jobNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val phoneBrand: String = "",
    val phoneModel: String = "",
    val problemDescription: String = "",
    val repairService: String = "",
    val estimatedCost: Double = 0.0,
    val advancePayment: Double = 0.0,
    val remainingPayment: Double = 0.0,
    val repairStatus: String = RepairStatus.RECEIVED.wireValue,
    val linkedBillId: String = "",
    val notes: String = "",
    val deleted: Boolean = false,
    val deletedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: RepairStatus get() = RepairStatus.fromWire(repairStatus)
}

@Keep
@IgnoreExtraProperties
data class SmsLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val billId: String = "",
    val billNumber: String = "",
    val smsType: String = SmsType.NEW_UDHAAR.wireValue,
    val language: String = "hi",
    val messageBody: String = "",
    val channel: String = SmsChannel.SMS_APP.wireValue,
    val deliveryStatus: String = SmsDeliveryStatus.DRAFTED.wireValue,
    val statusNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Employee(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val role: String = EmployeeRole.TECHNICIAN.wireValue,
    val active: Boolean = true,
    val canCreateBills: Boolean = true,
    val canRecordPayments: Boolean = true,
    val canManageInventory: Boolean = false,
    val canViewFinancialReports: Boolean = false,
    val canSoftDelete: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun normalizePhone(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return if (digits.length > 10) digits.takeLast(10) else digits
}
