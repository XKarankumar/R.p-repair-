package com.example.util

import androidx.compose.runtime.staticCompositionLocalOf
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

data class AppStrings(
    val isHindi: Boolean,
    val appTitle: String,
    val tagline: String,
    val navDashboard: String,
    val navCustomers: String,
    val navBilling: String,
    val navInventory: String,
    val navSettings: String,
    val cloudSynced: String,
    val offlinePendingSync: String,
    val todaysSales: String,
    val todaysCollection: String,
    val totalUdhaar: String,
    val totalCustomers: String,
    val totalRepairs: String,
    val pendingPayments: String,
    val monthlyRevenue: String,
    val recentTransactions: String,
    val searchPlaceholder: String,
    val newBill: String,
    val newCustomerBill: String,
    val newRepair: String,
    val recordPayment: String,
    val customers: String,
    val addCustomer: String,
    val customerName: String,
    val mobileNumber: String,
    val addressOptional: String,
    val mohalla: String,
    val cityOptional: String,
    val save: String,
    val cancel: String,
    val total: String,
    val paid: String,
    val remaining: String,
    val discount: String,
    val subtotal: String,
    val unpaid: String,
    val partialPaid: String,
    val fullyPaid: String,
    val reports: String,
    val udhaarLedger: String,
    val inventory: String,
    val repairs: String,
    val smsCenter: String,
    val settings: String,
    val logout: String,
    val daily: String,
    val weekly: String,
    val monthly: String,
    val received: String,
    val inProgress: String,
    val ready: String,
    val delivered: String,
    val stockIn: String,
    val stockOut: String,
    val lowStock: String,
    val sendSms: String,
    val sharePdf: String,
    val printInvoice: String,
    val exportExcel: String,
    val backupCloud: String,
    val restoreBackup: String,
    val recycleBin: String,
    val staffModeActive: String
)

val EnglishStrings = AppStrings(
    isHindi = false,
    appTitle = "R.P Phone Repair",
    tagline = "Smart Shop Management",
    navDashboard = "Home",
    navCustomers = "Customers",
    navBilling = "Bills",
    navInventory = "Stock & Jobs",
    navSettings = "Settings",
    cloudSynced = "Cloud Synced",
    offlinePendingSync = "Offline · Sync Pending",
    todaysSales = "Today's Sales",
    todaysCollection = "Today's Collection",
    totalUdhaar = "Total Udhaar",
    totalCustomers = "Customers",
    totalRepairs = "Active Repairs",
    pendingPayments = "Pending Bills",
    monthlyRevenue = "Monthly Revenue",
    recentTransactions = "Recent Transactions",
    searchPlaceholder = "Search name, mobile, mohalla, bill#, item, udhaar...",
    newBill = "New Bill",
    newCustomerBill = "Customer + Bill",
    newRepair = "New Repair",
    recordPayment = "Receive Payment",
    customers = "Customers",
    addCustomer = "Add Customer",
    customerName = "Customer Name",
    mobileNumber = "Mobile Number",
    addressOptional = "Address (Optional)",
    mohalla = "Mohalla / Area",
    cityOptional = "City (Optional)",
    save = "Save",
    cancel = "Cancel",
    total = "Total",
    paid = "Paid",
    remaining = "Remaining",
    discount = "Discount",
    subtotal = "Subtotal",
    unpaid = "UNPAID",
    partialPaid = "PARTIAL PAID",
    fullyPaid = "FULLY PAID",
    reports = "Reports",
    udhaarLedger = "Udhaar Ledger",
    inventory = "Inventory",
    repairs = "Repairs",
    smsCenter = "SMS History",
    settings = "Settings",
    logout = "Secure Logout",
    daily = "Daily",
    weekly = "Weekly",
    monthly = "Monthly",
    received = "Received",
    inProgress = "In Progress",
    ready = "Ready",
    delivered = "Delivered",
    stockIn = "Stock In",
    stockOut = "Stock Out",
    lowStock = "Low Stock",
    sendSms = "Send SMS",
    sharePdf = "Share PDF",
    printInvoice = "Print",
    exportExcel = "Export Excel (CSV)",
    backupCloud = "Export Backup",
    restoreBackup = "Restore Backup",
    recycleBin = "Recycle Bin",
    staffModeActive = "Staff Mode (Restricted)"
)

val HindiStrings = AppStrings(
    isHindi = true,
    appTitle = "R.P Phone Repair",
    tagline = "स्मार्ट शॉप मैनेजमेंट",
    navDashboard = "होम",
    navCustomers = "ग्राहक",
    navBilling = "बिल",
    navInventory = "स्टॉक / रिपेयर",
    navSettings = "सेटिंग्स",
    cloudSynced = "क्लाउड सिंक है",
    offlinePendingSync = "ऑफ़लाइन · सिंक बाकी",
    todaysSales = "आज की बिक्री",
    todaysCollection = "आज की वसूली",
    totalUdhaar = "कुल उधार",
    totalCustomers = "कुल ग्राहक",
    totalRepairs = "रिपेयर जॉब्स",
    pendingPayments = "बाकी बिल",
    monthlyRevenue = "मासिक बिक्री",
    recentTransactions = "हाल के लेन-देन",
    searchPlaceholder = "नाम, मोबाइल, मोहल्ला, बिल नं., सामान या उधार खोजें...",
    newBill = "नया बिल",
    newCustomerBill = "नया ग्राहक + बिल",
    newRepair = "नया रिपेयर",
    recordPayment = "पेमेंट जमा करें",
    customers = "ग्राहक सूची",
    addCustomer = "ग्राहक जोड़ें",
    customerName = "ग्राहक का नाम",
    mobileNumber = "मोबाइल नंबर",
    addressOptional = "पता (वैकल्पिक)",
    mohalla = "मोहल्ला / क्षेत्र",
    cityOptional = "शहर (वैकल्पिक)",
    save = "सेव करें",
    cancel = "रद्द करें",
    total = "कुल राशि",
    paid = "जमा",
    remaining = "बाकी उधार",
    discount = "छूट",
    subtotal = "उप-योग",
    unpaid = "बाकी (UNPAID)",
    partialPaid = "आंशिक जमा",
    fullyPaid = "पूरा जमा",
    reports = "रिपोर्ट्स",
    udhaarLedger = "उधार खाता",
    inventory = "इन्वेंटरी",
    repairs = "रिपेयर",
    smsCenter = "SMS इतिहास",
    settings = "सेटिंग्स",
    logout = "लॉगआउट",
    daily = "दैनिक",
    weekly = "साप्ताहिक",
    monthly = "मासिक",
    received = "प्राप्त हुआ",
    inProgress = "काम जारी",
    ready = "तैयार है",
    delivered = "डिलीवर हुआ",
    stockIn = "स्टॉक जोड़ें",
    stockOut = "स्टॉक घटाएं",
    lowStock = "कम स्टॉक",
    sendSms = "SMS भेजें",
    sharePdf = "PDF शेयर",
    printInvoice = "प्रिंट करें",
    exportExcel = "एक्सेल (CSV) एक्सपोर्ट",
    backupCloud = "बैकअप लें",
    restoreBackup = "बैकअप रीस्टोर",
    recycleBin = "रीसायकल बिन",
    staffModeActive = "स्टाफ मोड (सीमित)"
)

val LocalAppStrings = staticCompositionLocalOf { EnglishStrings }

fun stringsForLanguage(code: String): AppStrings =
    if (code == "hi") HindiStrings else EnglishStrings

fun formatInr(amount: Double): String {
    val rounded = if (kotlin.math.abs(amount - amount.roundToLong()) < 0.005) {
        amount.roundToLong().toString()
    } else {
        String.format(Locale.US, "%.2f", amount)
    }
    return try {
        val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))
        if (kotlin.math.abs(amount - amount.roundToLong()) < 0.005) {
            "₹${nf.format(amount.roundToLong())}"
        } else {
            nf.minimumFractionDigits = 2
            nf.maximumFractionDigits = 2
            "₹${nf.format(amount)}"
        }
    } catch (_: Exception) {
        "₹$rounded"
    }
}

fun formatInrPlain(amount: Double): String {
    return if (kotlin.math.abs(amount - amount.roundToLong()) < 0.005) {
        "₹${amount.roundToLong()}"
    } else {
        "₹${String.format(Locale.US, "%.2f", amount)}"
    }
}

fun formatDateTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(date)
}

fun formatDateShort(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date)
}
