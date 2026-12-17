package com.makhzooni.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MakhzooniApp()
        }
    }
}

@Composable
fun MakhzooniApp() {
    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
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
                    fontSize = 32.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "نظام إدارة المخزون والصلاحية",
                    fontSize = 18.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(onClick = {}) {
                    Text("إدارة المنتجات")
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(onClick = {}) {
                    Text("المبيعات")
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(onClick = {}) {
                    Text("المشتريات")
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(onClick = {}) {
                    Text("تقارير المخزون")
                }
            }
        }
    }
}
