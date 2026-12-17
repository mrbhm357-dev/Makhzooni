package com.makhzooni.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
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

    var currentScreen by remember {
        mutableStateOf("home")
    }

    BackHandler(enabled = currentScreen != "home") {
        currentScreen = "home"
    }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            when (currentScreen) {

                "home" -> HomeScreen(
                    onNavigate = { currentScreen = it }
                )

                "products" -> FeatureScreen(
                    title = "إدارة المنتجات",
                    description = "إضافة المنتجات وتعديلها وحذفها",
                    onBack = { currentScreen = "home" }
                )

                "sales" -> FeatureScreen(
                    title = "المبيعات",
                    description = "إدارة عمليات البيع والفواتير",
                    onBack = { currentScreen = "home" }
                )

                "purchases" -> FeatureScreen(
                    title = "المشتريات",
                    description = "إدارة المشتريات والموردين",
                    onBack = { currentScreen = "home" }
                )

                "reports" -> FeatureScreen(
                    title = "تقارير المخزون",
                    description = "عرض تقارير المنتجات والكميات والصلاحية",
                    onBack = { currentScreen = "home" }
                )
            }
        }
    }
}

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
            fontSize = 32.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "نظام إدارة المخزون والصلاحية",
            fontSize = 18.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { onNavigate("products") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("إدارة المنتجات")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { onNavigate("sales") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("المبيعات")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { onNavigate("purchases") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("المشتريات")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { onNavigate("reports") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("تقارير المخزون")
        }
    }
}

@Composable
fun FeatureScreen(
    title: String,
    description: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = title,
            fontSize = 28.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = description,
            fontSize = 18.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(onClick = onBack) {
            Text("العودة للرئيسية")
        }
    }
}
