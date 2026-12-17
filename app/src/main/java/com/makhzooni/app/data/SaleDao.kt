package com.makhzooni.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SaleDao {

    @Insert
    suspend fun insertSale(sale: Sale): Long

    @Update
    suspend fun updateSale(sale: Sale)

    @Delete
    suspend fun deleteSale(sale: Sale)

    @Insert
    suspend fun insertSaleItems(items: List<SaleItem>)

    @Query("SELECT * FROM sales ORDER BY id DESC")
    fun getAllSales(): Flow<List<Sale>>

    @Query("SELECT * FROM sales WHERE id = :saleId LIMIT 1")
    suspend fun getSaleById(saleId: Int): Sale?

    @Query("SELECT * FROM sale_items WHERE saleId = :saleId")
    suspend fun getSaleItems(saleId: Int): List<SaleItem>

    @Query("""
        SELECT * FROM sales
        WHERE invoiceNumber LIKE '%' || :search || '%'
        OR customerName LIKE '%' || :search || '%'
        ORDER BY id DESC
    """)
    fun searchSales(search: String): Flow<List<Sale>>

    @Query("SELECT COALESCE(SUM(total), 0) FROM sales")
    fun getTotalSales(): Flow<Double>

    @Query("SELECT COUNT(*) FROM sales")
    fun getSalesCount(): Flow<Int>
}
