package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.model.Bill
import com.example.data.model.Payment
import com.example.data.model.RepairJob
import com.example.data.model.SmsType

data class SmsDraft(
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val billId: String,
    val billNumber: String,
    val smsType: SmsType,
    val hindiMessage: String,
    val englishMessage: String
)

object SmsHelper {

    fun buildBillSmsDraft(
        bill: Bill,
        shopName: String = "R.P Phone Repair"
    ): SmsDraft {
        val itemLabel = bill.summaryProductLabel
        val totalStr = formatInrPlain(bill.totalAmount)
        val paidStr = formatInrPlain(bill.paidAmount)
        val remStr = formatInrPlain(bill.remainingAmount)

        return if (bill.remainingAmount <= 0.001) {
            val hi = """
                Namaste ${bill.customerName} ji!
                Aapka $shopName ka $totalStr ka bill (${bill.billNumber}) successfully FULL PAID ho gaya hai.
                Total Bill: $totalStr
                Paid: $paidStr
                Remaining: ₹0
                Dhanyavaad!
            """.trimIndent()

            val en = """
                Hello ${bill.customerName},
                Your bill ${bill.billNumber} for $itemLabel at $shopName is FULLY PAID.
                Total Bill: $totalStr
                Paid: $paidStr
                Remaining: ₹0
                Thank you!
            """.trimIndent()

            SmsDraft(
                customerId = bill.customerId,
                customerName = bill.customerName,
                customerPhone = bill.customerPhone,
                billId = bill.id,
                billNumber = bill.billNumber,
                smsType = SmsType.FULL_PAYMENT,
                hindiMessage = hi,
                englishMessage = en
            )
        } else {
            val hi = """
                Namaste ${bill.customerName} ji!
                $shopName par aapka $itemLabel ka bill $totalStr bana hai.
                Total Bill: $totalStr
                Paid: $paidStr
                Remaining Udhaar: $remStr
                Dhanyavaad!
            """.trimIndent()

            val en = """
                Hello ${bill.customerName},
                Your bill ${bill.billNumber} for $itemLabel at $shopName is $totalStr.
                Total Bill: $totalStr
                Paid: $paidStr
                Remaining Due: $remStr
                Thank you!
            """.trimIndent()

            SmsDraft(
                customerId = bill.customerId,
                customerName = bill.customerName,
                customerPhone = bill.customerPhone,
                billId = bill.id,
                billNumber = bill.billNumber,
                smsType = SmsType.NEW_UDHAAR,
                hindiMessage = hi,
                englishMessage = en
            )
        }
    }

    fun buildPaymentSmsDraft(
        bill: Bill,
        payment: Payment,
        shopName: String = "R.P Phone Repair"
    ): SmsDraft {
        val totalStr = formatInrPlain(bill.totalAmount)
        val justPaidStr = formatInrPlain(payment.amount)
        val totalPaidStr = formatInrPlain(bill.paidAmount)
        val remStr = formatInrPlain(bill.remainingAmount)

        return if (bill.remainingAmount <= 0.001) {
            val hi = """
                Namaste ${bill.customerName} ji!
                Aapka $shopName ka $totalStr ka bill successfully FULL PAID ho gaya hai.
                Total Bill: $totalStr
                Paid: $totalPaidStr
                Remaining: ₹0
                Dhanyavaad!
            """.trimIndent()

            val en = """
                Hello ${bill.customerName},
                We received $justPaidStr. Your $shopName bill ${bill.billNumber} ($totalStr) is now FULLY PAID.
                Total Bill: $totalStr
                Paid: $totalPaidStr
                Remaining: ₹0
                Thank you!
            """.trimIndent()

            SmsDraft(
                customerId = bill.customerId,
                customerName = bill.customerName,
                customerPhone = bill.customerPhone,
                billId = bill.id,
                billNumber = bill.billNumber,
                smsType = SmsType.FULL_PAYMENT,
                hindiMessage = hi,
                englishMessage = en
            )
        } else {
            val hi = """
                Namaste ${bill.customerName} ji!
                Aapka $shopName bill $totalStr tha.
                Aapne $justPaidStr jama kiye hain.
                Total Bill: $totalStr
                Total Paid: $totalPaidStr
                Remaining Udhaar: $remStr
                Dhanyavaad!
            """.trimIndent()

            val en = """
                Hello ${bill.customerName},
                Payment of $justPaidStr received at $shopName for bill ${bill.billNumber}.
                Total Bill: $totalStr
                Total Paid: $totalPaidStr
                Remaining Due: $remStr
                Thank you!
            """.trimIndent()

            SmsDraft(
                customerId = bill.customerId,
                customerName = bill.customerName,
                customerPhone = bill.customerPhone,
                billId = bill.id,
                billNumber = bill.billNumber,
                smsType = SmsType.PARTIAL_PAYMENT,
                hindiMessage = hi,
                englishMessage = en
            )
        }
    }

    fun buildRepairSmsDraft(
        job: RepairJob,
        shopName: String = "R.P Phone Repair"
    ): SmsDraft {
        val est = formatInrPlain(job.estimatedCost)
        val adv = formatInrPlain(job.advancePayment)
        val rem = formatInrPlain(job.remainingPayment)
        val device = "${job.phoneBrand} ${job.phoneModel}".trim()

        val hi = """
            Namaste ${job.customerName} ji!
            $shopName: Aapke $device (${job.jobNumber}) ka status ab ${job.repairStatus} hai.
            Estimated Cost: $est | Advance: $adv | Remaining: $rem
            Dhanyavaad!
        """.trimIndent()

        val en = """
            Hello ${job.customerName},
            $shopName Update: Your $device (${job.jobNumber}) repair status is now ${job.repairStatus}.
            Estimated: $est | Advance: $adv | Remaining: $rem
            Thank you!
        """.trimIndent()

        return SmsDraft(
            customerId = job.customerId,
            customerName = job.customerName,
            customerPhone = job.customerPhone,
            billId = job.linkedBillId,
            billNumber = job.jobNumber,
            smsType = SmsType.REPAIR_UPDATE,
            hindiMessage = hi,
            englishMessage = en
        )
    }

    /**
     * Opens the device's default SMS app with recipient and message body prefilled.
     * Requires zero restricted permissions and complies with Google Play policy.
     */
    fun openDeviceSmsApp(context: Context, phone: String, message: String): Boolean {
        return try {
            val cleanPhone = phone.filter { it.isDigit() || it == '+' }
            val uri = Uri.parse("smsto:$cleanPhone")
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareTextToWhatsAppOrApps(context: Context, phone: String, message: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "Send message to $phone").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }
}
