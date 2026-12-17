package com.makhzooni.app.expiry

import com.makhzooni.app.data.StockBatch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object ExpiryManager {

    // ترتيب الدفعات حسب أقرب تاريخ صلاحية
    // الدفعات التي ليس لها تاريخ صلاحية تظهر في النهاية
    fun sortByNearestExpiry(
        batches: List<StockBatch>
    ): List<StockBatch> {

        return batches.sortedWith(
            compareBy<StockBatch> {
                it.expiryDate == null
            }.thenBy {
                it.expiryDate
            }
        )
    }

    // تحويل الوقت المحفوظ إلى تاريخ محلي
    private fun toLocalDate(timestamp: Long): LocalDate {

        return Instant.ofEpochMilli(timestamp)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
    }

    // عدد الأيام المتبقية حتى انتهاء الصلاحية
    fun getDaysRemaining(expiryDate: Long): Long {

        val today = LocalDate.now()
        val expiry = toLocalDate(expiryDate)

        return today.until(expiry).days.toLong()
    }

    // هل انتهت الصلاحية؟
    fun isExpired(expiryDate: Long): Boolean {

        val today = LocalDate.now()
        val expiry = toLocalDate(expiryDate)

        return expiry.isBefore(today)
    }

    // هل تحتاج الصلاحية إلى تنبيه؟
    // التنبيه خلال 90 يوماً من تاريخ الانتهاء
    fun needsWarning(expiryDate: Long): Boolean {

        val days = getDaysRemaining(expiryDate)

        return days in 0..90
    }

    // هل تنتهي الصلاحية اليوم؟
    fun expiresToday(expiryDate: Long): Boolean {

        return toLocalDate(expiryDate) == LocalDate.now()
    }
}
