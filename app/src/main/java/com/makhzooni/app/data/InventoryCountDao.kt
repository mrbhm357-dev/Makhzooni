package com.makhzooni.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryCountDao {

    // إضافة عملية جرد جديدة
    @Insert
    suspend fun insertInventoryCount(
        inventoryCount: InventoryCount
    ): Long

    // تعديل بيانات الجرد
    @Update
    suspend fun updateInventoryCount(
        inventoryCount: InventoryCount
    )

    // حذف عملية جرد
    @Delete
    suspend fun deleteInventoryCount(
        inventoryCount: InventoryCount
    )

    // عرض جميع عمليات الجرد
    @Query("""
        SELECT * FROM inventory_counts
        ORDER BY year DESC, id DESC
    """)
    fun getAllInventoryCounts(): Flow<List<InventoryCount>>

    // البحث عن عملية جرد محددة
    @Query("""
        SELECT * FROM inventory_counts
        WHERE id = :id
        LIMIT 1
    """)
    suspend fun getInventoryCountById(
        id: Int
    ): InventoryCount?

    // البحث عن عمليات الجرد حسب السنة
    @Query("""
        SELECT * FROM inventory_counts
        WHERE year = :year
        ORDER BY id DESC
    """)
    fun getInventoryCountsByYear(
        year: Int
    ): Flow<List<InventoryCount>>

    // إضافة تفاصيل المنتجات إلى الجرد
    @Insert
    suspend fun insertItems(
        items: List<InventoryCountItem>
    )

    // تعديل تفاصيل منتج في الجرد
    @Update
    suspend fun updateItem(
        item: InventoryCountItem
    )

    // حذف تفاصيل منتج
    @Delete
    suspend fun deleteItem(
        item: InventoryCountItem
    )

    // عرض منتجات عملية جرد محددة
    @Query("""
        SELECT * FROM inventory_count_items
        WHERE inventoryCountId = :inventoryCountId
        ORDER BY productName ASC
    """)
    fun getItemsByInventoryCount(
        inventoryCountId: Int
    ): Flow<List<InventoryCountItem>>

    // جلب تفاصيل الجرد مرة واحدة
    @Query("""
        SELECT * FROM inventory_count_items
        WHERE inventoryCountId = :inventoryCountId
        ORDER BY productName ASC
    """)
    suspend fun getItemsOnce(
        inventoryCountId: Int
    ): List<InventoryCountItem>

    // حذف جميع تفاصيل عملية جرد
    @Query("""
        DELETE FROM inventory_count_items
        WHERE inventoryCountId = :inventoryCountId
    """)
    suspend fun deleteItemsByInventoryCount(
        inventoryCountId: Int
    )
}
