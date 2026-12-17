package com.makhzooni.app.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun AppearanceSettingsScreen(
    mode: String,
    selectedColor: String,
    onModeChange: (String) -> Unit,
    onColorChange: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = listOf(
        "blue" to ("أزرق" to Color(0xFF1976D2)),
        "green" to ("أخضر" to Color(0xFF2E7D32)),
        "purple" to ("بنفسجي" to Color(0xFF7B1FA2)),
        "orange" to ("برتقالي" to Color(0xFFEF6C00)),
        "red" to ("أحمر" to Color(0xFFC62828)),
        "gray" to ("رمادي" to Color(0xFF616161))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        TextButton(onClick = onBack) {
            Text("رجوع")
        }

        Text(
            text = "إعدادات المظهر",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "وضع العرض",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(8.dp))

        val modes = listOf(
            "light" to "الوضع النهاري ☀️",
            "dark" to "الوضع الليلي 🌙",
            "system" to "تلقائي حسب الهاتف 🔄"
        )

        modes.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        onModeChange(item.first)
                    }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = mode == item.first,
                    onClick = {
                        onModeChange(item.first)
                    }
                )

                Text(
                    text = item.second,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "لون التطبيق",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(12.dp))

        colors.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        onColorChange(item.first)
                    }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(item.second.second)
                )

                Text(
                    text = item.second.first,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                )

                RadioButton(
                    selected = selectedColor == item.first,
                    onClick = {
                        onColorChange(item.first)
                    }
                )
            }
        }
    }
}
