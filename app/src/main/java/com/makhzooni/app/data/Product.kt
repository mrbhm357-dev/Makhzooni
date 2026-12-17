package com.makhzooni.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val name: String,

    val barcode: String? = null,

    val category: String = "",

    val quantity: Double = 0.0,

    val purchasePrice: Double = 0.0,

    val salePrice: Double = 0.0,

    val minQuantity: Double = 0.0,

    val expiryDate: Long? = null,

    val createdAt: Long = System.currentTimeMillis()
)
