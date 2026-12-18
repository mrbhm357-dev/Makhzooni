package com.makhzooni.app.data

/**
 * ملخص نتائج عملية الجرد.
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
    val unchangedProducts: Int
)

/**
 * مستودع تقارير الجرد السنوي.
 */
class InventoryReportRepository(
    private val database: AppDatabase
) {

    private val inventoryDao = database.inventoryCountDao()

    /**
     * جميع عمليات الجرد.
     */
    fun getAllReports() =
        inventoryDao.getAllInventoryCounts()

    /**
     * تقارير سنة محددة.
     */
    fun getReportsByYear(year: Int) =
        inventoryDao.getInventoryCountsByYear(year)

    /**
     * تفاصيل عملية جرد محددة.
     */
    fun getReportItems(inventoryCountId: Int) =
        inventoryDao.getItemsByInventoryCount(
            inventoryCountId
        )

    /**
     * استخراج ملخص تقرير الجرد.
     */
    suspend fun calculateSummary(
        inventoryCountId: Int
    ): InventoryReportSummary {

        val items = inventoryDao.getItemsOnce(
            inventoryCountId
        )

        val countedItems = items.filter {
            it.isCounted
        }

        val systemQuantity = countedItems.sumOf {
            it.systemQuantity
        }

        val actualQuantity = countedItems.sumOf {
            it.actualQuantity
        }

        val differences = countedItems.map {
            it.difference
        }

        return InventoryReportSummary(

            totalProducts = items.size,

            countedProducts = countedItems.size,

            uncountedProducts = items.size - countedItems.size,

            totalSystemQuantity = systemQuantity,

            totalActualQuantity = actualQuantity,

            totalDifference = actualQuantity - systemQuantity,

            increasedProducts = differences.count {
                it > 0
            },

            decreasedProducts = differences.count {
                it < 0
            },

            unchangedProducts = differences.count {
                it == 0.0
            }
        )
    }

    /**
     * إنشاء عملية جرد جديدة.
     */
    suspend fun createReport(
        inventoryCount: InventoryCount
    ): Long {
        return inventoryDao.insertInventoryCount(
            inventoryCount
        )
    }

    /**
     * تحديث بيانات تقرير الجرد.
     */
    suspend fun updateReport(
        inventoryCount: InventoryCount
    ) {
        inventoryDao.updateInventoryCount(
            inventoryCount
        )
    }

    /**
     * حذف تقرير الجرد وتفاصيله.
     */
    suspend fun deleteReport(
        inventoryCount: InventoryCount
    ) {
        inventoryDao.deleteInventoryCount(
            inventoryCount
        )
    }
}
