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
    val stockBatchDao = database.stockBatchDao()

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

        Text(
            text = "اختر المنتجات",
            style = MaterialTheme.typography.titleMedium
        )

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

                            val currentQuantity =
                                existing?.quantity ?: 0.0

                            if (currentQuantity + 1 > product.quantity) {

                                message =
                                    "الكمية المتوفرة غير كافية للمنتج: ${product.name}"

                            } else {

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

                                    cart = cart + SaleItem(
                                        saleId = 0,
                                        productId = product.id,
                                        productName = product.name,
                                        quantity = 1.0,
                                        price = product.salePrice,
                                        total = product.salePrice
                                    )
                                }

                                message = ""
                            }
                        }
                ) {

                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {

                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text("السعر: ${product.salePrice}")

                        Text("المتوفر: ${product.quantity}")

                        Text("اضغط لإضافة المنتج")
                    }
                }
            }
        }

        HorizontalDivider()

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "المنتجات في الفاتورة",
            style = MaterialTheme.typography.titleMedium
        )

        if (cart.isEmpty()) {

            Text("لم تتم إضافة منتجات بعد")

        } else {

            cart.forEach { item ->

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        Text(item.productName)

                        Text(
                            "الكمية: ${item.quantity} × السعر: ${item.price}"
                        )
                    }

                    Text("${item.total}")

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "حذف",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.clickable {

                            cart = cart.filter {
                                it.productId != item.productId
                            }
                        }
                    )
                }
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

        Spacer(modifier = Modifier.height(8.dp))

        Text("الإجمالي قبل الخصم: $subtotal")

        Text("الخصم: $discount")

        Text(
            text = "الإجمالي النهائي: $total",
            style = MaterialTheme.typography.titleMedium
        )

        Text("المدفوع: $paid")

        Text("المتبقي: $remaining")

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {

                scope.launch {

                    try {

                        if (cart.isEmpty()) {
                            message = "أضف منتجاً واحداً على الأقل"
                            return@launch
                        }

                        if (discountText.toDoubleOrNull() == null ||
                            discount < 0 ||
                            discount > subtotal
                        ) {
                            message = "قيمة الخصم غير صحيحة"
                            return@launch
                        }

                        if (paidText.isNotBlank() &&
                            paidText.toDoubleOrNull() == null
                        ) {
                            message = "أدخل مبلغاً مدفوعاً صحيحاً"
                            return@launch
                        }

                        if (paid < 0 || paid > total) {
                            message = "المبلغ المدفوع غير صحيح"
                            return@launch
                        }

                        database.withTransaction {

                            // التحقق من المخزون واستهلاك الدفعات
                            for (item in cart) {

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

                                val batches = stockBatchDao
                                    .getBatchesForConsumption(product.id)

                                val batchQuantity = batches.sumOf {
                                    it.quantity
                                }

                                var remainingToConsume = item.quantity

                                // استهلاك دفعات المخزون بالترتيب
                                for (batch in batches) {

                                    if (remainingToConsume <= 0.000001) {
                                        break
                                    }

                                    val used = minOf(
                                        batch.quantity,
                                        remainingToConsume
                                    )

                                    stockBatchDao.update(
                                        batch.copy(
