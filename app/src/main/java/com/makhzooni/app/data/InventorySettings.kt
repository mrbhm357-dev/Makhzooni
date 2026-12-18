package com.makhzooni.app.data

data class InventorySettings(
    val annualInventoryEnabled: Boolean = true,
    val showExpectedQuantity: Boolean = true,
    val showActualQuantity: Boolean = true,
    val showDifference: Boolean = true,
    val showExpiryDates: Boolean = true,
    val showExpiredProducts: Boolean = true,
    val showNearExpiryProducts: Boolean = true,
    val expiryWarningDays: Int = 30,
    val requireInventoryNotes: Boolean = false
)
