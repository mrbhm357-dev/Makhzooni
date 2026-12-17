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
import androidx.room.withTransaction
import com.makhzooni.app.data.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PurchaseScreen() {

    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val productDao = database.productDao()
    val purchaseDao = database.purchaseDao()
    val stockBatchDao = database.stockBatchDao()
    val supplierDao = database.supplierDao()

    val products by productDao.getAllProducts()
        .collectAsState(initial = emptyList())

    val purchases by purchaseDao.getAllPurchases()
        .collectAsState(initial = emptyList())

    val suppliers by supplierDao.getAll()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var supplierName by remember { mutableStateOf("") }
    var selectedSupplier by remember { mutableStateOf<Supplier?>(null) }
    var showSupplierDialog by remember { mutableStateOf(false) }

    var paidText by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }

    var cart by remember {
        mutableStateOf<List<PurchaseItem>>(emptyList())
    }

    val expiryTexts = remember {
        mutableStateMapOf<Int, String>()
    }

    val priceTexts = remember {
        mutableStateMapOf<Int, String>()
    }

    var message by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    val subtotal = cart.sumOf {
        it.quantity * it.price
    }

    val discount = discountText.toDoubleOrNull() ?: 0.0
    val total = (subtotal - discount).coerceAtLeast(0.0)
    val paid = paidText.toDoubleOrNull() ?: 0.0
    val remaining = (total - paid).coerceAtLeast(0.0)

    fun parseExpiryDate(text: String): Long? {

        if (text.isBlank()) return null

        return try {
            val date = LocalDate.parse(
                text.trim(),
                DateTimeFormatter.ISO_LOCAL_DATE
            )

            date.atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()

        } catch (e: Exception) {
            null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            "إنشاء فاتورة مشتريات",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                showSupplierDialog = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                selectedSupplier?.let {
                    "المورد: ${it.name}"
                } ?: "اختيار مورد مسجل"
            )
        }

        if (selectedSupplier != null) {

            Text("الهاتف: ${selectedSupplier?.phone}")
            Text("الشركة: ${selectedSupplier?.companyName}")

            TextButton(
                onClick = {
                    selectedSupplier = null
                    supplierName = ""
                }
            ) {
                Text("إلغاء اختيار المورد")
            }

        } else {

            OutlinedTextField(
                value = supplierName,
                onValueChange = {
                    supplierName = it
                },
                label = { Text("اسم المورد") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            "المنتجات المتوفرة",
            style = MaterialTheme.typography.titleMedium
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {

            items(products, key = { it.id }) { product ->

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable {

                            val existing = cart.find {
                                it.productId == product.id
                            }

                            if (existing != null) {

                                cart = cart.map {
                                    if (it.productId == product.id) {

                                        val newQuantity =
                                            it.quantity + 1

                                        it.copy(
                                            quantity = newQuantity,
                                            total = newQuantity * it.price
                                        )

                                    } else {
                                        it
                                    }
                                }

                            } else {

                                cart = cart + PurchaseItem(
                                    purchaseId = 0,
                                    productId = product.id,
                                    productName = product.name,
                                    quantity = 1.0,
                                    price = product.purchasePrice,
                                    total = product.purchasePrice
                                )

                                priceTexts[product.id] =
                                    product.purchasePrice.toString()

                                expiryTexts[product.id] = ""
                            }
                        }
                ) {

                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {

                        Text(
                            product.name,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text("سعر الشراء: ${product.purchasePrice}")
                        Text("المخزون الحالي: ${product.quantity}")
                        Text("اضغط لإضافة المنتج")
                    }
                }
            }
        }

        HorizontalDivider()

        Text(
            "المنتجات في الفاتورة",
            style = MaterialTheme.typography.titleMedium
        )

        cart.forEach { item ->

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {

                Text(
                    item.productName,
                    style = MaterialTheme.typography.titleMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text("الكمية: ${item.quantity}")

                    Row {

                        OutlinedButton(
                            onClick = {

                                cart = cart.mapNotNull {

                                    if (it.productId != item.productId) {
                                        it
                                    } else if (it.quantity > 1) {

                                        val newQuantity =
                                            it.quantity -
