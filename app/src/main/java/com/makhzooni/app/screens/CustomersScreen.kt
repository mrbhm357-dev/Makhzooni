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
import com.makhzooni.app.data.Customer
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current

    val dao = remember {
        AppDatabase.getDatabase(context).customerDao()
    }

    val customers by dao.getAll()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var search by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var customerToDelete by remember { mutableStateOf<Customer?>(null) }

    val filteredCustomers = customers.filter {
        it.name.contains(search, true) ||
        it.phone.contains(search, true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إدارة العملاء") },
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
                    selectedCustomer = null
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
                label = { Text("البحث عن عميل") },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text("عدد العملاء: ${customers.size}")

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredCustomers.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("لا يوجد عملاء")
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        filteredCustomers,
                        key = { it.id }
                    ) { customer ->

                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Text(
                                    customer.name,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text("الهاتف: ${customer.phone}")
                                Text("العنوان: ${customer.address}")

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            selectedCustomer = customer
                                            showDialog = true
                                        }
                                    ) {
                                        Text("تعديل")
                                    }

                                    TextButton(
                                        onClick = {
                                            customerToDelete = customer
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
        CustomerDialog(
            customer = selectedCustomer,
            onDismiss = {
                showDialog = false
            },
            onSave = { customer ->

                scope.launch {
                    if (selectedCustomer == null) {
                        dao.insert(customer)
                    } else {
                        dao.update(customer)
                    }
                }

                showDialog = false
            }
        )
    }

    customerToDelete?.let { customer ->

        AlertDialog(
            onDismissRequest = {
                customerToDelete = null
            },
            title = {
                Text("حذف العميل")
            },
            text = {
                Text("هل تريد حذف ${customer.name}؟")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            dao.delete(customer)
                        }
                        customerToDelete = null
                    }
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        customerToDelete = null
                    }
                ) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun CustomerDialog(
    customer: Customer?,
    onDismiss: () -> Unit,
    onSave: (Customer) -> Unit
) {
    var name by remember(customer) {
        mutableStateOf(customer?.name ?: "")
    }

    var phone by remember(customer) {
        mutableStateOf(customer?.phone ?: "")
    }

    var address by remember(customer) {
        mutableStateOf(customer?.address ?: "")
    }

    var notes by remember(customer) {
        mutableStateOf(customer?.notes ?: "")
    }

    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (customer == null) "إضافة عميل" else "تعديل العميل")
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم العميل") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("العنوان") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange =
