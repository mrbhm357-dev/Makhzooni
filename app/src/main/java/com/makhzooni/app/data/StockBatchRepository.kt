package com.makhzooni.app.data

import androidx.room.withTransaction

class StockBatchRepository(
    private val database: AppDatabase
) {

    /**
     * إضافة دفعة جديدة وتحديث رصيد المنتج
     * وتسجيل حركة دخول المخزون.
     */
    suspend fun addBatch(
        productId: Int,
        purchaseId: Int?,
        quantity: Double,
        purchasePrice: Double,
        expiryDate: Long? = null,
        manufacturingDate: Long? = null
    ): Long {

        require(quantity.isFinite() && quantity > 0.0) {
            "كمية الدفعة يجب أن تكون أكبر من صفر"
        }

        require(purchasePrice.isFinite() && purchasePrice >= 0.0) {
            "قيمة الدفعة غير صحيحة"
        }

        if (manufacturingDate != null && expiryDate != null) {
            require(manufacturingDate <= expiryDate) {
                "تاريخ الإنتاج لا يمكن أن يكون بعد تاريخ الصلاحية"
            }
        }

        return database.withTransaction {

            val product = database.productDao()
                .getProductById(productId)
                ?: throw IllegalArgumentException(
                    "المنتج غير موجود"
                )

            val previousQuantity = product.quantity
            val newQuantity = previousQuantity + quantity

            val batch = StockBatch(
                productId = productId,
                purchaseId = purchaseId,
                quantity = quantity,
                purchasePrice = purchasePrice,
                manufacturingDate = manufacturingDate,
                expiryDate = expiryDate
            )

            val batchId = database.stockBatchDao()
                .insert(batch)

            val movement = StockMovement(
                productId = product.id,
                productName = product.name,
                movementType = "IN",
                quantity = quantity,
                previousQuantity = previousQuantity,
                newQuantity = newQuantity,
                notes = "إضافة دفعة جديدة للمخزون",
                reference = "BATCH:$batchId"
            )

            database.stockMovementDao()
                .updateProductWithMovement(
                    product.copy(
                        quantity = newQuantity
                    ),
                    movement
                )

            batchId
        }
    }

    /**
     * استهلاك كمية من المخزون حسب أقدم تاريخ صلاحية أولاً.
     */
    suspend fun consumeStock(
        productId: Int,
        quantity: Double
    ) {

        require(quantity.isFinite() && quantity > 0.0) {
            "الكمية المطلوبة غير صحيحة"
        }

        database.withTransaction {

            val product = database.productDao()
                .getProductById(productId)
                ?: throw IllegalArgumentException(
                    "المنتج غير موجود"
                )

            require(product.quantity >= quantity) {
                "الكمية المتوفرة غير كافية"
            }

            val batches = database.stockBatchDao()
                .getBatchesForConsumption(productId)

            val batchQuantity = batches.sumOf {
                it.quantity
            }

            // الكمية القديمة التي لا ترتبط بدفعات
            val legacyQuantity = (
                product.quantity - batchQuantity
            ).coerceAtLeast(0.0)

            var remaining = quantity

            // استهلاك الدفعات حسب ترتيب تاريخ الصلاحية
            for (batch in batches) {

                if (remaining <= 0.000001) {
                    break
                }

                val used = minOf(
                    batch.quantity,
                    remaining
                )

                val remainingBatchQuantity =
                    batch.quantity - used

                database.stockBatchDao().update(
                    batch.copy(
                        quantity = remainingBatchQuantity
                    )
                )

                remaining -= used
            }

            require(remaining <= legacyQuantity + 0.000001) {
                "لا توجد كمية كافية في دفعات المخزون"
            }

            val previousQuantity = product.quantity
            val newQuantity = (
                previousQuantity - quantity
            ).coerceAtLeast(0.0)

            val movement = StockMovement(
                productId = product.id,
                productName = product.name,
                movementType = "OUT",
                quantity = quantity,
                previousQuantity = previousQuantity,
                newQuantity = newQuantity,
                notes = "تسجيل خروج كمية من المخزون",
                reference = "STOCK_CONSUMPTION"
            )

            database.stockMovementDao()
                .updateProductWithMovement(
                    product.copy(
                        quantity = newQuantity
                    ),
                    movement
                )
        }
    }
}
