package com.makhzooni.app.data

import kotlinx.coroutines.flow.Flow

class ProductRepository(
    private val productDao: ProductDao
) {

    fun getAllProducts(): Flow<List<Product>> {
        return productDao.getAllProducts()
    }

    suspend fun getProductById(id: Int): Product? {
        return productDao.getProductById(id)
    }

    suspend fun addProduct(product: Product) {
        productDao.insertProduct(product)
    }

    suspend fun updateProduct(product: Product) {
        productDao.updateProduct(product)
    }

    suspend fun deleteProduct(product: Product) {
        productDao.deleteProduct(product)
    }

    fun getProductsCount(): Flow<Int> {
        return productDao.getProductsCount()
    }

    fun searchProducts(search: String): Flow<List<Product>> {
        return productDao.searchProducts(search)
    }

    fun getLowStockProducts(): Flow<List<Product>> {
        return productDao.getLowStockProducts()
    }

    fun getExpiredProducts(date: Long): Flow<List<Product>> {
        return productDao.getExpiredProducts(date)
    }
}
