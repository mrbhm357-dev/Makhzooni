package com.makhzooni.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.makhzooni.app.data.AppDatabase
import com.makhzooni.app.data.Product
import com.makhzooni.app.data.StockBatchRepository
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockBatchEntryScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current

    val database = remember {
        AppDatabase.getDatabase(context)
    }

    val repository = remember {
        StockBatchRepository(database)
    }

    val products by database.productDao()
        .getAllProducts()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

    var selectedProduct by remember {
        mutableStateOf<Product?>(null)
    }

    var showProducts by remember {
        mutableStateOf(false)
    }

    var quantity by remember {
        mutableStateOf("")
    }

    var manufacturingDate by remember {
        mutableStateOf("")
    }

    var expiryDate by remember {
        mutableStateOf("")
    }

    var message by remember {
        mutableStateOf<String?>(null)
    }

    var isSaving by remember {
        mutableStateOf(false)
    }

    fun convertDate(value: String): Long? {
        if (value.isBlank()) return null

        return LocalDate.parse(value.trim())
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("إضافة دفعة مخزون")
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("رجوع")
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            OutlinedButton(
                onClick = {
                    showProducts = true
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSaving
            ) {
                Text(
                    selectedProduct?.name ?: "اختر المنتج"
                )
            }

            OutlinedTextField(
                value = quantity,
                onValueChange = {
                    quantity = it
                },
                label = {
                    Text("كمية الدفعة")
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSaving
            )

            OutlinedTextField(
                value = manufacturingDate,
                onValueChange = {
                    manufacturingDate = it
                },
                label = {
                    Text("تاريخ الإنتاج (YYYY-MM-DD)")
                },
                placeholder = {
                    Text("2026-01-15")
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSaving
            )

            OutlinedTextField(
                value = expiryDate,
                onValueChange = {
                    expiryDate = it
                },
                label = {
                    Text("تاريخ انتهاء الصلاحية (YYYY-MM-DD)")
                },
                placeholder = {
                    Text("2027-01-15")
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSaving
            )

            if (isSaving) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = {

                    if (isSaving) return@Button

                    scope.launch {

                        isSaving = true

                        try {

                            val product = selectedProduct
                                ?: throw IllegalArgumentException(
                                    "يرجى اختيار المنتج"
                                )

                            val amount = quantity.toDoubleOrNull()
                                ?: throw IllegalArgumentException(
                                    "أدخل كمية صحيحة"
                                )

                            require(
                                amount.isFinite() && amount > 0.0
                            ) {
                                "يجب أن تكون الكمية أكبر من صفر"
                            }

                            val production = convertDate(
                                manufacturingDate
                            )

                            val expiry = convertDate(
                                expiryDate
                            )

                            require(
                                production == null ||
                                    expiry == null ||
                                    production <= expiry
                            ) {
                                "تاريخ الإنتاج يجب أن يسبق تاريخ الصلاحية"
                            }

                            repository.addBatch(
                                productId = product.id,
                                purchaseId = null,
                                quantity = amount,

                                // حقل قديم محفوظ للتوافق مع قاعدة البيانات.
                                // لا توجد وظيفة شراء في واجهة التطبيق.
                                purchasePrice = 0.0,

                                expiryDate = expiry,
                                manufacturingDate = production
                            )

                            quantity = ""
                            manufacturingDate = ""
                            expiryDate = ""

                            message = "تمت إضافة الدفعة وتحديث كمية المنتج بنجاح."

                        } catch (e: Exception) {

                            message = e.message
                                ?: "حدث خطأ أثناء حفظ الدفعة"

                        } finally {

                            isSaving = false
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (isSaving) {
                        "جارٍ الحفظ..."
                    } else {
                        "حفظ الدفعة"
                    }
                )
            }
        }
    }

    if (showProducts) {

        AlertDialog(
            onDismissRequest = {
                showProducts = false
            },
            title = {
                Text("اختر المنتج")
            },
            text = {
                LazyColumn {

                    items(
                        products,
                        key = { it.id }
                    ) { product ->

                        TextButton(
                            onClick = {
                                selectedProduct = product
                                showProducts = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(product.name)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showProducts = false
                    }
                ) {
                    Text("إغلاق")
                }
            }
        )
    }

    message?.let { result ->

        AlertDialog(
            onDismissRequest = {
                message = null
            },
            title = {
                Text("نتيجة العملية")
            },
            text = {
                Text(result)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        message = null
                    }
                ) {
                    Text("حسناً")
                }
            }
        )
    }
}
