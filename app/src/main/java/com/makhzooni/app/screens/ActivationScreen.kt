package com.makhzooni.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun ActivationScreen(
    onActivate: (String) -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null
) {

    var licenseCode by remember {
        mutableStateOf("")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = "مخزوني",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "تفعيل التطبيق",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "أدخل بيانات الترخيص التي حصلت عليها لتفعيل نسختك من تطبيق مخزوني.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(28.dp))

        OutlinedTextField(
            value = licenseCode,
            onValueChange = {
                licenseCode = it
            },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("رمز أو بيانات التفعيل")
            },
            placeholder = {
                Text("أدخل بيانات الترخيص هنا")
            },
            minLines = 3,
            maxLines = 6,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii
            ),
            enabled = !isLoading
        )

        if (errorMessage != null) {

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                onActivate(licenseCode.trim())
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            enabled = licenseCode.isNotBlank() && !isLoading
        ) {

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text("تفعيل التطبيق")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "يحتاج التفعيل إلى ترخيص صالح صادر لتطبيق مخزوني.",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
    }
}
