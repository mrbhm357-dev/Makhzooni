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
import com.makhzooni.app.data.StockMovement
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockMovementScreen() {

    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val movements by database
        .stockMovementDao()
        .getAllMovements()
        .collectAsState(initial = emptyList())

    var searchQuery by remember {
        mutableStateOf("")
    }

    var selectedFilter by remember {
        mutableStateOf("الكل")
    }

    var filterExpanded by remember {
        mutableStateOf(false)
    }

    val filteredMovements = remember(
        movements,
        searchQuery,
        selectedFilter
    ) {
        movements.filter { movement ->

            val query = searchQuery.trim()

            val matchesSearch =
                query.isBlank() ||
                movement.productName.contains(
                    query,
                    ignoreCase = true
                ) ||
                movement.reference.contains(
                    query,
                    ignoreCase = true
                ) ||
                movement.notes.contains(
                    query,
                    ignoreCase = true
                )

            val matchesFilter = when (selectedFilter) {
                "الزيادة" -> movement.movementType == "زيادة"
                "النقصان" -> movement.movementType == "نقصان"
                else -> true
            }

            matchesSearch && matchesFilter
        }
    }

    val increaseCount = movements.count {
        it.movementType == "زيادة"
    }

    val decreaseCount = movements.count {
        it.movementType == "نقصان"
    }

    val increaseQuantity = movements
        .filter { it.movementType == "زيادة" }
        .sumOf { it.quantity }

    val decreaseQuantity = movements
        .filter { it.movementType == "نقصان" }
        .sumOf { it.quantity }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("حركة المخزون")
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(12.dp)
        ) {

            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text("البحث عن حركة")
                },
                placeholder = {
                    Text("اسم المنتج أو المرجع أو الملاحظات")
                },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Text(
                        "ملخص حركات المخزون",
                        style = MaterialTheme.typography.titleMedium
                    )

                    HorizontalDivider()

                    SummaryRow(
                        title = "إجمالي الحركات",
                        value = movements.size.toString()
                    )

                    SummaryRow(
                        title = "عدد حركات الزيادة",
                        value = increaseCount.toString()
                    )

                    SummaryRow(
                        title = "كمية الزيادة",
                        value = formatMovementNumber(increaseQuantity)
                    )

                    SummaryRow(
                        title = "عدد حركات النقصان",
                        value = decreaseCount.toString()
                    )

                    SummaryRow(
                        title = "كمية النقصان",
                        value = formatMovementNumber(decreaseQuantity)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text(
                    "تصفية الحركات",
                    style = MaterialTheme.typography.titleMedium
                )

                Box {

                    OutlinedButton(
                        onClick = {
                            filterExpanded = true
                        }
                    ) {
                        Text(selectedFilter)
                    }

                    DropdownMenu(
                        expanded = filterExpanded,
                        onDismissRequest = {
                            filterExpanded = false
                        }
                    ) {

                        listOf(
                            "الكل",
                            "الزيادة",
                            "النقصان"
                        ).forEach { filter ->

                            DropdownMenuItem(
                                text = {
                                    Text(filter)
                                },
                                onClick = {
                                    selectedFilter = filter
                                    filterExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "النتائج: ${filteredMovements.size}",
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredMovements.isEmpty()) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(16.dp)
                ) {

                    Text(
                        text = if (movements.isEmpty()) {
                            "لا توجد حركات مخزون مسجلة حتى الآن"
                        } else {
                            "لا توجد نتائج مطابقة للبحث أو التصفية"
                        }
                    )
                }

            } else {

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    items(
                        items = filteredMovements,
                        key = { it.id }
                    ) { movement ->

                        StockMovementCard(movement)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    title: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title)

        Text(
            value,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
private fun StockMovementCard(
    movement: StockMovement
) {

    val date = remember(movement.createdAt) {
        SimpleDateFormat(
            "yyyy/MM/dd - hh:mm a",
            Locale.getDefault()
        ).format(Date(movement.createdAt))
    }

    val movementColor = when (movement.movementType) {
        "زيادة" -> MaterialTheme.colorScheme.primary
        "نقصان" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {

        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                text = movement.productName,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "نوع الحركة: ${movement.movementType}",
                color = movementColor,
                style = MaterialTheme.typography.titleSmall
            )

            HorizontalDivider()

            SummaryRow(
                "الكمية المتغيرة",
                formatMovementNumber(movement.quantity)
            )

            SummaryRow(
                "الكمية السابقة",
                formatMovementNumber(movement.previousQuantity)
            )

            SummaryRow(
                "الكمية الجديدة",
                formatMovementNumber(movement.newQuantity)
            )

            if (movement.notes.isNotBlank()) {
                Text("ملاحظات: ${movement.notes}")
            }

            if (movement.reference.isNotBlank()) {
                Text("المرجع: ${movement.reference}")
            }

            HorizontalDivider()

            Text(
                text = "التاريخ: $date",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private fun formatMovementNumber(
    value: Double
): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value)
    }
}
