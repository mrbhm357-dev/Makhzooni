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
    var message by remember { mutableStateOf("") }

    val filteredCustomers = customers.filter {
        it.name.contains(search, ignoreCase = true) ||
        it.phone.contains(search, ignoreCase = true)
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

            if (message.isNotBlank()) {
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.primary
                )
            }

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

                                if (customer.notes.isNotBlank()) {
                                    Text("ملاحظات: ${customer.notes}")
                                }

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

                    try {

                        if (selectedCustomer == null) {
                            dao.insert(customer)
                            message = "تمت إضافة العميل بنجاح"
                        } else {
                            dao.update(customer)
                            message = "تم تعديل بيانات العميل"
                        }

                    } catch (e: Exception) {
                        message = e.message ?: "حدث خطأ أثناء الحفظ"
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

                            try {
                                dao.delete(customer)
                                message = "تم حذف العميل"
                            } catch (e: Exception) {
                                message = e.message ?: "تعذر حذف العميل"
                            }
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
        mutableStateOf(customer?.notes
