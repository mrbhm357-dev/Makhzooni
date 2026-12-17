package com.makhzooni.app.data

data class Batch(
    val id: Long = 0,
    val productId: Long,
    val batchNumber: String,
    val quantity: Int,
    val productionDate: Long? = null,
    val expiryDate: Long,
    val purchasePrice: Double = 0.0,
    val salePrice: Double = 0.0,
    val supplierName: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
