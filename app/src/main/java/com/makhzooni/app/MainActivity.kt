package com.makhzooni.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = "مخزوني",
            fontSize = 34.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text("نظام الجرد السنوي وإدارة المخزون")

        Spacer(modifier = Modifier.height(25.dp))

        HomeButton("إدارة المنتجات") {
            onNavigate("products")
        }

        HomeButton("قارئ الباركود") {
            onNavigate("barcode_scanner")
        }

        HomeButton("الجرد السنوي") {
            onNavigate("inventory")
        }

        HomeButton("مقارنة الجرد السنوي") {
            onNavigate("inventory_comparison")
        }

        HomeButton("حركة المخزون") {
            onNavigate("stock_movements")
        }

        HomeButton("تواريخ الصلاحية") {
            onNavigate("expiry")
        }

        HomeButton("تقارير الجرد السنوي") {
            onNavigate("annual_inventory_report")
        }

        HomeButton("النسخ الاحتياطي والاستعادة") {
            onNavigate("backup")
        }

        HomeButton("إعدادات المنشأة") {
            onNavigate("business_settings")
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                onNavigate("appearance")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("⚙ إعدادات المظهر والألوان")
        }
    }
}

@Composable
fun HomeButton(
    title: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Text(title)
    }
}
