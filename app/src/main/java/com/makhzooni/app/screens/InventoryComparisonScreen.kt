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
import com.makhzooni.app.data.InventoryCountItem
import kotlinx.coroutines.launch
import java.util.Locale

private data class ComparisonResult(
    val productName: String,
    val oldQuantity: Double,
    val newQuantity: Double,
    val difference: Double,
    val status: String
)

@Composable
fun InventoryComparisonScreen() {
    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val inventoryDao = database.inventoryCountDao()

    val inventories by inventoryDao
        .getAllInventoryCounts()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var oldInventoryId by remember { mutableIntStateOf(-1) }
    var newInventoryId by remember { mutableIntStateOf(-1) }

    var oldExpanded by remember { mutableStateOf(false) }
    var newExpanded by remember { mutableStateOf(false) }

    var results by remember {
        mutableStateOf<List<ComparisonResult>>(emptyList())
    }

    var uncountedCount by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var compared by remember { mutableStateOf(false) }

    val oldInventory = inventories.find { it.id == oldInventoryId }
    val newInventory = inventories.find { it.id == newInventoryId }

    val increased = results.count { it.status == "زيادة" }
    val decreased = results.count { it.status == "نقص" }
    val unchanged = results.count { it.status == "ثابت" }
    val added = results.count { it.status == "جديد" }
    val removed = results.count { it.status == "اختفى" }

    val totalOld = results.sumOf { it.oldQuantity }
    val totalNew = results.sumOf { it.newQuantity }
    val totalDifference = totalNew - totalOld

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "مقارنة الجرد السنوي",
            fontSize = 26.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text("قارن الكميات الفعلية بين عمليتي جرد مختلفتين")

        Spacer(modifier = Modifier.height(20.dp))

        Text("الجرد القديم")

        Box {
            OutlinedButton(
                onClick = { oldExpanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    oldInventory?.let {
                        "${it.name} - ${it.year}"
                    } ?: "اختر الجرد القديم"
                )
            }

            DropdownMenu(
                expanded = oldExpanded,
                onDismissRequest = { oldExpanded = false }
            ) {
                inventories.forEach { inventory ->
                    DropdownMenuItem(
                        text = {
                            Text("${inventory.name} - ${inventory.year}")
                        },
                        onClick = {
                            oldInventoryId = inventory.id
                            oldExpanded = false
                            compared = false
                            results = emptyList()
                            message = ""
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text("الجرد الجديد")

        Box {
            OutlinedButton(
                onClick = { newExpanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    newInventory?.let {
                        "${it.name} - ${it.year}"
                    } ?: "اختر الجرد الجديد"
                )
            }

            DropdownMenu(
                expanded = newExpanded,
                onDismissRequest = { newExpanded = false }
            ) {
                inventories.forEach { inventory ->
                    DropdownMenuItem(
                        text = {
                            Text("${inventory.name} - ${inventory.year}")
                        },
                        onClick = {
                            newInventoryId = inventory.id
                            newExpanded = false
                            compared = false
                            results = emptyList()
                            message = ""
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (oldInventoryId == -1 || newInventoryId == -1) {
                    message = "اختر عمليتي الجرد أولاً"
                    return@Button
                }

                if (oldInventoryId == newInventoryId) {
                    message = "اختر عمليتي جرد مختلفتين"
                    return@Button
                }

                loading = true
                compared = false
                message = ""

                scope.launch {
                    try {
                        val oldItems =
                            inventoryDao.getItemsOnce(oldInventoryId)

                        val newItems =
                            inventoryDao.getItemsOnce(newInventoryId)

                        val comparison = compareInventories(
                            oldItems,
                            newItems
                        )

                        results = comparison.first
                        uncountedCount = comparison.second
                        compared = true

                        message = if (results.isEmpty()) {
                            "لا توجد منتجات مكتملة العد للمقارنة"
                        } else {
                            "تمت المقارنة بنجاح"
                        }
                    } catch (e: Exception) {
                        message = "تعذرت المقارنة: ${e.message}"
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (loading) "جارٍ إجراء المقارنة..."
                else "مقارنة الجرد"
            )
        }

        if (message.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (compared) {
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        "ملخص المقارنة",
                        style = MaterialTheme.typography.titleLarge
                    )

                    ComparisonRow("المنتجات التي زادت", increased)
                    ComparisonRow("المنتجات التي نقصت", decreased)
                    ComparisonRow("المنتجات الثابتة", unchanged)
                    ComparisonRow("المنتجات الجديدة", added)
                    ComparisonRow("المنتجات المختفية", removed)
                    ComparisonRow("منتجات لم يكتمل عدّها", uncountedCount)

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Text("إجمالي الكمية القديمة: ${formatComparisonQuantity(totalOld)}")
                    Text("إجمالي الكمية الجديدة: ${formatComparisonQuantity(totalNew)}")

                    Text(
                        "صافي الفرق: ${formatComparisonQuantity(totalDifference)}",
                        color = when {
                            totalDifference < 0 ->
                                MaterialTheme.colorScheme.error
                            totalDifference > 0 ->
                                MaterialTheme.colorScheme.primary
                            else ->
                                MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "تفاصيل المقارنة",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (results.isEmpty()) {
                Text("لا توجد نتائج لعرضها")
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(
                        items = results,
                        key = {
                            "${it.productName}_${it.status}"
                        }
                    ) { result ->
                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    result.productName,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text(
                                    "الكمية القديمة: ${
                                        formatComparisonQuantity(result.oldQuantity)
                                    }"
                                )

                                Text(
                                    "الكمية الجديدة: ${
                                        formatComparisonQuantity(result.newQuantity)
                                    }"
                                )

                                Text(
                                    "الفرق: ${
                                        formatComparisonQuantity(result.difference)
                                    }"
                                )

                                Text(
                                    "النتيجة: ${result.status}",
                                    color = when (result.status) {
                                        "نقص", "اختفى" ->
                                            MaterialTheme.colorScheme.error
                                        "زيادة", "جديد" ->
                                            MaterialTheme.colorScheme.primary
                                        else ->
                                            MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun compareInventories(
    oldItems: List<InventoryCountItem>,
    newItems: List<InventoryCountItem>
): Pair<List<ComparisonResult>, Int> {

    val oldMap = oldItems.associateBy { it.productId }
    val newMap = newItems.associateBy { it.productId }

    val results = mutableListOf<ComparisonResult>()

    var uncounted = 0

    oldMap.forEach { (productId, oldItem) ->
        val newItem = newMap[productId]

        if (newItem != null) {
            if (!oldItem.isCounted || !newItem.isCounted) {
                uncounted++
                return@forEach
            }

            val difference =
                newItem.actualQuantity - oldItem.actualQuantity

            val status = when {
                difference > 0 -> "زيادة"
                difference < 0 -> "نقص"
                else -> "ثابت"
            }

            results.add(
                ComparisonResult(
                    productName = newItem.productName,
                    oldQuantity = oldItem.actualQuantity,
                    newQuantity = newItem.actualQuantity,
                    difference = difference,
                    status = status
                )
            )
        } else if (oldItem.isCounted) {
            results.add(
                ComparisonResult(
                    productName = oldItem.productName,
                    oldQuantity = oldItem.actualQuantity,
                    newQuantity = 0.0,
                    difference = -oldItem.actualQuantity,
                    status = "اختفى"
                )
            )
        }
    }

    newMap.forEach { (productId, newItem) ->
        if (productId !in oldMap) {
            if (newItem.isCounted) {
                results.add(
                    ComparisonResult(
                        productName = newItem.productName,
                        oldQuantity = 0.0,
                        newQuantity = newItem.actualQuantity,
                        difference = newItem.actualQuantity,
                        status = "جديد"
                    )
                )
            } else {
                uncounted++
            }
        }
    }

    return Pair(
        results.sortedBy { it.productName },
        uncounted
    )
}

@Composable
private fun ComparisonRow(
    title: String,
    value: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title)
        Text(
            value.toString(),
            style = MaterialTheme.typography.titleMedium
        )
    }
}

private fun formatComparisonQuantity(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value)
    }
}
