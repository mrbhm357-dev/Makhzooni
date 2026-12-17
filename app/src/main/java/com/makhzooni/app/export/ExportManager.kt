package com.makhzooni.app.export

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object ExportManager {

    fun exportText(
        context: Context,
        fileName: String,
        content: String
    ): File? {
        return try {
            val directory = File(
                context.getExternalFilesDir(null),
                "MakhzooniExports"
            )

            if (!directory.exists()) {
                directory.mkdirs()
            }

            val file = File(directory, fileName)

            FileOutputStream(file).use { output ->
                output.write(content.toByteArray(Charsets.UTF_8))
            }

            file
        } catch (exception: Exception) {
            null
        }
    }
}
