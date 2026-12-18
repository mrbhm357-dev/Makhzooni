package com.makhzooni.app.expiry

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object ExpiryNotificationHelper {

    private const val CHANNEL_ID = "makhzooni_expiry_channel"
    private const val CHANNEL_NAME = "تنبيهات صلاحية المنتجات"

    /**
     * إنشاء قناة الإشعارات.
     */
    fun createNotificationChannel(context: Context) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "تنبيهات المنتجات القريبة من انتهاء الصلاحية والمنتهية"
            }

            val manager = context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }

    /**
     * التحقق من صلاحية إرسال الإشعارات.
     */
    private fun hasNotificationPermission(context: Context): Boolean {

        return if (Build.VERSION.SDK_INT >= 33) {

            context.checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        } else {
            true
        }
    }

    /**
     * تنسيق تاريخ انتهاء الصلاحية.
     */
    private fun formatExpiryDate(timestamp: Long): String {

        return Instant.ofEpochMilli(timestamp)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(
                DateTimeFormatter.ofPattern(
                    "yyyy/MM/dd",
                    Locale.getDefault()
                )
            )
    }

    /**
     * عرض إشعار انتهاء الصلاحية.
     */
    fun showExpiryNotification(
        context: Context,
        batchId: Int,
        productName: String,
        quantity: Double,
        expiryDate: Long,
        isExpired: Boolean
    ): Boolean {

        if (!hasNotificationPermission(context)) {
            return false
        }

        createNotificationChannel(context)

        val title = if (isExpired) {
            "منتج منتهي الصلاحية"
        } else {
            "تنبيه اقتراب انتهاء الصلاحية"
        }

        val message = buildString {

            append("المنتج: $productName\n")
            append("الكمية: $quantity\n")
            append("تاريخ الانتهاء: ${formatExpiryDate(expiryDate)}")
        }

        val notification = Notification.Builder(
            context,
            CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(
                if (isExpired) {
                    "انتهت صلاحية $productName"
                } else {
                    "اقترب انتهاء صلاحية $productName"
                }
            )
            .setStyle(
                Notification.BigTextStyle()
                    .bigText(message)
            )
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .build()

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        // استخدام رقم الدفعة يمنع إنشاء إشعار مستقل
        // في كل مرة يتم فيها فحص الدفعة نفسها.
        val notificationId = if (batchId > 0) batchId else 1

        manager.notify(notificationId, notification)

        return true
    }

    /**
     * إلغاء إشعار دفعة محددة.
     */
    fun cancelNotification(
        context: Context,
        batchId: Int
    ) {

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        manager.cancel(batchId)
    }
}
