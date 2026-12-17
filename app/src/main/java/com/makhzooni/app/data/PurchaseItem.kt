package com.makhzooni.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "purchase_items")
data class PurchaseItem(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val purchaseId: Int,

    val productId: Int,

    val productName: String,

    val quantity: Double,

    val price: Double,

    val total: Double,

    val expiryDate: Long? = null
)
