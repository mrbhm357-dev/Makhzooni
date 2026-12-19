package com.makhzooni.app.export

import android.content.Context
import android.os.Environment
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExportManager {

    @Synchronized
    fun exportExcel(
        context: Context,
        fileName: String,
        rows: List<List<String>>
    ): File? {

        var temporaryFile: File? = null

        return try {

            val directory = context.getExternalFilesDir(
                Environment.DIRECTORY_DOCUMENTS
            ) ?: File(context.filesDir, "exports")

            if (!directory.exists() && !directory.mkdirs()) {
                return null
            }

            val safeName = sanitizeFileName(fileName)

            if (safeName.isBlank()) {
                return null
            }

            val destinationFile = File(directory, safeName)

            temporaryFile = File.createTempFile(
                "makhzooni_export_",
                ".tmp",
                directory
            )

            FileOutputStream(temporaryFile).use { output ->

                ZipOutputStream(output).use { zip ->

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

                    zip.flush()
                    output.fd.sync()
                }
            }

            if (!isValidExcelFile(temporaryFile)) {
                return null
            }

            if (!replaceFile(temporaryFile, destinationFile)) {
                return null
            }

            temporaryFile = null

            destinationFile

        } catch (_: Exception) {

            null

        } finally {

            temporaryFile?.delete()
        }
    }

    private fun sanitizeFileName(name: String): String {

        var result = name.trim()
            .replace("/", "_")
            .replace("\\", "_")
            .replace(":", "_")
            .replace("*", "_")
            .replace("?", "_")
            .replace("\"", "_")
            .replace("<", "_")
            .replace(">", "_")
            .replace("|", "_")

        result = result.trim('.', ' ')

        if (result.isBlank()) {
            return ""
        }

        if (!result.endsWith(".xlsx", ignoreCase = true)) {
            result += ".xlsx"
        }

        return result
    }

    private fun addEntry(
        zip: ZipOutputStream,
        name: String,
        content: String
    ) {

        zip.putNextEntry(ZipEntry(name))

        zip.write(
            content.toByteArray(StandardCharsets.UTF_8)
        )

        zip.closeEntry()
    }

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

            xml.append("""<row r="$rowNumber">""")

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

    private fun escapeXml(
        value: String
    ): String {

        return buildString {

            value.forEach { character ->

                when (character) {

                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&apos;")

                    else -> {

                        if (
                            character == '\t' ||
                            character == '\n' ||
                            character == '\r' ||
                            character.code >= 32
                        ) {
                            append(character)
                        }
                    }
                }
            }
        }
    }

    private fun isValidExcelFile(file: File): Boolean {

        if (!file.exists() || file.length() == 0L) {
            return false
        }

        return try {

            java.util.zip.ZipFile(file).use { zip ->

                val requiredEntries = listOf(
                    "[Content_Types].xml",
                    "_rels/.rels",
                    "xl/workbook.xml",
                    "xl/_rels/workbook.xml.rels",
                    "xl/worksheets/sheet1.xml"
                )

                requiredEntries.all { entry ->
                    zip.getEntry(entry) != null
                }
            }

        } catch (_: Exception) {

            false
        }
    }

    private fun replaceFile(
        temporaryFile: File,
        destinationFile: File
    ): Boolean {

        val backupFile = File(
            destinationFile.parentFile,
            "${destinationFile.name}.bak"
        )

        var oldFileMoved = false
        var newFileInstalled = false

        return try {

            if (backupFile.exists() && !backupFile.delete()) {
                return false
            }

            if (destinationFile.exists()) {

                if (!destinationFile.renameTo(backupFile)) {
                    copyFile(destinationFile, backupFile)

                    if (!destinationFile.delete()) {
                        backupFile.delete()
                        return false
                    }
                }

                oldFileMoved = true
            }

            if (!temporaryFile.renameTo(destinationFile)) {

                copyFile(temporaryFile, destinationFile)

                if (!isValidExcelFile(destinationFile)) {
                    destinationFile.delete()
                    throw IllegalStateException("Excel installation failed")
                }
            }

            newFileInstalled = true

            if (!isValidExcelFile(destinationFile)) {
                throw IllegalStateException("Invalid Excel file")
            }

            backupFile.delete()

            true

        } catch (_: Exception) {

            if (newFileInstalled || destinationFile.exists()) {
                destinationFile.delete()
            }

            if (oldFileMoved && backupFile.exists()) {

                if (!backupFile.renameTo(destinationFile)) {

                    try {
                        copyFile(backupFile, destinationFile)
                    } catch (_: Exception) {
                    }
                }
            }

            false
        }
    }

    private fun copyFile(
        source: File,
        destination: File
    ) {

        source.inputStream().use { input ->

            FileOutputStream(destination).use { output ->

                input.copyTo(output)

                output.fd.sync()
            }
        }
    }
}
