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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SalesScreen() {

    val context = LocalContext.current
    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val productDao = database.productDao()
    val saleDao = database.saleDao()

    val products by productDao.getAllProducts()
        .collectAsState(initial = emptyList())

    val sales by saleDao.getAllSales()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var customerName by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("0") }

    var cart by remember {
        mutableStateOf<List<SaleItem>>(emptyList())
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
            text = "إنشاء فاتورة بيع",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = customerName,
            onValueChange = { customerName = it },
            label = { Text("اسم العميل") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text("اختر المنتجات")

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

                            if (product.quantity <= 0) {
                                message = "المنتج غير متوفر في المخزون"
                            } else {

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

                                    cart = cart + SaleItem(
                                        saleId = 0,
                                        productId = product.id,
                                        productName = product.name,
                                        quantity = 1.0,
                                        price = product.salePrice,
                                        total = product.salePrice
                                    )
                                }
                            }
                        }
                ) {

                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {

                        Text(product.name)

                        Text("السعر: ${product.salePrice}")

                        Text("المتوفر: ${product.quantity}")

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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text("${item.productName} × ${item.quantity}")

                Text("${item.total}")

                Text(
                    "حذف",
                    modifier = Modifier.clickable {
                        cart = cart.filter {
                            it.productId != item.productId
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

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

        Text("الإجمالي النهائي: $total")

        Text("المتبقي: $remaining")

        Button(
            onClick = {

                scope.launch {

                    try {

                        if (cart.isEmpty()) {
                            message = "أضف منتجاً واحداً على الأقل"
                            return@launch
                        }

                        if (discount < 0 || discount > subtotal) {
                            message = "قيمة الخصم غير صحيحة"
                            return@launch
                        }

                        if (paid < 0 || paid > total) {
                            message = "المبلغ المدفوع غير صحيح"
                            return@launch
                        }

                        val currentProducts = cart.map { item ->
                            val product = productDao
                                .getProductById(item.productId)
                                ?: throw IllegalStateException(
                                    "المنتج غير موجود: ${item.productName}"
                                )

                            if (product.quantity < item.quantity) {
                                throw IllegalStateException(
                                    "الكمية غير كافية للمنتج: ${product.name}"
                                )
                            }

                            product
                        }

                        database.withTransaction {

                            val invoiceNumber = "INV-" +
                                SimpleDateFormat(
                                    "yyyyMMddHHmmss",
                                    Locale.US
                                ).format(Date())

                            val status = when {
                                paid >= total -> "مدفوع"
                                paid > 0 -> "مدفوع جزئياً"
                                else -> "غير مدفوع"
                            }

                            val sale = Sale(
                                invoiceNumber = invoiceNumber,
                                customerName = customerName,
                                subtotal = subtotal,
                                discount = discount,
                                total = total,
                                paid = paid,
                                remaining = remaining,
                                paymentStatus = status
                            )

                            val saleId = saleDao.insertSale(sale)

                            val saleItems = cart.map {
                                it.copy(saleId = saleId.toInt())
                            }

                            saleDao.insertSaleItems(saleItems)

                            currentProducts.forEach { product ->

                                val soldQuantity = cart
                                    .first {
                                        it.productId == product.id
                                    }.quantity

                                productDao.updateProduct(
                                    product.copy(
                                        quantity = product.quantity - soldQuantity
                                    )
                                )
                            }
                        }

                        cart = emptyList()
                        customerName = ""
                        paidText = ""
                        discountText = "0"

                        message = "تم حفظ فاتورة البيع بنجاح"

                    } catch (e: Exception) {

                        message = e.message ?: "حدث خطأ أثناء البيع"
                    }
                }

            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("حفظ فاتورة البيع")
        }

        Spacer(modifier
