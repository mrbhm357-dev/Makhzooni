package com.makhzooni.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "inventory_counts")
data class InventoryCount(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val name: String,

    val year: Int,

    val notes: String = "",

    val createdAt: Long = System.currentTimeMillis()
)
