package com.makhzooni.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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

            val matchesSearch =
                searchQuery.isBlank() ||
                movement.productName.contains(
                    searchQuery,
                    ignoreCase = true
                ) ||
                movement.reference.contains(
                    searchQuery,
                    ignoreCase = true
                ) ||
                movement.notes.contains(
                    searchQuery,
                    ignoreCase = true
                )

            val matchesFilter =
                selectedFilter == "الكل" ||
                movement.movementType == selectedFilter

            matchesSearch && matchesFilter
        }
    }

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
                    Text("البحث عن منتج")
                },
                placeholder = {
                    Text("اكتب اسم المنتج أو المرجع")
                },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text(
                    text = "تصفية الحركات",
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
                            "زيادة",
                            "نقصان"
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

            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor =
                        MaterialTheme.colorScheme.secondaryContainer
                )
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text("إجمالي الحركات")

                    Text(
                        text = filteredMovements.size.toString(),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredMovements.isEmpty()) {

                Box(
                    modifier = Modifier
                        .fillMaxSize()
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
                    modifier = Modifier.fillMaxSize(),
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

            Text(
                text = "الكمية المتغيرة: ${movement.quantity}"
            )

            Text(
                text = "الكمية السابقة: ${movement.previousQuantity}"
            )

            Text(
                text = "الكمية الجديدة: ${movement.newQuantity}"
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
