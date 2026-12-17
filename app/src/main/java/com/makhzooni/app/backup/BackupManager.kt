package com.makhzooni.app.backup

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object BackupManager {

    fun createBackup(context: Context): File? {
        return try {
            val database = context.getDatabasePath("makhzooni_database")

            if (!database.exists()) return null

            val backupDirectory = File(
                context.getExternalFilesDir(null),
                "MakhzooniBackups"
            )

            if (!backupDirectory.exists()) {
                backupDirectory.mkdirs()
            }

            val backupFile = File(
                backupDirectory,
                "makhzooni_backup_${System.currentTimeMillis()}.db"
            )

            FileInputStream(database).use { input ->
                FileOutputStream(backupFile).use { output ->
                    input.copyTo(output)
                }
            }

            backupFile
        } catch (exception: Exception) {
            null
        }
    }
}
