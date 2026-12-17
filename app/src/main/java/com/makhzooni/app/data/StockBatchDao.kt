package com.makhzooni.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StockBatchDao {

    @Insert
    suspend fun insert(batch: StockBatch): Long

    @Insert
    suspend fun insertAll(batches: List<StockBatch>)

    @Update
    suspend fun update(batch: StockBatch)

    @Delete
    suspend fun delete(batch: StockBatch)

    @Query("""
        SELECT * FROM stock_batches
        WHERE productId = :productId
        ORDER BY
            CASE WHEN expiryDate IS NULL THEN 1 ELSE 0 END,
            expiryDate ASC
    """)
    fun getBatchesByProduct(
        productId: Int
    ): Flow<List<StockBatch>>

    @Query("""
        SELECT * FROM stock_batches
        WHERE productId = :productId
        AND quantity > 0
        ORDER BY
            CASE WHEN expiryDate IS NULL THEN 1 ELSE 0 END,
            expiryDate ASC,
            id ASC
    """)
    suspend fun getBatchesForConsumption(
        productId: Int
    ): List<StockBatch>

    @Query("SELECT * FROM stock_batches ORDER BY createdAt DESC")
    fun getAllBatches(): Flow<List<StockBatch>>

    @Query("""
        SELECT * FROM stock_batches
        WHERE expiryDate IS NOT NULL
        AND expiryDate <= :date
        AND quantity > 0
        ORDER BY expiryDate ASC
    """)
    fun getExpiredBatches(
        date: Long
    ): Flow<List<StockBatch>>

    @Query("""
        SELECT * FROM stock_batches
        WHERE expiryDate IS NOT NULL
        AND expiryDate > :today
        AND expiryDate <= :warningDate
        AND quantity > 0
        ORDER BY expiryDate ASC
    """)
    fun getNearExpiryBatches(
        today: Long,
        warningDate: Long
    ): Flow<List<StockBatch>>

    @Query("""
        SELECT COALESCE(SUM(quantity), 0)
        FROM stock_batches
        WHERE productId = :productId
    """)
    suspend fun getProductBatchQuantity(
        productId: Int
    ): Double

    @Query("""
        SELECT * FROM stock_batches
        WHERE id = :batchId
        LIMIT 1
    """)
    suspend fun getBatchById(
        batchId: Int
    ): StockBatch?
}
