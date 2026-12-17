package com.makhzooni.app.data

data class Product(
    val id: Long = 0,
    val name: String,
    val barcode: String = "",
    val category: String = "",
    val description: String = "",
    val purchasePrice: Double = 0.0,
    val salePrice: Double = 0.0,
    val quantity: Int = 0,
    val minimumQuantity: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
