package com.makhzooni.app.pdf

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

object PdfManager {

    fun createReport(
        context: Context,
        title: String,
        lines: List<String>
    ): File? {
        return try {
            val document = PdfDocument()

            val pageInfo = PdfDocument.PageInfo.Builder(
                595,
                842,
                1
            ).create()

            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val paint = Paint().apply {
                textSize = 18f
            }

            var y = 60f

            canvas.drawText(title, 40f, y, paint)
            y += 40f

            paint.textSize = 12f

            lines.forEach { line ->
                if (y > 800f) return@forEach
                canvas.drawText(line, 40f, y, paint)
                y += 24f
            }

            document.finishPage(page)

            val directory = File(
                context.getExternalFilesDir(null),
                "MakhzooniReports"
            )

            if (!directory.exists()) {
                directory.mkdirs()
            }

            val file = File(
                directory,
                "report_${System.currentTimeMillis()}.pdf"
            )

            FileOutputStream(file).use {
                document.writeTo(it)
            }

            document.close()
            file
        } catch (exception: Exception) {
            null
        }
    }
}
