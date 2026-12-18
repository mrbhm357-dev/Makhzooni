private fun replaceFile(
        temporaryFile: File,
        destinationFile: File
    ): Boolean {

        return try {
            val backupFile = File(
                destinationFile.parentFile,
                "${destinationFile.name}.bak"
            )

            // إزالة نسخة احتياطية قديمة
            if (backupFile.exists() && !backupFile.delete()) {
                return false
            }

            // الاحتفاظ بالملف القديم قبل الاستبدال
            if (destinationFile.exists()) {
                if (!destinationFile.renameTo(backupFile)) {
                    return false
                }
            }

            // نقل الملف الجديد
            if (!temporaryFile.renameTo(destinationFile)) {

                // استعادة الملف القديم إذا فشل النقل
                if (backupFile.exists()) {
                    backupFile.renameTo(destinationFile)
                }

                return false
            }

            // حذف النسخة القديمة بعد نجاح الاستبدال
            if (backupFile.exists()) {
                backupFile.delete()
            }

            true

        } catch (e: Exception) {
            false
        }
    }

    private fun addEntry(
        zip: ZipOutputStream,
        name: String,
        content: String
    ) {
        val entry = ZipEntry(name)

        zip.putNextEntry(entry)
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun columnName(columnNumber: Int): String {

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

    private fun escapeXml(value: String): String {

        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
