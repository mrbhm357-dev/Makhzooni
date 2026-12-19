package com.makhzooni.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

/**
 * مستودع إدارة بيانات المخزون.
 *
 * يدير المنتجات والدفعات والجرد وحركات المخزون.
 * جميع تغييرات الدفعات وكميات المنتجات تتم داخل
 * معاملات قاعدة البيانات لضمان اتساق البيانات.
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

    /**
     * إضافة دفعة جديدة وتحديث رصيد المنتج
     * وتسجيل حركة دخول للمخزون.
     */
    suspend fun addBatch(
        batch: StockBatch
    ): Long {

        validateBatch(batch)

        return database.withTransaction {

            val product = database.productDao()
                .getProductById(batch.productId)
                ?: throw IllegalArgumentException(
                    "المنتج غير موجود"
                )

            val previousQuantity = product.quantity
            val newQuantity = previousQuantity + batch.quantity

            val batchId = database.stockBatchDao()
                .insert(batch)

            val movement = StockMovement(
                productId = product.id,
                productName = product.name,
                movementType = "IN",
                quantity = batch.quantity,
                previousQuantity = previousQuantity,
                newQuantity = newQuantity,
                notes = "إضافة دفعة مخزون",
                reference = "BATCH:$batchId"
            )

            database.stockMovementDao()
                .updateProductWithMovement(
                    product.copy(quantity = newQuantity),
                    movement
                )

            batchId
        }
    }

    /**
     * تعديل دفعة موجودة.
     * يتم تعديل رصيد المنتج بحسب الفرق بين الكميتين.
     */
    suspend fun updateBatch(
        batch: StockBatch
    ) {

        validateBatch(batch)

        database.withTransaction {

            val oldBatch = database.stockBatchDao()
                .getBatchById(batch.id)
                ?: throw IllegalArgumentException(
                    "الدفعة غير موجودة"
                )

            require(oldBatch.productId == batch.productId) {
                "لا يمكن نقل الدفعة إلى منتج آخر"
            }

            val product = database.productDao()
                .getProductById(batch.productId)
                ?: throw IllegalArgumentException(
                    "المنتج غير موجود"
                )

            val difference = batch.quantity - oldBatch.quantity

            val newQuantity = product.quantity + difference

            require(newQuantity >= 0.0) {
                "لا يمكن أن تصبح كمية المنتج سالبة"
            }

            database.stockBatchDao().update(batch)

            if (difference != 0.0) {

                val movement = StockMovement(
                    productId = product.id,
                    productName = product.name,
                    movementType = if (difference > 0) "IN" else "OUT",
                    quantity = kotlin.math.abs(difference),
                    previousQuantity = product.quantity,
                    newQuantity = newQuantity,
                    notes = "تعديل كمية دفعة مخزون",
                    reference = "BATCH:${batch.id}"
                )

                database.stockMovementDao()
                    .updateProductWithMovement(
                        product.copy(quantity = newQuantity),
                        movement
                    )
            }
        }
    }

    /**
     * حذف دفعة وتخفيض كمية المنتج
     * وتسجيل حركة خروج للمخزون.
     */
    suspend fun deleteBatch(
        batch: StockBatch
    ) {

        database.withTransaction {

            val oldBatch = database.stockBatchDao()
                .getBatchById(batch.id)
                ?: return@withTransaction

            val product = database.productDao()
                .getProductById(oldBatch.productId)
                ?: throw IllegalArgumentException(
                    "المنتج المرتبط بالدفعة غير موجود"
                )

            val newQuantity = product.quantity - oldBatch.quantity

            require(newQuantity >= -0.000001) {
                "كمية الدفعة أكبر من رصيد المنتج المسجل"
            }

            val safeQuantity = newQuantity.coerceAtLeast(0.0)

            database.stockBatchDao().delete(oldBatch)

            val movement = StockMovement(
                productId = product.id,
                productName = product.name,
                movementType = "OUT",
                quantity = oldBatch.quantity,
                previousQuantity = product.quantity,
                newQuantity = safeQuantity,
                notes = "حذف دفعة من المخزون",
                reference = "BATCH:${oldBatch.id}"
            )

            database.stockMovementDao()
                .updateProductWithMovement(
                    product.copy(quantity = safeQuantity),
                    movement
                )
        }
    }

    private fun validateBatch(batch: StockBatch) {

        require(batch.productId > 0) {
            "المنتج المحدد غير صحيح"
        }

        require(batch.quantity > 0.0) {
            "يجب أن تكون كمية الدفعة أكبر من صفر"
        }

        require(batch.purchasePrice >= 0.0) {
            "قيمة الدفعة غير صحيحة"
        }

        if (
            batch.manufacturingDate != null &&
            batch.expiryDate != null
        ) {
            require(
                batch.manufacturingDate <= batch.expiryDate
            ) {
                "تاريخ الإنتاج لا يمكن أن يكون بعد تاريخ الصلاحية"
            }
        }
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
