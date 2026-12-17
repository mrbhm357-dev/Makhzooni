package com.makhzooni.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sales")
data class Sale(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val invoiceNumber: String,

    val customerId: Int? = null,

    val customerName: String = "",

    val subtotal: Double = 0.0,

    val discount: Double = 0.0,

    val total: Double = 0.0,

    val paid: Double = 0.0,

    val remaining: Double = 0.0,

    val paymentStatus: String = "غير مدفوع",

    val notes: String = "",

    val createdAt: Long = System.currentTimeMillis()
)
