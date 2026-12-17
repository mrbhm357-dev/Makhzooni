package com.makhzooni.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {

    @Insert
    suspend fun insert(customer: Customer)

    @Update
    suspend fun update(customer: Customer)

    @Delete
    suspend fun delete(customer: Customer)

    @Query("SELECT * FROM customers ORDER BY id DESC")
    fun getAll(): Flow<List<Customer>>

    @Query("""
        SELECT * FROM customers
        WHERE name LIKE '%' || :search || '%'
        OR phone LIKE '%' || :search || '%'
        ORDER BY name ASC
    """)
    fun search(search: String): Flow<List<Customer>>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): Customer?
}
