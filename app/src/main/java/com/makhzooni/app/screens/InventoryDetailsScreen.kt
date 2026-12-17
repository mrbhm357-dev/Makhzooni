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
import androidx.compose.ui.text.input.KeyboardType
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

    var itemNotes by remember {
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

    // المنتجات التي تم عدّها فقط
    val countedItems = inventoryItems.filter {
        it.isCounted
    }

    // المنتجات التي لم يتم عدّها
    val uncountedItems = inventoryItems.filter {
        !it.isCounted
    }

    // إجمالي الكميات المسجلة
    val totalSystemQuantity = countedItems.sumOf {
        it.systemQuantity
    }

    // إجمالي الكميات الفعلية
    val totalActualQuantity = countedItems.sumOf {
        it.actualQuantity
    }

    // إجمالي العجز
    val totalShortage = countedItems.sumOf {
        (it.systemQuantity - it.actualQuantity)
            .coerceAtLeast(0.0)
    }

    // إجمالي الزيادة
    val totalSurplus = countedItems.sumOf {
        (it.actualQuantity - it.systemQuantity)
            .coerceAtLeast(0.0)
    }

    // الفرق الصافي
    val totalDifference =
        totalActualQuantity - totalSystemQuantity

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

        // ملخص الجرد
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {

            Column(
                modifier = Modifier.padding(12.dp)
            ) {

                Text("إجمالي المنتجات: ${inventoryItems.size}")

                Text(
                    "تم عدّها: ${countedItems.size}",
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    "لم يتم عدّها: ${uncountedItems.size}",
                    color = MaterialTheme.colorScheme.error
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                Text(
                    "الكمية المسجلة: ${
                        formatNumber(totalSystemQuantity)
                    }"
                )

                Text(
                    "الكمية الفعلية: ${
                        formatNumber(totalActualQuantity)
                    }"
                )

                Text(
                    "إجمالي العجز: ${
                        formatNumber(totalShortage)
                    }",
                    color = MaterialTheme.colorScheme.error
                )

                Text(
                    "إجمالي الزيادة: ${
                        formatNumber(totalSurplus)
                    }",
                    color = MaterialTheme.colorScheme.primary
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                Text(
                    "الفرق الصافي: ${formatNumber(totalDifference)}",
                    color = if (totalDifference < 0)
                        MaterialTheme.colorScheme.error
                    else
                        MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // إضافة المنتجات إلى الجرد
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
                                    actualQuantity = product.quantity,
                                    isCounted = false
                                )
                            }

                        if (newItems.isNotEmpty()) {

                            inventoryDao.insertItems(newItems)

                            message =
                                "تمت إضافة ${newItems.size} منتج. يرجى عدّها فعلياً."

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

                                itemNotes = item.notes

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
                                    if (item.isCounted)
                                        formatNumber(item.actualQuantity)
                                    else
                                        "لم يتم العد"
                                }"
                            )

                            if (item.isCounted) {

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
                                    "الحالة: تم العد",
                                    color = MaterialTheme.colorScheme.primary
                                )

                            } else {

                                Text(
                                    "الحالة: لم يتم العد",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            if (item.notes.isNotBlank()) {
                                Text(
                                    "ملاحظات: ${item.notes}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Text(
                                "اضغط لإدخال الكمية الفعلية",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }

    // نافذة تسجيل الجرد الفعلي
    if (showEditDialog && selectedItem != null) {

        AlertDialog(

            onDismissRequest = {
                if (!saving) {
                    showEditDialog = false
                }
            },

            title = {
                Text("تسجيل الجرد الفعلي")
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
                        placeholder = {
                            Text("أدخل الكمية التي قمت بعدّها")
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = itemNotes,
                        onValueChange = {
                            itemNotes = it
                        },
                        label = {
                            Text("ملاحظات")
                        },
                        placeholder = {
                            Text("ملاحظات حول المنتج (اختياري)")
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
                                            actualQuantity = quantity,
                                            isCounted = true,
                                            notes = itemNotes.trim()
                                        )
                                    )

                                    showEditDialog = false
                                    selectedItem = null

                                    message =
                                        "تم تسجيل الكمية الفعلية بنجاح"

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
                    enabled = !saving,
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
