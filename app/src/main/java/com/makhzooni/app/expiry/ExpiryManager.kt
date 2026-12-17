package com.makhzooni.app.expiry

import com.makhzooni.app.data.Batch

object ExpiryManager {

    fun sortByNearestExpiry(
        batches: List<Batch>
    ): List<Batch> {
        return batches.sortedBy { it.expiryDate }
    }

    fun getDaysRemaining(expiryDate: Long): Long {
        val difference = expiryDate - System.currentTimeMillis()
        return difference / (24 * 60 * 60 * 1000)
    }

    fun isExpired(expiryDate: Long): Boolean {
        return expiryDate < System.currentTimeMillis()
    }

    fun needsWarning(expiryDate: Long): Boolean {
        val days = getDaysRemaining(expiryDate)
        return days in 0..90
    }
}
