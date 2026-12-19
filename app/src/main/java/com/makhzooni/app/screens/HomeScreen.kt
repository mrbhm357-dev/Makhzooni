package com.makhzooni.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "مخزوني",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "نظام الجرد السنوي وإدارة المخزون",
            fontSize = 16.sp
        )

        Spacer(modifier = Modifier.height(25.dp))

        HomeSectionTitle("إدارة المخزون")

        HomeButton(
            title = "📦 إدارة المنتجات",
            description = "إضافة المنتجات وتعديل بياناتها وكمياتها"
        ) {
            onNavigate("products")
        }

        HomeButton(
            title = "▦ قارئ الباركود",
            description = "البحث عن المنتجات باستخدام الباركود"
        ) {
            onNavigate("barcode_scanner")
        }

        Spacer(modifier = Modifier.height(15.dp))

        HomeSectionTitle("الجرد السنوي")

        HomeButton(
            title = "📋 إنشاء وإدارة الجرد السنوي",
            description = "إنشاء جرد جديد ومتابعة عمليات العد"
        ) {
            onNavigate("inventory")
        }

        HomeButton(
            title = "⚖ مقارنة الجرد",
            description = "مقارنة الكميات المسجلة بالكميات الفعلية"
        ) {
            onNavigate("inventory_comparison")
        }

        HomeButton(
            title = "📊 تقارير الجرد السنوي",
            description = "عرض العجز والزيادة ونسبة اكتمال الجرد"
        ) {
            onNavigate("annual_inventory_report")
        }

        Spacer(modifier = Modifier.height(15.dp))

        HomeSectionTitle("الصلاحية والمخزون")

        HomeButton(
            title = "⏳ تواريخ الصلاحية",
            description = "متابعة المنتجات القريبة من انتهاء الصلاحية"
        ) {
            onNavigate("expiry")
        }

        HomeButton(
            title = "📈 حركة المخزون",
            description = "متابعة التغييرات في كميات المنتجات"
        ) {
            onNavigate("stock_movements")
        }

        Spacer(modifier = Modifier.height(15.dp))

        HomeSectionTitle("الإعدادات والحماية")

        HomeButton(
            title = "💾 النسخ الاحتياطي والاستعادة",
            description = "حفظ بيانات المخزون واستعادتها"
        ) {
            onNavigate("backup")
        }

        HomeButton(
            title = "🏢 إعدادات المنشأة",
            description = "إعداد معلومات المنشأة"
        ) {
            onNavigate("business_settings")
        }

        OutlinedButton(
            onClick = {
                onNavigate("appearance")
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .heightIn(min = 52.dp)
        ) {
            Text("⚙ إعدادات المظهر والألوان")
        }

        Spacer(modifier = Modifier.height(20.dp))

        HorizontalDivider()

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "مخزوني | نظام إدارة الجرد والمخزون",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = "الإصدار 1.0.0",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun HomeSectionTitle(
    title: String
) {

    Text(
        text = title,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = 8.dp,
                bottom = 8.dp
            ),
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
fun HomeButton(
    title: String,
    description: String = "",
    onClick: () -> Unit
) {

    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .heightIn(min = 65.dp),
        contentPadding = PaddingValues(12.dp)
    ) {

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            if (description.isNotBlank()) {

                Spacer(
                    modifier = Modifier.height(3.dp)
                )

                Text(
                    text = description,
                    fontSize = 11.sp
                )
            }
        }
    }
}
