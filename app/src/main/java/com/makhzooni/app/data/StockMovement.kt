package com.makhzooni.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stock_movements")
data class StockMovement(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val productId: Int,

    val productName: String,

    // نوع الحركة: IN أو OUT أو ADJUSTMENT
    val movementType: String,

    // الكمية التي دخلت أو خرجت
    val quantity: Double,

    // الكمية قبل الحركة
    val previousQuantity: Double,

    // الكمية بعد الحركة
    val newQuantity: Double,

    // سبب الحركة أو ملاحظاتها
    val notes: String = "",

    // رقم الفاتورة أو مرجع العملية إن وجد
    val reference: String = "",

    val createdAt: Long = System.currentTimeMillis()
)
