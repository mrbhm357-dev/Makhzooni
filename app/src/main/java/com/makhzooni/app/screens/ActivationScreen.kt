package com.makhzooni.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.makhzooni.app.security.ActivationManager

@Composable
fun ActivationScreen(
    onActivate: (String) -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val deviceId = remember {
        ActivationManager.getDeviceId(context)
    }

    var licenseCode by remember {
        mutableStateOf("")
    }

    var copied by remember {
        mutableStateOf(false)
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
            text = "أرسل معرّف جهازك إلى الجهة المصدرة للتراخيص للحصول على رمز التفعيل.",
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "معرّف هذا الجهاز",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = deviceId,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            readOnly = true,
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = {
                clipboard.setText(AnnotatedString(deviceId))
                copied = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (copied) "تم نسخ معرّف الجهاز" else "نسخ معرّف الجهاز")
        }

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = licenseCode,
            onValueChange = {
                licenseCode = it
            },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("بيانات الترخيص")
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

        Spacer(modifier = Modifier.height(20.dp))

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
    }
}
