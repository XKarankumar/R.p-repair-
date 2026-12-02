package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.ShopProfile
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object PdfInvoiceGenerator {

    fun generateBillPdf(
        context: Context,
        bill: Bill,
        profile: ShopProfile
    ): Result<File> {
        return try {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeBill = bill.billNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val file = File(exportsDir, "Invoice_${safeBill}.pdf")

            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
            val page = document.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            drawInvoicePage(context, canvas, bill, profile)

            document.finishPage(page)
            FileOutputStream(file).use { out ->
                document.writeTo(out)
            }
            document.close()
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun drawInvoicePage(
        context: Context,
        canvas: Canvas,
        bill: Bill,
        profile: ShopProfile
    ) {
        val margin = 36f
        val pageWidth = 595f
        val contentRight = pageWidth - margin

        val bluePrimary = Color.parseColor("#0B4D81")
        val blueLight = Color.parseColor("#E3F2FD")
        val darkText = Color.parseColor("#0F172A")
        val mutedText = Color.parseColor("#475569")
        val borderGray = Color.parseColor("#CBD5E1")

        // Header band
        val headerPaint = Paint().apply { color = bluePrimary; style = Paint.Style.FILL }
        canvas.drawRoundRect(RectF(margin, 28f, contentRight, 134f), 12f, 12f, headerPaint)

        // Logo thumbnail
        try {
            val logoBmp = BitmapFactory.decodeResource(context.resources, R.drawable.ic_rp_logo_fg_1796233943474)
            if (logoBmp != null) {
                val scaled = Bitmap.createScaledBitmap(logoBmp, 64, 64, true)
                canvas.drawBitmap(scaled, margin + 16f, 48f, null)
            }
        } catch (_: Exception) {
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DBEAFE")
            textSize = 11f
        }
        val shopName = profile.shopName.ifBlank { "R.P Phone Repair" }
        canvas.drawText(shopName, margin + 94f, 64f, titlePaint)
        canvas.drawText(
            profile.shopTagline.ifBlank { "Smart Mobile Care & Accessories" },
            margin + 94f,
            82f,
            subtitlePaint
        )
        if (profile.shopAddress.isNotBlank()) {
            canvas.drawText(profile.shopAddress.take(65), margin + 94f, 99f, subtitlePaint)
        }
        val phoneLine = buildString {
            if (profile.shopPhone.isNotBlank()) append("Ph: ${profile.shopPhone}")
            if (profile.gstOrTag.isNotBlank()) {
                if (isNotEmpty()) append("  |  ")
                append(profile.gstOrTag)
            }
        }
        if (phoneLine.isNotBlank()) {
            canvas.drawText(phoneLine, margin + 94f, 116f, subtitlePaint)
        }

        // Invoice badge on top right
        val invoiceLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("INVOICE", contentRight - 18f, 62f, invoiceLabelPaint)
        invoiceLabelPaint.textSize = 12f
        canvas.drawText(bill.billNumber, contentRight - 18f, 82f, invoiceLabelPaint)
        subtitlePaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(formatDateTime(bill.createdAt), contentRight - 18f, 102f, subtitlePaint)
        subtitlePaint.textAlign = Paint.Align.LEFT

        // Customer details box
        var y = 156f
        val boxPaint = Paint().apply { color = blueLight; style = Paint.Style.FILL }
        canvas.drawRoundRect(RectF(margin, y, contentRight, y + 82f), 8f, 8f, boxPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bluePrimary
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 12f
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        canvas.drawText("BILL TO", margin + 14f, y + 18f, labelPaint)
        canvas.drawText(bill.customerName, margin + 14f, y + 36f, bodyBoldPaint)
        canvas.drawText("Mobile: ${bill.customerPhone}", margin + 14f, y + 54f, bodyPaint)
        val fullAddr = listOf(bill.customerAddress, bill.customerMohalla, bill.customerCity)
            .filter { it.isNotBlank() }
            .joinToString(", ")
        if (fullAddr.isNotBlank()) {
            canvas.drawText("Address: ${fullAddr.take(70)}", margin + 14f, y + 71f, bodyPaint)
        }

        // Status pill on right inside customer box
        val statusColor = when (bill.paymentStatus) {
            "FULLY_PAID" -> Color.parseColor("#00796B")
            "PARTIAL_PAID" -> Color.parseColor("#D97706")
            else -> Color.parseColor("#C62828")
        }
        val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusColor
            textSize = 12f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("STATUS: ${bill.paymentStatus.replace('_', ' ')}", contentRight - 14f, y + 36f, statusPaint)

        // Items table header
        y += 102f
        val tableHeaderPaint = Paint().apply { color = bluePrimary; style = Paint.Style.FILL }
        canvas.drawRect(margin, y, contentRight, y + 28f, tableHeaderPaint)

        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("#", margin + 10f, y + 18f, thPaint)
        canvas.drawText("Product / Service", margin + 36f, y + 18f, thPaint)
        thPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Qty", margin + 335f, y + 18f, thPaint)
        canvas.drawText("Rate", margin + 425f, y + 18f, thPaint)
        canvas.drawText("Amount", contentRight - 10f, y + 18f, thPaint)
        thPaint.textAlign = Paint.Align.LEFT

        y += 28f
        val rowStrokePaint = Paint().apply {
            color = borderGray
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        val rowTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 11.5f
        }
        val rowRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 11.5f
            textAlign = Paint.Align.RIGHT
        }

        bill.items.take(18).forEachIndexed { idx, item ->
            val rowH = 26f
            canvas.drawText("${idx + 1}", margin + 10f, y + 17f, rowTextPaint)
            canvas.drawText(item.productName.take(36), margin + 36f, y + 17f, rowTextPaint)
            canvas.drawText("${item.quantity}", margin + 335f, y + 17f, rowRightPaint)
            canvas.drawText(formatInrPlain(item.rate), margin + 425f, y + 17f, rowRightPaint)
            canvas.drawText(formatInrPlain(item.lineTotal), contentRight - 10f, y + 17f, rowRightPaint)
            canvas.drawLine(margin, y + rowH, contentRight, y + rowH, rowStrokePaint)
            y += rowH
        }

        // Totals Summary Box
        y += 18f
        val summaryLeft = contentRight - 220f
        canvas.drawRoundRect(RectF(summaryLeft, y, contentRight, y + 126f), 8f, 8f, boxPaint)

        val sumLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 11.5f
        }
        val sumValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 11.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        canvas.drawText("Subtotal:", summaryLeft + 14f, y + 22f, sumLabelPaint)
        canvas.drawText(formatInrPlain(bill.subtotal), contentRight - 14f, y + 22f, sumValPaint)

        canvas.drawText("Discount:", summaryLeft + 14f, y + 42f, sumLabelPaint)
        canvas.drawText("- ${formatInrPlain(bill.discount)}", contentRight - 14f, y + 42f, sumValPaint)

        canvas.drawLine(summaryLeft + 12f, y + 52f, contentRight - 12f, y + 52f, rowStrokePaint)

        val totalBoldLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bluePrimary
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val totalBoldVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bluePrimary
            textSize = 13f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Total Amount:", summaryLeft + 14f, y + 72f, totalBoldLabel)
        canvas.drawText(formatInrPlain(bill.totalAmount), contentRight - 14f, y + 72f, totalBoldVal)

        canvas.drawText("Paid Amount:", summaryLeft + 14f, y + 94f, sumLabelPaint)
        sumValPaint.color = Color.parseColor("#00796B")
        canvas.drawText(formatInrPlain(bill.paidAmount), contentRight - 14f, y + 94f, sumValPaint)

        canvas.drawText("Remaining Due:", summaryLeft + 14f, y + 114f, sumLabelPaint)
        sumValPaint.color = if (bill.remainingAmount > 0.0) Color.parseColor("#C62828") else Color.parseColor("#00796B")
        canvas.drawText(formatInrPlain(bill.remainingAmount), contentRight - 14f, y + 114f, sumValPaint)

        // Notes & Footer
        if (bill.notes.isNotBlank()) {
            canvas.drawText("Note: ${bill.notes.take(45)}", margin, y + 24f, sumLabelPaint)
        }
        if (profile.invoiceHeaderNote.isNotBlank()) {
            canvas.drawText(profile.invoiceHeaderNote.take(45), margin, y + 46f, sumLabelPaint)
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 10.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawLine(margin, 785f, contentRight, 785f, rowStrokePaint)
        canvas.drawText(
            profile.invoiceFooterNote.ifBlank { "Thank you for visiting R.P Phone Repair!" },
            pageWidth / 2f,
            805f,
            footerPaint
        )
    }

    fun sharePdf(context: Context, pdfFile: File, title: String = "Share Invoice PDF"): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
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

    fun printPdf(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
