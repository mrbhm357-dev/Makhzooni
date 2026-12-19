package com.makhzooni.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import android.content.Context
import com.makhzooni.app.expiry.ExpiryWorkScheduler
import com.makhzooni.app.screens.*
import com.makhzooni.app.security.ActivationGate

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

    val context = androidx.compose.ui.platform.LocalContext.current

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

    val systemDark = isSystemInDarkTheme()

    val darkTheme = when (appearanceMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    MaterialTheme(
        colorScheme = if (darkTheme) {
            darkColorScheme()
        } else {
            lightColorScheme()
        }
    ) {

        ActivationGate {

            MakhzooniNavigation(
                appearanceMode = appearanceMode,
                selectedColor = selectedColor,
                onAppearanceModeChange = { mode ->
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
                }
            )
        }
    }
}

@Composable
private fun MakhzooniNavigation(
    appearanceMode: String,
    selectedColor: String,
    onAppearanceModeChange: (String) -> Unit,
    onColorChange: (String) -> Unit
) {

    var currentScreen by remember {
        mutableStateOf("home")
    }

    var selectedInventoryId by remember {
        mutableIntStateOf(-1)
    }

    var scannedBarcode by remember {
        mutableStateOf<String?>(null)
    }

    BackHandler(
        enabled = currentScreen != "home"
    ) {
        currentScreen = when (currentScreen) {
            "inventory_details" -> "inventory"
            "barcode_scanner" -> "products"
            else -> "home"
        }
    }

    when (currentScreen) {

        "home" -> {
            HomeScreen(
                onNavigate = { destination ->
                    currentScreen = destination
                }
            )
        }

        "products" -> {
            ProductsScreen(
                onBack = {
                    currentScreen = "home"
                },
                initialBarcode = scannedBarcode
            )
        }

        "barcode_scanner" -> {
            BarcodeScannerScreen(
                onBarcodeDetected = { barcode ->
                    scannedBarcode = barcode
                    currentScreen = "products"
                },
                onBack = {
                    currentScreen = "products"
                }
            )
        }

        "inventory" -> {
            InventoryScreen(
                onOpenInventory = { inventoryId ->
                    selectedInventoryId = inventoryId
                    currentScreen = "inventory_details"
                }
            )
        }

        "inventory_details" -> {
            InventoryDetailsScreen(
                inventoryCountId = selectedInventoryId,
                onBack = {
                    currentScreen = "inventory"
                }
            )
        }

        "inventory_comparison" -> {
            InventoryComparisonScreen()
        }

        "stock_movements" -> {
            StockMovementScreen()
        }

        "expiry" -> {
            ExpiryScreen()
        }

        "annual_inventory_report" -> {
            AnnualInventoryReportScreen(
                onBack = {
                    currentScreen = "home"
                },
                onOpenReport = { inventoryId ->
                    selectedInventoryId = inventoryId
                    currentScreen = "inventory_details"
                }
            )
        }

        "backup" -> {
            BackupScreen()
        }

        "business_settings" -> {
            BusinessSettingsScreen(
                onBack = {
                    currentScreen = "home"
                }
            )
        }

        "appearance" -> {
            AppearanceSettingsScreen(
                mode = appearanceMode,
                selectedColor = selectedColor,
                onModeChange = onAppearanceModeChange,
                onColorChange = onColorChange,
                onBack = {
                    currentScreen = "home"
                }
            )
        }

        "reports" -> {
            ReportsScreen()
        }

        else -> {
            currentScreen = "home"
        }
    }
}
