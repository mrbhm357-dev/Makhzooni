package com.makhzooni.app.data

import androidx.room.withTransaction

class PurchaseRepository(
    private val database: AppDatabase
) {

    suspend fun createPurchase(
        purchase: Purchase,
        items: List<PurchaseItem>
    ): Long {

        require(items.isNotEmpty()) {
            "يجب إضافة منتج واحد على الأقل"
        }

        require(items.all {
            it.quantity > 0 && it.price >= 0
        }) {
            "تأكد من صحة الكميات والأسعار"
        }

        return database.withTransaction {

            // تجميع الكميات إذا تكرر المنتج في الفاتورة
            val groupedItems = items.groupBy {
                it.productId
            }

            // التحقق من وجود المنتجات
            val products = groupedItems.map { (productId, productItems) ->

                val product = database.productDao()
                    .getProductById(productId)
                    ?: throw IllegalArgumentException(
                        "المنتج غير موجود: ${productItems.first().productName}"
                    )

                product
            }

            // حفظ فاتورة الشراء
            val purchaseId = database.purchaseDao()
                .insertPurchase(purchase)

            // حفظ تفاصيل الفاتورة
            val purchaseItems = items.map {
                it.copy(purchaseId = purchaseId.toInt())
            }

            database.purchaseDao()
                .insertPurchaseItems(purchaseItems)

            // إضافة الكميات إلى المخزون
            products.forEach { product ->

                val productItems = groupedItems[product.id] ?: emptyList()

                val addedQuantity = productItems.sumOf {
                    it.quantity
                }

                val latestItem = productItems.last()

                database.productDao().updateProduct(
                    product.copy(
                        quantity = product.quantity + addedQuantity,
                        purchasePrice = latestItem.price,
                        expiryDate = latestItem.expiryDate
                            ?: product.expiryDate
                    )
                )
            }

            purchaseId
        }
    }
}
