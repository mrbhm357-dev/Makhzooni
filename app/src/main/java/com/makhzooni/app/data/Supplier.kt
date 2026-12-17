package com.makhzooni.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "suppliers")
data class Supplier(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val name: String,

    val phone: String = "",

    val address: String = "",

    val companyName: String = "",

    val notes: String = "",

    val totalPurchases: Double = 0.0,

    val totalPaid: Double = 0.0,

    val createdAt: Long = System.currentTimeMillis()
)
