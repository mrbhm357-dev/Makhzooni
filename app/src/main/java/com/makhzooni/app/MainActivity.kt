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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makhzooni.app.screens.ProductsScreen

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

                    "home" -> {
                        HomeScreen(
                            onNavigate = { screen ->
                                currentScreen = screen
                            }
                        )
                    }

                    "products" -> {
                        ProductsScreen(
                            onBack = {
                                currentScreen = "home"
                            }
                        )
                    }

                    "sales" -> {
                        FeatureScreen(
                            title = "المبيعات",
                            onBack = {
                                currentScreen = "home"
                            }
                        )
                    }

                    "purchases" -> {
                        FeatureScreen(
                            title = "المشتريات",
                            onBack = {
                                currentScreen = "home"
                            }
                        )
                    }

                    "reports" -> {
                        FeatureScreen(
                            title = "تقارير المخزون",
                            onBack = {
                                currentScreen = "home"
                            }
                        )
                    }
                }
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
            fontSize = 34.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "نظام إدارة المخزون والصلاحية",
            fontSize = 18.sp
        )

        Spacer(modifier = Modifier.height(30.dp))

        HomeButton("إدارة المنتجات") {
            onNavigate("products")
        }

        HomeButton("المبيعات") {
            onNavigate("sales")
        }

        HomeButton("المشتريات") {
            onNavigate("purchases")
        }

        HomeButton("تقارير المخزون") {
            onNavigate("reports")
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
            .padding(vertical = 6.dp)
            .height(52.dp)
    ) {

        Text(
            text = title,
            fontSize = 17.sp
        )
    }
}

@Composable
fun FeatureScreen(
    title: String,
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
            fontSize = 26.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text("سيتم تطوير هذا القسم في المراحل القادمة.")

        Spacer(modifier = Modifier.height(20.dp))

        Button(onClick = onBack) {
            Text("العودة للرئيسية")
        }
    }
}
