package com.makhzooni.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class ProductBatchTotal(
@ColumnInfo(name = "productId")
val productId: Int,

@ColumnInfo(name = "totalQuantity")
val totalQuantity: Double

)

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

@Query("SELECT * FROM stock_batches ORDER BY createdAt DESC")
fun getAllBatches(): Flow<List<StockBatch>>

@Query("""
    SELECT * FROM stock_batches
    WHERE productId = :productId
    ORDER BY expiryDate IS NULL, expiryDate ASC, id ASC
""")
fun getBatchesByProduct(productId: Int): Flow<List<StockBatch>>

@Query("""
    SELECT * FROM stock_batches
    WHERE productId = :productId AND quantity > 0
    ORDER BY expiryDate IS NULL, expiryDate ASC, id ASC
""")
suspend fun getBatchesForConsumption(productId: Int): List<StockBatch>

@Query("""
    SELECT * FROM stock_batches
    WHERE expiryDate IS NOT NULL
    AND expiryDate <= :date
    AND quantity > 0
    ORDER BY expiryDate ASC
""")
fun getExpiredBatches(date: Long): Flow<List<StockBatch>>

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
    SELECT * FROM stock_batches
    WHERE manufacturingDate IS NOT NULL
    ORDER BY manufacturingDate DESC
""")
fun getBatchesByManufacturingDate(): Flow<List<StockBatch>>

@Query("""
    SELECT * FROM stock_batches
    WHERE id = :batchId
    LIMIT 1
""")
suspend fun getBatchById(batchId: Int): StockBatch?

@Query("""
    SELECT COALESCE(SUM(quantity), 0)
    FROM stock_batches
    WHERE productId = :productId
""")
suspend fun getProductBatchQuantity(productId: Int): Double

@Query("""
    SELECT productId, COALESCE(SUM(quantity), 0) AS totalQuantity
    FROM stock_batches
    GROUP BY productId
""")
fun getAllProductBatchTotals(): Flow<List<ProductBatchTotal>>

@Query("""
    SELECT COUNT(*)
    FROM stock_batches
    WHERE productId = :productId
""")
suspend fun getBatchCountByProduct(productId: Int): Int

}
