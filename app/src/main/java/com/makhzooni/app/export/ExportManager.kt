package com.makhzooni.app.export

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExportManager {

    private fun getExportDirectory(context: Context): File? {
        return try {
            val baseDirectory =
                context.getExternalFilesDir(null) ?: context.filesDir

            val directory = File(baseDirectory, "MakhzooniExports")

            if (!directory.exists() && !directory.mkdirs()) {
                return null
            }

            if (!directory.isDirectory || !directory.canWrite()) {
                return null
            }

            directory
        } catch (e: Exception) {
            null
        }
    }

    private fun safeFileName(name: String): String? {
        val cleaned = name
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()

        if (cleaned.isBlank() || cleaned == "." || cleaned == "..") {
            return null
        }

        return cleaned
    }

    fun exportText(
        context: Context,
        fileName: String,
        content: String
    ): File? {

        return try {
            val directory = getExportDirectory(context) ?: return null
            val name = safeFileName(fileName) ?: return null

            val file = File(directory, name)
            val temporaryFile = File(directory, "$name.tmp")

            FileOutputStream(temporaryFile).use { output ->
                output.write(content.toByteArray(Charsets.UTF_8))
                output.flush()
                output.fd.sync()
            }

            if (!replaceFile(temporaryFile, file)) {
                return null
            }

            file.takeIf { it.exists() && it.isFile }
        } catch (e: Exception) {
            null
        }
    }

    fun exportExcel(
        context: Context,
        fileName: String,
        rows: List<List<String>>
    ): File? {

        return try {

            val directory = getExportDirectory(context) ?: return null
            val name = safeFileName(fileName) ?: return null

            val safeName = if (name.endsWith(".xlsx", true)) {
                name
            } else {
                "$name.xlsx"
            }

            val file = File(directory, safeName)
            val temporaryFile = File(directory, "$safeName.tmp")

            val columnCount = rows.maxOfOrNull { it.size } ?: 0

            ZipOutputStream(
                FileOutputStream(temporaryFile)
            ).use { zip ->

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
                        <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
                    </Types>
                    """.trimIndent()
                )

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

                addEntry(
                    zip,
                    "xl/_rels/workbook.xml.rels",
                    """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                        <Relationship Id="rId1"
                            Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet"
                            Target="worksheets/sheet1.xml"/>
                        <Relationship Id="rId2"
                            Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles"
                            Target="styles.xml"/>
                    </Relationships>
                    """.trimIndent()
                )

                // تنسيقات Excel
                addEntry(
                    zip,
                    "xl/styles.xml",
                    """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">

                        <fonts count="2">
                            <font>
                                <sz val="11"/>
                                <name val="Arial"/>
                                <family val="2"/>
                            </font>
                            <font>
                                <b/>
                                <sz val="12"/>
                                <color rgb="FFFFFFFF"/>
                                <name val="Arial"/>
                                <family val="2"/>
                            </font>
                        </fonts>

                        <fills count="3">
                            <fill>
                                <patternFill patternType="none"/>
                            </fill>
                            <fill>
                                <patternFill patternType="gray125"/>
                            </fill>
                            <fill>
                                <patternFill patternType="solid">
                                    <fgColor rgb="FF245A81"/>
                                    <bgColor indexed="64"/>
                                </patternFill>
                            </fill>
                        </fills>

                        <borders count="2">
                            <border>
                                <left/>
                                <right/>
                                <top/>
                                <bottom/>
                                <diagonal/>
                            </border>
                            <border>
                                <left style="thin">
                                    <color rgb="FFD9E2F3"/>
                                </left>
                                <right style="thin">
                                    <color rgb="FFD9E2F3"/>
                                </right>
                                <top style="thin">
                                    <color rgb="FFD9E2F3"/>
                                </top>
                                <bottom style="thin">
                                    <color rgb="FFD9E2F3"/>
                                </bottom>
                                <diagonal/>
                            </border>
                        </borders>

                        <cellStyleXfs count="1">
                            <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
                        </cellStyleXfs>

                        <cellXfs count="3">
                            <xf numFmtId="0" fontId="0" fillId="0"
                                borderId="1" xfId="0">
                                <alignment horizontal="right"
                                    vertical="center"
                                    wrapText="1"/>
                            </xf>

                            <xf numFmtId="0" fontId="1" fillId="2"
                                borderId="1" xfId="0">
                                <alignment horizontal="center"
                                    vertical="center"
                                    wrapText="1"/>
                            </xf>

                            <xf numFmtId="0" fontId="0" fillId="0"
                                borderId="1" xfId="0">
                                <alignment horizontal="center"
                                    vertical="center"
                                    wrapText="1"/>
                            </xf>
                        </cellXfs>

                        <cellStyles count="1">
                            <cellStyle name="Normal" xfId="0" builtinId="0"/>
                        </cellStyles>

                    </styleSheet>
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

                    append("""<sheetViews><sheetView workbookViewId="0" rightToLeft="1">""")
                    append(
                        """<pane ySplit="1" topLeftCell="A2" activePane="bottomRight" state="frozen"/>"""
                    )
                    append(
                        """<selection pane="bottomRight" activeCell="A2" sqref="A2"/>"""
                    )
                    append("</sheetView></sheetViews>")

                    // تحديد عرض الأعمدة
                    if (columnCount > 0) {
                        append("<cols>")

                        for (column in 1..columnCount) {
                            val maxLength = rows.maxOfOrNull {
                                it.getOrNull(column - 1)?.length ?: 0
                            } ?: 10

                            val width = (maxLength + 4)
                                .coerceIn(12, 40)

                            append(
                                """<col min="$column" max="$column" width="$width" customWidth="1"/>"""
                            )
                        }

                        append("</cols>")
                    }

                    append("<sheetData>")

                    rows.forEachIndexed { rowIndex, row ->

                        val rowNumber = rowIndex + 1

                        append("""<row r="$rowNumber" ht="24" customHeight="1">""")

                        for (columnIndex in 0 until columnCount) {

                            val value = row.getOrNull(columnIndex) ?: ""
                            val cellReference =
                                columnName(columnIndex + 1) + rowNumber

                            val style = if (rowIndex == 0) 1 else 0

                            append(
                                """<c r="$cellReference" s="$style" t="inlineStr"><is><t xml:space="preserve">${escapeXml(value)}</t></is></c>"""
                            )
                        }

                        append("</row>")
                    }

                    append("</sheetData>")

                    // إضافة التصفية عند وجود بيانات
                    if (rows.size > 1 && columnCount > 0) {
                        val lastCell =
                            columnName(columnCount) + rows.size

                        append(
                            """<autoFilter ref="A1:$lastCell"/>"""
                        )
                    }

                    append("</worksheet>")
                }

                addEntry(
                    zip,
                    "xl/worksheets/sheet1.xml",
                    sheet
                )
            }

            if (!temporaryFile.exists() || temporaryFile.length() == 0L) {
                temporaryFile.delete()
                return null
            }

            if (!replaceFile(temporaryFile, file)) {
                return null
            }

            file.takeIf { it.exists() && it.length() > 0L }

        } catch (e: Exception) {
            null
        }
    }

    private fun replaceFile(
        temporaryFile: File,
        destinationFile: File
    ): Boolean {

        return try {

            if (destinationFile.exists() && !destinationFile.delete()) {
                return false
            }
