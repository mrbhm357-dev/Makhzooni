package com.makhzooni.app.screens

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

data class InventoryReportData(
val inventory: InventoryCount,
val items: List<InventoryCountItem>
) {
val totalProducts: Int
get() = items.size

val matchingProducts: Int
    get() = items.count { it.difference == 0.0 }

val shortageProducts: Int
    get() = items.count { it.difference < 0.0 }

val surplusProducts: Int
    get() = items.count { it.difference > 0.0 }

val totalShortage: Double
    get() = items.filter { it.difference < 0.0 }
        .sumOf { -it.difference }

val totalSurplus: Double
    get() = items.filter { it.difference > 0.0 }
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
        errorMessage = "تعذر تحميل التقارير: ${e.message}"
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

            items(reports, key = { it.inventory.id }) { report ->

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

                        ReportRow(
                            "إجمالي المنتجات",
                            report.totalProducts.toString()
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

                        Button(
                            onClick = {

                                exportMessage = ""
                                exportingId = report.inventory.id

                                scope.launch {

                                    val file = withContext(Dispatchers.IO) {

                                        val lines = buildList {

                                            add("اسم الجرد: ${report.inventory.name}")
                                            add("السنة: ${report.inventory.year}")
                                            add("")
                                            add("ملخص الجرد")
                                            add("عدد المنتجات: ${report.totalProducts}")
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
                                                add("الكمية المسجلة: ${formatQuantity(item.systemQuantity)}")
                                                add("الكمية الفعلية: ${formatQuantity(item.actualQuantity)}")

                                                val differenceText = when {
                                                    item.difference < 0 ->
                                                        "عجز: ${formatQuantity(-item.difference)}"

                                                    item.difference > 0 ->
                                                        "زيادة: ${formatQuantity(item.difference)}"

                                                    else -> "مطابق"
                                                }

                                                add("النتيجة: $differenceText")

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

                                    exportingId = -1

                                    exportMessage = if (file != null) {
                                        "تم إنشاء PDF بنجاح:\n${file.absolutePath}"
                                    } else {
                                        "تعذر إنشاء ملف PDF"
                                    }
                                }
                            },
                            enabled = exportingId != report.inventory.id,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("تصدير PDF")
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {

                                exportMessage = ""
                                exportingId = report.inventory.id

                                scope.launch {

                                    val file = withContext(Dispatchers.IO) {

                                        val csv = buildString {

                                            append('\uFEFF')

                                            appendLine(
                                                listOf(
                                                    "اسم المنتج",
                                                    "الكمية المسجلة",
                                                    "الكمية الفعلية",
                                                    "الفرق",
                                                    "النتيجة",
                                                    "الملاحظات"
                                                ).joinToString(",")
                                            )

                                            report.items.forEach { item ->

                                                val result = when {
                                                    item.difference < 0 ->
                                                        "عجز"

                                                    item.difference > 0 ->
                                                        "زيادة"

                                                    else -> "مطابق"
                                                }

                                                val columns = listOf(
                                                    item.productName,
                                                    formatQuantity(item.systemQuantity),
                                                    formatQuantity(item.actualQuantity),
                                                    formatQuantity(item.difference),
                                                    result,
                                                    item.notes
                                                )

                                                appendLine(
                                                    columns.joinToString(",") {
                                                        "\"${it.replace("\"", "\"\"")}\""
                                                    }
                                                )
                                            }

                                            appendLine()
                                            appendLine("\"اسم الجرد\",\"${report.inventory.name}\"")
                                            appendLine("\"السنة\",\"${report.inventory.year}\"")
                                            appendLine("\"إجمالي المنتجات\",\"${report.totalProducts}\"")
                                            appendLine("\"المنتجات المطابقة\",\"${report.matchingProducts}\"")
                                            appendLine("\"منتجات العجز\",\"${report.shortageProducts}\"")
                                            appendLine("\"منتجات الزيادة\",\"${report.surplusProducts}\"")
                                            appendLine("\"إجمالي العجز\",\"${formatQuantity(report.totalShortage)}\"")
                                            appendLine("\"إجمالي الزيادة\",\"${formatQuantity(report.totalSurplus)}\"")
                                        }

                                        ExportManager.exportText(
                                            context = context,
                                            fileName = "inventory_${report.inventory.year}_${report.inventory.id}.csv",
                                            content = csv
                                        )
                                    }

                                    exportingId = -1

                                    exportMessage = if (file != null) {
                                        "تم إنشاء ملف Excel بنجاح:\n${file.absolutePath}"
                                    } else {
                                        "تعذر إنشاء ملف Excel"
                                    }
                                }
                            },
                            enabled = exportingId != report.inventory.id,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("تصدير Excel (CSV)")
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

private fun formatQuantity(value: Double): String {

return if (value % 1.0 == 0.0) {
    value.toLong().toString()
} else {
    String.format(
        java.util.Locale.US,
        "%.2f",
        value
    )
}

}
