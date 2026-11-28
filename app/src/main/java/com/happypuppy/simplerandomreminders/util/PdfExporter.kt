package com.happypuppy.simplerandomreminders.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.graphics.toColorInt
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import java.time.format.TextStyle
import java.util.Locale

object PdfExporter {

    fun exportToPdf(
        context: Context,
        reminders: List<Reminder>,
        outputUri: Uri,
    ) {
        val document = PdfDocument()
        val pageWidth = 595 // A4
        val pageHeight = 842

        val titlePaint = Paint().apply {
            textSize = 24f
            color = "#006A6A".toColorInt()
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            textSize = 14f
            color = "#171D1C".toColorInt()
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            textSize = 12f
            color = "#3F4948".toColorInt()
        }
        val colorDotPaint = Paint().apply {
            style = Paint.Style.FILL
        }

        var pageNumber = 1
        var yPosition = 60f
        var currentPage: PdfDocument.Page? = null
        lateinit var canvas: Canvas

        fun startNewPage() {
            currentPage?.let { document.finishPage(it) }
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber++).create()
            val page = document.startPage(pageInfo)
            currentPage = page
            canvas = page.canvas
            yPosition = 60f
        }

        startNewPage()
        canvas.drawText("Simple Random Reminders", 40f, yPosition, titlePaint)
        yPosition += 40f
        canvas.drawText("${reminders.size} reminders", 40f, yPosition, bodyPaint)
        yPosition += 30f

        reminders.forEach { reminder ->
            if (yPosition > pageHeight - 100) {
                startNewPage()
            }

            // Color dot
            colorDotPaint.color = reminder.color.hex.toColorInt()
            canvas.drawCircle(50f, yPosition - 4f, 6f, colorDotPaint)

            // Message
            canvas.drawText(reminder.message.take(80), 65f, yPosition, headerPaint)
            yPosition += 18f

            val daysText = reminder.activeDays
                .sortedBy { it.value }
                .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
            val detailText = "${reminder.frequencyPerDay}x/day | ${formatMinutes(reminder.timeWindowStartMinutes)} \u2013 ${formatMinutes(reminder.timeWindowEndMinutes)} | $daysText"
            canvas.drawText(detailText, 65f, yPosition, bodyPaint)
            yPosition += 14f

            if (reminder.actionItems.isNotEmpty()) {
                reminder.actionItems.forEach { action ->
                    canvas.drawText("  \u2022 ${action.question}", 65f, yPosition, bodyPaint)
                    yPosition += 14f
                }
            }
            yPosition += 10f
        }

        currentPage?.let { document.finishPage(it) }

        context.contentResolver.openOutputStream(outputUri)?.use { outputStream ->
            document.writeTo(outputStream)
        }
        document.close()
    }
}
