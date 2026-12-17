package com.makhzooni.app.data

import androidx.room.*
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
    suspend fun insertPurchaseItems(
        items: List<PurchaseItem>
    )

    @Query("SELECT * FROM purchases ORDER BY id DESC")
    fun getAllPurchases(): Flow<List<Purchase>>

    @Query("SELECT * FROM purchases WHERE id = :id LIMIT 1")
    suspend fun getPurchaseById(id: Int): Purchase?

    @Query("SELECT * FROM purchase_items WHERE purchaseId = :purchaseId")
    suspend fun getPurchaseItems(
        purchaseId: Int
    ): List<PurchaseItem>

    @Query("""
        SELECT * FROM purchases
        WHERE invoiceNumber LIKE '%' || :search || '%'
        OR supplierName LIKE '%' || :search || '%'
        ORDER BY id DESC
    """)
    fun searchPurchases(
        search: String
    ): Flow<List<Purchase>>

    @Query("SELECT COALESCE(SUM(total), 0) FROM purchases")
    fun getTotalPurchases(): Flow<Double>

    @Query("SELECT COUNT(*) FROM purchases")
    fun getPurchasesCount(): Flow<Int>
}
