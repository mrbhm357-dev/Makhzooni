package com.makhzooni.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StockMovementDao {

    @Insert
    suspend fun insertMovement(
        movement: StockMovement
    ): Long

    @Update
    suspend fun updateProduct(
        product: Product
    ): Int

    @Query("""
        UPDATE products
        SET quantity = :newQuantity
        WHERE id = :productId
    """)
    suspend fun updateProductQuantity(
        productId: Int,
        newQuantity: Double
    ): Int

    @Transaction
    suspend fun updateProductWithMovement(
        product: Product,
        movement: StockMovement?
    ): Int {

        val updatedRows = updateProduct(product)

        check(updatedRows == 1) {
            "تعذر تحديث المنتج"
        }

        if (movement != null) {

            require(movement.productId == product.id) {
                "رقم المنتج غير متطابق"
            }

            require(movement.quantity >= 0) {
                "الكمية لا يمكن أن تكون سالبة"
            }

            require(movement.newQuantity >= 0) {
                "الرصيد الجديد لا يمكن أن يكون سالباً"
            }

            check(
                movement.newQuantity == product.quantity
            ) {
                "الرصيد الجديد لا يطابق كمية المنتج"
            }

            insertMovement(movement)
        }

        return updatedRows
    }

    @Transaction
    suspend fun recordMovement(
        movement: StockMovement
    ): Long {

        require(movement.quantity >= 0) {
            "الكمية لا يمكن أن تكون سالبة"
        }

        require(movement.newQuantity >= 0) {
            "الرصيد الجديد لا يمكن أن يكون سالباً"
        }

        val updatedRows = updateProductQuantity(
            productId = movement.productId,
            newQuantity = movement.newQuantity
        )

        check(updatedRows == 1) {
            "المنتج غير موجود، لم يتم تسجيل الحركة"
        }

        return insertMovement(movement)
    }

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
