package com.makhzooni.app

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

import com.makhzooni.app.expiry.ExpiryWorkScheduler
import com.makhzooni.app.security.ActivationGate
import com.makhzooni.app.screens.*

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ExpiryWorkScheduler.schedule(applicationContext)

        setContent {
            MakhzooniApp()
        }
    }
}

@Composable
fun MakhzooniApp() {

    val context = LocalContext.current

    var currentScreen by remember {
        mutableStateOf("home")
    }

    var selectedInventoryId by remember {
        mutableIntStateOf(-1)
    }

    var initialBarcode by remember {
        mutableStateOf<String?>(null)
    }

    val preferences = remember {
        context.getSharedPreferences(
            "makhzooni_appearance",
            Context.MODE_PRIVATE
        )
    }

    var appearanceMode by remember {
        mutableStateOf(
            preferences.getString("mode", "system") ?: "system"
        )
    }

    var selectedColor by remember {
        mutableStateOf(
            preferences.getString("color", "blue") ?: "blue"
        )
    }

    val darkMode = when (appearanceMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    val primaryColor = when (selectedColor) {
        "green" -> Color(0xFF2E7D32)
        "purple" -> Color(0xFF7B1FA2)
        "orange" -> Color(0xFFEF6C00)
        "red" -> Color(0xFFC62828)
        "gray" -> Color(0xFF616161)
        else -> Color(0xFF1976D2)
    }

    val colorScheme = if (darkMode) {
        darkColorScheme(
            primary = primaryColor
        )
    } else {
        lightColorScheme(
            primary = primaryColor
        )
    }

    MaterialTheme(
        colorScheme = colorScheme
    ) {

        ActivationGate {

            BackHandler(
                enabled = currentScreen != "home"
            ) {
                currentScreen = when (currentScreen) {

                    "inventory_details" -> "inventory"

                    "barcode_scanner" -> "products"

                    "annual_report_details" ->
                        "annual_inventory_report"

                    else -> "home"
                }
            }

            when (currentScreen) {

                // الصفحة الرئيسية
                "home" -> {

                    HomeScreen(
                        onNavigate = { destination ->
                            currentScreen = destination
                        }
                    )
                }

                // إدارة المنتجات
                "products" -> {

                    ProductsScreen(
                        onBack = {
                            currentScreen = "home"
                        },
                        initialBarcode = initialBarcode
                    )

                    LaunchedEffect(Unit) {
                        initialBarcode = null
                    }
                }

                // قارئ الباركود
                "barcode_scanner" -> {

                    BarcodeScannerScreen(
                        onBarcodeDetected = { barcode ->

                            initialBarcode = barcode

                            currentScreen = "products"
                        },
                        onBack = {
                            currentScreen = "products"
                        }
                    )
                }

                // الجرد السنوي
                "inventory" -> {

                    InventoryScreen(
                        onOpenInventory = { id ->

                            selectedInventoryId = id

                            currentScreen = "inventory_details"
                        }
                    )
                }

                // تفاصيل الجرد
                "inventory_details" -> {

                    InventoryDetailsScreen(
                        inventoryCountId = selectedInventoryId,
                        onBack = {
                            currentScreen = "inventory"
                        }
                    )
                }

                // مقارنة الجرد
                "inventory_comparison" -> {

                    InventoryComparisonScreen()
                }

                // حركة المخزون
                "stock_movements" -> {

                    StockMovementScreen()
                }

                // تواريخ الصلاحية
                "expiry" -> {

                    ExpiryScreen()
                }

                // تقارير الجرد السنوي
                "annual_inventory_report" -> {

                    AnnualInventoryReportScreen(
                        onBack = {
                            currentScreen = "home"
                        },
                        onOpenReport = { id ->

                            selectedInventoryId = id

                            currentScreen = "annual_report_details"
                        }
                    )
                }

                // تفاصيل تقرير الجرد
                "annual_report_details" -> {

                    InventoryDetailsScreen(
                        inventoryCountId = selectedInventoryId,
                        onBack = {
                            currentScreen = "annual_inventory_report"
                        }
                    )
                }

                // النسخ الاحتياطي
                "backup" -> {

                    BackupScreen()
                }

                // إعدادات المنشأة
                "business_settings" -> {

                    BusinessSettingsScreen(
                        onBack = {
                            currentScreen = "home"
                        }
                    )
                }

                // إعدادات المظهر
                "appearance" -> {

                    AppearanceSettingsScreen(
                        mode = appearanceMode,
                        selectedColor = selectedColor,

                        onModeChange = { mode ->

                            appearanceMode = mode

                            preferences.edit()
                                .putString("mode", mode)
                                .apply()
                        },

                        onColorChange = { color ->

                            selectedColor = color

                            preferences.edit()
                                .putString("color", color)
                                .apply()
                        },

                        onBack = {
                            currentScreen = "home"
                        }
                    )
                }

                // التقارير
                "reports" -> {

                    ReportsScreen()
                }

                // الشاشة الافتراضية
                else -> {

                    HomeScreen(
                        onNavigate = { destination ->
                            currentScreen = destination
                        }
                    )
                }
            }
        }
    }
}
