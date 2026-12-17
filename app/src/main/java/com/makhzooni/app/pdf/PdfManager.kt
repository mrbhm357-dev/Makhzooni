package com.makhzooni.app.pdf

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil

object PdfManager {

    fun createReport(
        context: Context,
        title: String,
        lines: List<String>
    ): File? {

        val document = PdfDocument()

        return try {

            val pageWidth = 595
            val pageHeight = 842
            val margin = 40
            val topMargin = 50
            val bottomMargin = 50

            val contentWidth = pageWidth - (margin * 2)
            val contentHeight = pageHeight - topMargin - bottomMargin

            val textPaint = TextPaint(
                Paint.ANTI_ALIAS_FLAG
            ).apply {
                textSize = 16f
                color = android.graphics.Color.BLACK
            }

            val reportText = buildString {
                append(title)
                append("\n\n")
                append(lines.joinToString("\n"))
            }

            val layout = StaticLayout.Builder.obtain(
                reportText,
                0,
                reportText.length,
                textPaint,
                contentWidth
            )
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setIncludePad(false)
                .setLineSpacing(8f, 1f)
                .build()

            val totalPages = ceil(
                layout.height.toDouble() / contentHeight
            ).toInt().coerceAtLeast(1)

            for (pageNumber in 0 until totalPages) {

                val pageInfo = PdfDocument.PageInfo.Builder(
                    pageWidth,
                    pageHeight,
                    pageNumber + 1
                ).create()

                val page = document.startPage(pageInfo)
                val canvas = page.canvas

                canvas.save()

                canvas.clipRect(
                    margin,
                    topMargin,
                    pageWidth - margin,
                    pageHeight - bottomMargin
                )

                canvas.translate(
                    margin.toFloat(),
                    topMargin.toFloat() -
                        (pageNumber * contentHeight)
                )

                layout.draw(canvas)

                canvas.restore()

                document.finishPage(page)
            }

            val directory = File(
                context.getExternalFilesDir(null),
                "MakhzooniReports"
            )

            if (!directory.exists()) {
                directory.mkdirs()
            }

            val file = File(
                directory,
                "inventory_report_${System.currentTimeMillis()}.pdf"
            )

            FileOutputStream(file).use { output ->
                document.writeTo(output)
            }

            file

        } catch (exception: Exception) {

            null

        } finally {

            document.close()
        }
    }
}
