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

    val products by productDao.getAllProducts()
        .collectAsState(initial = emptyList())

    val purchases by purchaseDao.getAllPurchases()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var supplierName by remember { mutableStateOf("") }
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

    val subtotal = cart.sumOf { item ->
        item.quantity * item.price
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
            text = "إنشاء فاتورة مشتريات",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = supplierName,
            onValueChange = { supplierName = it },
            label = { Text("اسم المورد") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "المنتجات المتوفرة",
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

                                priceTexts[product.id] =
                                    product.purchasePrice.toString()

                                expiryTexts[product.id] = ""
                            }
                        }
                ) {

                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {

                        Text(product.name)

                        Text("سعر الشراء: ${product.purchasePrice}")

                        Text("المخزون الحالي: ${product.quantity}")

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
                    .padding(vertical = 8.dp)
            ) {

                Text(
                    text = item.productName,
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
                                            it.quantity - 1

                                        it.copy(
                                            quantity = newQuantity,
                                            total = newQuantity * it.price
                                        )
                                    } else {
                                        null
                                    }
                                }
                            }
                        ) {
                            Text("-")
                        }

                        Spacer(modifier = Modifier.width(5.dp))

                        OutlinedButton(
                            onClick = {

                                cart = cart.map {
                                    if (it.productId == item.productId) {
                                        val newQuantity =
                                            it.quantity + 1

                                        it.copy(
                                            quantity = newQuantity,
                                            total = newQuantity * it.price
                                        )
                                    } else it
                                }
                            }
                        ) {
                            Text("+")
                        }
                    }
                }

                OutlinedTextField(
                    value = priceTexts[item.productId]
                        ?: item.price.toString(),

                    onValueChange = { value ->

                        priceTexts[item.productId] = value

                        val price = value.toDoubleOrNull()

                        if (price != null && price >= 0) {

                            cart = cart.map {
                                if (it.productId == item.productId) {
                                    it.copy(
                                        price = price,
                                        total = it.quantity * price
                                    )
                                } else it
                            }
                        }
                    },

                    label = { Text("سعر الوحدة") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = expiryTexts[item.productId] ?: "",

                    onValueChange = {
                        expiryTexts[item.productId] = it
                    },

                    label = {
                        Text("تاريخ الصلاحية (YYYY-MM-DD)")
                    },

                    placeholder = {
                        Text("مثال: 2027-12-31")
                    },

                    modifier = Modifier.fillMaxWidth()
                )

                Text("الإجمالي: ${item.quantity * item.price}")

                TextButton(
                    onClick = {

                        cart = cart.filter {
                            it.productId != item.productId
                        }

                        expiryTexts.remove(item.productId)
                        priceTexts.remove(item.productId)
                    }
                ) {
                    Text("حذف المنتج")
                }
            }

            HorizontalDivider()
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

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("ملاحظات") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text("الإجمالي قبل الخصم: $subtotal")
        Text("الخصم: $discount")
        Text("الإجمالي النهائي: $total")
        Text("المدفوع: $paid")
        Text("المتبقي: $remaining")

        if (message.isNotEmpty()) {

            Text(
                text = message,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Button(
            onClick = {

                if (saving) return@Button

                if (cart.isEmpty()) {
                    message = "أضف منتجاً واحداً على الأقل"
                    return@Button
                }

                if (supplierName.isBlank()) {
                    message = "أدخل اسم المورد"
                    return@Button
                }

                if (discount < 0 || discount > subtotal) {
                    message = "قيمة الخصم غير صحيحة"
                    return@Button
                }

                if (paidText.isNotBlank() &&
                    (paidText.toDoubleOrNull() == null || paid < 0 || paid > total)
                ) {
                    message = "المبلغ المدفوع غير صحيح"
                    return@Button
                }

                val invalidPrice = cart.any {
                    val price = priceTexts[it.productId]
                        ?.toDoubleOrNull()

                    price == null || price < 0
                }

                if (invalidPrice) {
                    message = "تأكد من أسعار المنتجات"
                    return@Button
                }

                val invalidDate = cart.any {
                    val date = expiryTexts[it.productId] ?: ""
                    date.isNotBlank() && parseExpiryDate(date) == null
                }

                if (invalidDate) {
                    message = "تأكد من كتابة تاريخ الصلاحية بصيغة YYYY-MM-DD"
                    return@Button
                }

                saving = true
                message = ""

                scope.launch {

                    try {

                        database.withTransaction {

                            val invoiceNumber =
                                "PUR-${System.currentTimeMillis()}"

                            val paymentStatus = when {
                                paid >= total -> "مدفوع"
                                paid > 0 -> "مدفوع جزئياً"
                                else -> "غير مدفوع"
                            }

                            val purchase = Purchase(
                                invoiceNumber = invoiceNumber,
                                supplierName = supplierName.trim(),
                                subtotal = subtotal,
                                discount = discount,
                                total = total,
                                paid = paid,
                                remaining = remaining,
                                paymentStatus = paymentStatus,
                                notes = notes
                            )

                            val purchaseId =
                                purchaseDao.insertPurchase(purchase).toInt()

                            val purchaseItems = cart.map { item ->

                                val price =
                                    priceTexts[item.productId]!!.toDouble()

                                PurchaseItem(
                                    purchaseId = purchaseId,
                                    productId = item.productId,
                                    productName = item.productName,
                                    quantity = item.quantity,
                                    price = price,
                                    total = item.quantity * price,
                                    expiryDate = parseExpiryDate(
                                        expiryTexts[item.productId] ?: ""
                                    )
                                )
                            }

                            purchaseDao.insertPurchaseItems(
                                purchaseItems
                            )

                            for (item in purchaseItems)
