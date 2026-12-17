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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesScreen() {

    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val productDao = database.productDao()
    val saleDao = database.saleDao()
    val stockBatchDao = database.stockBatchDao()
    val customerDao = database.customerDao()
    val movementDao = database.stockMovementDao()

    val products by productDao.getAllProducts()
        .collectAsState(initial = emptyList())

    val sales by saleDao.getAllSales()
        .collectAsState(initial = emptyList())

    val customers by customerDao.getAll()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var customerName by remember { mutableStateOf("") }

    var selectedCustomer by remember {
        mutableStateOf<Customer?>(null)
    }

    var showCustomerDialog by remember {
        mutableStateOf(false)
    }

    var paidText by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("0") }

    var cart by remember {
        mutableStateOf<List<SaleItem>>(emptyList())
    }

    var message by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    val subtotal = cart.sumOf {
        it.total
    }

    val discount = discountText.toDoubleOrNull() ?: 0.0
    val total = (subtotal - discount).coerceAtLeast(0.0)
    val paid = paidText.toDoubleOrNull() ?: 0.0
    val remaining = (total - paid).coerceAtLeast(0.0)

    fun formatMoney(value: Double): String {
        return String.format(Locale.US, "%.2f", value)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            "إنشاء فاتورة بيع",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                showCustomerDialog = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {

            Text(
                selectedCustomer?.let {
                    "العميل: ${it.name}"
                } ?: "اختيار عميل مسجل"
            )
        }

        if (selectedCustomer != null) {

            Text("الهاتف: ${selectedCustomer?.phone}")

            TextButton(
                onClick = {
                    selectedCustomer = null
                    customerName = ""
                }
            ) {
                Text("إلغاء اختيار العميل")
            }

        } else {

            OutlinedTextField(
                value = customerName,
                onValueChange = {
                    customerName = it
                },
                label = {
                    Text("اسم العميل (اختياري)")
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            "اختر المنتجات",
            style = MaterialTheme.typography.titleMedium
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {

            items(
                products,
                key = { it.id }
            ) { product ->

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

                            if (
                                currentQuantity + 1 > product.quantity
                            ) {

                                message =
                                    "الكمية المتوفرة غير كافية: ${product.name}"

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
                            product.name,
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

        Text(
            "المنتجات في الفاتورة",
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

                        Text("الكمية: ${item.quantity}")

                        Text("السعر: ${item.price}")
                    }

                    Text(formatMoney(item.total))

                    TextButton(
                        onClick = {

                            cart = cart.filter {
                                it.productId != item.productId
                            }
                        }
                    ) {

                        Text(
                            "حذف",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = discountText,
            onValueChange = {
                discountText = it
            },
            label = {
                Text("الخصم")
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = paidText,
            onValueChange = {
                paidText = it
            },
            label = {
                Text("المبلغ المدفوع")
            },
            modifier = Modifier.fillMaxWidth()
        )

        Text("الإجمالي قبل الخصم: ${formatMoney(subtotal)}")

        Text("الخصم: ${formatMoney(discount)}")

        Text(
            "الإجمالي النهائي: ${formatMoney(total)}",
            style = MaterialTheme.typography.titleMedium
        )

        Text("المدفوع: ${formatMoney(paid)}")

        Text("المتبقي: ${formatMoney(remaining)}")

        if (message.isNotEmpty()) {

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                message,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {

                if (saving) return@Button

                if (cart.isEmpty()) {

                    message = "أضف منتجاً واحداً على الأقل"

                    return@Button
                }

                if (
                    discountText.toDoubleOrNull() == null ||
                    discount < 0 ||
                    discount > subtotal
                ) {

                    message = "قيمة الخصم غير صحيحة"

                    return@Button
                }

                if (
                    paidText.isNotBlank() &&
                    paidText.toDoubleOrNull() == null
                ) {

                    message = "المبلغ المدفوع غير صحيح"

                    return@Button
                }

                if (paid < 0 || paid > total) {

                    message =
                        "المبلغ المدفوع يجب ألا يتجاوز الإجمالي"

                    return@Button
                }

                if (cart.any {
                    it.quantity <= 0 ||
                    it.price < 0 ||
                    !it.price.isFinite()
                }) {

                    message = "تحقق من كميات وأسعار المنتجات"

                    return@Button
                }

                saving = true
                message = ""

                scope.launch {

                    try {

                        database.withTransaction {

                            val finalCustomer =
                                selectedCustomer?.let {
                                    customerDao.getById(it.id)
                                }

                            val finalCustomerName =
                                finalCustomer?.name
                                    ?: customerName.trim()

                            val currentProducts =
                                mutableMapOf<Int, Product>()

                            for (item in cart) {

                                val product =
                                    productDao.getById(item.productId)
                                        ?: throw IllegalStateException(
                                            "المنتج غير موجود: ${item.productName}"
                                        )

                                if (item.quantity > product.quantity) {

                                    throw IllegalStateException(
                                        "الكمية المتوفرة غير كافية للمنتج: ${product.name}"
                                    )
                                }

                                currentProducts[item.productId] = product
                            }

                            val now = System.currentTimeMillis()

                            val invoiceNumber = "SAL-$now"

                            val paymentStatus = when {
                                paid >= total -> "مدفوع"
                                paid > 0 -> "مدفوع جزئياً"
                                else -> "غير مدفوع"
                            }

                            val sale = Sale(
                                invoiceNumber = invoiceNumber,
                                customerId = finalCustomer?.id,
                                customerName = finalCustomerName,
                                subtotal = subtotal,
                                discount = discount,
                                total = total,
                                paid = paid,
                                remaining = remaining,
                                paymentStatus = paymentStatus
                            )

                            val saleId =
                                saleDao.insertSale(sale)

                            val savedItems = cart.map { item ->

                                item.copy(
                                    id = 0,
                                    saleId = saleId.toInt(),
                                    total = item.quantity * item.price
                                )
                            }

                            saleDao.insertSaleItems(savedItems)

                            // خصم الكميات وتسجيل حركات المخزون

                            for (item in savedItems) {

                                val product =
                                    currentProducts[item.productId]
                                        ?: throw IllegalStateException(
                                            "تعذر العثور على المنتج"
                                        )

                                val previousQuantity =
                                    product.quantity

                                if (
                                    item.quantity <= 0 ||
                                    item.quantity > previousQuantity
                                ) {

                                    throw IllegalStateException(
                                        "الكمية المطلوبة غير متوفرة: ${product.name}"
                                    )
                                }

                                var quantityToConsume =
                                    item.quantity

                                val batches =
                                    stockBatchDao.getBatchesForConsumption(
                                        item.productId
                                    )

                                for (batch in batches) {

                                    if (quantityToConsume <= 0.0) {
                                        break
                                    }

                                    val consumed = minOf(
                                        batch.quantity,
                                        quantityToConsume
                                    )

                                    stockBatchDao.update(
                                        batch.copy(
                                            quantity =
                                                batch.quantity - consumed
                                        )
                                    )

                                    quantityToConsume -= consumed
                                }

                                if (quantityToConsume > 0.000001) {

                                    throw IllegalStateException(
                                        "رصيد دفعات المنتج غير كافٍ: ${product.name}"
                                    )
                                }

                                val newQuantity =
                                    previousQuantity - item.quantity

                                val updatedProduct = product.copy(
                                    quantity = newQuantity
                                )

                                val movement = StockMovement(
                                    productId = item.productId,
                                    productName = product.name,
                                    movementType = "نقصان",
                                    quantity = item.quantity,
                                    previousQuantity = previousQuantity,
                                    newQuantity = newQuantity,
                                    notes = "خصم كمية من فاتورة مبيعات",
                                    reference = invoiceNumber,
                                    createdAt = now
                                )

                                movementDao.updateProductWithMovement(
                                    product = updatedProduct,
                                    movement = movement
                                )
                            }

                            // تحديث رصيد العميل

                            if (finalCustomer != null) {

                                customerDao.update(
                                    finalCustomer.copy(

                                        totalPurchases =
                                            finalCustomer.totalPurchases + total,

                                        totalPaid =
                                            finalCustomer.totalPaid + paid
                                    )
                                )
                            }
                        }

                        cart = emptyList()

                        paidText = ""
                        discountText = "0"

                        customerName = ""
                        selectedCustomer = null

                        message =
                            "تم حفظ فاتورة البيع وخصم المخزون وتسجيل حركات النقصان بنجاح"

                    } catch (e: Exception) {

                        message =
                            "حدث خطأ أثناء حفظ الفاتورة: ${
                                e.message ?: "خطأ غير معروف"
                            }"

                    } finally {

                        saving = false
                    }
                }
            },

            enabled = !saving,
            modifier = Modifier.fillMaxWidth()
        ) {

            Text(
                if (saving)
                    "جارٍ الحفظ..."
                else
                    "حفظ فاتورة البيع"
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            "آخر فواتير المبيعات",
            style = MaterialTheme.typography.titleMedium
        )

        sales.take(5).forEach { sale ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {

                Column(
                    modifier = Modifier.padding(12.dp)
                ) {

                    Text("رقم الفاتورة: ${sale.invoiceNumber}")

                    Text("العميل: ${sale.customerName}")

                    Text("الإجمالي: ${formatMoney(sale.total)}")

                    Text("المدفوع: ${formatMoney(sale.paid)}")

                    Text("المتبقي: ${formatMoney(sale.remaining)}")

                    Text("الحالة: ${sale.paymentStatus}")
                }
            }
        }
    }

    // نافذة اختيار العميل

    if (showCustomerDialog) {

        AlertDialog(
            onDismissRequest = {
                showCustomerDialog = false
            },

            title = {
                Text("اختيار العميل")
            },

            text = {

                if (customers.isEmpty()) {

                    Text("لا يوجد عملاء مسجلون")

                } else {

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 400.dp)
                    ) {

                        items(
                            customers,
                            key = { it.id }
                        ) { customer ->

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {

                                        selectedCustomer = customer
                                        customerName = ""
                                        showCustomerDialog = false
                                    }
                                    .padding(12.dp)
                            ) {

                                Text(
                                    customer.name,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text("الهاتف: ${customer.phone}")
                            }

                            HorizontalDivider()
                        }
                    }
                }
            },

            confirmButton = {

                TextButton(
                    onClick = {
                        showCustomerDialog = false
                    }
                ) {
                    Text("إغلاق")
                }
            }
        )
    }
}
