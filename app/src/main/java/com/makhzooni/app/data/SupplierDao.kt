package com.makhzooni.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SupplierDao {

    @Insert
    suspend fun insert(supplier: Supplier)

    @Update
    suspend fun update(supplier: Supplier)

    @Delete
    suspend fun delete(supplier: Supplier)

    @Query("SELECT * FROM suppliers ORDER BY id DESC")
    fun getAll(): Flow<List<Supplier>>

    @Query("""
        SELECT * FROM suppliers
        WHERE name LIKE '%' || :search || '%'
        OR phone LIKE '%' || :search || '%'
        OR companyName LIKE '%' || :search || '%'
        ORDER BY name ASC
    """)
    fun search(search: String): Flow<List<Supplier>>

    @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): Supplier?

    @Query("""
        SELECT COUNT(*) FROM purchases
        WHERE supplierId = :supplierId
    """)
    suspend fun getPurchaseCount(supplierId: Int): Int
}
