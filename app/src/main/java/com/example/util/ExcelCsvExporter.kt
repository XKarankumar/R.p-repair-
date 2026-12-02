package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.Bill
import com.example.data.model.Customer
import com.example.data.model.Payment
import com.example.data.model.Product
import com.example.data.model.RepairJob
import java.io.File
import java.io.FileOutputStream

object ExcelCsvExporter {

    private fun csvEscape(value: String): String {
        val cleaned = value.replace("\"", "\"\"")
        return "\"$cleaned\""
    }

    fun exportAllRecordsCsv(
        context: Context,
        customers: List<Customer>,
        bills: List<Bill>,
        payments: List<Payment>,
        repairs: List<RepairJob>,
        products: List<Product>
    ): Result<File> {
        return try {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportsDir, "RP_Phone_Repair_Records_${System.currentTimeMillis()}.csv")
            val sb = StringBuilder()

            // UTF-8 BOM for clean Excel rendering of Hindi and ₹ symbol
            sb.append('\uFEFF')

            sb.appendLine("=== CUSTOMERS SUMMARY ===")
            sb.appendLine("Name,Mobile,Address,Mohalla,City,Total Billed,Total Paid,Remaining Udhaar,Bills Count,Status")
            customers.forEach { c ->
                sb.appendLine(
                    listOf(
                        csvEscape(c.name),
                        csvEscape(c.phone),
                        csvEscape(c.address),
                        csvEscape(c.mohalla),
                        csvEscape(c.city),
                        c.totalBilled.toString(),
                        c.totalPaid.toString(),
                        c.totalDue.toString(),
                        c.billsCount.toString(),
                        if (c.deleted) "SOFT_DELETED" else "ACTIVE"
                    ).joinToString(",")
                )
            }
            sb.appendLine()

            sb.appendLine("=== BILLS & INVOICES ===")
            sb.appendLine("Bill Number,Date,Customer,Mobile,Items,Subtotal,Discount,Total,Paid,Remaining,Payment Status,Record Status")
            bills.forEach { b ->
                val itemsText = b.items.joinToString(" | ") { "${it.productName} x${it.quantity} @${it.rate}" }
                sb.appendLine(
                    listOf(
                        csvEscape(b.billNumber),
                        csvEscape(formatDateTime(b.createdAt)),
                        csvEscape(b.customerName),
                        csvEscape(b.customerPhone),
                        csvEscape(itemsText),
                        b.subtotal.toString(),
                        b.discount.toString(),
                        b.totalAmount.toString(),
                        b.paidAmount.toString(),
                        b.remainingAmount.toString(),
                        b.paymentStatus,
                        if (b.deleted) "SOFT_DELETED" else "ACTIVE"
                    ).joinToString(",")
                )
            }
            sb.appendLine()

            sb.appendLine("=== PAYMENT LEDGER ===")
            sb.appendLine("Date,Bill Number,Customer,Mobile,Amount Paid,Method,Previous Due,Remaining After,Note")
            payments.forEach { p ->
                sb.appendLine(
                    listOf(
                        csvEscape(formatDateTime(p.createdAt)),
                        csvEscape(p.billNumber),
                        csvEscape(p.customerName),
                        csvEscape(p.customerPhone),
                        p.amount.toString(),
                        p.paymentMethod,
                        p.previousDue.toString(),
                        p.remainingAfter.toString(),
                        csvEscape(p.note)
                    ).joinToString(",")
                )
            }
            sb.appendLine()

            sb.appendLine("=== REPAIR JOBS ===")
            sb.appendLine("Job Number,Date,Customer,Mobile,Device,Problem,Service,Estimated,Advance,Remaining,Status")
            repairs.forEach { r ->
                sb.appendLine(
                    listOf(
                        csvEscape(r.jobNumber),
                        csvEscape(formatDateTime(r.createdAt)),
                        csvEscape(r.customerName),
                        csvEscape(r.customerPhone),
                        csvEscape("${r.phoneBrand} ${r.phoneModel}"),
                        csvEscape(r.problemDescription),
                        csvEscape(r.repairService),
                        r.estimatedCost.toString(),
                        r.advancePayment.toString(),
                        r.remainingPayment.toString(),
                        r.repairStatus
                    ).joinToString(",")
                )
            }
            sb.appendLine()

            sb.appendLine("=== INVENTORY STOCK ===")
            sb.appendLine("Product,Category,Purchase Price,Selling Price,Stock Qty,Low Threshold,Track Stock")
            products.forEach { p ->
                sb.appendLine(
                    listOf(
                        csvEscape(p.name),
                        csvEscape(p.category),
                        p.purchasePrice.toString(),
                        p.sellingPrice.toString(),
                        p.stockQuantity.toString(),
                        p.lowStockThreshold.toString(),
                        p.trackStock.toString()
                    ).joinToString(",")
                )
            }

            FileOutputStream(file).use { out ->
                out.write(sb.toString().toByteArray(Charsets.UTF_8))
            }
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun exportJsonBackupFile(context: Context, jsonContent: String): Result<File> {
        return try {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportsDir, "RP_Phone_Repair_Backup_${System.currentTimeMillis()}.json")
            FileOutputStream(file).use { out ->
                out.write(jsonContent.toByteArray(Charsets.UTF_8))
            }
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }
}
