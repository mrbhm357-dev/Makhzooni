package com.makhzooni.app.screens

import android.widget.Toast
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

    val totalRemaining = totalPurchases - totalPaid

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("إدارة الموردين")
                },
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
                onValueChange = {
                    search = it
                },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text("البحث عن مورد")
                },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text("عدد الموردين: ${suppliers.size}")

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Text(
                        "ملخص حسابات الموردين",
                        style = MaterialTheme.typography.titleMedium
                    )

                    HorizontalDivider()

                    Text(
                        "إجمالي المشتريات: ${formatMoney(totalPurchases)}"
                    )

                    Text(
                        "إجمالي المدفوع: ${formatMoney(totalPaid)}"
                    )

                    Text(
                        "إجمالي المتبقي: ${formatMoney(totalRemaining)}",
                        color = if (totalRemaining > 0)
                            MaterialTheme.colorScheme.error
                        else
                            MaterialTheme.colorScheme.primary
                    )
                }
            }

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
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {

                                Text(
                                    supplier.name,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text("الشركة: ${supplier.companyName}")
                                Text("الهاتف: ${supplier.phone}")
                                Text("العنوان: ${supplier.address}")

                                HorizontalDivider()

                                Text(
                                    "إجمالي المشتريات: ${
                                        formatMoney(supplier.totalPurchases)
                                    }"
                                )

                                Text(
                                    "المبلغ المدفوع: ${
                                        formatMoney(supplier.totalPaid)
                                    }",
                                    color = MaterialTheme.colorScheme.primary
                                )

                                val remaining =
                                    supplier.totalPurchases - supplier.totalPaid

                                Text(
                                    "المبلغ المتبقي: ${
                                        formatMoney(remaining)
                                    }",
                                    color = if (remaining > 0)
                                        MaterialTheme.colorScheme.error
                                    else
                                        MaterialTheme.colorScheme.primary
                                )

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

    // نافذة إضافة وتعديل المورد

    if (showDialog) {

        SupplierDialog(
            supplier = selectedSupplier,
            onDismiss = {
                showDialog = false
            },
            onSave = { supplier ->

                scope.launch {

                    try {

                        if (selectedSupplier == null) {

                            dao.insert(supplier)

                            Toast.makeText(
                                context,
                                "تمت إضافة المورد بنجاح",
                                Toast.LENGTH_SHORT
                            ).show()

                        } else {

                            dao.update(supplier)

                            Toast.makeText(
                                context,
                                "تم تعديل بيانات المورد",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                    } catch (e: Exception) {

                        Toast.makeText(
                            context,
                            e.message ?: "حدث خطأ أثناء الحفظ",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                showDialog = false
            }
        )
    }

    // تأكيد حذف المورد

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

                            try {

                                val purchaseCount =
                                    dao.getPurchaseCount(supplier.id)

                                if (purchaseCount > 0) {

                                    Toast.makeText(
                                        context,
                                        "لا يمكن حذف المورد لأنه مرتبط بـ $purchaseCount فاتورة مشتريات",
                                        Toast.LENGTH_LONG
                                    ).show()

                                } else {

                                    dao.delete(supplier)

                                    Toast.makeText(
                                        context,
                                        "تم حذف المورد بنجاح",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }

                            } catch (e: Exception) {

                                Toast.makeText(
                                    context,
                                    e.message ?: "تعذر حذف المورد",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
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

// نافذة بيانات المورد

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

    var error by remember(supplier) {
        mutableStateOf("")
    }

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text(
                if (supplier == null)
                    "إضافة مورد"
                else
                    "تعديل المورد"
            )
        },

        text = {

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                    },
                    label = {
                        Text("اسم المورد")
                    },
                    singleLine = true
                )

                OutlinedTextField(
                    value = companyName,
                    onValueChange = {
                        companyName = it
                    },
                    label = {
                        Text("اسم الشركة")
                    },
                    singleLine = true
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it
                    },
                    label = {
                        Text("رقم الهاتف")
                    },
                    singleLine = true
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = {
                        address = it
                    },
                    label = {
                        Text("العنوان")
                    }
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = {
                        notes = it
                    },
                    label = {
                        Text("ملاحظات")
                    }
                )

                if (error.isNotEmpty()) {
                    Text(
                        error,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },

        confirmButton = {
            TextButton(
                onClick = {

                    if (name.isBlank()) {

                        error = "يرجى إدخال اسم المورد"

                    } else {

                        val updatedSupplier = Supplier(
                            id = supplier?.id ?: 0,
                            name = name.trim(),
                            phone = phone.trim(),
                            address = address.trim(),
                            companyName = companyName.trim(),
                            notes = notes.trim(),

                            totalPurchases =
                                supplier?.totalPurchases ?: 0.0,

                            totalPaid =
                                supplier?.totalPaid ?: 0.0,

                            createdAt =
                                supplier?.createdAt
                                    ?: System.currentTimeMillis()
                        )

                        onSave(updatedSupplier)
                    }
                }
            ) {
                Text("حفظ")
            }
        },

        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("إلغاء")
            }
        }
    )
}

// تنسيق المبالغ

private fun formatMoney(value: Double): String {
    return String.format(
        java.util.Locale.US,
        "%.2f",
        value
    )
}
