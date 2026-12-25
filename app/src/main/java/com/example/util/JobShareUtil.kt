package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.JobFormatters
import com.example.data.RepairJob
import java.io.File

object JobShareUtil {

    fun dialCustomer(context: Context, phone: String) {
        val clean = phone.filter { it.isDigit() || it == '+' }
        if (clean.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No phone app available", Toast.LENGTH_SHORT).show()
        }
    }

    fun jobText(job: RepairJob): String = buildString {
        appendLine("LAXMI MOBILE")
        appendLine("MOBILE REPAIRING JOB SHEET")
        appendLine("----------------------------")
        appendLine("Job No: ${job.effectiveJobNo}")
        appendLine("Date: ${job.formattedDate}")
        appendLine("Status: ${job.status}")
        appendLine()
        appendLine("Customer: ${job.customerName}")
        appendLine("Mobile: ${job.phone}")
        if (job.alternatePhone.isNotBlank()) appendLine("Alternate: ${job.alternatePhone}")
        appendLine()
        appendLine("Device: ${listOf(job.company, job.model).filter { it.isNotBlank() }.joinToString(" ")}")
        if (job.imei1.isNotBlank()) appendLine("IMEI 1: ${job.imei1}")
        if (job.imei2.isNotBlank()) appendLine("IMEI 2: ${job.imei2}")
        if (job.problem.isNotBlank()) appendLine("Problem: ${job.problem}")
        if (job.condition.isNotBlank()) appendLine("Condition: ${job.condition}")
        if (job.workRequired.isNotBlank()) appendLine("Work Required: ${job.workRequired}")
        appendLine()
        appendLine("Repairing Charge: ${JobFormatters.formatRs(job.repairCharge)}")
        appendLine("Parts Charge: ${JobFormatters.formatRs(job.partsCharge)}")
        appendLine("Total Bill: ${JobFormatters.formatRs(job.total)}")
        appendLine("Advance Paid: ${JobFormatters.formatRs(job.advance)}")
        appendLine("Balance Due: ${JobFormatters.formatRs(job.balance)}")
        appendLine("----------------------------")
        append("Thank you - LAXMI MOBILE")
    }

    fun shareJobText(context: Context, job: RepairJob) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Laxmi Mobile Job Sheet - ${job.effectiveJobNo}")
            putExtra(Intent.EXTRA_TEXT, jobText(job))
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Share LAXMI MOBILE Job Sheet"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No share app available", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareJobPdf(context: Context, job: RepairJob) {
        try {
            val doc = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            drawJobSheetPdf(canvas, job, pageWidth.toFloat(), pageHeight.toFloat())
            doc.finishPage(page)

            val safeName = job.effectiveJobNo.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val file = File(context.cacheDir, "$safeName.pdf")
            file.outputStream().use { doc.writeTo(it) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Laxmi Mobile Receipt - ${job.effectiveJobNo}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share / Print Job Sheet PDF"))
        } catch (e: Exception) {
            Toast.makeText(
                context,
                e.localizedMessage ?: "Failed to generate PDF",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun drawJobSheetPdf(canvas: Canvas, job: RepairJob, pageW: Float, pageH: Float) {
        val margin = 36f
        val contentW = pageW - margin * 2

        val navy = Color.parseColor("#0B2545")
        val gold = Color.parseColor("#F59E0B")
        val slateText = Color.parseColor("#0F172A")
        val mutedText = Color.parseColor("#475569")
        val cardBg = Color.parseColor("#F8FAFC")
        val borderColor = Color.parseColor("#CBD5E1")
        val statusBg = when (job.status) {
            "Completed" -> Color.parseColor("#D1FAE5")
            "Working" -> Color.parseColor("#DBEAFE")
            "Delivered" -> Color.parseColor("#E2E8F0")
            else -> Color.parseColor("#FEF3C7")
        }
        val statusFg = when (job.status) {
            "Completed" -> Color.parseColor("#065F46")
            "Working" -> Color.parseColor("#1E40AF")
            "Delivered" -> Color.parseColor("#334155")
            else -> Color.parseColor("#92400E")
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = borderColor
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header banner
        fillPaint.color = navy
        canvas.drawRoundRect(RectF(0f, 0f, pageW, 118f), 0f, 0f, fillPaint)
        fillPaint.color = gold
        canvas.drawRect(0f, 114f, pageW, 120f, fillPaint)

        textPaint.color = Color.WHITE
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 26f
        canvas.drawText("LAXMI MOBILE", margin, 52f, textPaint)

        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textPaint.textSize = 11f
        textPaint.color = Color.parseColor("#CBD5E1")
        canvas.drawText("MOBILE REPAIRING & SERVICE JOB SHEET", margin, 74f, textPaint)

        // Right-aligned job number & date
        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.color = gold
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 13f
        canvas.drawText("JOB NO: ${job.effectiveJobNo}", pageW - margin, 48f, textPaint)

        textPaint.color = Color.WHITE
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textPaint.textSize = 10.5f
        canvas.drawText(job.formattedDate, pageW - margin, 68f, textPaint)

        // Status pill in header
        val pillText = job.status.uppercase()
        textPaint.textSize = 10f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val pillW = textPaint.measureText(pillText) + 26f
        val pillRect = RectF(pageW - margin - pillW, 80f, pageW - margin, 102f)
        fillPaint.color = statusBg
        canvas.drawRoundRect(pillRect, 11f, 11f, fillPaint)
        textPaint.color = statusFg
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(pillText, pillRect.centerX(), pillRect.centerY() + 3.5f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        var y = 148f

        // Two-column Customer & Device card
        val colGap = 14f
        val colW = (contentW - colGap) / 2f
        val infoCardH = 128f

        drawInfoBox(canvas, margin, y, colW, infoCardH, "CUSTOMER DETAILS", navy, cardBg, borderColor, listOf(
            "Name" to job.customerName,
            "Mobile" to job.phone,
            "Alternate" to job.alternatePhone.ifBlank { "-" }
        ))

        val deviceName = listOf(job.company, job.model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "-" }
        drawInfoBox(canvas, margin + colW + colGap, y, colW, infoCardH, "DEVICE DETAILS", navy, cardBg, borderColor, listOf(
            "Device" to deviceName,
            "IMEI 1" to job.imei1.ifBlank { "-" },
            "IMEI 2" to job.imei2.ifBlank { "-" }
        ))

        y += infoCardH + 20f

        // Inspection & Work Required card
        val problemLines = wrapText(job.problem.ifBlank { "Not specified" }, contentW - 28f, 11f)
        val condLines = wrapText(job.condition.ifBlank { "Standard intake condition" }, contentW - 28f, 11f)
        val workLines = wrapText(job.workRequired.ifBlank { "To be diagnosed" }, contentW - 28f, 11f)
        val inspHeight = 42f + (problemLines.size + condLines.size + workLines.size) * 16f + 62f

        val inspRect = RectF(margin, y, pageW - margin, y + inspHeight)
        fillPaint.color = cardBg
        canvas.drawRoundRect(inspRect, 10f, 10f, fillPaint)
        canvas.drawRoundRect(inspRect, 10f, 10f, strokePaint)

        textPaint.color = navy
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 10.5f
        canvas.drawText("INSPECTION & WORK REQUIRED", margin + 14f, y + 22f, textPaint)

        var iy = y + 44f
        iy = drawLabelledParagraph(canvas, margin + 14f, iy, "Reported Problem", problemLines, mutedText, slateText)
        iy += 8f
        iy = drawLabelledParagraph(canvas, margin + 14f, iy, "Physical Condition", condLines, mutedText, slateText)
        iy += 8f
        drawLabelledParagraph(canvas, margin + 14f, iy, "Work / Parts Required", workLines, mutedText, slateText)

        y += inspHeight + 22f

        // Billing Summary table
        val billRect = RectF(margin, y, pageW - margin, y + 178f)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(billRect, 10f, 10f, fillPaint)
        canvas.drawRoundRect(billRect, 10f, 10f, strokePaint)

        fillPaint.color = Color.parseColor("#EEF2F7")
        canvas.drawRoundRect(RectF(margin, y, pageW - margin, y + 32f), 10f, 10f, fillPaint)
        canvas.drawRect(margin, y + 20f, pageW - margin, y + 32f, fillPaint)

        textPaint.color = navy
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = 10.5f
        canvas.drawText("BILLING SUMMARY", margin + 14f, y + 20f, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("AMOUNT", pageW - margin - 14f, y + 20f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        var by = y + 56f
        drawBillRow(canvas, margin + 14f, pageW - margin - 14f, by, "Repairing / Service Charge", JobFormatters.formatRs(job.repairCharge), slateText, false)
        by += 24f
        drawBillRow(canvas, margin + 14f, pageW - margin - 14f, by, "Replacement Parts Charge", JobFormatters.formatRs(job.partsCharge), slateText, false)
        by += 16f
        canvas.drawLine(margin + 14f, by, pageW - margin - 14f, by, strokePaint)
        by += 22f
        drawBillRow(canvas, margin + 14f, pageW - margin - 14f, by, "Total Bill", JobFormatters.formatRs(job.total), navy, true)
        by += 24f
        drawBillRow(canvas, margin + 14f, pageW - margin - 14f, by, "Advance Paid", JobFormatters.formatRs(job.advance), Color.parseColor("#065F46"), false)

        // Highlight Balance Due strip
        val dueRect = RectF(margin + 8f, y + 136f, pageW - margin - 8f, y + 170f)
        fillPaint.color = if (job.balance > 0) Color.parseColor("#FEF3C7") else Color.parseColor("#D1FAE5")
        canvas.drawRoundRect(dueRect, 8f, 8f, fillPaint)
        drawBillRow(
            canvas,
            dueRect.left + 12f,
            dueRect.right - 12f,
            dueRect.centerY() + 4.5f,
            if (job.balance > 0) "BALANCE DUE" else "FULLY PAID",
            JobFormatters.formatRs(job.balance),
            if (job.balance > 0) Color.parseColor("#92400E") else Color.parseColor("#065F46"),
            true
        )

        // Footer & Signatures
        val sigY = pageH - 110f
        canvas.drawLine(margin, sigY, margin + 180f, sigY, strokePaint)
        canvas.drawLine(pageW - margin - 180f, sigY, pageW - margin, sigY, strokePaint)

        textPaint.color = mutedText
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textPaint.textSize = 10f
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Customer Signature", margin + 90f, sigY + 16f, textPaint)
        canvas.drawText("Authorized Signatory - LAXMI MOBILE", pageW - margin - 90f, sigY + 16f, textPaint)

        textPaint.textSize = 8.5f
        textPaint.color = Color.parseColor("#64748B")
        canvas.drawText(
            "Please bring this receipt at pickup. IMEI recorded with customer consent. No PIN/Password stored.",
            pageW / 2f,
            pageH - 54f,
            textPaint
        )
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.color = navy
        canvas.drawText("Thank you for choosing LAXMI MOBILE!", pageW / 2f, pageH - 36f, textPaint)
    }

    private fun drawInfoBox(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        title: String,
        titleColor: Int,
        bgColor: Int,
        borderColor: Int,
        rows: List<Pair<String, String>>
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = borderColor
        }
        val rect = RectF(x, y, x + w, y + h)
        canvas.drawRoundRect(rect, 10f, 10f, fill)
        canvas.drawRoundRect(rect, 10f, 10f, stroke)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColor
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 10.5f
        }
        canvas.drawText(title, x + 14f, y + 22f, p)

        var ry = y + 46f
        rows.forEach { (label, value) ->
            p.color = Color.parseColor("#64748B")
            p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            p.textSize = 9.5f
            canvas.drawText(label, x + 14f, ry, p)

            p.color = Color.parseColor("#0F172A")
            p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            p.textSize = 11f
            canvas.drawText(value.take(28), x + 14f, ry + 14f, p)
            ry += 28f
        }
    }

    private fun drawLabelledParagraph(
        canvas: Canvas,
        x: Float,
        startY: Float,
        label: String,
        lines: List<String>,
        labelColor: Int,
        textColor: Int
    ): Float {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = labelColor
        p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        p.textSize = 9.5f
        canvas.drawText(label, x, startY, p)

        var y = startY + 15f
        p.color = textColor
        p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        p.textSize = 11f
        lines.forEach { line ->
            canvas.drawText(line, x, y, p)
            y += 15f
        }
        return y
    }

    private fun drawBillRow(
        canvas: Canvas,
        leftX: Float,
        rightX: Float,
        y: Float,
        label: String,
        amount: String,
        color: Int,
        bold: Boolean
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textSize = if (bold) 12.5f else 11.5f
        }
        canvas.drawText(label, leftX, y, p)
        p.textAlign = Paint.Align.RIGHT
        canvas.drawText(amount, rightX, y, p)
    }

    private fun wrapText(text: String, maxWidth: Float, textSize: Float): List<String> {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val words = text.replace("\n", " \n ").split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            if (word == "\n") {
                lines.add(current.toString().trim())
                current = StringBuilder()
                continue
            }
            if (word.isEmpty()) continue
            val candidate = if (current.isEmpty()) word else "${current} $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines.ifEmpty { listOf("-") }
    }
}
