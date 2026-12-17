package com.makhzooni.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sale_items")
data class SaleItem(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val saleId: Int,

    val productId: Int,

    val productName: String,

    val quantity: Double,

    val price: Double,

    val total: Double
)
