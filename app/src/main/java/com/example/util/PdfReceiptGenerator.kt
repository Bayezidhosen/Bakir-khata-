package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.CustomerSummary
import com.example.data.FinancialReportSummary
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import java.io.File
import java.io.FileOutputStream

object PdfReceiptGenerator {

    fun shareCustomerReceiptPdf(
        context: Context,
        summary: CustomerSummary,
        transactions: List<TransactionEntity>,
    ): Result<Unit> = runCatching {
        val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val safeName = summary.customer.name.replace(Regex("""[^\p{L}\p{N}_-]"""), "_").take(24)
        val outFile = File(receiptsDir, "receipt_${safeName}_${System.currentTimeMillis()}.pdf")

        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D653F")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#102419")
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 13f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4B5563")
            textSize = 11.5f
        }
        val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B42318")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D653F")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D0E3D6")
            strokeWidth = 1.5f
        }

        var y = 52f
        canvas.drawText("বাকির খাতা - ক্রেতার হিসাব রসিদ", 40f, y, titlePaint)
        y += 22f
        canvas.drawText(
            "তারিখ: ${BanglaFormat.formatDateBangla(System.currentTimeMillis())} (${BanglaFormat.formatBongabdoDate(System.currentTimeMillis())})",
            40f,
            y,
            mutedPaint,
        )
        y += 16f
        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 24f

        canvas.drawText("ক্রেতার নাম: ${summary.customer.name}", 40f, y, headerPaint)
        y += 20f
        if (summary.customer.phone.isNotBlank()) {
            canvas.drawText("মোবাইল: ${BanglaFormat.toBanglaDigits(summary.customer.phone)}", 40f, y, bodyPaint)
            y += 18f
        }
        if (summary.customer.note.isNotBlank()) {
            canvas.drawText("বিবরণ: ${summary.customer.note}", 40f, y, mutedPaint)
            y += 18f
        }
        y += 8f

        canvas.drawText("মোট বাকি নিয়েছেন: ${BanglaFormat.formatTaka(summary.totalCredit)}", 40f, y, bodyPaint)
        y += 18f
        canvas.drawText("মোট পরিশোধ করেছেন: ${BanglaFormat.formatTaka(summary.totalPayment)}", 40f, y, greenPaint)
        y += 20f
        val dueLabel = if (summary.totalDue > 0) {
            "বর্তমান মোট বাকি: ${BanglaFormat.formatTaka(summary.totalDue)}"
        } else {
            "বর্তমান অবস্থা: পরিশোধিত (${BanglaFormat.formatTaka(0.0)})"
        }
        canvas.drawText(dueLabel, 40f, y, if (summary.totalDue > 0) redPaint else greenPaint)
        y += 18f
        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 24f

        canvas.drawText("লেনদেনের ইতিহাস:", 40f, y, headerPaint)
        y += 20f

        for (tx in transactions) {
            if (y > pageHeight - 60f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
            val isCredit = tx.type == TransactionType.CREDIT
            val label = if (isCredit) "বাকি দিলাম" else "টাকা পেলাম"
            val dateStr = BanglaFormat.formatDateBangla(tx.dateMillis)
            val amtStr = BanglaFormat.formatTaka(tx.amount)
            val noteStr = if (tx.note.isNotBlank()) " — ${tx.note}" else ""
            canvas.drawText("$dateStr  |  $label$noteStr", 40f, y, bodyPaint)
            canvas.drawText(amtStr, pageWidth - 130f, y, if (isCredit) redPaint else greenPaint)
            y += 18f
        }

        doc.finishPage(page)
        FileOutputStream(outFile).use { stream ->
            doc.writeTo(stream)
        }
        doc.close()

        sharePdfFile(context, outFile, "${summary.customer.name} - বাকির রসিদ")
    }

    fun shareFinancialReportPdf(
        context: Context,
        periodTitle: String,
        report: FinancialReportSummary,
        totalMarketDue: Double,
    ): Result<Unit> = runCatching {
        val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val outFile = File(receiptsDir, "report_${System.currentTimeMillis()}.pdf")

        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas: Canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D653F")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#102419")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 14f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D0E3D6")
            strokeWidth = 1.5f
        }

        var y = 56f
        canvas.drawText("বাকির খাতা - আর্থিক রিপোর্ট", 40f, y, titlePaint)
        y += 24f
        canvas.drawText("সময়কাল: $periodTitle", 40f, y, headerPaint)
        y += 20f
        canvas.drawText(
            "তৈরির তারিখ: ${BanglaFormat.formatDateBangla(System.currentTimeMillis())}",
            40f,
            y,
            bodyPaint,
        )
        y += 16f
        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 28f

        val rows = listOf(
            "মোট নগদ বিক্রি (${BanglaFormat.toBanglaDigits(report.salesCount.toString())} টি)" to BanglaFormat.formatTaka(report.cashSales),
            "বাকি আদায় (${BanglaFormat.toBanglaDigits(report.paymentTxCount.toString())} টি)" to BanglaFormat.formatTaka(report.creditCollected),
            "নতুন বাকি দেওয়া (${BanglaFormat.toBanglaDigits(report.creditTxCount.toString())} টি)" to BanglaFormat.formatTaka(report.creditGiven),
            "মোট দোকান খরচ (${BanglaFormat.toBanglaDigits(report.expenseCount.toString())} টি)" to BanglaFormat.formatTaka(report.expenses),
            "হাতে নিট টাকা (নগদ বিক্রি + আদায় - খরচ)" to BanglaFormat.formatTaka(report.netCashInHand),
            "দোকানের সর্বমোট পাওনা বাকি" to BanglaFormat.formatTaka(totalMarketDue),
        )

        for ((label, value) in rows) {
            canvas.drawText(label, 40f, y, bodyPaint)
            canvas.drawText(value, pageWidth - 150f, y, headerPaint)
            y += 28f
        }

        doc.finishPage(page)
        FileOutputStream(outFile).use { stream ->
            doc.writeTo(stream)
        }
        doc.close()

        sharePdfFile(context, outFile, "বাকির খাতা - আর্থিক রিপোর্ট ($periodTitle)")
    }

    private fun sharePdfFile(context: Context, file: File, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
