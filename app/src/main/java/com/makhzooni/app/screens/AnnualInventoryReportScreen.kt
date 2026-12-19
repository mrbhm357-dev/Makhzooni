package com.makhzooni.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makhzooni.app.data.AppDatabase
import com.makhzooni.app.data.InventoryCount
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnualInventoryReportScreen(
    onBack: () -> Unit = {},
    onOpenReport: (Int) -> Unit = {}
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

    val currentYear = remember {
        Calendar.getInstance().get(Calendar.YEAR)
    }

    var showCreateDialog by remember {
        mutableStateOf(false)
    }

    var inventoryName by remember {
        mutableStateOf("الجرد السنوي $currentYear")
    }

    var inventoryYear by remember {
        mutableStateOf(currentYear.toString())
    }

    var inventoryNotes by remember {
        mutableStateOf("")
    }

    var errorMessage by remember {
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            TextButton(
                onClick = onBack
            ) {
                Text("رجوع")
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "الجرد السنوي",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                inventoryName = "الجرد السنوي $currentYear"
                inventoryYear = currentYear.toString()
                inventoryNotes = ""
                errorMessage = ""
                showCreateDialog = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {

            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text("إنشاء جرد سنوي جديد")
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "سجلات الجرد السابقة",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (inventories.isEmpty()) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = "لا توجد سجلات جرد حتى الآن",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

        } else {

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                items(
                    items = inventories,
                    key = { it.id }
                ) { inventory ->

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {

                            Text(
                                text = inventory.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(
                                modifier = Modifier.height(6.dp)
                            )

                            Text(
                                text = "السنة: ${inventory.year}"
                            )

                            if (inventory.notes.isNotBlank()) {

                                Spacer(
                                    modifier = Modifier.height(4.dp)
                                )

                                Text(
                                    text = "ملاحظات: ${inventory.notes}"
                                )
                            }

                            Spacer(
                                modifier = Modifier.height(10.dp)
                            )

                            Button(
                                onClick = {
                                    onOpenReport(inventory.id)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {

                                Text("فتح تقرير الجرد")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {

        AlertDialog(
            onDismissRequest = {
                if (!saving) {
                    showCreateDialog = false
                }
            },

            title = {
                Text("إنشاء سجل جرد سنوي")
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
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(
                        modifier = Modifier.height(10.dp)
                    )

                    OutlinedTextField(
                        value = inventoryYear,
                        onValueChange = {
                            inventoryYear = it.filter { char ->
                                char.isDigit()
                            }.take(4)
                        },
                        label = {
                            Text("سنة الجرد")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(
                        modifier = Modifier.height(10.dp)
                    )

                    OutlinedTextField(
                        value = inventoryNotes,
                        onValueChange = {
                            inventoryNotes = it
                        },
                        label = {
                            Text("ملاحظات")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorMessage.isNotBlank()) {

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },

            confirmButton = {

                TextButton(
                    enabled = !saving,
                    onClick = {

                        val year = inventoryYear.toIntOrNull()

                        if (inventoryName.isBlank()) {

                            errorMessage = "يرجى إدخال اسم الجرد"
                            return@TextButton
                        }

                        if (year == null || year < 2000 || year > 3000) {

                            errorMessage = "يرجى إدخال سنة صحيحة"
                            return@TextButton
                        }

                        saving = true
                        errorMessage = ""

                        scope.launch {

                            try {

                                val newInventory = InventoryCount(
                                    name = inventoryName.trim(),
                                    year = year,
                                    notes = inventoryNotes.trim()
                                )

                                val newId = inventoryDao
                                    .insertInventoryCount(newInventory)

                                showCreateDialog = false

                                onOpenReport(newId.toInt())

                            } catch (e: Exception) {

                                errorMessage =
                                    "تعذر إنشاء سجل الجرد: ${e.message}"

                            } finally {

                                saving = false
                            }
                        }
                    }
                ) {

                    Text(
                        if (saving) "جارٍ الحفظ..." else "إنشاء"
                    )
                }
            },

            dismissButton = {

                TextButton(
                    enabled = !saving,
                    onClick = {
                        showCreateDialog = false
                    }
                ) {

                    Text("إلغاء")
                }
            }
        )
    }
}
