package com.makhzooni.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makhzooni.app.screens.ProductsScreen
import com.makhzooni.app.screens.CustomersScreen
import com.makhzooni.app.screens.SuppliersScreen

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

        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl
        ) {

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {

                when (currentScreen) {

                    "home" -> HomeScreen(
                        onNavigate = { currentScreen = it }
                    )

                    "products" -> ProductsScreen(
                        onBack = { currentScreen = "home" }
                    )

                    "customers" -> CustomersScreen(
                        onBack = { currentScreen = "home" }
                    )

                    "suppliers" -> SuppliersScreen(
                        onBack = { currentScreen = "home" }
                    )

                    "sales" -> FeatureScreen(
                        title = "المبيعات",
                        onBack = { currentScreen = "home" }
                    )

                    "purchases" -> FeatureScreen(
                        title = "المشتريات",
                        onBack = { currentScreen = "home" }
                    )

                    "reports" -> FeatureScreen(
                        title = "التقارير",
                        onBack = { currentScreen = "home" }
                    )
                }
            }
        }
    }
}

@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {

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

        Text("نظام إدارة المخزون والصلاحية")

        Spacer(modifier = Modifier.height(25.dp))

        HomeButton("إدارة المنتجات") {
            onNavigate("products")
        }

        HomeButton("إدارة العملاء") {
            onNavigate("customers")
        }

        HomeButton("
