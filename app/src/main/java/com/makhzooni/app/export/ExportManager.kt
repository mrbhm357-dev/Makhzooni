package com.makhzooni.app.export

import android.content.Context
import android.os.Environment
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExportManager {

    /**
     * إنشاء ملف Excel لتقرير الجرد.
     *
     * @param context سياق التطبيق
     * @param fileName اسم الملف
     * @param rows بيانات التقرير
     * @return الملف الناتج أو null عند الفشل
     */
    fun exportExcel(
        context: Context,
        fileName: String,
        rows: List<List<String>>
    ): File? {

        return try {

            val directory = context.getExternalFilesDir(
                Environment.DIRECTORY_DOCUMENTS
            ) ?: File(context.filesDir, "exports")

            if (!directory.exists()) {
                directory.mkdirs()
            }

            val safeName = fileName
                .replace("/", "_")
                .replace("\\", "_")
                .let {
                    if (it.endsWith(".xlsx", true)) {
                        it
                    } else {
                        "$it.xlsx"
                    }
                }

            val destinationFile = File(directory, safeName)

            val temporaryFile = File(
                directory,
                "${safeName}.tmp"
            )

            ZipOutputStream(
                FileOutputStream(temporaryFile)
            ).use { zip ->

                addEntry(
                    zip,
                    "[Content_Types].xml",
                    contentTypesXml()
                )

                addEntry(
                    zip,
                    "_rels/.rels",
                    rootRelationshipsXml()
                )

                addEntry(
                    zip,
                    "xl/workbook.xml",
                    workbookXml()
                )

                addEntry(
                    zip,
                    "xl/_rels/workbook.xml.rels",
                    workbookRelationshipsXml()
                )

                addEntry(
                    zip,
                    "xl/worksheets/sheet1.xml",
                    worksheetXml(rows)
                )
            }

            if (!replaceFile(temporaryFile, destinationFile)) {
                temporaryFile.delete()
                return null
            }

            destinationFile

        } catch (e: Exception) {

            null
        }
    }

    /**
     * إنشاء ملف XML داخل ملف Excel.
     */
    private fun addEntry(
        zip: ZipOutputStream,
        name: String,
        content: String
    ) {

        zip.putNextEntry(
            ZipEntry(name)
        )

        zip.write(
            content.toByteArray(StandardCharsets.UTF_8)
        )

        zip.closeEntry()
    }

    /**
     * تعريف أنواع الملفات داخل Excel.
     */
    private fun contentTypesXml(): String {

        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                <Default Extension="xml" ContentType="application/xml"/>
                <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
            </Types>
        """.trimIndent()
    }

    /**
     * العلاقات الرئيسية لملف Excel.
     */
    private fun rootRelationshipsXml(): String {

        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                <Relationship
                    Id="rId1"
                    Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument"
                    Target="xl/workbook.xml"/>
            </Relationships>
        """.trimIndent()
    }

    /**
     * تعريف المصنف.
     */
    private fun workbookXml(): String {

        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <workbook
                xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">

                <sheets>
                    <sheet
                        name="تقرير الجرد"
                        sheetId="1"
                        r:id="rId1"/>
                </sheets>

            </workbook>
        """.trimIndent()
    }

    /**
     * ربط ورقة العمل بالمصنف.
     */
    private fun workbookRelationshipsXml(): String {

        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                <Relationship
                    Id="rId1"
                    Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet"
                    Target="worksheets/sheet1.xml"/>
            </Relationships>
        """.trimIndent()
    }

    /**
     * إنشاء ورقة Excel من البيانات.
     */
    private fun worksheetXml(
        rows: List<List<String>>
    ): String {

        val xml = StringBuilder()

        xml.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
        )

        xml.append(
            """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">"""
        )

        xml.append(
            """<sheetViews><sheetView workbookViewId="0" rightToLeft="1"/></sheetViews>"""
        )

        xml.append("<sheetData>")

        rows.forEachIndexed { rowIndex, row ->

            val rowNumber = rowIndex + 1

            xml.append(
                """<row r="$rowNumber">"""
            )

            row.forEachIndexed { columnIndex, value ->

                val cellReference =
                    columnName(columnIndex + 1) + rowNumber

                xml.append(
                    """<c r="$cellReference" t="inlineStr">"""
                )

                xml.append(
                    """<is><t xml:space="preserve">${escapeXml(value)}</t></is>"""
                )

                xml.append("</c>")
            }

            xml.append("</row>")
        }

        xml.append("</sheetData>")
        xml.append("</worksheet>")

        return xml.toString()
    }

    /**
     * تحويل رقم العمود إلى اسم Excel.
     */
    private fun columnName(
        columnNumber: Int
    ): String {

        var number = columnNumber

        val result = StringBuilder()

        while (number > 0) {

            val remainder = (number - 1) % 26

            result.insert(
                0,
                ('A'.code + remainder).toChar()
            )

            number = (number - 1) / 26
        }

        return result.toString()
    }

    /**
     * حماية نصوص XML من الرموز الخاصة.
     */
    private fun escapeXml(
        value: String
    ): String {

        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    /**
     * استبدال الملف القديم مع إمكانية استعادته
     * إذا فشل إنشاء الملف الجديد.
     */
    private fun replaceFile(
        temporaryFile: File,
        destinationFile: File
    ): Boolean {

        return try {

            val backupFile = File(
                destinationFile.parentFile,
                "${destinationFile.name}.bak"
            )

            if (backupFile.exists()) {
                backupFile.delete()
            }

            if (destinationFile.exists()) {

                if (!destinationFile.renameTo(backupFile)) {
                    return false
                }
            }

            if (!temporaryFile.renameTo(destinationFile)) {

                if (backupFile.exists()) {
                    backupFile.renameTo(destinationFile)
                }

                return false
            }

            if (backupFile.exists()) {
                backupFile.delete()
            }

            true

        } catch (e: Exception) {

            false
        }
    }
}
