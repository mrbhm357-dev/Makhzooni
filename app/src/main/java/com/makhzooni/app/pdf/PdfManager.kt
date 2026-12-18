package com.makhzooni.app.pdf

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import java.io.File
import java.io.FileOutputStream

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
                color = Color.BLACK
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

            // تقسيم التقرير إلى صفحات عند حدود الأسطر
            val pageRanges = mutableListOf<Pair<Int, Int>>()

            var firstLine = 0
            var pageStartY = 0

            while (firstLine < layout.lineCount) {

                val pageEndY = pageStartY + contentHeight
                var lastLine = firstLine

                while (lastLine < layout.lineCount) {

                    val lineBottom = layout.getLineBottom(lastLine)

                    if (lineBottom > pageEndY && lastLine > firstLine) {
                        break
                    }

                    lastLine++
                }

                if (lastLine == firstLine) {
                    lastLine++
                }

                pageRanges.add(
                    Pair(firstLine, lastLine)
                )

                pageStartY = layout.getLineTop(lastLine)
                firstLine = lastLine
            }

            // إنشاء صفحات التقرير
            pageRanges.forEachIndexed { index, range ->

                val pageInfo = PdfDocument.PageInfo.Builder(
                    pageWidth,
                    pageHeight,
                    index + 1
                ).create()

                val page = document.startPage(pageInfo)
                val canvas = page.canvas

                val startY = layout.getLineTop(range.first)

                val endY = if (range.second < layout.lineCount) {
                    layout.getLineTop(range.second)
                } else {
                    layout.height
                }

                canvas.save()

                canvas.clipRect(
                    margin,
                    topMargin,
                    pageWidth - margin,
                    pageHeight - bottomMargin
                )

                canvas.translate(
                    margin.toFloat(),
                    topMargin.toFloat() - startY
                )

                canvas.clipRect(
                    0f,
                    startY.toFloat(),
                    contentWidth.toFloat(),
                    endY.toFloat()
                )

                layout.draw(canvas)

                canvas.restore()

                document.finishPage(page)
            }

            // حفظ التقرير
            val baseDirectory = context.getExternalFilesDir(null)
                ?: context.filesDir

            val directory = File(
                baseDirectory,
                "MakhzooniReports"
            )

            if (!directory.exists() && !directory.mkdirs()) {
                throw IllegalStateException(
                    "تعذر إنشاء مجلد التقارير"
                )
            }

            val file = File(
                directory,
                "inventory_report_${System.currentTimeMillis()}.pdf"
            )

            FileOutputStream(file).use { output ->
                document.writeTo(output)
                output.flush()
            }

            file

        } catch (exception: Exception) {

            null

        } finally {

            document.close()
        }
    }
}
