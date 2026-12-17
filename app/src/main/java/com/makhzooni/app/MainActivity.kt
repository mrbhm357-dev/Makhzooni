package com.makhzooni.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.makhzooni.app.screens.ProductsScreen
import com.makhzooni.app.screens.InventoryScreen
import com.makhzooni.app.screens.InventoryDetailsScreen
import com.makhzooni.app.screens.ReportsScreen
import com.makhzooni.app.screens.BackupScreen
import com.makhzooni.app.screens.ExpiryScreen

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

    var currentScreen by rememberSaveable {
        mutableStateOf("home")
    }

    var currentInventoryId by rememberSaveable {
        mutableStateOf<Int?>(null)
    }

    // زر الرجوع في الهاتف
    BackHandler(
        enabled = currentScreen != "home"
    ) {

        if (currentScreen == "inventory_details") {

            currentScreen = "inventory"
            currentInventoryId = null

        } else {

            currentScreen = "home"
        }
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

                    // الرئيسية
                    "home" -> {

                        HomeScreen(
                            onNavigate = { screen ->
                                currentScreen = screen
                            }
                        )
                    }

                    // إدارة المنتجات
                    "products" -> {

                        ProductsScreen(
                            onBack = {
                                currentScreen = "home"
                            }
                        )
                    }

                    // الجرد السنوي
                    "inventory" -> {

                        InventoryScreen(
                            onOpenInventory = { inventoryId ->

                                currentInventoryId = inventoryId
                                currentScreen = "inventory_details"
                            }
                        )
                    }

                    // تفاصيل الجرد
                    "inventory_details" -> {

                        val inventoryId = currentInventoryId

                        if (inventoryId != null) {

                            InventoryDetailsScreen(
                                inventoryCountId = inventoryId,
                                onBack = {
                                    currentInventoryId = null
                                    currentScreen = "inventory"
                                }
                            )

                        } else {

                            // معالجة حالة فقدان رقم الجرد
                            MissingInventoryScreen(
                                onBack = {
                                    currentScreen = "inventory"
                                }
                            )
                        }
                    }

                    // التقارير
                    "reports" -> {

                        ReportsScreen()
                    }

                    // النسخ الاحتياطي والاستعادة
                    "backup" -> {

                        BackupScreen()
                    }

                    // تواريخ الصلاحية
                    "expiry" -> {

                        ExpiryScreen()
                    }

                    // الشاشة الافتراضية
                    else -> {

                        HomeScreen(
                            onNavigate = { screen ->
                                currentScreen = screen
                            }
                        )
                    }
                }
            }
        }
    }
}

// الشاشة الرئيسية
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

        HomeButton("الجرد السنوي") {
            onNavigate("inventory")
        }

        HomeButton("تواريخ الصلاحية") {
            onNavigate("expiry")
        }

        HomeButton("تقارير الجرد") {
            onNavigate("reports")
        }

        HomeButton("النسخ الاحتياطي والاستعادة") {
            onNavigate("backup")
        }
    }
}

// أزرار الرئيسية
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

// معالجة عدم وجود رقم الجرد
@Composable
fun MissingInventoryScreen(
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
            text = "تعذر فتح تفاصيل الجرد",
            fontSize = 22.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text("يرجى اختيار عملية الجرد مرة أخرى.")

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onBack
        ) {

            Text("العودة إلى قائمة الجرد")
        }
    }
}
