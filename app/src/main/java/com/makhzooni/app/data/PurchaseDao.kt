package com.makhzooni.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PurchaseDao {

    @Insert
    suspend fun insertPurchase(purchase: Purchase): Long

    @Update
    suspend fun updatePurchase(purchase: Purchase)

    @Delete
    suspend fun deletePurchase(purchase: Purchase)

    @Insert
    suspend fun insertPurchaseItems(items: List<PurchaseItem>)

    @Insert
    suspend fun insertPurchaseItem(item: PurchaseItem): Long

    @Query("""
        SELECT * FROM purchases
        ORDER BY createdAt DESC
    """)
    fun getAllPurchases(): Flow<List<Purchase>>

    @Query("""
        SELECT * FROM purchases
        WHERE id = :id
        LIMIT 1
    """)
    suspend fun getPurchaseById(id: Int): Purchase?

    @Query("""
        SELECT * FROM purchase_items
        WHERE purchaseId = :purchaseId
        ORDER BY id ASC
    """)
    suspend fun getPurchaseItems(purchaseId: Int): List<PurchaseItem>

    @Query("""
        SELECT * FROM purchases
        WHERE invoiceNumber LIKE '%' || :search || '%'
        OR supplierName LIKE '%' || :search || '%'
        ORDER BY createdAt DESC
    """)
    fun searchPurchases(search: String): Flow<List<Purchase>>

    @Query("""
        SELECT COALESCE(SUM(total), 0)
        FROM purchases
    """)
    fun getTotalPurchases(): Flow<Double>

    @Query("""
        SELECT COUNT(*)
        FROM purchases
    """)
    fun getPurchasesCount(): Flow<Int>

    @Query("""
        SELECT COALESCE(SUM(remaining), 0)
        FROM purchases
    """)
    fun getTotalRemaining(): Flow<Double>
}
