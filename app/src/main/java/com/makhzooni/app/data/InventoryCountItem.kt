package com.makhzooni.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "inventory_count_items")
data class InventoryCountItem(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val inventoryCountId: Int,

    val productId: Int,

    val productName: String,

    // الكمية المسجلة في النظام وقت الجرد
    val systemQuantity: Double,

    // الكمية الفعلية بعد العد
    val actualQuantity: Double,

    // هل تم عد المنتج فعلياً؟
    @ColumnInfo(defaultValue = "1")
    val isCounted: Boolean = false,

    // ملاحظات خاصة بالمنتج
    val notes: String = ""
) {

    // الفرق بين الكمية الفعلية والمسجلة
    val difference: Double
        get() = actualQuantity - systemQuantity
}
