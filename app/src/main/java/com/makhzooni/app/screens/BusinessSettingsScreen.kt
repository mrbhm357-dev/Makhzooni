package com.makhzooni.app.screens

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BusinessSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val preferences = remember {
        context.getSharedPreferences(
            "makhzooni_business",
            Context.MODE_PRIVATE
        )
    }

    var businessName by remember {
        mutableStateOf(
            preferences.getString("business_name", "") ?: ""
        )
    }

    var phone by remember {
        mutableStateOf(
            preferences.getString("business_phone", "") ?: ""
        )
    }

    var address by remember {
        mutableStateOf(
            preferences.getString("business_address", "") ?: ""
        )
    }

    var taxNumber by remember {
        mutableStateOf(
            preferences.getString("business_tax_number", "") ?: ""
        )
    }

    var savedMessage by remember {
        mutableStateOf("")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        Text(
            text = "بيانات المنشأة",
            fontSize = 26.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = businessName,
            onValueChange = {
                businessName = it
                savedMessage = ""
            },
            label = { Text("اسم المنشأة") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = phone,
            onValueChange = {
                phone = it
                savedMessage = ""
            },
            label = { Text("رقم الهاتف") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = address,
            onValueChange = {
                address = it
                savedMessage = ""
            },
            label = { Text("العنوان") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = taxNumber,
            onValueChange = {
                taxNumber = it
                savedMessage = ""
            },
            label = { Text("الرقم الضريبي (اختياري)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                preferences.edit()
                    .putString("business_name", businessName.trim())
                    .putString("business_phone", phone.trim())
                    .putString("business_address", address.trim())
                    .putString("business_tax_number", taxNumber.trim())
                    .apply()

                savedMessage = "تم حفظ بيانات المنشأة"
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("حفظ البيانات")
        }

        if (savedMessage.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = savedMessage,
                color = MaterialTheme.colorScheme.primary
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
