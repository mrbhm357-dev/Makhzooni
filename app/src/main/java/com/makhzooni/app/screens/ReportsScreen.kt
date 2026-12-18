package com.makhzooni.app.screens

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makhzooni.app.data.AppDatabase
import com.makhzooni.app.data.InventoryCount
import com.makhzooni.app.data.InventoryCountItem
import com.makhzooni.app.pdf.PdfManager
import com.makhzooni.app.export.ExportManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class InventoryReportData(
    val inventory: InventoryCount,
    val items: List<InventoryCountItem>
) {

    val totalProducts: Int
        get() = items.size

    val countedProducts: List<InventoryCountItem>
        get() = items.filter { it.isCounted }

    val uncountedProducts: List<InventoryCountItem>
        get() = items.filter { !it.isCounted }

    val countedProductsCount: Int
        get() = countedProducts.size

    val uncountedProductsCount: Int
        get() = uncountedProducts.size

    val matchingProducts: Int
        get() = countedProducts.count {
            it.difference == 0.0
        }

    val shortageProducts: Int
        get() = countedProducts.count {
            it.difference < 0.0
        }

    val surplusProducts: Int
        get() = countedProducts.count {
            it.difference > 0.0
        }

    val totalShortage: Double
        get() = countedProducts
            .filter { it.difference < 0.0 }
            .sumOf { -it.difference }

    val totalSurplus: Double
        get() = countedProducts
            .filter { it.difference > 0.0 }
            .sumOf { it.difference }
}

@Composable
fun ReportsScreen() {

    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val inventoryDao = database.inventoryCountDao()

    val inventories by inventoryDao.getAllInventoryCounts()
        .collectAsState(initial = emptyList())

    // قراءة بيانات المنشأة
    val businessPreferences = remember {
        context.getSharedPreferences(
            "makhzooni_business",
            Context.MODE_PRIVATE
        )
    }

    val businessName = remember {
        businessPreferences.getString("business_name", "") ?: ""
    }

    val businessPhone = remember {
        businessPreferences.getString("business_phone", "") ?: ""
    }

    val businessAddress = remember {
        businessPreferences.getString("business_address", "") ?: ""
    }

    val businessTaxNumber = remember {
        businessPreferences.getString("business_tax_number", "") ?: ""
    }

    val scope = rememberCoroutineScope()

    var reports by remember {
        mutableStateOf<List<InventoryReportData>>(emptyList())
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var errorMessage by remember {
        mutableStateOf("")
    }

    var exportMessage by remember {
        mutableStateOf("")
    }

    var exportingId by remember {
        mutableIntStateOf(-1)
    }

    // تحميل تقارير الجرد
    LaunchedEffect(inventories) {

        loading = true
        errorMessage = ""

        try {

            reports = inventories.map { inventory ->

                InventoryReportData(
                    inventory = inventory,
                    items = inventoryDao.getItemsOnce(inventory.id)
                )
            }

        } catch (e: Exception) {

            errorMessage =
                "تعذر تحميل التقارير: ${e.message}"
        }

        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            text = "تقارير الجرد",
            fontSize = 28.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text("ملخص نتائج عمليات الجرد السنوية")

        if (businessName.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text("المنشأة: $businessName")
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (loading) {

            CircularProgressIndicator()

        } else if (errorMessage.isNotBlank()) {

            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error
            )

        } else if (reports.isEmpty()) {

            Text("لا توجد عمليات جرد لعرض تقاريرها")

        } else {

            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {

                items(
                    reports,
                    key = { it.inventory.id }
                ) { report ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {

                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {

                            Text(
                                text = report.inventory.name,
                                style = MaterialTheme.typography.titleLarge
                            )

                            Text("السنة: ${report.inventory.year}")

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp)
                            )

                            Text(
                                "إحصائيات المنتجات",
                                style = MaterialTheme.typography.titleMedium
                            )

                            ReportRow(
                                "إجمالي المنتجات",
                                report.totalProducts.toString()
                            )

                            ReportRow(
                                "المنتجات التي تم عدّها",
                                report.countedProductsCount.toString()
                            )

                            ReportRow(
                                "المنتجات التي لم يتم عدّها",
                                report.uncountedProductsCount.toString()
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp)
                            )

                            Text(
                                "نتائج العد الفعلي",
                                style = MaterialTheme.typography.titleMedium
                            )

                            ReportRow(
                                "المنتجات المطابقة",
                                report.matchingProducts.toString()
                            )

                            ReportRow(
                                "المنتجات التي بها عجز",
                                report.shortageProducts.toString()
                            )

                            ReportRow(
                                "المنتجات التي بها زيادة",
                                report.surplusProducts.toString()
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp)
                            )

                            ReportRow(
                                "إجمالي العجز",
                                formatQuantity(report.totalShortage)
                            )

                            ReportRow(
                                "إجمالي الزيادة",
                                formatQuantity(report.totalSurplus)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // تصدير PDF
                            Button(
                                onClick = {

                                    exportMessage = ""
                                    exportingId = report.inventory.id

                                    scope.launch {

                                        try {

                                            val file = withContext(
                                                Dispatchers.IO
                                            ) {

                                                val lines = buildList {

                                                    add("بيانات المنشأة")

                                                    if (businessName.isNotBlank()) {
                                                        add("اسم المنشأة: $businessName")
                                                    }

                                                    if (businessPhone.isNotBlank()) {
                                                        add("رقم الهاتف: $businessPhone")
                                                    }

                                                    if (businessAddress.isNotBlank()) {
                                                        add("العنوان: $businessAddress")
                                                    }

                                                    if (businessTaxNumber.isNotBlank()) {
                                                        add("الرقم الضريبي: $businessTaxNumber")
                                                    }

                                                    add("")
                                                    add("تقرير الجرد السنوي")
                                                    add("اسم الجرد: ${report.inventory.name}")
                                                    add("السنة: ${report.inventory.year}")
                                                    add("")

                                                    add("ملخص الجرد")
                                                    add("إجمالي المنتجات: ${report.totalProducts}")
                                                    add("المنتجات التي تم عدّها: ${report.countedProductsCount}")
                                                    add("المنتجات التي لم يتم عدّها: ${report.uncountedProductsCount}")
                                                    add("المنتجات المطابقة: ${report.matchingProducts}")
                                                    add("منتجات العجز: ${report.shortageProducts}")
                                                    add("منتجات الزيادة: ${report.surplusProducts}")
                                                    add("إجمالي العجز: ${formatQuantity(report.totalShortage)}")
                                                    add("إجمالي الزيادة: ${formatQuantity(report.totalSurplus)}")

                                                    add("")
                                                    add("تفاصيل المنتجات")
                                                    add("--------------------------------")

                                                    report.items.forEach { item ->

                                                        add("المنتج: ${item.productName}")

                                                        add(
                                                            "الكمية المسجلة: ${
                                                                formatQuantity(item.systemQuantity)
                                                            }"
                                                        )

                                                        if (item.isCounted) {

                                                            add(
                                                                "الكمية الفعلية: ${
                                                                    formatQuantity(item.actualQuantity)
                                                                }"
                                                            )

                                                            val differenceText = when {

                                                                item.difference < 0 ->
                                                                    "عجز: ${formatQuantity(-item.difference)}"

                                                                item.difference > 0 ->
                                                                    "زيادة: ${formatQuantity(item.difference)}"

                                                                else ->
                                                                    "مطابق"
                                                            }

                                                            add("النتيجة: $differenceText")
                                                            add("حالة العد: تم العد")

                                                        } else {

                                                            add("الكمية الفعلية: لم يتم العد")
                                                            add("النتيجة: غير محسوبة")
                                                            add("حالة العد: لم يتم العد")
                                                        }

                                                        if (item.notes.isNotBlank()) {
                                                            add("ملاحظات: ${item.notes}")
                                                        }

                                                        add("--------------------------------")
                                                    }
                                                }

                                                PdfManager.createReport(
                                                    context = context,
                                                    title = "تقرير الجرد السنوي",
                                                    lines = lines
                                                )
                                            }

                                            exportMessage = if (file != null) {

                                                "تم إنشاء PDF بنجاح:\n${file.absolutePath}"

                                            } else {

                                                "تعذر إنشاء ملف PDF"
                                            }

                                        } catch (e: Exception) {

                                            exportMessage =
                                                "حدث خطأ أثناء إنشاء PDF: ${e.message}"

                                        } finally {

                                            exportingId = -1
                                        }
                                    }
                                },
                                enabled = exportingId != report.inventory.id,
                                modifier = Modifier.fillMaxWidth()
                            ) {

                                Text("تصدير PDF")
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // تصدير Excel
                            OutlinedButton(
                                onClick = {

                                    exportMessage = ""
                                    exportingId = report.inventory.id

                                    scope.launch {

                                        try {

                                            val file = withContext(
                                                Dispatchers.IO
                                            ) {

                                                val rows = buildList<List<String>> {

                                                    add(
                                                        listOf(
                                                            "بيانات المنشأة",
                                                            "",
                                                            ""
                                                        )
                                                    )

                                                    if (businessName.isNotBlank()) {
                                                        add(listOf("اسم المنشأة", businessName))
                                                    }

                                                    if (businessPhone.isNotBlank()) {
                                                        add(listOf("رقم الهاتف", businessPhone))
                                                    }

                                                    if (businessAddress.isNotBlank()) {
                                                        add(listOf("العنوان", businessAddress))
                                                    }

                                                    if (businessTaxNumber.isNotBlank()) {
                                                        add(listOf("الرقم الضريبي", businessTaxNumber))
                                                    }

                                                    add(emptyList())

                                                    add(
                                                        listOf(
                                                            "تقرير الجرد السنوي",
                                                            "",
                                                            ""
                                                        )
                                                    )

                                                    add(
                                                        listOf(
                                                            "اسم الجرد",
                                                            report.inventory.name
                                                        )
                                                    )

                                                    add(
                                                        listOf(
                                                            "السنة",
                                                            report.inventory.year.toString()
                                                        )
                                                    )

                                                    add(emptyList())

                                                    add(listOf("ملخص الجرد"))

                                                    add(
                                                        listOf(
                                                            "إجمالي المنتجات",
                                                            report.totalProducts.toString()
                                                        )
                                                    )

                                                    add(
                                                        listOf(
                                                            "المنتجات التي تم عدّها",
                                                            report.countedProductsCount.toString()
                                                        )
                                                    )

                                                    add(
                                                        listOf(
                                                            "المنتجات التي لم يتم عدّها",
                                                            report.uncountedProductsCount.toString()
                                                        )
                                                    )

                                                    add(
                                                        listOf(
                                                            "المنتجات المطابقة",
                                                            report.matchingProducts.toString()
                                                        )
                                                    )

                                                    add(
                                                        listOf(
                                                            "منتجات العجز",
                                                            report.shortageProducts.toString()
                                                        )
                                                    )

                                                    add(
                                                        listOf(
                                                            "منتجات الزيادة",
                                                            report.surplusProducts.toString()
                                                        )
                                                    )

                                                    add(
                                                        listOf(
                                                            "إجمالي العجز",
                                                            formatQuantity(report.totalShortage)
                                                        )
                                                    )

                                                    add(
                                                        listOf(
                                                            "إجمالي الزيادة",
                                                            formatQuantity(report.totalSurplus)
                                                        )
                                                    )

                                                    add(emptyList())

                                                    add(
                                                        listOf(
                                                            "اسم المنتج",
                                                            "الكمية المسجلة",
                                                            "الكمية الفعلية",
                                                            "الفرق",
                                                            "النتيجة",
                                                            "حالة العد",
                                                            "الملاحظات"
                                                        )
                                                    )

                                                    report.items.forEach { item ->

                                                        val actualQuantity: String
                                                        val difference: String
                                                        val result: String
                                                        val countStatus: String

                                                        if (item.isCounted) {

                                                            actualQuantity =
                                                                formatQuantity(item.actualQuantity)

                                                            difference =
                                                                formatQuantity(item.difference)

                                                            result = when {

                                                                item.difference < 0 ->
                                                                    "عجز"

                                                                item.difference > 0 ->
                                                                    "زيادة"

                                                                else ->
                                                                    "مطابق"
                                                            }

                                                            countStatus = "تم العد"

                                                        } else {

                                                            actualQuantity = "لم يتم العد"
                                                            difference = ""
                                                            result = "غير محسوب"
                                                            countStatus = "لم يتم العد"
                                                        }

                                                        add(
                                                            listOf(
                                                                item.productName,
                                                                formatQuantity(item.systemQuantity),
                                                                actualQuantity,
                                                                difference,
                                                                result,
                                                                countStatus,
                                                                item.notes
                                                            )
                                                        )
                                                    }
                                                }

                                                ExportManager.exportExcel(
                                                    context = context,
                                                    fileName = "inventory_${report.inventory.year}_${report.inventory.id}.xlsx",
                                                    rows = rows
                                                )
                                            }

                                            exportMessage = if (file != null) {

                                                "تم إنشاء ملف Excel بنجاح:\n${file.absolutePath}"

                                            } else {

                                                "تعذر إنشاء ملف Excel"
                                            }

                                        } catch (e: Exception) {

                                            exportMessage =
                                                "حدث خطأ أثناء إنشاء Excel: ${e.message}"

                                        } finally {

                                            exportingId = -1
                                        }
                                    }
                                },
                                enabled = exportingId != report.inventory.id,
                                modifier = Modifier.fillMaxWidth()
                            ) {

                                Text("تصدير Excel (XLSX)")
                            }

                            if (exportMessage.isNotBlank()) {

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = exportMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// صف بيانات التقرير
@Composable
private fun ReportRow(
    title: String,
    value: String
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {

        Text(title)

        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

// تنسيق الكميات
private fun formatQuantity(value: Double): String {

    return if (value % 1.0 == 0.0) {

        value.toLong().toString()

    } else {

        String.format(
            Locale.US,
            "%.2f",
            value
        )
    }
}
