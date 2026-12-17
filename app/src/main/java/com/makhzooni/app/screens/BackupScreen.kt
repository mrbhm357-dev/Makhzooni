package com.makhzooni.app.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makhzooni.app.backup.BackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

@Composable
fun BackupScreen() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var pendingBackup by remember { mutableStateOf<File?>(null) }
    var showRestoreDialog by remember { mutableStateOf(false) }

    // اختيار مكان حفظ النسخة الاحتياطية
    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/octet-stream"
        )
    ) { uri ->

        val backupFile = pendingBackup

        if (uri != null && backupFile != null) {

            loading = true
            message = "جارٍ حفظ النسخة..."

            scope.launch {

                val success = withContext(Dispatchers.IO) {

                    try {

                        val outputStream =
                            context.contentResolver.openOutputStream(uri)

                        if (outputStream == null) {
                            false
                        } else {

                            outputStream.use { output ->

                                FileInputStream(backupFile).use { input ->
                                    input.copyTo(output)
                                    output.flush()
                                }
                            }

                            true
                        }

                    } catch (e: Exception) {
                        false
                    }
                }

                loading = false

                message = if (success) {
                    "تم حفظ النسخة الاحتياطية بنجاح"
                } else {
                    "تعذر حفظ النسخة الاحتياطية"
                }

                pendingBackup = null
            }

        } else {

            pendingBackup = null
            message = "تم إلغاء حفظ النسخة"
        }
    }

    // اختيار نسخة احتياطية لاستعادتها
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->

        if (uri != null) {

            loading = true
            message = "جارٍ التحقق من النسخة واستعادتها..."

            scope.launch {

                val result = withContext(Dispatchers.IO) {

                    var temporaryFile: File? = null

                    try {

                        temporaryFile = File.createTempFile(
                            "makhzooni_restore_",
                            ".db",
                            context.cacheDir
                        )

                        val inputStream =
                            context.contentResolver.openInputStream(uri)
                                ?: throw Exception("تعذر قراءة الملف")

                        inputStream.use { input ->

                            temporaryFile.outputStream().use { output ->
                                input.copyTo(output)
                                output.flush()
                            }
                        }

                        BackupManager.restoreBackup(
                            context,
                            temporaryFile
                        )

                    } catch (e: Exception) {

                        false

                    } finally {

                        temporaryFile?.delete()
                    }
                }

                loading = false

                message = if (result) {

                    "تمت استعادة النسخة بنجاح. أغلق التطبيق وافتحه مجدداً لتحديث البيانات."

                } else {

                    "فشلت الاستعادة. تأكد من اختيار نسخة احتياطية سليمة بالإصدار 6 أو 7."
                }

            }

        } else {

            message = "تم إلغاء اختيار النسخة الاحتياطية"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        Text(
            text = "النسخ الاحتياطي والاستعادة",
            fontSize = 25.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "احمِ منتجاتك وسجلات الجرد السنوية من الفقدان."
        )

        Spacer(modifier = Modifier.height(25.dp))

        // إنشاء نسخة احتياطية
        Button(
            onClick = {

                loading = true
                message = "جارٍ إنشاء النسخة الاحتياطية..."

                scope.launch {

                    val file = withContext(Dispatchers.IO) {
                        BackupManager.createBackup(context)
                    }

                    loading = false

                    if (file != null) {

                        pendingBackup = file

                        saveBackupLauncher.launch(
                            "makhzooni_backup_${System.currentTimeMillis()}.db"
                        )

                    } else {

                        message = "تعذر إنشاء النسخة الاحتياطية"
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {

            Text("إنشاء نسخة احتياطية")
        }

        Spacer(modifier = Modifier.height(14.dp))

        // استعادة نسخة احتياطية
        OutlinedButton(
            onClick = {
                showRestoreDialog = true
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {

            Text("استعادة نسخة احتياطية")
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (loading) {

            CircularProgressIndicator()

            Spacer(modifier = Modifier.height(10.dp))
        }

        if (message.isNotBlank()) {

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {

                Text(
                    text = message,
                    modifier = Modifier.padding(14.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "تنبيه: استعادة نسخة احتياطية تستبدل البيانات الحالية ببيانات النسخة المختارة. احفظ نسخة من بياناتك الحالية أولاً.",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium
        )
    }

    // نافذة تأكيد الاستعادة
    if (showRestoreDialog) {

        AlertDialog(

            onDismissRequest = {
                showRestoreDialog = false
            },

            title = {
                Text("تأكيد الاستعادة")
            },

            text = {
                Text(
                    "هل تريد استعادة نسخة احتياطية؟ ستُستبدل قاعدة البيانات الحالية ببيانات النسخة المختارة. يُنصح بإنشاء نسخة احتياطية من بياناتك الحالية أولاً."
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        showRestoreDialog = false

                        restoreLauncher.launch(
                            arrayOf("*/*")
                        )
                    }
                ) {

                    Text("اختيار النسخة")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showRestoreDialog = false
                    }
                ) {

                    Text("إلغاء")
                }
            }
        )
    }
}
