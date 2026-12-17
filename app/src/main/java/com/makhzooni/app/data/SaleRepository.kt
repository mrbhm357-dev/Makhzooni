package com.makhzooni.app.data

import androidx.room.withTransaction

class SaleRepository(
    private val database: AppDatabase
) {

    suspend fun createSale(
        sale: Sale,
        items: List<SaleItem>
    ): Long {

        require(items.isNotEmpty()) {
            "يجب إضافة منتج واحد على الأقل"
        }

        return database.withTransaction {

            // التحقق من الكميات وتوفر المنتجات
            for (item in items) {

                require(item.quantity > 0) {
                    "كمية المنتج يجب أن تكون أكبر من صفر"
                }

                val product = database.productDao()
                    .getProductById(item.productId)
                    ?: throw IllegalArgumentException(
                        "المنتج غير موجود: ${item.productName}"
                    )

                require(product.quantity >= item.quantity) {
                    "الكمية غير كافية للمنتج: ${product.name}"
                }
            }

            // حفظ الفاتورة
            val saleId = database.saleDao()
                .insertSale(sale)

            // حفظ تفاصيل الفاتورة
            val saleItems = items.map {
                it.copy(saleId = saleId.toInt())
            }

            database.saleDao()
                .insertSaleItems(saleItems)

            // خصم الكميات من المخزون
            for (item in items) {

                val product = database.productDao()
                    .getProductById(item.productId)
                    ?: throw IllegalArgumentException(
                        "المنتج غير موجود"
                    )

                database.productDao().updateProduct(
                    product.copy(
                        quantity = product.quantity - item.quantity
                    )
                )
            }

            saleId
        }
    }
}
