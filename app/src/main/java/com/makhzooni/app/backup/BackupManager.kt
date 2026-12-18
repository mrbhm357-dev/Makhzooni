package com.makhzooni.app.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.makhzooni.app.data.AppDatabase
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object BackupManager {

    private const val DATABASE_NAME = "makhzooni_database"

    private const val DATABASE_VERSION = 8

    private val SUPPORTED_VERSIONS = 6..8

    @Synchronized
    fun createBackup(context: Context): File? {

        var databaseClosed = false

        return try {

            val database = AppDatabase.getDatabase(context)

            database.openHelper.writableDatabase
                .query("PRAGMA wal_checkpoint(TRUNCATE)")
                .use { cursor ->

                    if (cursor.moveToFirst() && cursor.getInt(0) != 0) {
                        return null
                    }
                }

            AppDatabase.closeDatabase()
            databaseClosed = true

            val databaseFile = context.getDatabasePath(DATABASE_NAME)

            if (!databaseFile.exists()) {
                return null
            }

            val externalDirectory =
                context.getExternalFilesDir(null) ?: context.filesDir

            val backupDirectory = File(
                externalDirectory,
                "MakhzooniBackups"
            )

            if (!backupDirectory.exists() && !backupDirectory.mkdirs()) {
                return null
            }

            val backupFile = File(
                backupDirectory,
                "makhzooni_backup_${System.currentTimeMillis()}.db"
            )

            copyFile(databaseFile, backupFile)

            if (
                isValidBackup(backupFile) &&
                getDatabaseVersion(backupFile) == DATABASE_VERSION
            ) {
                backupFile
            } else {
                backupFile.delete()
                null
            }

        } catch (exception: Exception) {

            null

        } finally {

            if (databaseClosed) {
                try {
                    AppDatabase.getDatabase(context)
                } catch (_: Exception) {
                }
            }
        }
    }

    @Synchronized
    fun restoreBackup(
        context: Context,
        backupFile: File
    ): Boolean {

        val databaseFile = context.getDatabasePath(DATABASE_NAME)

        val directory = databaseFile.parentFile ?: return false

        var temporaryFile: File? = null
        var oldDatabaseFile: File? = null

        var databaseClosed = false
        var oldDatabaseMoved = false
        var newDatabaseInstalled = false
        var restoredSuccessfully = false

        try {

            // التحقق من النسخة المختارة
            if (!isValidBackup(backupFile)) {
                return false
            }

            if (!directory.exists() && !directory.mkdirs()) {
                return false
            }

            // إنشاء نسخة مؤقتة
            temporaryFile = File(
                directory,
                "$DATABASE_NAME.restore"
            )

            if (temporaryFile.exists() && !temporaryFile.delete()) {
                return false
            }

            copyFile(backupFile, temporaryFile)

            if (!isValidBackup(temporaryFile)) {
                return false
            }

            // إنشاء نسخة احتياطية من البيانات الحالية
            val currentBackup = createBackup(context)

            if (currentBackup == null) {
                return false
            }

            // إغلاق قاعدة البيانات
            AppDatabase.closeDatabase()
            databaseClosed = true

            // حذف ملفات SQLite المؤقتة
            deleteDatabaseSideFiles(databaseFile)

            // الاحتفاظ بالقاعدة الحالية
            if (databaseFile.exists()) {

                oldDatabaseFile = File(
                    directory,
                    "$DATABASE_NAME.old"
                )

                if (
                    oldDatabaseFile.exists() &&
                    !oldDatabaseFile.delete()
                ) {
                    return false
                }

                if (!databaseFile.renameTo(oldDatabaseFile)) {
                    return false
                }

                oldDatabaseMoved = true
            }

            // تثبيت النسخة الجديدة
            if (!temporaryFile.renameTo(databaseFile)) {
                return false
            }

            newDatabaseInstalled = true

            // التحقق من سلامة القاعدة بعد التثبيت
            if (!isValidBackup(databaseFile)) {
                return false
            }

            // نجاح الاستعادة
            restoredSuccessfully = true

            // حذف القاعدة القديمة بعد نجاح التثبيت
            oldDatabaseFile?.delete()

            true

        } catch (exception: Exception) {

            false

        } finally {

            temporaryFile?.delete()

            if (!restoredSuccessfully) {

                // التراجع عند فشل الاستعادة
                try {

                    if (newDatabaseInstalled && databaseFile.exists()) {
                        databaseFile.delete()
                    }

                    if (
                        oldDatabaseMoved &&
                        oldDatabaseFile?.exists() == true
                    ) {

                        if (!oldDatabaseFile.renameTo(databaseFile)) {

                            oldDatabaseFile.copyTo(
                                databaseFile,
                                overwrite = true
                            )
                        }
                    }

                    deleteDatabaseSideFiles(databaseFile)

                } catch (_: Exception) {
                }
            }

            // إعادة فتح قاعدة البيانات عند الفشل
            if (!restoredSuccessfully && databaseClosed) {

                try {
                    AppDatabase.getDatabase(context)
                } catch (_: Exception) {
                }
            }

            // إبقاء قاعدة البيانات مغلقة بعد نجاح الاستعادة
            if (restoredSuccessfully) {

                try {
                    AppDatabase.closeDatabase()
                } catch (_: Exception) {
                }
            }
        }
    }

    // فحص سلامة قاعدة البيانات
    private fun isValidBackup(file: File): Boolean {

        if (!file.exists() || file.length() == 0L) {
            return false
        }

        var database: SQLiteDatabase? = null

        return try {

            database = SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )

            var integrityOk = false
            var version = -1

            database.rawQuery(
                "PRAGMA integrity_check",
                null
            ).use { cursor ->

                if (cursor.moveToFirst()) {
                    integrityOk = cursor.getString(0) == "ok"
                }
            }

            database.rawQuery(
                "PRAGMA user_version",
                null
            ).use { cursor ->

                if (cursor.moveToFirst()) {
                    version = cursor.getInt(0)
                }
            }

            integrityOk &&
                version in SUPPORTED_VERSIONS &&
                hasRequiredTables(database, version)

        } catch (exception: Exception) {

            false

        } finally {

            database?.close()
        }
    }

    // التحقق من وجود الجداول المطلوبة
    private fun hasRequiredTables(
        database: SQLiteDatabase,
        version: Int
    ): Boolean {

        val requiredTables = mutableListOf(
            "products",
            "stock_batches",
            "inventory_counts",
            "inventory_count_items"
        )

        // جدول حركات المخزون موجود ابتداءً من الإصدار 8
        if (version >= 8) {
            requiredTables.add("stock_movements")
        }

        return try {

            requiredTables.all { tableName ->

                database.rawQuery(
                    """
                    SELECT name
                    FROM sqlite_master
                    WHERE type = 'table'
                    AND name = ?
                    """.trimIndent(),
                    arrayOf(tableName)
                ).use { cursor ->

                    cursor.moveToFirst()
                }
            }

        } catch (exception: Exception) {

            false
        }
    }

    // قراءة إصدار قاعدة البيانات
    private fun getDatabaseVersion(file: File): Int {

        var database: SQLiteDatabase? = null

        return try {

            database = SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )

            var version = -1

            database.rawQuery(
                "PRAGMA user_version",
                null
            ).use { cursor ->

                if (cursor.moveToFirst()) {
                    version = cursor.getInt(0)
                }
            }

            version

        } catch (exception: Exception) {

            -1

        } finally {

            database?.close()
        }
    }

    // نسخ الملفات
    private fun copyFile(
        source: File,
        destination: File
    ) {

        FileInputStream(source).use { input ->

            FileOutputStream(destination).use { output ->

                input.copyTo(output)

                output.fd.sync()
            }
        }
    }

    // حذف ملفات SQLite المؤقتة
    private fun deleteDatabaseSideFiles(
        databaseFile: File
    ) {

        File(
            databaseFile.absolutePath + "-wal"
        ).delete()

        File(
            databaseFile.absolutePath + "-shm"
        ).delete()

        File(
            databaseFile.absolutePath + "-journal"
        ).delete()
    }
}
