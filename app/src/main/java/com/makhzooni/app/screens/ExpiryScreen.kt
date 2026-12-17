package com.makhzooni.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.makhzooni.app.data.AppDatabase
import com.makhzooni.app.data.StockBatch
import com.makhzooni.app.data.Product
import com.makhzooni.app.expiry.ExpiryManager
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpiryScreen() {

    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val batches by database.stockBatchDao()
        .getAllBatches()
        .collectAsState(initial = emptyList())

    val products by database.productDao()
        .getAllProducts()
        .collectAsState(initial = emptyList())

    var selectedFilter by remember {
        mutableStateOf("الكل")
    }

    val productMap = remember(products) {
        products.associateBy { it.id }
    }

    val today = LocalDate.now()

    val filteredBatches = remember(
        batches,
        selectedFilter,
        today
    ) {

        val sorted = ExpiryManager.sortByNearestExpiry(batches)

        sorted.filter { batch ->

            val expiry = batch.expiryDate

            when (selectedFilter) {

                "منتهية" -> {
                    expiry != null &&
                    ExpiryManager.isExpired(expiry)
                }

                "قريبة" -> {
                    expiry != null &&
                    ExpiryManager.needsWarning(expiry) &&
                    !ExpiryManager.isExpired(expiry)
                }

                "بدون تاريخ" -> {
                    expiry == null
                }

                else -> true
            }
        }
    }

    val expiredCount = batches.count {
        it.expiryDate != null &&
        ExpiryManager.isExpired(it.expiryDate)
    }

    val nearExpiryCount = batches.count {
        it.expiryDate != null &&
        ExpiryManager.needsWarning(it.expiryDate) &&
        !ExpiryManager.isExpired(it.expiryDate)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("متابعة تواريخ الصلاحية")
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

            // ملخص الصلاحية
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                SummaryCard(
                    title = "إجمالي الدفعات",
                    count = batches.size,
                    modifier = Modifier.weight(1f)
                )

                SummaryCard(
                    title = "منتهية",
                    count = expiredCount,
                    modifier = Modifier.weight(1f)
                )

                SummaryCard(
                    title = "قريبة",
                    count = nearExpiryCount,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "تصفية الدفعات",
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {

                listOf(
                    "الكل",
                    "منتهية",
                    "قريبة",
                    "بدون تاريخ"
                ).forEach { filter ->

                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = {
                            selectedFilter = filter
                        },
                        label = {
                            Text(filter)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredBatches.isEmpty()) {

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {

                    Text("لا توجد دفعات في هذا التصنيف")
                }

            } else {

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    items(
                        items = filteredBatches,
                        key = { it.id }
                    ) { batch ->

                        ExpiryBatchCard(
                            batch = batch,
                            product = productMap[batch.productId]
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryCard(
    title: String,
    count: Int,
    modifier: Modifier = Modifier
) {

    Card(
        modifier = modifier
    ) {

        Column(
            modifier = Modifier
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ExpiryBatchCard(
    batch: StockBatch,
    product: Product?
) {

    val expiryDate = batch.expiryDate

    val status: String
    val remainingDays: Long?

    if (expiryDate == null) {

        status = "لا يوجد تاريخ صلاحية"
        remainingDays = null

    } else {

        remainingDays = ExpiryManager.getDaysRemaining(expiryDate)

        status = when {

            ExpiryManager.isExpired(expiryDate) ->
                "منتهية الصلاحية"

            ExpiryManager.expiresToday(expiryDate) ->
                "تنتهي اليوم"

            ExpiryManager.needsWarning(expiryDate) ->
                "قريبة الانتهاء"

            else ->
                "صالحة"
        }
    }

    val statusColor = when (status) {

        "منتهية الصلاحية" ->
            MaterialTheme.colorScheme.error

        "تنتهي اليوم" ->
            MaterialTheme.colorScheme.error

        "قريبة الانتهاء" ->
            MaterialTheme.colorScheme.tertiary

        else ->
            MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(14.dp)
        ) {

            Text(
                text = product?.name ?: "منتج محذوف أو غير معروف",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text("رقم الدفعة: ${batch.id}")

            Text("الكمية المتبقية: ${batch.quantity}")

            if (expiryDate != null) {

                val date = Instant.ofEpochMilli(expiryDate)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()

                Text("تاريخ الانتهاء: $date")

                Text(
                    text = when {
                        remainingDays!! < 0 ->
                            "انتهت منذ ${-remainingDays} يوم"

                        remainingDays == 0L ->
                            "تنتهي اليوم"

                        else ->
                            "متبقي $remainingDays يوم"
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = status,
                color = statusColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
