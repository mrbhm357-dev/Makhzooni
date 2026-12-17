package com.makhzooni.app.backup

import android.content.Context
import android.package com.makhzooni.app.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.makhzooni.app.data.AppDatabase
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object BackupManager {

    private const val DATABASE_NAME = "makhzooni_database"
    private const val DATABASE_VERSION = 6

    // إنشاء نسخة احتياطية
    @Synchronized
    fun createBackup(context: Context): File? {

        var databaseClosed = false

        return try {

            val database = AppDatabase.getDatabase(context)

            // مزامنة بيانات SQLite قبل النسخ
            database.openHelper.writableDatabase
                .query("PRAGMA wal_checkpoint(TRUNCATE)")
                .use { cursor ->

                    if (cursor.moveToFirst() && cursor.getInt(0) != 0) {
                        return null
                    }
                }

            // إغلاق قاعدة البيانات قبل النسخ
            AppDatabase.closeDatabase()
            databaseClosed = true

            val databaseFile = context.getDatabasePath(DATABASE_NAME)

            if (!databaseFile.exists()) {
                return null
            }

            val backupDirectory = File(
                context.getExternalFilesDir(null),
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

            if (isValidBackup(backupFile)) {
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

        val databaseFile = context.getDatabasePath(DATABASE_NAME)

        try {

            // التحقق من النسخة المختارة
            if (!isValidBackup(backupFile)) {
                return false
            }

            val directory = databaseFile.parentFile
                ?: return false

            if (!directory.exists() && !directory.mkdirs()) {
                return false
            }

            // إنشاء نسخة مؤقتة
            temporaryFile = File(
                directory,
                "$DATABASE_NAME.restore"
            )

            copyFile(backupFile, temporaryFile)

            if (!isValidBackup(temporaryFile)) {
                return false
            }

            // حفظ نسخة من قاعدة البيانات الحالية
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

            // استبدال القاعدة بالنسخة المختارة
            if (!temporaryFile.renameTo(databaseFile)) {

                oldDatabaseFile?.renameTo(databaseFile)

                return false
            }

            // التحقق من سلامة القاعدة بعد الاستعادة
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

            // محاولة استرجاع القاعدة السابقة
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

            // في حالة الفشل نعيد فتح القاعدة القديمة
            // أما عند النجاح فتظل مغلقة حتى إعادة فتح التطبيق
            if (!restoredSuccessfully) {

                try {
                    AppDatabase.getDatabase(context)
                } catch (_: Exception) {
                }

            } else {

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

            integrityOk && version == DATABASE_VERSION

        } catch (exception: Exception) {

            false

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
    private fun deleteDatabaseSideFiles(databaseFile: File) {

        File(databaseFile.absolutePath + "-wal").delete()
        File(databaseFile.absolutePath + "-shm").delete()
        File(databaseFile.absolutePath + "-journal").delete()
    }
}.sqlite.SQLiteDatabase
import com.makhzooni.app.data.AppDatabase
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object BackupManager {

    private const val DATABASE_NAME = "makhzooni_database"
    private const val DATABASE_VERSION = 6

    // إنشاء نسخة احتياطية
    fun createBackup(context: Context): File? {

        return try {

            val database = AppDatabase.getDatabase(context)

            // مزامنة بيانات SQLite قبل النسخ
            database.openHelper.writableDatabase
                .query("PRAGMA wal_checkpoint(TRUNCATE)")
                .use { cursor ->

                    if (cursor.moveToFirst()) {
                        if (cursor.getInt(0) != 0) {
                            return null
                        }
                    }
                }

            // إغلاق قاعدة البيانات قبل نسخ الملف
            AppDatabase.closeDatabase()

            val databaseFile = context.getDatabasePath(DATABASE_NAME)

            if (!databaseFile.exists()) {
                return null
            }

            val backupDirectory = File(
                context.getExternalFilesDir(null),
                "MakhzooniBackups"
            )

            if (!backupDirectory.exists()) {
                if (!backupDirectory.mkdirs()) {
                    return null
                }
            }

            val backupFile = File(
                backupDirectory,
                "makhzooni_backup_${System.currentTimeMillis()}.db"
            )

            copyFile(databaseFile, backupFile)

            if (isValidBackup(backupFile)) {
                backupFile
            } else {
                backupFile.delete()
                null
            }

        } catch (exception: Exception) {
            null
        }
    }

    // استعادة نسخة احتياطية
    fun restoreBackup(
        context: Context,
        backupFile: File
    ): Boolean {

        var temporaryFile: File? = null
        var oldDatabaseFile: File? = null

        try {

            // التأكد من وجود النسخة
            if (!backupFile.exists()) {
                return false
            }

            // التأكد من سلامة قاعدة البيانات وإصدارها
            if (!isValidBackup(backupFile)) {
                return false
            }

            val databaseFile = context.getDatabasePath(
                DATABASE_NAME
            )

            val directory = databaseFile.parentFile
                ?: return false

            if (!directory.exists()) {
                directory.mkdirs()
            }

            // إنشاء نسخة مؤقتة
            temporaryFile = File(
                directory,
                "$DATABASE_NAME.restore"
            )

            copyFile(backupFile, temporaryFile)

            if (!isValidBackup(temporaryFile)) {
                temporaryFile.delete()
                return false
            }

            // إنشاء نسخة احتياطية من البيانات الحالية
            val currentBackup = createBackup(context)

            if (currentBackup == null) {
                temporaryFile.delete()
                return false
            }

            // إغلاق قاعدة البيانات
            AppDatabase.closeDatabase()

            // إزالة ملفات SQLite المؤقتة بعد الإغلاق
            deleteDatabaseSideFiles(databaseFile)

            // الاحتفاظ بالقاعدة الحالية للرجوع إليها عند الفشل
            if (databaseFile.exists()) {

                oldDatabaseFile = File(
                    directory,
                    "$DATABASE_NAME.old"
                )

                oldDatabaseFile.delete()

                if (!databaseFile.renameTo(oldDatabaseFile)) {
                    temporaryFile.delete()
                    return false
                }
            }

            // وضع قاعدة البيانات المستعادة
            if (!temporaryFile.renameTo(databaseFile)) {

                oldDatabaseFile?.renameTo(databaseFile)

                return false
            }

            // التأكد من سلامة الملف بعد الاستعادة
            if (!isValidBackup(databaseFile)) {

                databaseFile.delete()

                oldDatabaseFile?.renameTo(databaseFile)

                return false
            }

            // حذف النسخة القديمة بعد نجاح الاستعادة
            oldDatabaseFile?.delete()

            AppDatabase.closeDatabase()

            true

        } catch (exception: Exception) {

            val databaseFile = context.getDatabasePath(
                DATABASE_NAME
            )

            // محاولة الرجوع للقاعدة السابقة عند الفشل
            if (oldDatabaseFile?.exists() == true) {

                databaseFile.delete()

                oldDatabaseFile.renameTo(databaseFile)
            }

            false

        } finally {

            temporaryFile?.delete()

            AppDatabase.closeDatabase()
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

            integrityOk && version == DATABASE_VERSION

        } catch (exception: Exception) {

            false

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

    // حذف ملفات WAL وSHM وJournal
    private fun deleteDatabaseSideFiles(databaseFile: File) {

        File(databaseFile.absolutePath + "-wal").delete()

        File(databaseFile.absolutePath + "-shm").delete()

        File(databaseFile.absolutePath + "-journal").delete()
    }
}
