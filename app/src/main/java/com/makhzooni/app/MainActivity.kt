package com.makhzooni.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.content.Context
import android.content.pm.PackageManager

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

import com.makhzooni.app.data.AppDatabase
import com.makhzooni.app.expiry.ExpiryNotificationHelper
import com.makhzooni.app.expiry.ExpiryWorkScheduler

import com.makhzooni.app.security.ActivationGate

import com.makhzooni.app.screens.HomeScreen
import com.makhzooni.app.screens.ProductsScreen
import com.makhzooni.app.screens.InventoryScreen
import com.makhzooni.app.screens.InventoryDetailsScreen
import com.makhzooni.app.screens.ReportsScreen
import com.makhzooni.app.screens.BackupScreen
import com.makhzooni.app.screens.ExpiryScreen
import com.makhzooni.app.screens.AppearanceSettingsScreen
import com.makhzooni.app.screens.InventoryComparisonScreen
import com.makhzooni.app.screens.StockMovementScreen
import com.makhzooni.app.screens.BarcodeScannerScreen
import com.makhzooni.app.screens.BusinessSettingsScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ActivationGate {
                MakhzooniApp()
            }
        }
    }
}

@Composable
fun MakhzooniApp() {

    val context = LocalContext.current

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                ExpiryNotificationHelper.createNotificationChannel(context)
            }
        }

    LaunchedEffect(Unit) {

        ExpiryNotificationHelper.createNotificationChannel(context)

        ExpiryWorkScheduler.schedule(context)

        if (Build.VERSION.SDK_INT >= 33) {

            val permissionGranted =
                context.checkSelfPermission(
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

            if (!permissionGranted) {
                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    val preferences = remember {
        context.getSharedPreferences(
            "makhzooni_settings",
            Context.MODE_PRIVATE
        )
    }

    var currentScreen by rememberSaveable {
        mutableStateOf("home")
    }

    var currentInventoryId by rememberSaveable {
        mutableStateOf<Int?>(null)
    }

    var scannedBarcode by rememberSaveable {
        mutableStateOf("")
    }

    var appearanceMode by remember {
        mutableStateOf(
            preferences.getString("appearance_mode", "system")
                ?: "system"
        )
    }

    var selectedColor by remember {
        mutableStateOf(
            preferences.getString("selected_color", "blue")
                ?: "blue"
        )
    }

    val systemDark = isSystemInDarkTheme()

    val darkMode = when (appearanceMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    val primaryColor = when (selectedColor) {
        "green" -> Color(0xFF2E7D32)
        "purple" -> Color(0xFF7B1FA2)
        "orange" -> Color(0xFFEF6C00)
        "red" -> Color(0xFFC62828)
        "gray" -> Color(0xFF616161)
        else -> Color(0xFF1976D2)
    }

    val colors = if (darkMode) {
        darkColorScheme(
            primary = primaryColor,
            secondary = primaryColor,
            tertiary = primaryColor
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            secondary = primaryColor,
            tertiary = primaryColor
        )
    }

    BackHandler(
        enabled = currentScreen != "home"
    ) {

        when (currentScreen) {

            "inventory_details" -> {
                currentScreen = "inventory"
                currentInventoryId = null
            }

            "barcode_result" -> {
                currentScreen = "barcode_scanner"
            }

            "products" -> {
                scannedBarcode = ""
                currentScreen = "home"
            }

            else -> {
                currentScreen = "home"
            }
        }
    }

    MaterialTheme(
        colorScheme = colors
    ) {

        CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides
                LayoutDirection.Rtl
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
                            initialBarcode = scannedBarcode.takeIf {
                                it.isNotBlank()
                            },
                            onBack = {
                                scannedBarcode = ""
                                currentScreen = "home"
                            }
                        )
                    }

                    "barcode_scanner" -> {

                        BarcodeScannerScreen(
                            onBarcodeDetected = { code ->
                                scannedBarcode = code.trim()
                                currentScreen = "barcode_result"
                            },
                            onBack = {
                                currentScreen = "home"
                            }
                        )
                    }

                    "barcode_result" -> {

                        BarcodeResultScreen(
                            barcode = scannedBarcode,

                            onScanAgain = {
                                currentScreen = "barcode_scanner"
                            },

                            onOpenProducts = {
                                currentScreen = "products"
                            },

                            onBack = {
                                currentScreen = "home"
                            }
                        )
                    }

                    "inventory" -> {

                        InventoryScreen(
                            onOpenInventory = { inventoryId ->
                                currentInventoryId = inventoryId
                                currentScreen = "inventory_details"
                            }
                        )
                    }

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

                            MissingInventoryScreen(
                                onBack = {
                                    currentScreen = "inventory"
                                }
                            )
                        }
                    }

                    "inventory_comparison" -> {

                        InventoryComparisonScreen()
                    }

                    "stock_movements" -> {

                        StockMovementScreen()
                    }

                    "reports" -> {

                        ReportsScreen()
                    }

                    "backup" -> {

                        BackupScreen()
                    }

                    "expiry" -> {

                        ExpiryScreen()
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

                            onModeChange = { newMode ->

                                appearanceMode = newMode

                                preferences.edit()
                                    .putString(
                                        "appearance_mode",
                                        newMode
                                    )
                                    .apply()
                            },

                            onColorChange = { newColor ->

                                selectedColor = newColor

                                preferences.edit()
                                    .putString(
                                        "selected_color",
                                        newColor
                                    )
                                    .apply()
                            },

                            onBack = {
                                currentScreen = "home"
                            }
                        )
                    }

                    else -> {

                        MissingInventoryScreen(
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
fun BarcodeResultScreen(
    barcode: String,
    onScanAgain: () -> Unit,
    onOpenProducts: () -> Unit,
    onBack: () -> Unit
) {

    val context = LocalContext.current

    var product by remember(barcode) {
        mutableStateOf<com.makhzooni.app.data.Product?>(null)
    }

    var isLoading by remember(barcode) {
        mutableStateOf(true)
    }

    var searchError by remember(barcode) {
        mutableStateOf(false)
    }

    LaunchedEffect(barcode) {

        isLoading = true
        searchError = false
        product = null

        try {

            val database = AppDatabase.getDatabase(context)

            product = database.productDao()
                .getProductByBarcode(barcode.trim())

        } catch (e: Exception) {

            searchError = true

        } finally {

            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = "نتيجة مسح الباركود",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = barcode,
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(24.dp))

        when {

            isLoading -> {

                CircularProgressIndicator()

                Spacer(modifier = Modifier.height(12.dp))

                Text("جاري البحث عن المنتج...")
            }

            searchError -> {

                Text(
                    text = "حدث خطأ أثناء البحث عن المنتج",
                    color = MaterialTheme.colorScheme.error
                )
            }

            product != null -> {

                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {

                        Text(
                            text = "تم العثور على المنتج",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text("اسم المنتج: ${product!!.name}")

                        Text("الباركود: ${product!!.barcode}")

                        Text("الكمية المتوفرة: ${product!!.quantity}")
                    }
                }
            }

            else -> {

                Text(
                    text = "هذا الباركود غير مسجل في المنتجات",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onOpenProducts,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("الانتقال إلى المنتجات")
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onScanAgain,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("مسح باركود آخر")
        }

        Spacer(modifier = Modifier.height(10.dp))

        TextButton(onClick = onBack) {
            Text("رجوع")
        }
    }
}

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
            text = "تعذر فتح الصفحة",
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            text = "يرجى العودة والمحاولة مرة أخرى.",
            modifier = Modifier.padding(top = 12.dp)
        )

        Button(
            onClick = onBack,
            modifier = Modifier.padding(top = 20.dp)
        ) {
            Text("رجوع")
        }
    }
}
