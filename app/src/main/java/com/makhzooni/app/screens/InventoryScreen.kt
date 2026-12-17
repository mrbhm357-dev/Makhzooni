package com.makhzooni.app.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makhzooni.app.data.AppDatabase
import com.makhzooni.app.data.InventoryCount
import kotlinx.coroutines.launch
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InventoryScreen(
    onOpenInventory: (Int) -> Unit
) {

    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val inventoryDao = database.inventoryCountDao()

    val inventories by inventoryDao
        .getAllInventoryCounts()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    val currentYear = Calendar.getInstance()
        .get(Calendar.YEAR)

    var showDialog by remember {
        mutableStateOf(false)
    }

    var inventoryName by remember {
        mutableStateOf("")
    }

    var yearText by remember {
        mutableStateOf(currentYear.toString())
    }

    var notes by remember {
        mutableStateOf("")
    }

    var message by remember {
        mutableStateOf("")
    }

    var saving by remember {
        mutableStateOf(false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            text = "الجرد السنوي",
            fontSize = 28.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text("إدارة سجلات الجرد السنوية")

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                inventoryName = ""
                yearText = currentYear.toString()
                notes = ""
                message = ""
                showDialog = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("إنشاء جرد جديد")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "سجلات الجرد السابقة",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (inventories.isEmpty()) {

            Text("لا توجد سجلات جرد حتى الآن")

        } else {

            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {

                items(
                    inventories,
                    key = { it.id }
                ) { inventory ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clickable {
                                onOpenInventory(inventory.id)
                            }
                    ) {

                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {

                            Text(
                                inventory.name,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text("السنة: ${inventory.year}")

                            Text(
                                "التاريخ: ${
                                    SimpleDateFormat(
                                        "yyyy/MM/dd",
                                        Locale.getDefault()
                                    ).format(Date(inventory.createdAt))
                                }"
                            )

                            if (inventory.notes.isNotBlank()) {
                                Text("ملاحظات: ${inventory.notes}")
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                "اضغط لفتح تفاصيل الجرد",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {

        AlertDialog(

            onDismissRequest = {
                if (!saving) {
                    showDialog = false
                }
            },

            title = {
                Text("إنشاء جرد جديد")
            },

            text = {

                Column {

                    OutlinedTextField(
                        value = inventoryName,
                        onValueChange = {
                            inventoryName = it
                        },
                        label = {
                            Text("اسم الجرد")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = yearText,
                        onValueChange = {
                            yearText = it.filter { c ->
                                c.isDigit()
                            }.take(4)
                        },
                        label = {
                            Text("السنة")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = notes,
                        onValueChange = {
                            notes = it
                        },
                        label = {
                            Text("ملاحظات")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (message.isNotBlank()) {

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            message,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },

            confirmButton = {

                TextButton(
                    enabled = !saving,
                    onClick = {

                        val name = inventoryName.trim()
                        val year = yearText.toIntOrNull()

                        if (name.isBlank()) {

                            message = "اكتب اسم الجرد"

                        } else if (
                            year == null ||
                            year < 2000 ||
                            year > 2200
                        ) {

                            message = "السنة غير صحيحة"

                        } else {

                            saving = true

                            scope.launch {

                                try {

                                    inventoryDao.insertInventoryCount(
                                        InventoryCount(
                                            name = name,
                                            year = year,
                                            notes = notes.trim()
                                        )
                                    )

                                    showDialog = false

                                } catch (e: Exception) {

                                    message =
                                        "تعذر حفظ الجرد: ${e.message}"

                                } finally {

                                    saving = false
                                }
                            }
                        }
                    }
                ) {

                    Text(
                        if (saving) "جارٍ الحفظ..." else "حفظ"
                    )
                }
            },

            dismissButton = {

                TextButton(
                    enabled = !saving,
                    onClick = {
                        showDialog = false
                    }
                ) {
                    Text("إلغاء")
                }
            }
        )
    }
}
