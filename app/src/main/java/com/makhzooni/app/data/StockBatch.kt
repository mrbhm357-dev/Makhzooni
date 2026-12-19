package com.makhzooni.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stock_batches")
data class StockBatch(

@PrimaryKey(autoGenerate = true)
val id: Int = 0,

val productId: Int,

val purchaseId: Int? = null,

val quantity: Double,

val purchasePrice: Double = 0.0,

// تاريخ الإنتاج
val manufacturingDate: Long? = null,

// تاريخ انتهاء الصلاحية
val expiryDate: Long? = null,

val createdAt: Long = System.currentTimeMillis()

)
