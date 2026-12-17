package com.makhzooni.app.data

import androidx.room.withTransaction

class StockBatchRepository(
    private val database: AppDatabase
) {

    suspend fun addBatch(
        productId: Int,
        purchaseId: Int?,
        quantity: Double,
        purchasePrice: Double,
        expiryDate: Long? = null
    ): Long {

        require(quantity > 0) {
            "كمية الدفعة يجب أن تكون أكبر من صفر"
        }

        require(purchasePrice >= 0) {
            "سعر الشراء غير صحيح"
        }

        return database.withTransaction {

            val product = database.productDao()
                .getProductById(productId)
                ?: throw IllegalArgumentException("المنتج غير موجود")

            val batch = StockBatch(
                productId = productId,
                purchaseId = purchaseId,
                quantity = quantity,
                purchasePrice = purchasePrice,
                expiryDate = expiryDate
            )

            val batchId = database.stockBatchDao().insert(batch)

            database.productDao().updateProduct(
                product.copy(
                    quantity = product.quantity + quantity,
                    purchasePrice = purchasePrice
                )
            )

            batchId
        }
    }

    suspend fun consumeStock(
        productId: Int,
        quantity: Double
    ) {

        require(quantity > 0) {
            "الكمية المطلوبة غير صحيحة"
        }

        database.withTransaction {

            val product = database.productDao()
                .getProductById(productId)
                ?: throw IllegalArgumentException("المنتج غير موجود")

            require(product.quantity >= quantity) {
                "الكمية المتوفرة غير كافية"
            }

            val batches = database.stockBatchDao()
                .getBatchesForConsumption(productId)

            val batchQuantity = batches.sumOf {
                it.quantity
            }

            var remaining = quantity

            for (batch in batches) {

                if (remaining <= 0) break

                val used = minOf(batch.quantity, remaining)

                database.stockBatchDao().update(
                    batch.copy(
                        quantity = batch.quantity - used
                    )
                )

                remaining -= used
            }

            val legacyQuantity = (
                product.quantity - batchQuantity
            ).coerceAtLeast(0.0)

            require(remaining <= legacyQuantity + 0.000001) {
                "لا توجد كمية كافية في دفعات المخزون"
            }

            database.productDao().updateProduct(
                product.copy(
                    quantity = product.quantity - quantity
                )
            )
        }
    }
}
