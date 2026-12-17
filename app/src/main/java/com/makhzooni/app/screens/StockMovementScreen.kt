package com.makhzooni.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.room.Room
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("حركة المخزون")
                }
            )
        }
    ) { padding ->

        if (movements.isEmpty()) {

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            ) {
                Text("لا توجد حركات مخزون مسجلة حتى الآن")
            }

        } else {

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                items(
                    items = movements,
                    key = { it.id }
                ) { movement ->

                    StockMovementCard(movement)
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

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {

            Text(
                text = movement.productName,
                style = MaterialTheme.typography.titleMedium
            )

            Text("نوع الحركة: ${movement.movementType}")

            Text("الكمية المتغيرة: ${movement.quantity}")

            Text("الكمية السابقة: ${movement.previousQuantity}")

            Text("الكمية الجديدة: ${movement.newQuantity}")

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
