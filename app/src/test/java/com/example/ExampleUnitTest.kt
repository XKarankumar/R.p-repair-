package com.example

import com.example.data.model.Bill
import com.example.data.model.BillLineItem
import com.example.data.model.Payment
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.SmsType
import com.example.data.model.normalizePhone
import com.example.util.SmsHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun normalizePhone_extractsLast10DigitsForIndiaNumbers() {
        assertEquals("9876543210", normalizePhone("+91 98765-43210"))
        assertEquals("9876543210", normalizePhone("09876543210"))
        assertEquals("9876543210", normalizePhone("9876543210"))
    }

    @Test
    fun billSmsDraft_generatesHindiNewUdhaarMessage() {
        val bill = Bill(
            id = "b1",
            billNumber = "RP-1001",
            customerId = "c1",
            customerName = "Rahul",
            customerPhone = "9876543210",
            items = listOf(BillLineItem(productName = "Mobile Glass", quantity = 1, rate = 70.0, lineTotal = 70.0)),
            subtotal = 70.0,
            totalAmount = 70.0,
            paidAmount = 0.0,
            remainingAmount = 70.0,
            paymentStatus = PaymentStatus.UNPAID.wireValue
        )

        val draft = SmsHelper.buildBillSmsDraft(bill)
        assertEquals(SmsType.NEW_UDHAAR, draft.smsType)
        assertTrue(draft.hindiMessage.contains("Namaste Rahul ji!"))
        assertTrue(draft.hindiMessage.contains("Mobile Glass"))
        assertTrue(draft.hindiMessage.contains("Total Bill: ₹70"))
        assertTrue(draft.hindiMessage.contains("Paid: ₹0"))
        assertTrue(draft.hindiMessage.contains("Remaining Udhaar: ₹70"))
        assertTrue(draft.hindiMessage.contains("Dhanyavaad!"))
    }

    @Test
    fun paymentSmsDraft_generatesPartialAndFullPaymentHindiMessages() {
        val partialBill = Bill(
            id = "b1",
            billNumber = "RP-1001",
            customerId = "c1",
            customerName = "Rahul",
            customerPhone = "9876543210",
            totalAmount = 70.0,
            paidAmount = 30.0,
            remainingAmount = 40.0,
            paymentStatus = PaymentStatus.PARTIAL_PAID.wireValue
        )
        val p1 = Payment(id = "p1", billId = "b1", amount = 30.0)
        val partialDraft = SmsHelper.buildPaymentSmsDraft(partialBill, p1)
        assertEquals(SmsType.PARTIAL_PAYMENT, partialDraft.smsType)
        assertTrue(partialDraft.hindiMessage.contains("Aapne ₹30 jama kiye hain."))
        assertTrue(partialDraft.hindiMessage.contains("Total Paid: ₹30"))
        assertTrue(partialDraft.hindiMessage.contains("Remaining Udhaar: ₹40"))

        val fullBill = partialBill.copy(
            paidAmount = 70.0,
            remainingAmount = 0.0,
            paymentStatus = PaymentStatus.FULLY_PAID.wireValue
        )
        val p2 = Payment(id = "p2", billId = "b1", amount = 40.0)
        val fullDraft = SmsHelper.buildPaymentSmsDraft(fullBill, p2)
        assertEquals(SmsType.FULL_PAYMENT, fullDraft.smsType)
        assertTrue(fullDraft.hindiMessage.contains("FULL PAID"))
        assertTrue(fullDraft.hindiMessage.contains("Paid: ₹70"))
        assertTrue(fullDraft.hindiMessage.contains("Remaining: ₹0"))
    }

    @Test
    fun productProfitAndLowStockCalculationsAreAccurate() {
        val glass = Product(
            name = "Mobile Glass",
            purchasePrice = 30.0,
            sellingPrice = 70.0,
            stockQuantity = 2L,
            lowStockThreshold = 3L,
            trackStock = true
        )
        assertEquals(40.0, glass.unitProfit, 0.001)
        assertTrue(glass.lowStockAlert)
    }
}
