package com.makhzooni.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "batches",
    indices = [androidx.room.Index(value = ["productId"])]
)
data class Batch(
    @PrimaryKey(autoGenerate = true)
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
