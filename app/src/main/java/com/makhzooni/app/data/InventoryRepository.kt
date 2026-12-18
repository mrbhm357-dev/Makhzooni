package com.makhzooni.app.data

import kotlinx.coroutines.flow.Flow

/**
 * مستودع إدارة بيانات المخزون.
 *
 * يجمع عمليات المنتجات والدفعات والجرد
 * في مكان واحد لتسهيل تطوير التطبيق مستقبلاً.
 */
class InventoryRepository(
    private val database: AppDatabase
) {

    // ==============================
    // المنتجات
    // ==============================

    fun getAllProducts(): Flow<List<Product>> {
        return database.productDao().getAllProducts()
    }

    suspend fun getProductById(id: Int): Product? {
        return database.productDao().getProductById(id)
    }

    suspend fun addProduct(product: Product) {
        database.productDao().insertProduct(product)
    }

    suspend fun updateProduct(product: Product) {
        database.productDao().updateProduct(product)
    }

    suspend fun deleteProduct(product: Product) {
        database.productDao().deleteProduct(product)
    }

    fun getProductsCount(): Flow<Int> {
        return database.productDao().getProductsCount()
    }

    fun getLowStockProducts(): Flow<List<Product>> {
        return database.productDao().getLowStockProducts()
    }

    // ==============================
    // دفعات المخزون
    // ==============================

    fun getAllBatches(): Flow<List<StockBatch>> {
        return database.stockBatchDao().getAllBatches()
    }

    fun getProductBatches(
        productId: Int
    ): Flow<List<StockBatch>> {
        return database.stockBatchDao()
            .getBatchesByProduct(productId)
    }

    suspend fun getBatchById(
        batchId: Int
    ): StockBatch? {
        return database.stockBatchDao()
            .getBatchById(batchId)
    }

    suspend fun addBatch(
        batch: StockBatch
    ): Long {
        require(batch.quantity > 0) {
            "يجب أن تكون كمية الدفعة أكبر من صفر"
        }

        require(batch.purchasePrice >= 0) {
            "قيمة الدفعة غير صحيحة"
        }

        return database.stockBatchDao().insert(batch)
    }

    suspend fun updateBatch(batch: StockBatch) {
        database.stockBatchDao().update(batch)
    }

    suspend fun deleteBatch(batch: StockBatch) {
        database.stockBatchDao().delete(batch)
    }

    // ==============================
    // الجرد السنوي
    // ==============================

    fun getAllInventoryCounts(): Flow<List<InventoryCount>> {
        return database.inventoryCountDao()
            .getAllInventoryCounts()
    }

    fun getInventoryCountsByYear(
        year: Int
    ): Flow<List<InventoryCount>> {
        return database.inventoryCountDao()
            .getInventoryCountsByYear(year)
    }

    suspend fun getInventoryCountById(
        id: Int
    ): InventoryCount? {
        return database.inventoryCountDao()
            .getInventoryCountById(id)
    }

    suspend fun createInventoryCount(
        inventoryCount: InventoryCount
    ): Long {
        return database.inventoryCountDao()
            .insertInventoryCount(inventoryCount)
    }

    suspend fun updateInventoryCount(
        inventoryCount: InventoryCount
    ) {
        database.inventoryCountDao()
            .updateInventoryCount(inventoryCount)
    }

    suspend fun deleteInventoryCount(
        inventoryCount: InventoryCount
    ) {
        database.inventoryCountDao()
            .deleteInventoryCount(inventoryCount)
    }

    // ==============================
    // تفاصيل الجرد
    // ==============================

    fun getInventoryItems(
        inventoryCountId: Int
    ): Flow<List<InventoryCountItem>> {
        return database.inventoryCountDao()
            .getItemsByInventoryCount(inventoryCountId)
    }

    suspend fun getInventoryItemsOnce(
        inventoryCountId: Int
    ): List<InventoryCountItem> {
        return database.inventoryCountDao()
            .getItemsOnce(inventoryCountId)
    }

    suspend fun addInventoryItems(
        items: List<InventoryCountItem>
    ) {
        database.inventoryCountDao()
            .insertItems(items)
    }

    suspend fun updateInventoryItem(
        item: InventoryCountItem
    ) {
        database.inventoryCountDao()
            .updateItem(item)
    }

    suspend fun deleteInventoryItem(
        item: InventoryCountItem
    ) {
        database.inventoryCountDao()
            .deleteItem(item)
    }

    // ==============================
    // حركة المخزون
    // ==============================

    fun getAllMovements(): Flow<List<StockMovement>> {
        return database.stockMovementDao()
            .getAllMovements()
    }

    fun getProductMovements(
        productId: Int
    ): Flow<List<StockMovement>> {
        return database.stockMovementDao()
            .getMovementsByProduct(productId)
    }

    suspend fun getMovementsCount(): Int {
        return database.stockMovementDao()
            .getMovementsCount()
    }
}
