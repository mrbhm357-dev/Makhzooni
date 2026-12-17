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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
    val movementDao = database.stockMovementDao()

    val products by productDao.getAllProducts()
        .collectAsState(initial = emptyList())

    val purchases by purchaseDao.getAllPurchases()
        .collectAsState(initial = emptyList())

    val suppliers by supplierDao.getAll()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var supplierName by remember { mutableStateOf("") }

    var selectedSupplier by remember {
        mutableStateOf<Supplier?>(null)
    }

    var showSupplierDialog by remember {
        mutableStateOf(false)
    }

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

    fun formatMoney(value: Double): String {
        return String.format(Locale.US, "%.2f", value)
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
                label = {
                    Text("اسم المورد")
                },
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

                        Text(
                            "سعر الشراء: ${product.purchasePrice}"
                        )

                        Text(
                            "المخزون الحالي: ${product.quantity}"
                        )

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

                        Spacer(modifier = Modifier.width(6.dp))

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

                                    } else {
                                        it
                                    }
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

                        val newPrice =
                            value.toDoubleOrNull()

                        if (newPrice != null && newPrice >= 0) {

                            cart = cart.map {

                                if (it.productId == item.productId) {

                                    it.copy(
                                        price = newPrice,
                                        total = newPrice * it.quantity
                                    )

                                } else {
                                    it
                                }
                            }
                        }
                    },

                    label = {
                        Text("سعر شراء الوحدة")
                    },

                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = expiryTexts[item.productId] ?: "",

                    onValueChange = {
                        expiryTexts[item.productId] = it
                    },

                    label = {
                        Text("تاريخ الصلاحية YYYY-MM-DD")
                    },

                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    "الإجمالي: ${formatMoney(item.quantity * item.price)}"
                )

                TextButton(
                    onClick = {

                        cart = cart.filter {
                            it.productId != item.productId
                        }

                        priceTexts.remove(item.productId)
                        expiryTexts.remove(item.productId)
                    }
                ) {
                    Text(
                        "حذف المنتج",
                        color = MaterialTheme.colorScheme.error
                    )
                }

                HorizontalDivider()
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
            singleLine = true,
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
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = notes,
            onValueChange = {
                notes = it
            },
            label = {
                Text("ملاحظات الفاتورة")
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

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

                    message = "المبلغ المدفوع يجب ألا يتجاوز الإجمالي"

                    return@Button
                }

                if (
                    selectedSupplier == null &&
                    supplierName.isBlank()
                ) {

                    message = "يرجى اختيار مورد أو كتابة اسمه"

                    return@Button
                }

                val invalidPrice = cart.any {
                    it.price < 0 ||
                    priceTexts[it.productId]
                        ?.toDoubleOrNull() == null
                }

                if (invalidPrice) {

                    message = "تحقق من أسعار المنتجات"

                    return@Button
                }

                val invalidExpiry = cart.any { item ->

                    val text =
                        expiryTexts[item.productId] ?: ""

                    text.isNotBlank() &&
                    parseExpiryDate(text) == null
                }

                if (invalidExpiry) {

                    message = "تاريخ الصلاحية يجب أن يكون YYYY-MM-DD"

                    return@Button
                }

                saving = true
                message = ""

                scope.launch {

                    try {

                        database.withTransaction {

                            val finalSupplier =
                                selectedSupplier?.let {
                                    supplierDao.getById(it.id)
                                }

                            val finalSupplierName =
                                finalSupplier?.name
                                    ?: supplierName.trim()

                            val now = System.currentTimeMillis()

                            val invoiceNumber =
                                "PUR-$now"

                            val paymentStatus = when {
                                paid >= total -> "مدفوع"
                                paid > 0 -> "مدفوع جزئياً"
                                else -> "غير مدفوع"
                            }

                            val purchase = Purchase(
                                invoiceNumber = invoiceNumber,
                                supplierId = finalSupplier?.id,
                                supplierName = finalSupplierName,
                                subtotal = subtotal,
                                discount = discount,
                                total = total,
                                paid = paid,
                                remaining = remaining,
                                paymentStatus = paymentStatus,
                                notes = notes.trim()
                            )

                            val purchaseId =
                                purchaseDao.insertPurchase(purchase)

                            val savedItems = cart.map { item ->

                                val expiryDate =
                                    parseExpiryDate(
                                        expiryTexts[item.productId] ?: ""
                                    )

                                item.copy(
                                    id = 0,
                                    purchaseId = purchaseId.toInt(),
                                    total = item.quantity * item.price,
                                    expiryDate = expiryDate
                                )
                            }

                            purchaseDao.insertPurchaseItems(savedItems)

                            // إنشاء دفعات المخزون وتسجيل حركة الزيادة

                            for (item in savedItems) {

                                val product =
                                    productDao.getById(item.productId)
                                        ?: throw IllegalStateException(
                                            "المنتج غير موجود: ${item.productName}"
                                        )

                                val previousQuantity =
                                    product.quantity

                                val newQuantity =
                                    previousQuantity + item.quantity

                                stockBatchDao.insert(
                                    StockBatch(
                                        productId = item.productId,
                                        purchaseId = purchaseId.toInt(),
                                        quantity = item.quantity,
                                        purchasePrice = item.price,
                                        expiryDate = item.expiryDate
                                    )
                                )

                                val updatedProduct = product.copy(
                                    quantity = newQuantity,
                                    purchasePrice = item.price
                                )

                                val movement = StockMovement(
                                    productId = item.productId,
                                    productName = product.name,
                                    movementType = "زيادة",
                                    quantity = item.quantity,
                                    previousQuantity = previousQuantity,
                                    newQuantity = newQuantity,
                                    notes = "إضافة كمية من فاتورة مشتريات",
                                    reference = invoiceNumber,
                                    createdAt = now
                                )

                                movementDao.updateProductWithMovement(
                                    product = updatedProduct,
                                    movement = movement
                                )
                            }

                            // تحديث رصيد المورد المسجل

                            if (finalSupplier != null) {

                                supplierDao.update(
                                    finalSupplier.copy(
                                        totalPurchases =
                                            finalSupplier.totalPurchases + total,

                                        totalPaid =
                                            finalSupplier.totalPaid + paid
                                    )
                                )
                            }
                        }

                        cart = emptyList()
                        paidText = ""
                        discountText = "0"
                        notes = ""
                        supplierName = ""
                        selectedSupplier = null

                        priceTexts.clear()
                        expiryTexts.clear()

                        message =
                            "تم حفظ فاتورة المشتريات وتحديث المخزون وتسجيل حركات الزيادة بنجاح"

                    } catch (e: Exception) {

                        message = "حدث خطأ أثناء حفظ الفاتورة: ${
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
                    "حفظ فاتورة المشتريات"
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            "آخر فواتير المشتريات",
            style = MaterialTheme.typography.titleMedium
        )

        purchases.take(5).forEach { purchase ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {

                Column(
                    modifier = Modifier.padding(12.dp)
                ) {

                    Text("رقم الفاتورة: ${purchase.invoiceNumber}")

                    Text("المورد: ${purchase.supplierName}")

                    Text(
                        "الإجمالي: ${formatMoney(purchase.total)}"
                    )

                    Text(
                        "المدفوع: ${formatMoney(purchase.paid)}"
                    )

                    Text(
                        "المتبقي: ${formatMoney(purchase.remaining)}"
                    )

                    Text("الحالة: ${purchase.paymentStatus}")
                }
            }
        }
    }

    // نافذة اختيار المورد المسجل

    if (showSupplierDialog) {

        AlertDialog(
            onDismissRequest = {
                showSupplierDialog = false
            },

            title = {
                Text("اختيار المورد")
            },

            text = {

                if (suppliers.isEmpty()) {

                    Text("لا يوجد موردون مسجلون")

                } else {

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 400.dp)
                    ) {

                        items(
                            suppliers,
                            key = { it.id }
                        ) { supplier ->

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {

                                        selectedSupplier = supplier
                                        supplierName = ""
                                        showSupplierDialog = false
                                    }
                                    .padding(12.dp)
                            ) {

                                Text(
                                    supplier.name,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text("الهاتف: ${supplier.phone}")

                                Text("الشركة: ${supplier.companyName}")
                            }

                            HorizontalDivider()
                        }
                    }
                }
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        showSupplierDialog = false
                    }
                ) {
                    Text("إغلاق")
                }
            }
        )
    }
}
