package com.makhzooni.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BatchDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(batch: Batch): Long

    @Update
    suspend fun update(batch: Batch)

    @Query("""
        SELECT * FROM batches
        WHERE productId = :productId
        ORDER BY expiryDate ASC
    """)
    fun getBatchesByProduct(productId: Long): Flow<List<Batch>>

    @Query("""
        SELECT * FROM batches
        ORDER BY expiryDate ASC
    """)
    fun getAllBatchesByExpiry(): Flow<List<Batch>>

    @Query("""
        SELECT * FROM batches
        WHERE expiryDate <= :date
        ORDER BY expiryDate ASC
    """)
    fun getBatchesExpiringBefore(date: Long): Flow<List<Batch>>

    @Query("""
        SELECT * FROM batches
        WHERE expiryDate < :currentTime
        ORDER BY expiryDate ASC
    """)
    fun getExpiredBatches(currentTime: Long): Flow<List<Batch>>

    @Query("DELETE FROM batches WHERE id = :batchId")
    suspend fun deleteBatch(batchId: Long)

    @Query("SELECT SUM(quantity) FROM batches WHERE productId = :productId")
    suspend fun getTotalQuantity(productId: Long): Int?
}
