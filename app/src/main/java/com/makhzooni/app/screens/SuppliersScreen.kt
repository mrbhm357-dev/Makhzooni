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
    var selectedSupplier by remember { mutableStateOf<Supplier?>(null) }
    var supplierToDelete by remember { mutableStateOf<Supplier?>(null) }

    val filteredSuppliers = suppliers.filter {
        it.name.contains(search, true) ||
        it.phone.contains(search, true) ||
        it.companyName.contains(search, true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إدارة الموردين") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("رجوع")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    selectedSupplier = null
                    showDialog = true
                }
            ) {
                Text("+")
            }
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("البحث عن مورد") },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text("عدد الموردين: ${suppliers.size}")

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredSuppliers.isEmpty()) {

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("لا يوجد موردون")
                }

            } else {

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    items(
                        filteredSuppliers,
                        key = { it.id }
                    ) { supplier ->

                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {

                            Column(
                                modifier = Modifier.padding(14.dp)
                            ) {

                                Text(
                                    supplier.name,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text("الشركة: ${supplier.companyName}")
                                Text("الهاتف: ${supplier.phone}")
                                Text("العنوان: ${supplier.address}")

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {

                                    TextButton(
                                        onClick = {
                                            selectedSupplier = supplier
                                            showDialog = true
                                        }
                                    ) {
                                        Text("تعديل")
                                    }

                                    TextButton(
                                        onClick = {
                                            supplierToDelete = supplier
                                        }
                                    ) {
                                        Text(
                                            "حذف",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {

        SupplierDialog(
            supplier = selectedSupplier,
            onDismiss = {
                showDialog = false
            },
            onSave = { supplier ->

                scope.launch {
                    if (selectedSupplier == null) {
                        dao.insert(supplier)
                    } else {
                        dao.update(supplier)
                    }
                }

                showDialog = false
            }
        )
    }

    supplierToDelete?.let { supplier ->

        AlertDialog(
            onDismissRequest = {
                supplierToDelete = null
            },
            title = {
                Text("حذف المورد")
            },
            text = {
                Text("هل تريد حذف ${supplier.name}؟")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            dao.delete(supplier)
                        }
                        supplierToDelete = null
                    }
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        supplierToDelete = null
                    }
                ) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun SupplierDialog(
    supplier: Supplier?,
    onDismiss: () -> Unit,
    onSave: (Supplier) -> Unit
) {

    var name by remember(supplier) {
        mutableStateOf(supplier?.name ?: "")
    }

    var phone by remember(supplier) {
        mutableStateOf(supplier?.phone ?: "")
    }

    var address by remember(supplier) {
        mutableStateOf(supplier?.address ?: "")
    }

    var companyName by remember(supplier) {
        mutableStateOf(supplier?.companyName ?: "")
    }

    var notes by remember(supplier) {
        mutableStateOf(supplier?.notes ?: "")
    }

    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (supplier == null) "إضافة مورد" else "تعديل المورد")
        },
        text = {

            Column {

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المورد") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = { Text("اسم الشركة") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    singleLine = true
                )
