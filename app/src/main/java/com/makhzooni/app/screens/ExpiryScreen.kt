package com.makhzooni.app.screens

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
import androidx.room.withTransaction
import com.makhzooni.app.data.AppDatabase
import com.makhzooni.app.data.Product
import com.makhzooni.app.data.StockBatch
import com.makhzooni.app.expiry.ExpiryManager
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpiryScreen() {

val context = LocalContext.current

val database = remember {
    AppDatabase.getDatabase(context)
}

val batchDao = database.stockBatchDao()
val productDao = database.productDao()

val batches by batchDao.getAllBatches()
    .collectAsState(initial = emptyList())

val products by productDao.getAllProducts()
    .collectAsState(initial = emptyList())

val scope = rememberCoroutineScope()

var search by remember { mutableStateOf("") }
var filter by remember { mutableStateOf("الكل") }
var showDialog by remember { mutableStateOf(false) }
var selectedBatch by remember {
    mutableStateOf<StockBatch?>(null)
}
var deletingBatch by remember {
    mutableStateOf<StockBatch?>(null)
}
var loading by remember { mutableStateOf(false) }
var message by remember { mutableStateOf("") }

val productMap = remember(products) {
    products.associateBy { it.id }
}

val filteredBatches = batches.filter { batch ->

    val name = productMap[batch.productId]?.name ?: ""

    val matchesSearch = search.isBlank() ||
        name.contains(search.trim(), ignoreCase = true)

    val expired = batch.expiryDate?.let {
        ExpiryManager.isExpired(it)
    } ?: false

    val near = batch.expiryDate?.let {
        ExpiryManager.needsWarning(it) && !ExpiryManager.isExpired(it)
    } ?: false

    val matchesFilter = when (filter) {
        "منتهية" -> expired
        "قريبة" -> near
        "صالحة" -> batch.expiryDate != null && !expired && !near
        "بدون تاريخ" -> batch.expiryDate == null
        else -> true
    }

    matchesSearch && matchesFilter

}.sortedWith(
    compareBy(
        { it.expiryDate == null },
        { it.expiryDate ?: Long.MAX_VALUE }
    )
)

val expiredCount = batches.count {
    it.expiryDate != null &&
        ExpiryManager.isExpired(it.expiryDate)
}

val nearCount = batches.count {
    it.expiryDate != null &&
        ExpiryManager.needsWarning(it.expiryDate) &&
        !ExpiryManager.isExpired(it.expiryDate)
}

Scaffold(
    topBar = {
        TopAppBar(
            title = {
                Text("متابعة تواريخ الصلاحية")
            }
        )
    },
    floatingActionButton = {
        FloatingActionButton(
            onClick = {
                selectedBatch = null
                showDialog = true
            },
            enabled = !loading
        ) {
            Text("+")
        }
    }
) { padding ->

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(12.dp)
    ) {

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryCard(
                "إجمالي الدفعات",
                batches.size,
                Modifier.weight(1f)
            )
            SummaryCard(
                "منتهية",
                expiredCount,
                Modifier.weight(1f)
            )
            SummaryCard(
                "قريبة",
                nearCount,
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("البحث عن منتج") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                "الكل",
                "منتهية",
                "قريبة",
                "صالحة",
                "بدون تاريخ"
            ).forEach { item ->

                FilterChip(
                    selected = filter == item,
                    onClick = { filter = item },
                    label = { Text(item) }
                )
            }
        }

        if (message.isNotBlank()) {
            Text(
                text = message,
                modifier = Modifier.padding(8.dp),
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filteredBatches.isEmpty()) {

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("لا توجد دفعات مطابقة")
            }

        } else {

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                items(
                    filteredBatches,
                    key = { it.id }
                ) { batch ->

                    ExpiryBatchCard(
                        batch = batch,
                        product = productMap[batch.productId],
                        onEdit = {
                            selectedBatch = batch
                            showDialog = true
                        },
                        onDelete = {
                            deletingBatch = batch
                        }
                    )
                }
            }
        }
    }
}

if (showDialog) {

    BatchDialog(
        products = products,
        batch = selectedBatch,
        saving = loading,
        onDismiss = {
            if (!loading) showDialog = false
        },
        onSave = { newBatch ->

            scope.launch {
                loading = true

                try {
                    database.withTransaction {

                        val old = selectedBatch

                        val newProduct = productDao
                            .getProductById(newBatch.productId)
                            ?: error("المنتج غير موجود")

                        if (old == null) {

                            batchDao.insert(newBatch)

                            productDao.updateProduct(
                                newProduct.copy(
                                    quantity = newProduct.quantity +
                                        newBatch.quantity
                                )
                            )

                        } else {

                            val oldProduct = productDao
                                .getProductById(old.productId)
                                ?: error("المنتج السابق غير موجود")

                            if (old.productId == newBatch.productId) {

                                val updated =
                                    newProduct.quantity -
                                        old.quantity +
                                        newBatch.quantity

                                require(updated >= 0) {
                                    "الكمية الناتجة غير صحيحة"
                                }

                                productDao.updateProduct(
                                    newProduct.copy(quantity = updated)
                                )

                            } else {

                                val oldQuantity =
                                    oldProduct.quantity - old.quantity

                                require(oldQuantity >= 0) {
                                    "تعذر نقل الدفعة"
                                }

                                productDao.updateProduct(
                                    oldProduct.copy(
                                        quantity = oldQuantity
                                    )
                                )

                                productDao.updateProduct(
                                    newProduct.copy(
                                        quantity = newProduct.quantity +
                                            newBatch.quantity
                                    )
                                )
                            }

                            batchDao.update(newBatch)
                        }
                    }

                    message = "تم حفظ الدفعة بنجاح"
                    showDialog = false
                    selectedBatch = null

                } catch (e: Exception) {
                    message = "تعذر الحفظ: ${e.message}"
                } finally {
                    loading = false
                }
            }
        }
    )
}

deletingBatch?.let { batch ->

    AlertDialog(
        onDismissRequest = {
            deletingBatch = null
        },
        title = { Text("حذف الدفعة") },
        text = {
            Text("هل تريد حذف الدفعة وخصم كميتها من المخزون؟")
        },
        confirmButton = {
            TextButton(
                enabled = !loading,
                onClick = {

                    scope.launch {
                        loading = true

                        try {
                            database.withTransaction {

                                val product = productDao
                                    .getProductById(batch.productId)

                                if (product != null) {
                                    val updated =
                                        product.quantity - batch.quantity

                                    require(updated >= 0) {
                                        "الكمية غير متطابقة"
                                    }

                                    productDao.updateProduct(
                                        product.copy(quantity = updated)
                                    )
                                }

                                batchDao.delete(batch)
                            }

                            message = "تم حذف الدفعة بنجاح"
                            deletingBatch = null

                        } catch (e: Exception) {
                            message = "تعذر الحذف: ${e.message}"
                        } finally {
                            loading = false
                        }
                    }
                }
            ) {
                Text("حذف")
            }
        },
        dismissButton = {
            TextButton(
                onClick = { deletingBatch = null }
            ) {
                Text("إلغاء")
            }
        }
    )
}

}

@Composable
fun SummaryCard(
title: String,
count: Int,
modifier: Modifier = Modifier
) {
Card(modifier = modifier) {
Column(
modifier = Modifier.padding(10.dp),
horizontalAlignment = Alignment.CenterHorizontally
) {
Text(title)
Text(
count.toString(),
style = MaterialTheme.typography.titleLarge,
fontWeight = FontWeight.Bold
)
}
}
}

@Composable
fun ExpiryBatchCard(
batch: StockBatch,
product: Product?,
onEdit: () -> Unit,
onDelete: () -> Unit
) {

fun formatDate(value: Long?): String {
    if (value == null) return "غير مسجل"

    return Instant.ofEpochMilli(value)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .toString()
}

val expired = batch.expiryDate?.let {
    ExpiryManager.isExpired(it)
} ?: false

val near = batch.expiryDate?.let {
    ExpiryManager.needsWarning(it) && !expired
} ?: false

val status = when {
    batch.expiryDate == null -> "بدون تاريخ صلاحية"
    expired -> "منتهية الصلاحية"
    near -> "قريبة الانتهاء"
    else -> "صالحة"
}

Card(
    modifier = Modifier.fillMaxWidth()
) {
    Column(
        modifier = Modifier.padding(14.dp)
    ) {

        Text(
            product?.name ?: "منتج غير معروف",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Text("رقم الدفعة: ${batch.id}")
        Text("الكمية المتبقية: ${batch.quantity}")

        Text("تاريخ الإنتاج: ${formatDate(batch.manufacturingDate)}")
        Text("تاريخ الصلاحية: ${formatDate(batch.expiryDate)}")

        Text(
            status,
            color = when {
                expired -> MaterialTheme.colorScheme.error
                near -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.primary
            },
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onEdit) {
                Text("تعديل")
            }

            TextButton(onClick = onDelete) {
                Text(
                    "حذف",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchDialog(
products: List<Product>,
batch: StockBatch?,
saving: Boolean = false,
onDismiss: () -> Unit,
onSave: (StockBatch) -> Unit
) {

var selectedProduct by remember(batch, products) {
    mutableStateOf(
        products.firstOrNull {
            it.id == batch?.productId
        } ?: products.firstOrNull()
    )
}

var quantity by remember(batch) {
    mutableStateOf(batch?.quantity?.toString() ?: "")
}

var productionDate by remember(batch) {
    mutableStateOf(batch?.manufacturingDate?.let {
        Instant.ofEpochMilli(it)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toString()
    } ?: "")
}

var expiryDate by remember(batch) {
    mutableStateOf(batch?.expiryDate?.let {
        Instant.ofEpochMilli(it)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toString()
    } ?: "")
}

var expanded by remember {
    mutableStateOf(false)
}

var error by remember {
    mutableStateOf("")
}

fun parseDate(value: String): Long? {
    if (value.isBlank()) return null

    return LocalDate.parse(value.trim())
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}

AlertDialog(
    onDismissRequest = {
        if (!saving) onDismiss()
    },
    title = {
        Text(if (batch == null) "إضافة دفعة" else "تعديل الدفعة")
    },
    text = {
        Column {

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = {
                    expanded = !expanded
                }
            ) {
                OutlinedTextField(
                    value = selectedProduct?.name ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("المنتج") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    enabled = !saving
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = {
                        expanded = false
                    }
                ) {
                    products.forEach { product ->
                        DropdownMenuItem(
                            text = { Text(product.name) },
                            onClick = {
                                selectedProduct = product
                                expanded = false
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = quantity,
                onValueChange = { quantity = it },
                label = { Text("الكمية") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = productionDate,
                onValueChange = { productionDate = it },
                label = { Text("تاريخ الإنتاج YYYY-MM-DD") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = expiryDate,
                onValueChange = { expiryDate = it },
                label = { Text("تاريخ الصلاحية YYYY-MM-DD") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving
            )

            if (error.isNotBlank()) {
                Text(
                    error,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    },
    confirmButton = {
        TextButton(
            enabled = !saving,
            onClick = {

                try {
                    val product = selectedProduct
                        ?: error("يرجى اختيار المنتج")

                    val amount = quantity.toDoubleOrNull()
                        ?: error("أدخل كمية صحيحة")

                    require(amount > 0 && amount.isFinite()) {
                        "الكمية يجب أن تكون أكبر من صفر"
                    }

                    val production = parseDate(productionDate)
                    val expiry = parseDate(expiryDate)

                    require(
                        production == null ||
                            expiry == null ||
                            production <= expiry
                    ) {
                        "تاريخ الإنتاج يجب أن يسبق تاريخ الصلاحية"
                    }

                    onSave(
                        StockBatch(
                            id = batch?.id ?: 0,
                            productId = product.id,
                            purchaseId = batch?.purchaseId,
                            quantity = amount,
                            purchasePrice = batch?.purchasePrice ?: 0.0,
                            manufacturingDate = production,
                            expiryDate = expiry,
                            createdAt = batch?.createdAt
                                ?: System.currentTimeMillis()
                        )
                    )

                } catch (e: Exception) {
                    error = e.message ?: "تحقق من البيانات المدخلة"
                }
            }
        ) {
            Text(if (saving) "جارٍ الحفظ..." else "حفظ")
        }
    },
    dismissButton = {
        TextButton(
            enabled = !saving,
            onClick = onDismiss
        ) {
            Text("إلغاء")
        }
    }
)

}
