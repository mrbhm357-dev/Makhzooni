package com.makhzooni.app.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.makhzooni.app.backup.BackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun BackupScreen() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var loading by remember {
        mutableStateOf(false)
    }

    var message by remember {
        mutableStateOf("")
    }

    var pendingBackup by remember {
        mutableStateOf<File?>(null)
    }

    var selectedRestoreUri by remember {
        mutableStateOf<Uri?>(null)
    }

    var showRestoreDialog by remember {
        mutableStateOf(false)
    }

    // اختيار مكان حفظ النسخة الاحتياطية
    val createDocumentLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument(
                "application/octet-stream"
            )
        ) { uri ->

            val backup = pendingBackup

            if (uri != null && backup != null) {

                scope.launch {

                    loading = true

                    try {

                        withContext(Dispatchers.IO) {

                            context.contentResolver
                                .openOutputStream(uri, "w")
                                ?.use { output ->

                                    backup.inputStream().use { input ->
                                        input.copyTo(output)
                                    }

                                } ?: throw Exception(
                                    "تعذر فتح ملف الحفظ"
                                )
                        }

                        message = "تم حفظ النسخة الاحتياطية بنجاح"

                    } catch (e: Exception) {

                        message =
                            "تعذر حفظ النسخة: ${e.message}"

                    } finally {

                        loading = false
                        pendingBackup = null
                    }
                }

            } else {

                pendingBackup = null
                message = "تم إلغاء حفظ النسخة الاحتياطية"
            }
        }

    // اختيار نسخة للاستعادة
    val openDocumentLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->

            if (uri != null) {

                selectedRestoreUri = uri
                showRestoreDialog = true

            } else {

                message = "لم يتم اختيار ملف"
            }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = "النسخ الاحتياطي والاستعادة",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "يمكنك حفظ نسخة من بيانات مخزوني واستعادتها عند الحاجة.",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(25.dp))

        // إنشاء نسخة احتياطية
        Button(
            enabled = !loading,
            modifier = Modifier.fillMaxWidth(),
            onClick = {

                scope.launch {

                    loading = true
                    message = ""

                    try {

                        val backupFile = withContext(
                            Dispatchers.IO
                        ) {

                            BackupManager.createBackup(context)
                        }

                        if (backupFile != null) {

                            pendingBackup = backupFile

                            createDocumentLauncher.launch(
                                backupFile.name
                            )

                        } else {

                            message =
                                "تعذر إنشاء النسخة الاحتياطية"
                        }

                    } catch (e: Exception) {

                        message =
                            "حدث خطأ: ${e.message}"

                    } finally {

                        loading = false
                    }
                }
            }
        ) {

            Text("إنشاء نسخة احتياطية")
        }

        Spacer(modifier = Modifier.height(12.dp))

        // استعادة نسخة احتياطية
        OutlinedButton(
            enabled = !loading,
            modifier = Modifier.fillMaxWidth(),
            onClick = {

                openDocumentLauncher.launch(
                    arrayOf("*/*")
                )
            }
        ) {

            Text("استعادة نسخة احتياطية")
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (loading) {

            CircularProgressIndicator()

            Spacer(modifier = Modifier.height(8.dp))

            Text("يرجى الانتظار...")
        }

        if (message.isNotBlank()) {

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {

                Text(
                    text = message,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }

    // تأكيد الاستعادة
    if (showRestoreDialog) {

        AlertDialog(

            onDismissRequest = {

                if (!loading) {
                    showRestoreDialog = false
                    selectedRestoreUri = null
                }
            },

            title = {
                Text("تأكيد استعادة النسخة")
            },

            text = {

                Text(
                    "تنبيه: ستُستبدل البيانات الحالية بالبيانات الموجودة في النسخة الاحتياطية. " +
                        "تأكد من الاحتفاظ بنسخة من بياناتك الحالية قبل المتابعة."
                )
            },

            confirmButton = {

                TextButton(
                    enabled = !loading,
                    onClick = {

                        val uri = selectedRestoreUri

                        if (uri != null) {

                            showRestoreDialog = false

                            scope.launch {

                                loading = true
                                message = ""

                                try {

                                    val restored = withContext(
                                        Dispatchers.IO
                                    ) {

                                        val temporaryFile = File(
                                            context.cacheDir,
                                            "makhzooni_restore_${System.currentTimeMillis()}.db"
                                        )

                                        try {

                                            context.contentResolver
                                                .openInputStream(uri)
                                                ?.use { input ->

                                                    temporaryFile.outputStream()
                                                        .use { output ->
                                                            input.copyTo(output)
                                                        }

                                                } ?: throw Exception(
                                                    "تعذر قراءة الملف"
                                                )

                                            BackupManager.restoreBackup(
                                                context,
                                                temporaryFile
                                            )

                                        } finally {

                                            temporaryFile.delete()
                                        }
                                    }

                                    message = if (restored) {

                                        "تمت الاستعادة بنجاح. أغلق التطبيق وافتحه مرة أخرى."

                                    } else {

                                        "فشلت الاستعادة. لم يتم اعتماد النسخة المختارة."
                                    }

                                } catch (e: Exception) {

                                    message =
                                        "حدث خطأ أثناء الاستعادة: ${e.message}"

                                } finally {

                                    loading = false
                                    selectedRestoreUri = null
                                }
                            }
                        }
                    }
                ) {

                    Text("استعادة")
                }
            },

            dismissButton = {

                TextButton(
                    enabled = !loading,
                    onClick = {

                        showRestoreDialog = false
                        selectedRestoreUri = null
                    }
                ) {

                    Text("إلغاء")
                }
            }
        )
    }
}
