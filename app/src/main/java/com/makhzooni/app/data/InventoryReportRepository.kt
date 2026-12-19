package com.makhzooni.app.data

/**

* ملخص نتائج عملية الجرد السنوي.
  */
  data class InventoryReportSummary(
  val totalProducts: Int,
  val countedProducts: Int,
  val uncountedProducts: Int,
  val totalSystemQuantity: Double,
  val totalActualQuantity: Double,
  val totalDifference: Double,
  val increasedProducts: Int,
  val decreasedProducts: Int,
  val unchangedProducts: Int,
  val totalShortage: Double,
  val totalSurplus: Double
  ) {
  val countingPercentage: Double
  get() = if (totalProducts == 0) {
  0.0
  } else {
  countedProducts.toDouble() / totalProducts * 100.0
  }
  }

/**

* مستودع تقارير الجرد السنوي.
  */
  class InventoryReportRepository(
  private val database: AppDatabase
  ) {
  
  private val inventoryDao = database.inventoryCountDao()
  
  /**
  
  * جلب جميع عمليات الجرد.
    */
    fun getAllReports() =
    inventoryDao.getAllInventoryCounts()
  
  /**
  
  * جلب عمليات الجرد لسنة محددة.
    */
    fun getReportsByYear(year: Int) =
    inventoryDao.getInventoryCountsByYear(year)
  
  /**
  
  * جلب تفاصيل عملية جرد.
    */
    fun getReportItems(inventoryCountId: Int) =
    inventoryDao.getItemsByInventoryCount(inventoryCountId)
  
  /**
  
  * حساب ملخص نتائج الجرد.
  
  * المنتجات التي لم يتم عدّها لا تدخل في حساب العجز والزيادة.
    */
    suspend fun calculateSummary(
    inventoryCountId: Int
    ): InventoryReportSummary {
    
    val items = inventoryDao.getItemsOnce(inventoryCountId)
    
    val countedItems = items.filter {
    it.isCounted
    }
    
    val differences = countedItems.map {
    it.difference
    }
    
    val totalShortage = countedItems
    .filter { it.difference < 0.0 }
    .sumOf { -it.difference }
    
    val totalSurplus = countedItems
    .filter { it.difference > 0.0 }
    .sumOf { it.difference }
    
    val totalSystemQuantity = countedItems.sumOf {
    it.systemQuantity
    }
    
    val totalActualQuantity = countedItems.sumOf {
    it.actualQuantity
    }
    
    return InventoryReportSummary(
    totalProducts = items.size,
    countedProducts = countedItems.size,
    uncountedProducts = items.size - countedItems.size,
    totalSystemQuantity = totalSystemQuantity,
    totalActualQuantity = totalActualQuantity,
    totalDifference = totalActualQuantity - totalSystemQuantity,
    increasedProducts = differences.count { it > 0.0 },
    decreasedProducts = differences.count { it < 0.0 },
    unchangedProducts = differences.count { it == 0.0 },
    totalShortage = totalShortage,
    totalSurplus = totalSurplus
    )
    }
  
  /**
  
  * إنشاء عملية جرد جديدة.
    */
    suspend fun createReport(
    inventoryCount: InventoryCount
    ): Long {
    return inventoryDao.insertInventoryCount(inventoryCount)
    }
  
  /**
  
  * تحديث بيانات عملية الجرد.
    */
    suspend fun updateReport(
    inventoryCount: InventoryCount
    ) {
    inventoryDao.updateInventoryCount(inventoryCount)
    }
  
  /**
  
  * حذف عملية الجرد وتفاصيلها.
    */
    suspend fun deleteReport(
    inventoryCount: InventoryCount
    ) {
    inventoryDao.deleteInventoryCount(inventoryCount)
    }
  }
