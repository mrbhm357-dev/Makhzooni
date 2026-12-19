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

    var selectedFilter by remember {
        mutableStateOf("الكل")
    }

    var searchQuery by remember {
        mutableStateOf("")
    }

    var showDialog by remember {
        mutableStateOf(false)
    }

    var selectedBatch by remember {
        mutableStateOf<StockBatch?>(null)
    }

    var batchToDelete by remember {
        mutableStateOf<StockBatch?>(null)
    }

    var loading by remember {
        mutableStateOf(false)
    }

    var message by remember {
        mutableStateOf("")
    }

    val productMap = remember(products) {
        products.associateBy { it.id }
    }

    val filteredBatches = remember(
        batches,
        selectedFilter,
        searchQuery,
        productMap
    ) {

        batches.filter { batch ->

            val productName =
                productMap[batch.productId]?.name ?: "منتج غير معروف"

            val matchesSearch =
                searchQuery.isBlank() ||
                    productName.contains(
                        searchQuery.trim(),
                        ignoreCase = true
                    )

            val matchesFilter = when (selectedFilter) {

                "منتهية" ->
                    batch.expiryDate != null &&
                        ExpiryManager.isExpired(batch.expiryDate)

                "قريبة" ->
                    batch.expiryDate != null &&
                        ExpiryManager.needsWarning(batch.expiryDate) &&
                        !ExpiryManager.isExpired(batch.expiryDate)

                "صالحة" ->
                    batch.expiryDate != null &&
                        !ExpiryManager.isExpired(batch.expiryDate) &&
                        !ExpiryManager.needsWarning(batch.expiryDate)

                "بدون تاريخ" ->
                    batch.expiryDate == null

                else -> true
            }

            matchesSearch && matchesFilter

        }.let {
            ExpiryManager.sortByNearestExpiry(it)
        }
    }

    val expiredCount = batches.count {
        it.expiryDate != null &&
            ExpiryManager.isExpired(it.expiryDate)
    }

    val nearExpiryCount = batches.count {
        it.expiryDate != null &&
            ExpiryManager.needsWarning(it.expiryDate) &&
            !ExpiryManager.isExpired(it.expiryDate)
    }

    val validCount = batches.count {
        it.expiryDate != null &&
            !ExpiryManager.isExpired(it.expiryDate) &&
            !ExpiryManager.needsWarning(it.expiryDate)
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
                    message = ""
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                SummaryCard(
                    title = "إجمالي الدفعات",
                    count = batches.size,
                    modifier = Modifier.weight(1f)
                )

                SummaryCard(
                    title = "منتهية",
                    count = expiredCount,
                    modifier = Modifier.weight(1f)
                )

                SummaryCard(
                    title = "قريبة",
                    count = nearExpiryCount,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text("دفعات صالحة")

                    Text(
                        text = validCount.toString(),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text("البحث عن منتج")
                },
                placeholder = {
                    Text("اكتب اسم المنتج")
                },
                singleLine = true,
                enabled = !loading
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "تصفية الدفعات",
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {

                listOf(
                    "الكل",
                    "منتهية",
                    "قريبة",
                    "صالحة",
                    "بدون تاريخ"
                ).forEach { filter ->

                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = {
                            selectedFilter = filter
                        },
                        label = {
                            Text(filter)
                        },
                        enabled = !loading
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (message.isNotBlank()) {

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {

                    Text(
                        text = message,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (loading) {

                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))
            }

            if (filteredBatches.isEmpty()) {

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {

                    Text(
                        if (batches.isEmpty()) {
                            "لا توجد دفعات مسجلة حتى الآن"
                        } else {
                            "لا توجد دفعات مطابقة للبحث أو التصفية"
                        }
                    )
                }

            } else {

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    items(
                        items = filteredBatches,
                        key = { it.id }
                    ) { batch ->

                        ExpiryBatchCard(
                            batch = batch,
                            product = productMap[batch.productId],

                            onEdit = {
                                selectedBatch = batch
                                showDialog = true
                                message = ""
                            },

                            onDelete = {
                                batchToDelete = batch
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
                if (!loading) {
                    showDialog = false
                }
            },

            onSave = { newBatch ->

                scope.launch {

                    loading = true
                    message = ""

                    try {

                        database.withTransaction {

                            val oldBatch = selectedBatch

                            val newProduct = productDao
                                .getProductById(newBatch.productId)
                                ?: throw IllegalArgumentException(
                                    "المنتج المحدد غير موجود"
                                )

                            if (oldBatch == null) {

                                batchDao.insert(newBatch)

                                productDao.updateProduct(
                                    newProduct.copy(
                                        quantity =
                                            newProduct.quantity +
                                                newBatch.quantity
                                    )
                                )

                            } else {

                                val oldProduct = productDao
                                    .getProductById(oldBatch.productId)
                                    ?: throw IllegalArgumentException(
                                        "المنتج السابق غير موجود"
                                    )

                                if (oldBatch.productId == newBatch.productId) {

                                    val updatedQuantity =
                                        newProduct.quantity -
                                            oldBatch.quantity +
                                            newBatch.quantity

                                    require(updatedQuantity >= 0.0) {
                                        "الكمية الناتجة غير صحيحة"
                                    }

                                    productDao.updateProduct(
                                        newProduct.copy(
                                            quantity = updatedQuantity
                                        )
                                    )

                                } else {

                                    val oldQuantity =
                                        oldProduct.quantity -
                                            oldBatch.quantity

                                    require(oldQuantity >= 0.0) {
                                        "لا يمكن نقل الدفعة بسبب عدم تطابق كمية المنتج السابق"
                                    }

                                    productDao.updateProduct(
                                        oldProduct.copy(
                                            quantity = oldQuantity
                                        )
                                    )

                                    productDao.updateProduct(
                                        newProduct.copy(
                                            quantity =
                                                newProduct.quantity +
                                                    newBatch.quantity
                                        )
                                    )
                                }

                                batchDao.update(newBatch)
                            }
                        }

                        message = if (selectedBatch == null) {
                            "تمت إضافة الدفعة وتحديث المخزون بنجاح"
                        } else {
                            "تم تعديل الدفعة وتحديث المخزون بنجاح"
                        }

                        showDialog = false
                        selectedBatch = null

                    } catch (e: Exception) {

                        message =
                            "تعذر حفظ الدفعة: ${e.message}"

                    } finally {

                        loading = false
                    }
                }
            }
        )
    }

    batchToDelete?.let { batch ->

        AlertDialog(

            onDismissRequest = {
                if (!loading) {
                    batchToDelete = null
                }
            },

            title = {
                Text("حذف الدفعة")
            },

            text = {
                Text(
                    "هل تريد حذف هذه الدفعة نهائياً؟ " +
                        "سيتم خصم كميتها من مخزون المنتج."
                )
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

                                        val newQuantity =
                                            product.quantity -
                                                batch.quantity

                                        require(newQuantity >= 0.0) {
                                            "تعذر الحذف بسبب عدم تطابق كمية المنتج"
                                        }

                                        productDao.updateProduct(
                                            product.copy(
                                                quantity = newQuantity
                                            )
                                        )
                                    }

                                    batchDao.delete(batch)
                                }

                                message =
                                    "تم حذف الدفعة وتحديث المخزون بنجاح"

                                batchToDelete = null

                            } catch (e: Exception) {

                                message =
                                    "تعذر حذف الدفعة: ${e.message}"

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
                    enabled = !loading,
                    onClick = {
                        batchToDelete = null
                    }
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
                text = count.toString(),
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

    val expiryDate = batch.expiryDate

    val remainingDays = expiryDate?.let {
        ExpiryManager.getDaysRemaining(it)
    }

    val status = when {

        expiryDate == null ->
            "لا يوجد تاريخ صلاحية"

        ExpiryManager.isExpired(expiryDate) ->
            "منتهية الصلاحية"

        ExpiryManager.expiresToday(expiryDate) ->
            "تنتهي اليوم"

        ExpiryManager.needsWarning(expiryDate) ->
            "قريبة الانتهاء"

        else ->
            "صالحة"
    }

    val statusColor = when (status) {

        "منتهية الصلاحية",
        "تنتهي اليوم" ->
            MaterialTheme.colorScheme.error

        "قريبة الانتهاء" ->
            MaterialTheme.colorScheme.tertiary

        else ->
            MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(14.dp)
        ) {

            Text(
                text = product?.name ?: "منتج غير معروف",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text("رقم الدفعة: ${batch.id}")

            Text("الكمية المتبقية: ${batch.quantity}")

            if (expiryDate != null) {

                val date = Instant.ofEpochMilli(expiryDate)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()

                Text("تاريخ الانتهاء: $date")

                Text(
                    text = when {
                        remainingDays!! < 0 ->
                            "انتهت منذ ${-remainingDays} يوم"

                        remainingDays == 0L ->
                            "تنتهي اليوم"

                        else ->
                            "متبقي $remainingDays يوم"
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = status,
                color = statusColor,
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

    var expiryDate by remember(batch) {

        mutableStateOf(
            batch?.expiryDate?.let {

                Instant.ofEpochMilli(it)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                    .toString()

            } ?: ""
        )
    }

    var expanded by remember {
        mutableStateOf(false)
    }

    var error by remember {
        mutableStateOf("")
    }

    AlertDialog(

        onDismissRequest = {
            if (!saving) {
                onDismiss()
            }
        },

        title = {
            Text(
                if (batch == null) {
                    "إضافة دفعة جديدة"
                } else {
                    "تعديل الدفعة"
                }
            )
        },

        text = {

            Column {

                if (products.isEmpty()) {

                    Text("يجب إضافة منتج أولاً")

                } else {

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
                            label = {
                                Text("اختر المنتج")
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(
                                    expanded = expanded
                                )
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
                                    text = {
                                        Text(product.name)
                                    },
                                    enabled = !saving,
                                    onClick = {
                                        selectedProduct = product
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = quantity,
                        onValueChange = {
                            quantity = it
                        },
                        label = {
                            Text("كمية الدفعة")
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = expiryDate,
                        onValueChange = {
                            expiryDate = it
                        },
                        label = {
                            Text("تاريخ الصلاحية YYYY-MM-DD")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        "اترك تاريخ الصلاحية فارغاً إذا لم يكن محدداً."
                    )
                }

                if (error.isNotEmpty()) {

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },

        confirmButton = {

            TextButton(
                enabled = !saving && products.isNotEmpty(),
                onClick = {

                    val product = selectedProduct

                    if (product == null) {
                        error = "يرجى اختيار المنتج"
                        return@TextButton
                    }

                    val qty = quantity.toDoubleOrNull()

                    if (
                        qty == null ||
                        !qty.isFinite() ||
                        qty <= 0.0
                    ) {
                        error = "أدخل كمية صحيحة أكبر من صفر"
                        return@TextButton
                    }

                    val expiry = if (expiryDate.isBlank()) {

                        null

                    } else {

                        try {

                            LocalDate.parse(expiryDate)
                                .atStartOfDay(ZoneId.systemDefault())
                                .toInstant()
                                .toEpochMilli()

                        } catch (e: Exception) {

                            error =
                                "صيغة التاريخ غير صحيحة، استخدم YYYY-MM-DD"

                            return@TextButton
                        }
                    }

                    onSave(
                        StockBatch(
                            id = batch?.id ?: 0,
                            productId = product.id,
                            purchaseId = batch?.purchaseId,
                            quantity = qty,
                            purchasePrice = batch?.purchasePrice ?: 0.0,
                            expiryDate = expiry,
                            createdAt = batch?.createdAt
                                ?: System.currentTimeMillis()
                        )
                    )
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
