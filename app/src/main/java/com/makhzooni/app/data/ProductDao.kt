package com.makhzooni.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    @Insert
    suspend fun insertProduct(product: Product)

    @Update
    suspend fun updateProduct(product: Product)

    @Delete
    suspend fun deleteProduct(product: Product)

    @Query("SELECT * FROM products ORDER BY id DESC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Int): Product?

    // البحث عن منتج باستخدام الباركود
    @Query("""
        SELECT * FROM products
        WHERE TRIM(barcode) = TRIM(:barcode)
        LIMIT 1
    """)
    suspend fun getProductByBarcode(barcode: String): Product?

    @Query("""
        SELECT * FROM products
        WHERE name LIKE '%' || :search || '%'
        OR barcode LIKE '%' || :search || '%'
        ORDER BY name ASC
    """)
    fun searchProducts(search: String): Flow<List<Product>>

    @Query("SELECT COUNT(*) FROM products")
    fun getProductsCount(): Flow<Int>

    @Query("SELECT * FROM products WHERE quantity <= minQuantity")
    fun getLowStockProducts(): Flow<List<Product>>

    @Query("""
        SELECT * FROM products
        WHERE expiryDate IS NOT NULL
        AND expiryDate <= :date
    """)
    fun getExpiredProducts(date: Long): Flow<List<Product>>
}
