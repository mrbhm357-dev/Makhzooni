package com.makhzooni.app.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.room.withTransaction

import com.makhzooni.app.data.AppDatabase
import com.makhzooni.app.data.InventoryCount
import com.makhzooni.app.data.InventoryCountItem

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

import java.text.SimpleDateFormat
import java.util.Calendar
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

    val currentYear = remember {
        Calendar.getInstance().get(Calendar.YEAR)
    }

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
                compareByDescending<InventoryCount> {
                    it.year
                }.thenByDescending {
                    it.createdAt
                }
            )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("الجرد السنوي")
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {

            Text(
                text = "إدارة عمليات الجرد السنوي",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "إنشاء عمليات جرد مستقلة ومقارنة الكميات الفعلية بالكميات المسجلة."
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {

                    inventoryName = "جرد سنة $currentYear"
                    yearText = currentYear.toString()
                    notes = ""
                    message = ""

                    showDialog = true
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving
            ) {
                Text("إنشاء جرد سنوي جديد")
            }

            Spacer(Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text("إجمالي عمليات الجرد")

                    Text(
                        text = inventories.size.toString(),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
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
                    Text("الاسم أو السنة")
                },
                singleLine = true
            )

            Spacer(Modifier.height(16.dp))

            Text(
                text = "سجلات الجرد السابقة",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(Modifier.height(10.dp))

            when {

                inventories.isEmpty() -> {

                    EmptyInventoryMessage(
                        text = "لا توجد عمليات جرد حتى الآن"
                    )
                }

                filteredInventories.isEmpty() -> {

                    EmptyInventoryMessage(
                        text = "لا توجد نتائج مطابقة للبحث"
                    )
                }

                else -> {

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                        items(
                            items = filteredInventories,
                            key = { it.id }
                        ) { inventory ->

                            InventoryCard(
                                inventory = inventory,
                                onClick = {
                                    onOpenInventory(inventory.id)
                                }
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
                Text("إنشاء جرد سنوي")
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

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = yearText,
                        onValueChange = {
                            yearText = it.filter { c ->
                                c.isDigit()
                            }.take(4)
                        },
                        label = {
                            Text("سنة الجرد")
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !saving
                    )

                    Spacer(Modifier.height(10.dp))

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

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    if (saving) {

                        Spacer(Modifier.height(12.dp))

                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("جارٍ إنشاء الجرد...")
                    }
                }
            },

            confirmButton = {

                TextButton(
                    enabled = !saving,
                    onClick = {

                        val name = inventoryName.trim()
                        val year = yearText.toIntOrNull()

                        when {

                            name.isBlank() -> {

                                message = "يرجى كتابة اسم الجرد"
                            }

                            year == null ||
                                year < 2000 ||
                                year > 2200 -> {

                                message = "سنة الجرد غير صحيحة"
                            }

                            inventories.any {
                                it.year == year
                            } -> {

                                message = "يوجد سجل جرد لهذه السنة بالفعل"
                            }

                            else -> {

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
                    }
                ) {
                    Text("إنشاء")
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

@Composable
private fun InventoryCard(
    inventory: InventoryCount,
    onClick: () -> Unit
) {

    val date = remember(inventory.createdAt) {

        SimpleDateFormat(
            "yyyy/MM/dd",
            Locale.getDefault()
        ).format(
            Date(inventory.createdAt)
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onClick()
            }
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {

            Text(
                text = inventory.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text("سنة الجرد: ${inventory.year}")

            Text("تاريخ الإنشاء: $date")

            if (inventory.notes.isNotBlank()) {

                Text("ملاحظات: ${inventory.notes}")
            }

            Text(
                text = "فتح تفاصيل الجرد ←",
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun EmptyInventoryMessage(
    text: String
) {

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(30.dp),
        contentAlignment = Alignment.Center
    ) {

        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
