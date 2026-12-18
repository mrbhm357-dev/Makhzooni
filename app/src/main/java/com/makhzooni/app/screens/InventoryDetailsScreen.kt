package com.makhzooni.app.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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

    var searchText by remember {
        mutableStateOf("")
    }

    var selectedFilter by remember {
        mutableStateOf("الكل")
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

    val countedItems = inventoryItems.filter {
        it.isCounted
    }

    val uncountedItems = inventoryItems.filter {
        !it.isCounted
    }

    val shortageItems = countedItems.filter {
        it.actualQuantity < it.systemQuantity
    }

    val surplusItems = countedItems.filter {
        it.actualQuantity > it.systemQuantity
    }

    val totalSystemQuantity = countedItems.sumOf {
        it.systemQuantity
    }

    val totalActualQuantity = countedItems.sumOf {
        it.actualQuantity
    }

    val totalShortage = countedItems.sumOf {
        (it.systemQuantity - it.actualQuantity)
            .coerceAtLeast(0.0)
    }

    val totalSurplus = countedItems.sumOf {
        (it.actualQuantity - it.systemQuantity)
            .coerceAtLeast(0.0)
    }

    val totalDifference =
        totalActualQuantity - totalSystemQuantity

    fun formatNumber(value: Double): String {
        return String.format(Locale.US, "%.2f", value)
    }

    val filteredItems = remember(
        inventoryItems,
        searchText,
        selectedFilter
    ) {
        inventoryItems.filter { item ->

            val matchesSearch =
                searchText.isBlank() ||
                item.productName.contains(
                    searchText.trim(),
                    ignoreCase = true
                )

            val difference =
                item.actualQuantity - item.systemQuantity

            val matchesFilter = when (selectedFilter) {
                "تم عدّها" -> item.isCounted

                "لم يتم عدّها" -> !item.isCounted

                "العجز" ->
                    item.isCounted && difference < 0

                "الزيادة" ->
                    item.isCounted && difference > 0

                else -> true
            }

            matchesSearch && matchesFilter
        }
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

                Text(
                    "ملخص الجرد",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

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
                    "الكمية المسجلة: ${formatNumber(totalSystemQuantity)}"
                )

                Text(
                    "الكمية الفعلية: ${formatNumber(totalActualQuantity)}"
                )

                Text(
                    "إجمالي العجز: ${formatNumber(totalShortage)}",
                    color = MaterialTheme.colorScheme.error
                )

                Text(
                    "إجمالي الزيادة: ${formatNumber(totalSurplus)}",
                    color = MaterialTheme.colorScheme.primary
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                Text(
                    "الفرق الصافي: ${formatNumber(totalDifference)}",
                    color = when {
                        totalDifference < 0 ->
                            MaterialTheme.colorScheme.error

                        totalDifference > 0 ->
                            MaterialTheme.colorScheme.primary

                        else ->
                            MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // إضافة المنتجات الجديدة إلى الجرد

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
                            .filter { product ->
                                product.id !in existingIds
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
                                "تمت إضافة ${newItems.size} منتج جديد إلى الجرد"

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
                    "إضافة المنتجات الجديدة إلى الجرد"
            )
        }

        if (message.isNotBlank()) {

            Text(
                message,
                modifier = Modifier.padding(vertical = 6.dp),
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            "قائمة المنتجات",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(6.dp))

        // البحث

        OutlinedTextField(
            value = searchText,
            onValueChange = {
                searchText = it
            },
            label = {
                Text("البحث عن منتج")
            },
            placeholder = {
                Text("اكتب اسم المنتج")
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // خيارات التصفية

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            val filters = listOf(
                "الكل",
                "تم عدّها",
                "لم يتم عدّها",
                "العجز",
                "الزيادة"
            )

            filters.forEach { filter ->

                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = {
                        selectedFilter = filter
                    },
                    label = {
                        Text(filter)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            "عدد النتائج: ${filteredItems.size}",
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(modifier = Modifier.height(6.dp))

        // قائمة المنتجات

        if (filteredItems.isEmpty()) {

            Text(
                if (inventoryItems.isEmpty())
                    "لم تتم إضافة منتجات إلى هذا الجرد بعد"
                else
                    "لا توجد منتجات مطابقة للبحث أو التصفية",
                modifier = Modifier.padding(12.dp)
            )

        } else {

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {

                items(
                    filteredItems,
                    key = { it.id }
                ) { item ->

                    val difference =
                        item.actualQuantity - item.systemQuantity

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {

                                if (!saving) {

                                    selectedItem = item

                                    actualQuantityText =
                                        if (item.isCounted)
                                            item.actualQuantity.toString()
                                        else
                                            ""

                                    itemNotes = item.notes

                                    showEditDialog = true
                                }
                            }
                    ) {

                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {

                            Text(
                                item.productName,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Spacer(modifier = Modifier.height(4.dp))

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

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                "اضغط لتسجيل أو تعديل الكمية الفعلية",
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

        val currentItem = selectedItem!!

        AlertDialog(

            onDismissRequest = {
                if (!saving) {
                    showEditDialog = false
                    selectedItem = null
                }
            },

            title = {
                Text("تسجيل الجرد الفعلي")
            },

            text = {

                Column {

                    Text(
                        currentItem.productName,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        "الكمية المسجلة: ${
                            formatNumber(currentItem.systemQuantity)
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
                        singleLine = true,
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

                        val normalizedQuantity =
                            actualQuantityText
                                .trim()
                                .replace(',', '.')

                        val quantity =
                            normalizedQuantity.toDoubleOrNull()

                        if (
                            quantity == null ||
                            !quantity.isFinite() ||
                            quantity < 0
                        ) {

                            message =
                                "أدخل كمية صحيحة غير سالبة"

                        } else {

                            scope.launch {

                                saving = true

                                try {

                                    inventoryDao.updateItem(
                                        currentItem.copy(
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

                    Text(
                        if (saving) "جارٍ الحفظ..." else "حفظ"
                    )
                }
            },

            dismissButton = {

                TextButton(
                    enabled = !saving,
                    onClick = {
                        showEditDialog = false
                        selectedItem = null
                    }
                ) {
                    Text("إلغاء")
                }
            }
        )
    }
}
