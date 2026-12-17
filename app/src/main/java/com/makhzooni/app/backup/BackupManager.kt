package com.makhzooni.app.backup

import android.content.Context
import com.makhzooni.app.data.AppDatabase
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object BackupManager {

fun createBackup(context: Context): File? {

    return try {

        val database = AppDatabase.getDatabase(context)

        // التأكد من كتابة التغييرات الموجودة في WAL
        val sqliteDatabase = database.openHelper.writableDatabase

        sqliteDatabase.query(
            "PRAGMA wal_checkpoint(TRUNCATE)"
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                val busy = cursor.getInt(0)

                if (busy != 0) {
                    return null
                }
            }
        }

        val databaseFile = context.getDatabasePath(
            "makhzooni_database"
        )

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

        FileInputStream(databaseFile).use { input ->

            FileOutputStream(backupFile).use { output ->

                input.copyTo(output)
                output.fd.sync()
            }
        }

        backupFile

    } catch (exception: Exception) {

        null
    }
}

}
