package com.makhzooni.app.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import com.makhzooni.app.data.AppDatabase
import com.makhzooni.app.data.InventoryCount
import com.makhzooni.app.data.InventoryCountItem
import androidx.room.withTransaction
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
onOpenInventory: (Int) -> Unit
) {

val context = LocalContext.current

val database = remember {
    AppDatabase.getDatabase(context)
}

val inventoryDao = database.inventoryCountDao()
val productDao = database.productDao()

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

var searchQuery by remember {
    mutableStateOf("")
}

var message by remember {
    mutableStateOf("")
}

var saving by remember {
    mutableStateOf(false)
}

val filteredInventories = remember(
    inventories,
    searchQuery
) {

    inventories
        .filter { inventory ->

            searchQuery.isBlank() ||
                inventory.name.contains(
                    searchQuery.trim(),
                    ignoreCase = true
                ) ||
                inventory.year.toString().contains(
                    searchQuery.trim()
                )
        }
        .sortedWith(
            compareByDescending<InventoryCount> { it.year }
                .thenByDescending { it.createdAt }
        )
}

Column(
    modifier = Modifier
        .fillMaxSize()
        .padding(16.dp)
) {

    Text(
        text = "الجرد السنوي",
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(8.dp))

    Text("إدارة سجلات الجرد السنوية")

    Spacer(Modifier.height(16.dp))

    Button(
        onClick = {
            inventoryName = ""
            yearText = currentYear.toString()
            notes = ""
            message = ""
            showDialog = true
        },
        modifier = Modifier.fillMaxWidth(),
        enabled = !saving
    ) {
        Text("إنشاء جرد جديد")
    }

    Spacer(Modifier.height(14.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.secondaryContainer
        )
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text("إجمالي سجلات الجرد")

            Text(
                inventories.size.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }

    Spacer(Modifier.height(14.dp))

    OutlinedTextField(
        value = searchQuery,
        onValueChange = {
            searchQuery = it
        },
        modifier = Modifier.fillMaxWidth(),
        label = {
            Text("البحث في سجلات الجرد")
        },
        placeholder = {
            Text("ابحث بالاسم أو السنة")
        },
        singleLine = true
    )

    Spacer(Modifier.height(16.dp))

    Text(
        "سجلات الجرد السابقة",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(8.dp))

    if (inventories.isEmpty()) {

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Text("لا توجد سجلات جرد حتى الآن")
        }

    } else if (filteredInventories.isEmpty()) {

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Text("لا توجد سجلات مطابقة للبحث")
        }

    } else {

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            items(
                items = filteredInventories,
                key = { it.id }
            ) { inventory ->

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onOpenInventory(inventory.id)
                        }
                ) {

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {

                        Text(
                            inventory.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Text("السنة: ${inventory.year}")

                        val date = remember(inventory.createdAt) {
                            SimpleDateFormat(
                                "yyyy/MM/dd",
                                Locale.getDefault()
                            ).format(Date(inventory.createdAt))
                        }

                        Text("تاريخ الإنشاء: $date")

                        if (inventory.notes.isNotBlank()) {
                            Text("ملاحظات: ${inventory.notes}")
                        }

                        Text(
                            "اضغط لفتح تفاصيل الجرد",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall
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
            Text("إنشاء جرد سنوي جديد")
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
                    singleLine = true,
                    enabled = !saving
                )

                Spacer(Modifier.height(8.dp))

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
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !saving
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = {
                        notes = it
                    },
                    label = {
                        Text("ملاحظات")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving
                )

                if (message.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))

                    Text(
                        message,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (saving) {
                    Spacer(Modifier.height(12.dp))

                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("جارٍ إنشاء الجرد وإضافة المنتجات...")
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
                        message = ""

                        scope.launch {

                            try {

                                database.withTransaction {

                                    val products = productDao
                                        .getAllProducts()
                                        .first()

                                    val inventoryId =
                                        inventoryDao.insertInventoryCount(
                                            InventoryCount(
                                                name = name,
                                                year = year,
                                                notes = notes.trim()
                                            )
                                        ).toInt()

                                    val items = products.map { product ->

                                        InventoryCountItem(
                                            inventoryCountId = inventoryId,
                                            productId = product.id,
                                            productName = product.name,
                                            systemQuantity = product.quantity,
                                            actualQuantity = product.quantity,
                                            isCounted = false,
                                            notes = ""
                                        )
                                    }

                                    if (items.isNotEmpty()) {
                                        inventoryDao.insertItems(items)
                                    }

                                }

                                showDialog = false

                            } catch (e: Exception) {

                                message =
                                    "تعذر إنشاء الجرد: ${e.message}"

                            } finally {

                                saving = false
                            }
                        }
                    }
                }
            ) {

                Text(
                    if (saving) "جارٍ الإنشاء..." else "إنشاء الجرد"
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
