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
    var notes
