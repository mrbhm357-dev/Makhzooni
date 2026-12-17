package com.makhzooni.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StockMovementDao {

    @Insert
    suspend fun insertMovement(
        movement: StockMovement
    ): Long

    @Query("""
        SELECT * FROM stock_movements
        ORDER BY createdAt DESC
    """)
    fun getAllMovements(): Flow<List<StockMovement>>

    @Query("""
        SELECT * FROM stock_movements
        WHERE productId = :productId
        ORDER BY createdAt DESC
    """)
    fun getMovementsByProduct(
        productId: Int
    ): Flow<List<StockMovement>>

    @Query("""
        SELECT * FROM stock_movements
        WHERE createdAt BETWEEN :startDate AND :endDate
        ORDER BY createdAt DESC
    """)
    fun getMovementsByDate(
        startDate: Long,
        endDate: Long
    ): Flow<List<StockMovement>>

    @Query("""
        SELECT * FROM stock_movements
        WHERE movementType = :type
        ORDER BY createdAt DESC
    """)
    fun getMovementsByType(
        type: String
    ): Flow<List<StockMovement>>

    @Query("""
        SELECT COUNT(*) FROM stock_movements
    """)
    suspend fun getMovementsCount(): Int
}
