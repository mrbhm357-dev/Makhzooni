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
import com.makhzooni.app.data.InventoryCountItem
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun InventoryDetailsScreen(
    inventoryCountId: Int,
    onBack: () -> Unit
) {

    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val inventoryDao = database.inventoryCountDao()
    val productDao = database.productDao()

    val products by productDao.getAllProducts()
        .collectAsState(initial = emptyList())

    val inventoryItems by inventoryDao
        .getItemsByInventoryCount(inventoryCountId)
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var inventoryName by remember {
        mutableStateOf("")
    }

    var showEditDialog by remember {
        mutableStateOf(false)
    }

    var selectedItem by remember {
        mutableStateOf<InventoryCountItem?>(null)
    }

    var actualQuantityText by remember {
        mutableStateOf("")
    }

    var message by remember {
        mutableStateOf("")
    }

    var saving by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(inventoryCountId) {
        val inventory = inventoryDao.getInventoryCountById(
            inventoryCountId
        )

        inventoryName = inventory?.name ?: "الجرد السنوي"
    }

    val totalSystemQuantity = inventoryItems.sumOf {
        it.systemQuantity
    }

    val totalActualQuantity = inventoryItems.sumOf {
        it.actualQuantity
    }

    val totalDifference = totalActualQuantity - totalSystemQuantity

    fun formatNumber(value: Double): String {
        return String.format(Locale.US, "%.2f", value)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            TextButton(
                onClick = onBack
            ) {
                Text("العودة")
            }

            Text(
                "تفاصيل الجرد",
                fontSize = 24.sp
            )
        }

        Text(
            inventoryName,
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {

            Column(
                modifier = Modifier.padding(12.dp)
            ) {

                Text("عدد المنتجات: ${inventoryItems.size}")

                Text(
                    "إجمالي الكمية المسجلة: ${
                        formatNumber(totalSystemQuantity)
                    }"
                )

                Text(
                    "إجمالي الكمية الفعلية: ${
                        formatNumber(totalActualQuantity)
                    }"
                )

                Text(
                    "الفرق: ${
                        formatNumber(totalDifference)
                    }",
                    color = if (totalDifference < 0)
                        MaterialTheme.colorScheme.error
                    else
                        MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            enabled = !saving,
            onClick = {

                scope.launch {

                    saving = true

                    try {

                        val existingIds = inventoryItems
                            .map { it.productId }
                            .toSet()

                        val newItems = products
                            .filter {
                                it.id !in existingIds
                            }
                            .map { product ->

                                InventoryCountItem(
                                    inventoryCountId = inventoryCountId,
                                    productId = product.id,
                                    productName = product.name,
                                    systemQuantity = product.quantity,
                                    actualQuantity = product.quantity
                                )
                            }

                        if (newItems.isNotEmpty()) {

                            inventoryDao.insertItems(newItems)

                            message =
                                "تمت إضافة ${newItems.size} منتج إلى الجرد"

                        } else {

                            message =
                                "جميع المنتجات موجودة بالفعل في الجرد"
                        }

                    } catch (e: Exception) {

                        message =
                            "تعذر إضافة المنتجات: ${e.message}"

                    } finally {

                        saving = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {

            Text(
                if (saving)
                    "جارٍ إضافة المنتجات..."
                else
                    "إضافة المنتجات إلى الجرد"
            )
        }

        if (message.isNotBlank()) {

            Text(
                message,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            "قائمة المنتجات",
            style = MaterialTheme.typography.titleMedium
        )

        if (inventoryItems.isEmpty()) {

            Text("لم تتم إضافة منتجات إلى هذا الجرد بعد")

        } else {

            LazyColumn(
                modifier = Modifier.weight(1f)
            ) {

                items(
                    inventoryItems,
                    key = { it.id }
                ) { item ->

                    val difference =
                        item.actualQuantity - item.systemQuantity

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clickable {

                                selectedItem = item

                                actualQuantityText =
                                    item.actualQuantity.toString()

                                showEditDialog = true
                            }
                    ) {

                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {

                            Text(
                                item.productName,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(
                                "الكمية المسجلة: ${
                                    formatNumber(item.systemQuantity)
                                }"
                            )

                            Text(
                                "الكمية الفعلية: ${
                                    formatNumber(item.actualQuantity)
                                }"
                            )

                            Text(
                                when {
                                    difference < 0 ->
                                        "العجز: ${formatNumber(-difference)}"

                                    difference > 0 ->
                                        "الزيادة: ${formatNumber(difference)}"

                                    else ->
                                        "الحالة: مطابق"
                                },
                                color = when {
                                    difference < 0 ->
                                        MaterialTheme.colorScheme.error

                                    difference > 0 ->
                                        MaterialTheme.colorScheme.primary

                                    else ->
                                        MaterialTheme.colorScheme.onSurface
                                }
                            )

                            Text(
                                "اضغط لتعديل الكمية الفعلية",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && selectedItem != null) {

        AlertDialog(

            onDismissRequest = {
                showEditDialog = false
            },

            title = {
                Text("تعديل الكمية الفعلية")
            },

            text = {

                Column {

                    Text(selectedItem!!.productName)

                    Text(
                        "الكمية المسجلة: ${
                            formatNumber(selectedItem!!.systemQuantity)
                        }"
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = actualQuantityText,
                        onValueChange = {
                            actualQuantityText = it
                        },
                        label = {
                            Text("الكمية الفعلية")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },

            confirmButton = {

                TextButton(
                    enabled = !saving,
                    onClick = {

                        val quantity =
                            actualQuantityText.toDoubleOrNull()

                        if (
                            quantity == null ||
                            !quantity.isFinite() ||
                            quantity < 0
                        ) {

                            message = "أدخل كمية صحيحة غير سالبة"

                        } else {

                            scope.launch {

                                saving = true

                                try {

                                    inventoryDao.updateItem(
                                        selectedItem!!.copy(
                                            actualQuantity = quantity
                                        )
                                    )

                                    showEditDialog = false
                                    message = "تم تحديث الكمية الفعلية"

                                } catch (e: Exception) {

                                    message =
                                        "تعذر تحديث الكمية: ${e.message}"

                                } finally {

                                    saving = false
                                }
                            }
                        }
                    }
                ) {

                    Text("حفظ")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showEditDialog = false
                    }
                ) {
                    Text("إلغاء")
                }
            }
        )
    }
}
