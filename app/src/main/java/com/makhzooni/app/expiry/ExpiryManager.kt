package com.makhzooni.app.expiry

import com.makhzooni.app.data.StockBatch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

object ExpiryManager {

    // ترتيب الدفعات حسب أقرب تاريخ انتهاء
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

    // حساب الأيام المتبقية حتى انتهاء الصلاحية
    fun getDaysRemaining(expiryDate: Long): Long {

        val today = LocalDate.now()
        val expiry = toLocalDate(expiryDate)

        return ChronoUnit.DAYS.between(today, expiry)
    }

    // التحقق من انتهاء الصلاحية قبل اليوم
    fun isExpired(expiryDate: Long): Boolean {

        return toLocalDate(expiryDate).isBefore(LocalDate.now())
    }

    // التنبيه قبل انتهاء الصلاحية بشهر واحد
    fun needsWarning(expiryDate: Long): Boolean {

        val days = getDaysRemaining(expiryDate)

        return days in 0..30
    }

    // التحقق من انتهاء الصلاحية اليوم
    fun expiresToday(expiryDate: Long): Boolean {

        return toLocalDate(expiryDate) == LocalDate.now()
    }
}
