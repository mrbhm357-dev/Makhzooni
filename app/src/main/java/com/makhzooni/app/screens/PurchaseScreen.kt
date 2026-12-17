package com.makhzooni.app.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.room.withTransaction
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import com.makhzooni.app.data.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun PurchaseScreen() {

    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val productDao = database.productDao()
    val purchaseDao = database.purchaseDao()

    val products by productDao.getAllProducts()
        .collectAsState(initial = emptyList())

    val purchases by purchaseDao.getAllPurchases()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var supplierName by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("0") }

    var cart by remember {
        mutableStateOf<List<PurchaseItem>>(emptyList())
    }

    var message by remember { mutableStateOf("") }

    val subtotal = cart.sumOf { it.total }
    val discount = discountText.toDoubleOrNull() ?: 0.0
    val total = (subtotal - discount).coerceAtLeast(0.0)
    val paid = paidText.toDoubleOrNull() ?: 0.0
    val remaining = (total - paid).coerceAtLeast(0.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            text = "إنشاء فاتورة مشتريات",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = supplierName,
            onValueChange = { supplierName = it },
            label = { Text("اسم المورد") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text("اختر المنتجات لإضافتها إلى الفاتورة")

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {

            items(products) { product ->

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
                                        val newQuantity = it.quantity + 1

                                        it.copy(
                                            quantity = newQuantity,
                                            total = newQuantity * it.price
                                        )
                                    } else it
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
                            }
                        }
                ) {

                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {

                        Text(product.name)

                        Text("سعر الشراء: ${product.purchasePrice}")

                        Text("الكمية الحالية: ${product.quantity}")

                        Text("اضغط لإضافة المنتج")
                    }
                }
            }
        }

        HorizontalDivider()

        Text(
            text = "المنتجات في الفاتورة",
            style = MaterialTheme.typography.titleMedium
        )

        cart.forEach { item ->

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
            ) {

                Text(item.productName)

                Text("الكمية: ${item.quantity}")

                Text("سعر الوحدة: ${item.price}")

                Text("الإجمالي: ${item.total}")

                OutlinedButton(
                    onClick = {
                        cart = cart.filter {
                            it.productId != item.productId
                        }
                    }
                ) {
                    Text("حذف المنتج")
                }
            }
        }

        OutlinedTextField(
            value = discountText,
            onValueChange = { discountText = it },
            label = { Text("الخصم") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = paidText,
            onValueChange = { paidText = it },
            label = { Text("المبلغ المدفوع") },
            modifier = Modifier.fillMaxWidth()
        )

        Text("الإجمالي قبل الخصم: $subtotal")

        Text("الإ
