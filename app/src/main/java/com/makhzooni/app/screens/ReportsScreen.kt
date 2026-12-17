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
import kotlinx.coroutines.launch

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

var reports by remember {
    mutableStateOf<List<InventoryReportData>>(emptyList())
}

var loading by remember {
    mutableStateOf(true)
}

var errorMessage by remember {
    mutableStateOf("")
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
String.format(java.util.Locale.getDefault(), "%.2f", value)
}
}
