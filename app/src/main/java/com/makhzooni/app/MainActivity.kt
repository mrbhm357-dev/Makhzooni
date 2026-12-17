package com.makhzooni.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

import com.makhzooni.app.screens.HomeScreen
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

                    "reports" -> {
                        ReportsScreen()
                    }

                    "backup" -> {
                        BackupScreen()
                    }

                    "expiry" -> {
                        ExpiryScreen()
                    }

                    else -> {
                        currentScreen = "home"
                    }
                }
            }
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
            text = "تعذر فتح تفاصيل الجرد",
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            text = "يرجى اختيار عملية الجرد مرة أخرى.",
            modifier = Modifier.padding(top = 12.dp)
        )

        Button(
            onClick = onBack,
            modifier = Modifier.padding(top = 20.dp)
        ) {
            Text("العودة إلى قائمة الجرد")
        }
    }
}
