package com.mackiea.weekmaster

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.util.DisplayMetrics
import android.util.TypedValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

class Printer() {
    // Helper function to convert SP to Pixels
    private fun spToPx(sp: Float, displayMetrics: DisplayMetrics): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            sp,
            displayMetrics
        )
    }

    fun drawRect(page: PdfDocument.Page, x: Float, y: Float, colour: Int) {
        val borderPaint = Paint().apply {
            style = Paint.Style.STROKE // Draws outline only
            strokeWidth = 1f
            isAntiAlias = true
        }
        page.canvas.drawRect(Rect(
            x.toInt(),
            (y+4).toInt(),
            (72*8.5).toInt(),
            (y-16).toInt()
        ), borderPaint)

        val fillPaint = Paint().apply {
            style = Paint.Style.FILL // Draws outline only
            color=colour
        }
        page.canvas.drawRect(Rect(
            x.toInt(),
            (y+4).toInt(),
            (72*8.5).toInt(),
            (y-16).toInt()
        ), fillPaint)

    }

    fun shareForPrinting(
        context: Context,
        day: Day,
        displayMetrics: DisplayMetrics,
        fileName: String = "document.pdf",
    ) {
        val pdfDocument = PdfDocument()
        val width = (72 * 8.5).toInt()
        val height = (72 * 11).toInt()
        var pageNumber = 1

        val pageInfo = PdfDocument.PageInfo.Builder(
            width, height, pageNumber++
        ).create()
        var page = pdfDocument.startPage(pageInfo)
        val paint = Paint()
        var line = 0

        paint.textSize = spToPx(sp=12f, displayMetrics=displayMetrics)
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)

        page.canvas.drawText(day.getFormattedDate(), 0.0f, 30.0f, paint)
        line += 3
        paint.textSize = spToPx(sp=8f, displayMetrics=displayMetrics)
        for(task in day.tasks) {
            // Task name.
            val y = 20.0f * line++
            drawRect(page=page, x=0f, y=y, colour=task.getCalendarColour().toArgb())
            drawRect(page=page, x=72*8.5f*.75f, y=y, colour=task.getCalendarColour().toArgb())
            page.canvas.drawText(task.name, 3.0f, y, paint)
            page.canvas.drawText(task.getPeepList(), 72*8.5f*.75f+3, y, paint)

            if(line + day.tasks.count() > 30) {
                pdfDocument.finishPage(page)
                val pageInfo = PdfDocument.PageInfo.Builder(
                    width, height, pageNumber++
                ).create()
                page = pdfDocument.startPage(pageInfo)
                line = 0
            }
        }

        // Spaces for extra write-in tasks.
        for(blanks in 1..3) {
            val y = 20.0f * line++
            drawRect(page = page, x = 0f, y = y, colour=Color.White.toArgb())
            drawRect(page = page, x = 72*8.5f*.75f, y = y, colour=Color.White.toArgb())
        }

        pdfDocument.finishPage(page)
        val docsDir = File(context.cacheDir, "documents").apply { mkdirs() }
        val pdfFile = File(docsDir, fileName)
        FileOutputStream(pdfFile).use { outputStream ->
            pdfDocument.writeTo(outputStream)
        }
        pdfDocument.close()

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(shareIntent, "Share Document"))
    }

    fun shareForPrinting(
        context: Context,
        days: Array<Day>,
        displayMetrics: DisplayMetrics,
        fileName: String = "document.pdf"
    ) {
        val pdfDocument = PdfDocument()
        val width = (72 * 8.5).toInt()
        val height = (72 * 11).toInt()
        var pageNumber = 2

        val pageInfo = PdfDocument.PageInfo.Builder(
                width, height, 1
        ).create()
        var page = pdfDocument.startPage(pageInfo)
        val paint = Paint()
        var line = 0

        for(day in days) {
            if(line + day.tasks.count() > 30) {
                pdfDocument.finishPage(page)
                val pageInfo = PdfDocument.PageInfo.Builder(
                        width, height, pageNumber++
                ).create()
                page = pdfDocument.startPage(pageInfo)
                line = 0
            }
            paint.textSize = spToPx(sp=12f, displayMetrics=displayMetrics)
            paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)

            page.canvas.drawText(day.getFormattedDate(), 0.0f, 30.0f + line * 20, paint)
            line += 3
            paint.textSize = spToPx(sp=8f, displayMetrics=displayMetrics)
            for(task in day.tasks) {
                // Task name.
                val y = 20.0f * line++
                drawRect(page=page, x=0f, y=y, colour=task.getCalendarColour().toArgb())
                drawRect(page=page, x=72*8.5f*.75f, y=y, colour=task.getCalendarColour().toArgb())
                page.canvas.drawText(task.name, 3.0f, y, paint)
                page.canvas.drawText(task.getPeepList(), 72*8.5f*.75f+3, y, paint)
            }

            // Spaces for extra write-in tasks.
            for(blanks in 1..3) {
                val y = 20.0f * line++
                drawRect(page = page, x = 0f, y = y, colour=Color.White.toArgb())
                drawRect(page = page, x = 72*8.5f*.75f, y = y, colour=Color.White.toArgb())
            }
        }
        pdfDocument.finishPage(page)
        val docsDir = File(context.cacheDir, "documents").apply { mkdirs() }
        val pdfFile = File(docsDir, fileName)
        FileOutputStream(pdfFile).use { outputStream ->
                pdfDocument.writeTo(outputStream)
        }
        pdfDocument.close()

        val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(shareIntent, "Share Document"))
    }
}
