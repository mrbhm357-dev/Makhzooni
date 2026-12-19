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
import com.makhzooni.app.data.AppDatabase
import com.makhzooni.app.data.Product
import com.makhzooni.app.data.StockMovement
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    onBack: () -> Unit = {},
    initialBarcode: String? = null
) {
    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val dao = database.productDao()
    val batchDao = database.stockBatchDao()
    val movementDao = database.stockMovementDao()

    val products by dao.getAllProducts()
        .collectAsState(initial = emptyList())

    val batchTotals by batchDao.getAllProductBatchTotals()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var search by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var deleteProduct by remember { mutableStateOf<Product?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    var isCheckingDelete by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(initialBarcode) {
        if (!initialBarcode.isNullOrBlank()) {
            search = initialBarcode.trim()

            try {
                selectedProduct = dao.getProductByBarcode(
                    initialBarcode.trim()
                )
                showDialog = true
            } catch (e: Exception) {
                selectedProduct = null
                showDialog = true
                message = "تعذر البحث عن الباركود: ${e.message}"
            }
        }
    }

    val batchQuantityMap = remember(batchTotals) {
        batchTotals.associate {
            it.productId to it.totalQuantity
        }
    }

    val filteredProducts = products.filter {
        it.name.contains(search, ignoreCase = true) ||
            (it.barcode ?: "").contains(search, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("إدارة المنتجات")
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("رجوع")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    selectedProduct = null
                    showDialog = true
                }
            ) {
                Text("+")
            }
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {

            OutlinedTextField(
                value = search,
                onValueChange = {
                    search = it
                },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text("ابحث عن منتج أو باركود")
                },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "عدد المنتجات: ${products.size}",
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredProducts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (products.isEmpty()) {
                            "لا توجد منتجات مسجلة"
                        } else {
                            "لا توجد نتائج مطابقة للبحث"
                        }
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = filteredProducts,
                        key = { it.id }
                    ) { product ->

                        ProductCard(
                            product = product,
                            batchQuantity = batchQuantityMap[product.id],
                            onEdit = {
                                selectedProduct = product
                                showDialog = true
                            },
                            onDelete = {
                                deleteProduct = product
                            }
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        ProductDialog(
            product = selectedProduct,
            initialBarcode = initialBarcode,

            onDismiss = {
                if (!isSaving) {
                    showDialog = false
                }
            },

            onSave = { product ->

                if (!isSaving) {
                    scope.launch {
                        isSaving = true

                        try {
                            val oldProduct = selectedProduct

                            val enteredBarcode = product.barcode?.trim()

                            if (!enteredBarcode.isNullOrBlank()) {
                                val duplicateProduct =
                                    dao.getProductByBarcode(enteredBarcode)

                                if (
                                    duplicateProduct != null &&
                                    duplicateProduct.id != product.id
                                ) {
                                    message =
                                        "هذا الباركود مستخدم بالفعل للمنتج: " +
                                            duplicateProduct.name

                                    return@launch
                                }
                            }

                            if (oldProduct == null) {
                                dao.insertProduct(product)
                                message = "تمت إضافة المنتج بنجاح."
                            } else {

                                val movement =
                                    if (oldProduct.quantity != product.quantity) {
                                        val difference = kotlin.math.abs(
                                            product.quantity - oldProduct.quantity
                                        )

                                        StockMovement(
                                            productId = product.id,
                                            productName = product.name,
                                            movementType = if (
                                                product.quantity > oldProduct.quantity
                                            ) {
                                                "زيادة"
                                            } else {
                                                "نقصان"
                                            },
                                            quantity = difference,
                                            previousQuantity = oldProduct.quantity,
                                            newQuantity = product.quantity,
                                            notes = "تعديل الكمية يدوياً",
                                            reference = "إدارة المنتجات",
                                            createdAt = System.currentTimeMillis()
                                        )
                                    } else {
                                        null
                                    }

                                movementDao.updateProductWithMovement(
                                    product = product,
                                    movement = movement
                                )

                                message = if (movement != null) {
                                    "تم تعديل المنتج وتسجيل حركة المخزون."
                                } else {
                                    "تم تعديل المنتج بنجاح."
                                }
                            }

                            showDialog = false

                        } catch (e: Exception) {
                            message =
                                "تعذر حفظ المنتج:\n${e.message ?: "خطأ غير معروف"}"
                        } finally {
                            isSaving = false
                        }
                    }
                }
            }
        )
    }

    message?.let { text ->
        AlertDialog(
            onDismissRequest = {
                message = null
            },
            title = {
                Text("تنبيه")
            },
            text = {
                Text(text)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        message = null
                    }
                ) {
                    Text("حسناً")
                }
            }
        )
    }

    deleteProduct?.let { product ->
        AlertDialog(
            onDismissRequest = {
                if (!isCheckingDelete) {
                    deleteProduct = null
                }
            },
            title = {
                Text("حذف المنتج")
            },
            text = {
                Text("هل تريد حذف ${product.name}؟")
            },
            confirmButton = {
                TextButton(
                    enabled = !isCheckingDelete,
                    onClick = {
                        if (!isCheckingDelete) {
                            scope.launch {
                                isCheckingDelete = true

                                try {
                                    val batchCount =
                                        batchDao.getBatchCountByProduct(product.id)

                                    if (batchCount > 0) {
                                        message =
                                            "لا يمكن حذف المنتج لأنه مرتبط بـ $batchCount دفعة مسجلة."
                                    } else {
                                        dao.deleteProduct(product)
                                        message = "تم حذف المنتج بنجاح."
                                    }
                                } catch (e: Exception) {
                                    message =
                                        "تعذر حذف المنتج:\n${e.message ?: "خطأ غير معروف"}"
                                } finally {
                                    isCheckingDelete = false
                                    deleteProduct = null
                                }
                            }
                        }
                    }
                ) {
                    Text(
                        if (isCheckingDelete) "جارٍ التحقق..." else "حذف"
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isCheckingDelete,
                    onClick = {
                        deleteProduct = null
                    }
                ) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun ProductCard(
    product: Product,
    batchQuantity: Double?,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val difference = batchQuantity?.let {
        it - product.quantity
    }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text("الباركود: ${product.barcode ?: "غير محدد"}")

            Text(
                "التصنيف: ${product.category.ifBlank { "غير محدد" }}"
            )

            Text(
                "الكمية المسجلة: ${formatProductNumber(product.quantity)}"
            )

            if (batchQuantity == null) {
                Text(
                    text = "لم تُسجل دفعات لهذا المنتج",
                    color = MaterialTheme.colorScheme.tertiary
                )
            } else {
                Text(
                    "مجموع كميات الدفعات: ${formatProductNumber(batchQuantity)}"
                )

                Text(
                    "الفرق بين الدفعات والكمية المسجلة: ${
                        formatProductNumber(difference ?: 0.0)
                    }"
                )

                if (difference != 0.0) {
                    Text(
                        text = "تنبيه: الكميات غير متطابقة",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = "الكميات متطابقة",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (product.quantity <= product.minQuantity) {
                Text(
                    text = "تنبيه: الكمية المسجلة منخفضة",
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onEdit) {
                    Text("تعديل")
                }

                TextButton(onClick = onDelete) {
                    Text(
                        text = "حذف",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun ProductDialog(
    product: Product?,
    initialBarcode: String? = null,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var name by remember(product) {
        mutableStateOf(product?.name ?: "")
    }

    var barcode by remember(product, initialBarcode) {
        mutableStateOf(
            product?.barcode ?: initialBarcode ?: ""
        )
    }

    var category by remember(product) {
        mutableStateOf(product?.category ?: "")
    }

    var quantity by remember(product) {
        mutableStateOf(product?.quantity?.toString() ?: "")
    }

    var minQuantity by remember(product) {
        mutableStateOf(product?.minQuantity?.toString() ?: "")
    }

    var error by remember {
        mutableStateOf("")
    }

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text(
                if (product == null) {
                    "إضافة منتج"
                } else {
                    "تعديل المنتج"
                }
            )
        },

        text = {
            Column(
                modifier = Modifier.heightIn(max = 450.dp)
            ) {
                LazyColumn {

                    item {
                        ProductInput(
                            name = "اسم المنتج",
                            value = name,
                            onValueChange = {
                                name = it
                            }
                        )
                    }

                    item {
                        ProductInput(
                            name = "الباركود",
                            value = barcode,
                            onValueChange = {
                                barcode = it
                            }
                        )
                    }

                    item {
                        ProductInput(
                            name = "التصنيف",
                            value = category,
                            onValueChange = {
                                category = it
                            }
                        )
                    }

                    item {
                        ProductInput(
                            name = "الكمية المسجلة",
                            value = quantity,
                            onValueChange = {
                                quantity = it
                            },
                            numeric = true
                        )
                    }

                    item {
                        ProductInput(
                            name = "الحد الأدنى للكمية",
                            value = minQuantity,
                            onValueChange = {
                                minQuantity = it
                            },
                            numeric = true
                        )
                    }

                    item {
                        if (error.isNotEmpty()) {
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        },

        confirmButton = {
            TextButton(
                onClick = {
                    val productName = name.trim()

                    if (productName.isEmpty()) {
                        error = "يرجى كتابة اسم المنتج"
                        return@TextButton
                    }

                    val qty = quantity.trim()
                        .replace(',', '.')
                        .toDoubleOrNull()

                    if (qty == null || !qty.isFinite() || qty < 0) {
                        error = "يرجى إدخال كمية صحيحة غير سالبة"
                        return@TextButton
                    }

                    val minimum = minQuantity.trim()
                        .replace(',', '.')
                        .toDoubleOrNull()

                    if (
                        minimum == null ||
                        !minimum.isFinite() ||
                        minimum < 0
                    ) {
                        error = "يرجى إدخال حد أدنى صحيح غير سالب"
                        return@TextButton
                    }

                    onSave(
                        Product(
                            id = product?.id ?: 0,
                            name = productName,
                            barcode = barcode.trim().ifBlank { null },
                            category = category.trim(),
                            quantity = qty,

                            // الاحتفاظ بالحقول القديمة للتوافق مع قاعدة البيانات.
                            purchasePrice = product?.purchasePrice ?: 0.0,
                            salePrice = product?.salePrice ?: 0.0,

                            minQuantity = minimum,

                            // الاحتفاظ بتاريخ الصلاحية القديم.
                            expiryDate = product?.expiryDate,

                            createdAt = product?.createdAt
                                ?: System.currentTimeMillis()
                        )
                    )
                }
            ) {
                Text("حفظ")
            }
        },

        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun ProductInput(
    name: String,
    value: String,
    onValueChange: (String) -> Unit,
    numeric: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        label = {
            Text(name)
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (numeric) {
                KeyboardType.Decimal
            } else {
                KeyboardType.Text
            }
        )
    )
}

private fun formatProductNumber(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value)
    }
}
