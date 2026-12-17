package com.makhzooni.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BatchDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(batch: Batch): Long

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

    @Query("DELETE FROM batches WHERE id = :batchId")
    suspend fun deleteBatch(batchId: Long)
}
