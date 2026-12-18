package com.makhzooni.app.data

import kotlinx.coroutines.flow.Flow

/**

* مستودع متابعة تواريخ صلاحية المنتجات والدفعات.
  */
  class ExpiryRepository(
  private val database: AppDatabase
  ) {
  
  private val productDao = database.productDao()
  private val stockBatchDao = database.stockBatchDao()
  
  /**
  
  * جميع الدفعات التي انتهت صلاحيتها.
    */
    fun getExpiredBatches(
    currentDate: Long
    ): Flow<List<StockBatch>> {
    return stockBatchDao.getExpiredBatches(currentDate)
    }
  
  /**
  
  * الدفعات القريبة من انتهاء الصلاحية.
    */
    fun getNearExpiryBatches(
    currentDate: Long,
    warningDate: Long
    ): Flow<List<StockBatch>> {
    return stockBatchDao.getNearExpiryBatches(
    currentDate,
    warningDate
    )
    }
  
  /**
  
  * جميع الدفعات المسجلة.
    */
    fun getAllBatches(): Flow<List<StockBatch>> {
    return stockBatchDao.getAllBatches()
    }
  
  /**
  
  * دفعات منتج محدد.
    */
    fun getProductBatches(
    productId: Int
    ): Flow<List<StockBatch>> {
    return stockBatchDao.getBatchesByProduct(productId)
    }
  
  /**
  
  * المنتجات المنتهية الصلاحية
  * وفق تاريخ الصلاحية المسجل في بيانات المنتج.
    */
    fun getExpiredProducts(
    currentDate: Long
    ): Flow<List<Product>> {
    return productDao.getExpiredProducts(currentDate)
    }
  
  /**
  
  * حساب إجمالي كمية دفعات منتج محدد.
    */
    suspend fun getProductBatchQuantity(
    productId: Int
    ): Double {
    return stockBatchDao.getProductBatchQuantity(productId)
    }
  
  /**
  
  * عدد دفعات منتج محدد.
    */
    suspend fun getBatchCount(
    productId: Int
    ): Int {
    return stockBatchDao.getBatchCountByProduct(productId)
    }
    }
