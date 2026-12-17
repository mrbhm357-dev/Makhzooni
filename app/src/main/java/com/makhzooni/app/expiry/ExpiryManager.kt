package com.makhzooni.app.expiry

import com.makhzooni.app.data.StockBatch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

object ExpiryManager {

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

    private fun toLocalDate(timestamp: Long): LocalDate {

        return Instant.ofEpochMilli(timestamp)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
    }

    // حساب عدد الأيام الفعلي بين اليوم وتاريخ الانتهاء
    fun getDaysRemaining(expiryDate: Long): Long {

        val today = LocalDate.now()
        val expiry = toLocalDate(expiryDate)

        return ChronoUnit.DAYS.between(today, expiry)
    }

    // التحقق من انتهاء الصلاحية
    fun isExpired(expiryDate: Long): Boolean {

        return toLocalDate(expiryDate).isBefore(LocalDate.now())
    }

    // التنبيه إذا بقي 90 يوماً أو أقل
    fun needsWarning(expiryDate: Long): Boolean {

        val days = getDaysRemaining(expiryDate)

        return days in 0..90
    }

    // التحقق من انتهاء الصلاحية اليوم
    fun expiresToday(expiryDate: Long): Boolean {

        return toLocalDate(expiryDate) == LocalDate.now()
    }
}
