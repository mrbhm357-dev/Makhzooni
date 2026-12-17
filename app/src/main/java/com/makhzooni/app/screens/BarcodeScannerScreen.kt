package com.makhzooni.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BarcodeScannerScreen(
    onBarcodeDetected: (String) -> Unit,
    onBack: () -> Unit
) {
    var barcode by remember {
        mutableStateOf("")
    }

    var errorMessage by remember {
        mutableStateOf("")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        Text(
            text = "قراءة الباركود",
            fontSize = 26.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "أدخل رقم الباركود أو امسحه بالكاميرا بعد تفعيل قارئ الكاميرا."
        )

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = barcode,
            onValueChange = {
                barcode = it
                errorMessage = ""
            },
            label = {
                Text("رقم الباركود")
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val normalized =
                    barcode.trim()

                if (normalized.isEmpty()) {
                    errorMessage = "أدخل رقم الباركود أولاً"
                } else {
                    onBarcodeDetected(normalized)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("تأكيد الباركود")
        }

        if (errorMessage.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("العودة")
        }
    }
}
