package com.makhzooni.app.pdf

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

object InvoicePdfManager {

    fun createInvoicePdf(
        context: Context,
        invoiceTitle: String,
        invoiceLines: List<String>
    ): File {

        val document = PdfDocument()

        val pageWidth = 595
        val pageHeight = 842

        val paint = Paint().apply {
            textSize = 14f
            isAntiAlias = true
        }

        val titlePaint = Paint().apply {
            textSize = 22f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val pageInfo = PdfDocument.PageInfo.Builder(
            pageWidth,
            pageHeight,
            1
        ).create()

        val page = document.startPage(pageInfo)

        val canvas = page.canvas

        var y = 60f

        canvas.drawText(
            invoiceTitle,
            40f,
            y,
            titlePaint
        )

        y += 45f

        invoiceLines.forEach { line ->

            if (y > pageHeight - 50) {
                return@forEach
            }

            canvas.drawText(
                line,
                40f,
                y,
                paint
            )

            y += 25f
        }

        document.finishPage(page)

        val directory = File(
            context.filesDir,
            "invoices"
        )

        if (!directory.exists()) {
            directory.mkdirs()
        }

        val file = File(
            directory,
            "invoice_${System.currentTimeMillis()}.pdf"
        )

        FileOutputStream(file).use { output ->
            document.writeTo(output)
        }

        document.close()

        return file
    }
}
