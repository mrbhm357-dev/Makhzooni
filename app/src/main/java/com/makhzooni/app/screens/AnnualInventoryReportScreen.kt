package com.makhzooni.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.makhzooni.app.data.AppDatabase
import com.makhzooni.app.data.InventoryCount
import com.makhzooni.app.data.InventoryCountItem

import kotlinx.coroutines.flow.Flow

@Composable
fun AnnualInventoryReportScreen(
    onBack: () -> Unit = {},
    onOpenReport: (Int) -> Unit = {}
) {

    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val inventoryDao = database.inventoryCountDao()

    val inventories by inventoryDao
        .getAllInventoryCounts()
        .collectAsState(initial = emptyList())

    var searchQuery by remember {
        mutableStateOf("")
    }

    val filteredInventories = remember(
        inventories,
        searchQuery
    ) {
        inventories.filter {
            searchQuery.isBlank() ||
                it.name.contains(
                    searchQuery.trim(),
                    ignoreCase = true
                ) ||
                it.year.toString().contains(searchQuery.trim())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            TextButton(
                onClick = onBack
            ) {
                Text("رجوع")
            }

            Spacer(
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "تقارير الجرد السنوي",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(
            modifier = Modifier.height(16.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {

            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text(
                    "ملخص سجلات الجرد",
                    fontWeight = FontWeight.Bold
                )

                Spacer(
                    modifier = Modifier.height(8.dp)
                )

                Text(
                    "إجمالي عمليات الجرد: ${inventories.size}"
                )

                Text(
                    "عدد السنوات المسجلة: ${
                        inventories.map { it.year }.distinct().size
                    }"
                )
            }
        }

        Spacer(
            modifier = Modifier.height(14.dp)
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
            },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("البحث باسم الجرد أو السنة")
            },
            singleLine = true
        )

        Spacer(
            modifier = Modifier.height(16.dp)
        )

        Text(
            text = "تفاصيل التقارير",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(
            modifier = Modifier.height(10.dp)
        )

        when {

            inventories.isEmpty() -> {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {

                    Text("لا توجد تقارير جرد حتى الآن")
                }
            }

            filteredInventories.isEmpty() -> {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {

                    Text("لا توجد نتائج مطابقة")
                }
            }

            else -> {

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    items(
                        items = filteredInventories,
                        key = { it.id }
                    ) { inventory ->

                        AnnualInventoryReportCard(
                            inventory = inventory,
                            inventoryItems = inventoryDao
                                .getItemsByInventoryCount(inventory.id),
                            onOpen = {
                                onOpenReport(inventory.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnualInventoryReportCard(
    inventory: InventoryCount,
    inventoryItems: Flow<List<InventoryCountItem>>,
    onOpen: () -> Unit
) {

    val items by inventoryItems.collectAsState(
        initial = emptyList()
    )

    val totalProducts = items.size

    val countedProducts = items.count {
        it.isCounted
    }

    val remainingProducts =
        totalProducts - countedProducts

    val deficit = items
        .filter { it.isCounted && it.difference < 0 }
        .sumOf { -it.difference }

    val surplus = items
        .filter { it.isCounted && it.difference > 0 }
        .sumOf { it.difference }

    val matchingProducts = items.count {
        it.isCounted && it.difference == 0.0
    }

    val completion = if (totalProducts > 0) {
        countedProducts.toFloat() / totalProducts.toFloat()
    } else {
        0f
    }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Text(
                text = inventory.name,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(
                modifier = Modifier.height(5.dp)
            )

            Text("سنة الجرد: ${inventory.year}")

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            HorizontalDivider()

            Spacer(
                modifier = Modifier.height(10.dp)
            )

            Text("إجمالي المنتجات: $totalProducts")

            Text(
                text = "المنتجات التي تم جردها: $countedProducts",
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "المنتجات المتبقية: $remainingProducts",
                color = MaterialTheme.colorScheme.error
            )

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            Text(
                text = "نسبة اكتمال الجرد: ${
                    String.format("%.1f", completion * 100)
                }%"
            )

            Spacer(
                modifier = Modifier.height(6.dp)
            )

            LinearProgressIndicator(
                progress = { completion },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            HorizontalDivider()

            Spacer(
                modifier = Modifier.height(10.dp)
            )

            Text(
                text = "نتائج الجرد",
                fontWeight = FontWeight.Bold
            )

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            ReportResultRow(
                title = "المنتجات المطابقة",
                value = matchingProducts.toString()
            )

            ReportResultRow(
                title = "إجمالي العجز",
                value = formatReportNumber(deficit)
            )

            ReportResultRow(
                title = "إجمالي الزيادة",
                value = formatReportNumber(surplus)
            )

            if (inventory.notes.isNotBlank()) {

                Spacer(
                    modifier = Modifier.height(8.dp)
                )

                Text(
                    text = "ملاحظات: ${inventory.notes}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            Button(
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth()
            ) {

                Text("فتح التقرير التفصيلي")
            }
        }
    }
}

@Composable
private fun ReportResultRow(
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
            fontWeight = FontWeight.Bold
        )
    }
}

private fun formatReportNumber(
    value: Double
): String {

    return if (value % 1.0 == 0.0) {

        value.toLong().toString()

    } else {

        String.format("%.2f", value)
    }
}
