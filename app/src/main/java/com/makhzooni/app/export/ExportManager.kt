package com.makhzooni.app.export

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExportManager {

    // مجلد حفظ ملفات التصدير
    private fun getExportDirectory(context: Context): File? {

        val directory = File(
            context.getExternalFilesDir(null),
            "MakhzooniExports"
        )

        if (!directory.exists() && !directory.mkdirs()) {
            return null
        }

        return directory
    }

    // تصدير النصوص والملفات CSV
    fun exportText(
        context: Context,
        fileName: String,
        content: String
    ): File? {

        return try {

            val directory = getExportDirectory(context)
                ?: return null

            val file = File(directory, fileName)

            file.writeText(content, Charsets.UTF_8)

            file

        } catch (e: Exception) {

            null
        }
    }

    // إنشاء ملف Excel حقيقي بصيغة XLSX
    fun exportExcel(
        context: Context,
        fileName: String,
        rows: List<List<String>>
    ): File? {

        return try {

            val directory = getExportDirectory(context)
                ?: return null

            val safeName = if (fileName.endsWith(".xlsx", true)) {
                fileName
            } else {
                "$fileName.xlsx"
            }

            val file = File(directory, safeName)

            ZipOutputStream(
                FileOutputStream(file)
            ).use { zip ->

                // أنواع الملفات
                addEntry(
                    zip,
                    "[Content_Types].xml",
                    """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                        <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                        <Default Extension="xml" ContentType="application/xml"/>
                        <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                        <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                    </Types>
                    """.trimIndent()
                )

                // العلاقات الرئيسية
                addEntry(
                    zip,
                    "_rels/.rels",
                    """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                        <Relationship Id="rId1"
                            Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument"
                            Target="xl/workbook.xml"/>
                    </Relationships>
                    """.trimIndent()
                )

                // المصنف
                addEntry(
                    zip,
                    "xl/workbook.xml",
                    """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                        xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                        <sheets>
                            <sheet name="تقرير الجرد" sheetId="1" r:id="rId1"/>
                        </sheets>
                    </workbook>
                    """.trimIndent()
                )

                // علاقات المصنف
                addEntry(
                    zip,
                    "xl/_rels/workbook.xml.rels",
                    """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                        <Relationship Id="rId1"
                            Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet"
                            Target="worksheets/sheet1.xml"/>
                    </Relationships>
                    """.trimIndent()
                )

                // إنشاء ورقة العمل
                val sheet = buildString {

                    append(
                        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
                    )

                    append(
                        """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">"""
                    )

                    append("<sheetData>")

                    rows.forEachIndexed { rowIndex, row ->

                        val rowNumber = rowIndex + 1

                        append("""<row r="$rowNumber">""")

                        row.forEachIndexed { columnIndex, value ->

                            val cellReference =
                                columnName(columnIndex + 1) + rowNumber

                            append(
                                """<c r="$cellReference" t="inlineStr"><is><t xml:space="preserve">${escapeXml(value)}</t></is></c>"""
                            )
                        }

                        append("</row>")
                    }

                    append("</sheetData>")
                    append("</worksheet>")
                }

                addEntry(
                    zip,
                    "xl/worksheets/sheet1.xml",
                    sheet
                )
            }

            if (file.exists() && file.length() > 0) {
                file
            } else {
                null
            }

        } catch (e: Exception) {

            null
        }
    }

    // إضافة ملف داخل حزمة Excel
    private fun addEntry(
        zip: ZipOutputStream,
        name: String,
        content: String
    ) {

        zip.putNextEntry(ZipEntry(name))

        zip.write(
            content.toByteArray(Charsets.UTF_8)
        )

        zip.closeEntry()
    }

    // تحويل رقم العمود إلى حرف Excel
    private fun columnName(number: Int): String {

        var value = number
        val result = StringBuilder()

        while (value > 0) {

            val remainder = (value - 1) % 26

            result.insert(
                0,
                ('A'.code + remainder).toChar()
            )

            value = (value - 1) / 26
        }

        return result.toString()
    }

    // حماية النصوص داخل XML
    private fun escapeXml(value: String): String {

        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
