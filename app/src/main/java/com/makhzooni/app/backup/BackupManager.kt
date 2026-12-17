package com.makhzooni.app.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.makhzooni.app.data.AppDatabase
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object BackupManager {

    private const val DATABASE_NAME = "makhzooni_database"

    // الإصدار الحالي
    private const val DATABASE_VERSION = 7

    // الإصدارات المدعومة للاستعادة
    private val SUPPORTED_VERSIONS = 6..7

    // إنشاء نسخة احتياطية
    @Synchronized
    fun createBackup(context: Context): File? {

        var databaseClosed = false

        return try {

            val database = AppDatabase.getDatabase(context)

            // فتح قاعدة البيانات ومزامنة بيانات SQLite
            database.openHelper.writableDatabase
                .query("PRAGMA wal_checkpoint(TRUNCATE)")
                .use { cursor ->

                    if (cursor.moveToFirst() && cursor.getInt(0) != 0) {
                        return null
                    }
                }

            // إغلاق قاعدة البيانات قبل نسخ الملف
            AppDatabase.closeDatabase()
            databaseClosed = true

            val databaseFile = context.getDatabasePath(
                DATABASE_NAME
            )

            if (!databaseFile.exists()) {
                return null
            }

            val backupDirectory = File(
                context.getExternalFilesDir(null),
                "MakhzooniBackups"
            )

            if (
                !backupDirectory.exists() &&
                !backupDirectory.mkdirs()
            ) {
                return null
            }

            val backupFile = File(
                backupDirectory,
                "makhzooni_backup_${System.currentTimeMillis()}.db"
            )

            copyFile(
                databaseFile,
                backupFile
            )

            // التحقق من سلامة النسخة وأنها بالإصدار الحالي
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

            // إعادة فتح قاعدة البيانات بعد النسخ
            if (databaseClosed) {

                try {
                    AppDatabase.getDatabase(context)
                } catch (_: Exception) {
                }
            }
        }
    }

    // استعادة نسخة احتياطية
    @Synchronized
    fun restoreBackup(
        context: Context,
        backupFile: File
    ): Boolean {

        var temporaryFile: File? = null
        var oldDatabaseFile: File? = null
        var restoredSuccessfully = false

        val databaseFile = context.getDatabasePath(
            DATABASE_NAME
        )

        try {

            // التحقق من النسخة المختارة
            if (!isValidBackup(backupFile)) {
                return false
            }

            val directory = databaseFile.parentFile
                ?: return false

            if (
                !directory.exists() &&
                !directory.mkdirs()
            ) {
                return false
            }

            // إنشاء نسخة مؤقتة
            temporaryFile = File(
                directory,
                "$DATABASE_NAME.restore"
            )

            copyFile(
                backupFile,
                temporaryFile
            )

            if (!isValidBackup(temporaryFile)) {
                return false
            }

            // إنشاء نسخة احتياطية من قاعدة البيانات الحالية
            val currentBackup = createBackup(context)

            if (currentBackup == null) {
                return false
            }

            // إغلاق قاعدة البيانات
            AppDatabase.closeDatabase()

            // حذف ملفات SQLite المؤقتة
            deleteDatabaseSideFiles(databaseFile)

            // الاحتفاظ بالقاعدة الحالية للرجوع إليها
            if (databaseFile.exists()) {

                oldDatabaseFile = File(
                    directory,
                    "$DATABASE_NAME.old"
                )

                if (oldDatabaseFile.exists()) {
                    oldDatabaseFile.delete()
                }

                if (!databaseFile.renameTo(oldDatabaseFile)) {
                    return false
                }
            }

            // وضع النسخة المختارة مكان قاعدة البيانات
            if (!temporaryFile.renameTo(databaseFile)) {

                oldDatabaseFile?.renameTo(databaseFile)

                return false
            }

            // التحقق من سلامة قاعدة البيانات بعد الاستعادة
            if (!isValidBackup(databaseFile)) {

                databaseFile.delete()

                oldDatabaseFile?.renameTo(databaseFile)

                return false
            }

            // نجاح الاستعادة
            oldDatabaseFile?.delete()

            restoredSuccessfully = true

            true

        } catch (exception: Exception) {

            // محاولة استرجاع قاعدة البيانات السابقة
            try {

                if (oldDatabaseFile?.exists() == true) {

                    databaseFile.delete()

                    oldDatabaseFile.renameTo(databaseFile)
                }

            } catch (_: Exception) {
            }

            false

        } finally {

            temporaryFile?.delete()

            if (!restoredSuccessfully) {

                // إعادة فتح القاعدة القديمة عند الفشل
                try {
                    AppDatabase.getDatabase(context)
                } catch (_: Exception) {
                }

            } else {

                // تظل مغلقة حتى يعيد التطبيق فتحها
                AppDatabase.closeDatabase()
            }
        }
    }

    // التحقق من سلامة النسخة الاحتياطية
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

            // فحص سلامة قاعدة البيانات
            database.rawQuery(
                "PRAGMA integrity_check",
                null
            ).use { cursor ->

                if (cursor.moveToFirst()) {
                    integrityOk = cursor.getString(0) == "ok"
                }
            }

            // قراءة إصدار قاعدة البيانات
            database.rawQuery(
                "PRAGMA user_version",
                null
            ).use { cursor ->

                if (cursor.moveToFirst()) {
                    version = cursor.getInt(0)
                }
            }

            integrityOk && version in SUPPORTED_VERSIONS

        } catch (exception: Exception) {

            false

        } finally {

            database?.close()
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

    // نسخ ملف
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
