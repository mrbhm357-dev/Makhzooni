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
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current

    val dao = remember {
        AppDatabase.getDatabase(context).productDao()
    }

    val products by dao.getAllProducts()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var search by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var deleteProduct by remember { mutableStateOf<Product?>(null) }

    val filteredProducts = products.filter {
        it.name.contains(search, ignoreCase = true) ||
        (it.barcode ?: "").contains(search)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إدارة المنتجات") },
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
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("ابحث عن منتج أو باركود") },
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
                    Text("لا توجد منتجات")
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
            onDismiss = {
                showDialog = false
            },
            onSave = { product ->

                scope.launch {
                    if (selectedProduct == null) {
                        dao.insertProduct(product)
                    } else {
                        dao.updateProduct(product)
                    }
                }

                showDialog = false
            }
        )
    }

    deleteProduct?.let { product ->

        AlertDialog(
            onDismissRequest = {
                deleteProduct = null
            },
            title = {
                Text("حذف المنتج")
            },
            text = {
                Text("هل تريد حذف ${product.name}؟")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            dao.deleteProduct(product)
                        }
                        deleteProduct = null
                    }
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(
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
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {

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

            Text("الباركود: ${product.barcode ?: "غير محدد"}")

            Text("التصنيف: ${product.category}")

            Text("الكمية: ${product.quantity}")

            Text("سعر الشراء: ${product.purchasePrice}")

            Text("سعر البيع: ${product.salePrice}")

            if (product.quantity <= product.minQuantity) {
                Text(
                    text = "تنبيه: الكمية منخفضة",
                    color = MaterialTheme.colorScheme.error
                )
            }

            product.expiryDate?.let {
                val date = LocalDate.ofInstant(
                    java.time.Instant.ofEpochMilli(it),
                    ZoneId.systemDefault()
                )

                Text("الصلاحية: $date")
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
                        "حذف",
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
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {

    var name by remember(product) {
        mutableStateOf(product?.name ?: "")
    }

    var barcode by remember(product) {
        mutableStateOf(product?.barcode ?: "")
    }

    var category by remember(product) {
        mutableStateOf(product?.category ?: "")
    }

    var quantity by remember(product) {
        mutableStateOf(product?.quantity?.toString() ?: "")
    }

    var purchasePrice by remember(product) {
        mutableStateOf(product?.purchasePrice?.toString() ?: "")
    }

    var salePrice by remember(product) {
        mutableStateOf(product?.salePrice?.toString() ?: "")
    }

    var minQuantity by remember(product) {
        mutableStateOf(product?.minQuantity?.toString() ?: "")
    }

    var expiryDate by remember(product) {
        mutableStateOf(
            product?.expiryDate?.let {
                LocalDate.ofInstant(
                    java.time.Instant.ofEpochMilli(it),
                    ZoneId.systemDefault()
                ).toString()
            } ?: ""
        )
    }

    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (product == null) "إضافة منتج" else "تعديل المنتج")
        },
        text = {

            Column(
                modifier = Modifier.heightIn(max = 500.dp)
            ) {

                LazyColumn {

                    item {
                        ProductInput(
                            name = "اسم المنتج",
                            value = name,
                            onValueChange = { name = it }
                        )
                    }

                    item {
                        ProductInput(
                            name = "الباركود",
                            value = barcode,
                            onValueChange = { barcode = it }
                        )
                    }

                    item {
                        ProductInput(
                            name = "التصنيف",
                            value = category,
                            onValueChange = { category = it }
                        )
                    }

                    item {
                        ProductInput(
                            name = "الكمية",
                            value = quantity,
                            onValueChange = { quantity = it },
                            numeric = true
                        )
                    }

                    item {
                        ProductInput(
                            name = "سعر الشراء",
                            value = purchasePrice,
                            onValueChange = { purchasePrice = it },
                            numeric = true
                        )
                    }

                    item {
                        ProductInput(
                            name = "سعر البيع",
                            value = salePrice,
                            onValueChange = { salePrice = it },
                            numeric = true
                        )
                    }

                    item {
                        ProductInput(
                            name = "الحد الأدنى للكمية",
                            value = minQuantity,
                            onValueChange = { minQuantity = it },
                            numeric = true
                        )
                    }

                    item {
                        ProductInput(
                            name = "تاريخ الصلاحية (YYYY-MM-DD)",
                            value = expiryDate,
                            onValueChange = { expiryDate = it }
                        )
                    }

                    item {
                        if (error.isNotEmpty()) {
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.error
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

                    val qty = quantity.toDoubleOrNull() ?: 0.0
                    val buy = purchasePrice.toDoubleOrNull() ?: 0.0
                    val sell = salePrice.toDoubleOrNull() ?: 0.0
                    val minimum = minQuantity.toDoubleOrNull() ?: 0.0

                    if (
                        qty < 0 || buy < 0 ||
                        sell < 0 || minimum < 0
                    ) {
                        error = "لا يمكن إدخال قيم سالبة"
                        return@TextButton
                    }

                    val expiry = if (expiryDate.isBlank()) {
                        null
                    } else {
                        try {
                            LocalDate.parse(
                                expiryDate,
                                DateTimeFormatter.ISO_LOCAL_DATE
                            ).atStartOfDay(ZoneId.systemDefault())
                                .toInstant()
                                .toEpochMilli()
                        } catch (e: Exception) {
                            error = "صيغة التاريخ غير صحيحة"
                            return@TextButton
                        }
                    }

                    onSave(
                        Product(
                            id = product?.id ?: 0,
                            name = productName,
                            barcode = barcode.ifBlank { null },
                            category = category,
                            quantity = qty,
                            purchasePrice = buy,
                            salePrice = sell,
                            minQuantity
