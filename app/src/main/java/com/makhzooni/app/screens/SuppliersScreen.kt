package com.makhzooni.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.makhzooni.app.data.AppDatabase
import com.makhzooni.app.data.Supplier
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuppliersScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current

    val dao = remember {
        AppDatabase.getDatabase(context).supplierDao()
    }

    val suppliers by dao.getAll()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var search by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var selectedSupplier by remember {
        mutableStateOf<Supplier?>(null)
    }
    var supplierToDelete by remember {
        mutableStateOf<Supplier?>(null)
    }

    val filteredSuppliers = suppliers.filter {
        it.name.contains(search, true) ||
        it.phone.contains(search, true) ||
        it.companyName.contains(search, true)
    }

    val totalPurchases = suppliers.sumOf {
        it.totalPurchases
    }

    val totalPaid = suppliers.sumOf {
        it.totalPaid
    }

    val totalRemaining =
