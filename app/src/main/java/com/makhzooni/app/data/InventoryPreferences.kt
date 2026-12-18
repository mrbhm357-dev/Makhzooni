package com.makhzooni.app.data

data class InventoryPreferences(
    val defaultInventoryName: String = "الجرد السنوي",
    val expiryWarningDays: Int = 30,
    val enableExpiryAlerts: Boolean = true,
    val showExpiredProducts: Boolean = true,
    val showNearExpiryProducts: Boolean = true,
    val allowNegativeDifference: Boolean = true,
    val saveInventoryHistory: Boolean = true,
    val requireNotesForDifferences: Boolean = false
)
