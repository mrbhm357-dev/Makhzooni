package com.makhzooni.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class InventoryRepository(
private val database: AppDatabase
) {

// ==============================
// المنتجات
// ==============================

fun getAllProducts(): Flow<List<Product>> =
    database.productDao().getAllProducts()

suspend fun getProductById(id: Int): Product? =
    database.productDao().getProductById(id)

suspend fun addProduct(product: Product) =
    database.productDao().insertProduct(product)

suspend fun updateProduct(product: Product) =
    database.productDao().updateProduct(product)

suspend fun deleteProduct(product: Product) =
    database.productDao().deleteProduct(product)

fun getProductsCount(): Flow<Int> =
    database.productDao().getProductsCount()

fun getLowStockProducts(): Flow<List<Product>> =
    database.productDao().getLowStockProducts()

// ==============================
// دفعات المخزون
// ==============================

fun getAllBatches(): Flow<List<StockBatch>> =
    database.stockBatchDao().getAllBatches()

fun getProductBatches(productId: Int): Flow<List<StockBatch>> =
    database.stockBatchDao().getBatchesByProduct(productId)

suspend fun getBatchById(batchId: Int): StockBatch? =
    database.stockBatchDao().getBatchById(batchId)

suspend fun addBatch(batch: StockBatch): Long {
    require(batch.quantity > 0) {
        "يجب أن تكون كمية الدفعة أكبر من صفر"
    }

    require(batch.purchasePrice >= 0) {
        "قيمة الدفعة غير صحيحة"
    }

    require(
        batch.manufacturingDate == null ||
            batch.expiryDate == null ||
            batch.manufacturingDate <= batch.expiryDate
    ) {
        "تاريخ الإنتاج لا يمكن أن يكون بعد تاريخ الصلاحية"
    }

    return database.stockBatchDao().insert(batch)
}

suspend fun updateBatch(batch: StockBatch) {
    require(batch.quantity >= 0) {
        "الكمية غير صحيحة"
    }

    require(
        batch.manufacturingDate == null ||
            batch.expiryDate == null ||
            batch.manufacturingDate <= batch.expiryDate
    ) {
        "تاريخ الإنتاج لا يمكن أن يكون بعد تاريخ الصلاحية"
    }

    database.stockBatchDao().update(batch)
}

suspend fun deleteBatch(batch: StockBatch) {
    database.stockBatchDao().delete(batch)
}

// ==============================
// الجرد السنوي
// ==============================

fun getAllInventoryCounts(): Flow<List<InventoryCount>> =
    database.inventoryCountDao().getAllInventoryCounts()

fun getInventoryCountsByYear(year: Int): Flow<List<InventoryCount>> =
    database.inventoryCountDao().getInventoryCountsByYear(year)

suspend fun getInventoryCountById(id: Int): InventoryCount? =
    database.inventoryCountDao().getInventoryCountById(id)

suspend fun createInventoryCount(
    inventoryCount: InventoryCount
): Long {
    require(inventoryCount.name.isNotBlank()) {
        "يرجى إدخال اسم الجرد"
    }

    require(inventoryCount.year > 0) {
        "سنة الجرد غير صحيحة"
    }

    return database.inventoryCountDao()
        .insertInventoryCount(inventoryCount)
}

/**
 * إنشاء جرد جديد وإضافة جميع المنتجات إليه
 * بالكميات المسجلة في النظام وقت إنشاء الجرد.
 */
suspend fun createInventoryCountSnapshot(
    name: String,
    year: Int,
    notes: String = ""
): Long {

    require(name.isNotBlank()) {
        "يرجى إدخال اسم الجرد"
    }

    require(year > 0) {
        "سنة الجرد غير صحيحة"
    }

    return database.withTransaction {

        val products = database.productDao()
            .getAllProducts()
            .first()

        val count = InventoryCount(
            name = name.trim(),
            year = year,
            notes = notes.trim()
        )

        val countId = database.inventoryCountDao()
            .insertInventoryCount(count)

        val items = products.map { product ->

            InventoryCountItem(
                inventoryCountId = countId.toInt(),
                productId = product.id,
                productName = product.name,
                systemQuantity = product.quantity,
                actualQuantity = product.quantity,
                isCounted = false,
                notes = ""
            )
        }

        database.inventoryCountDao().insertItems(items)

        countId
    }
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
): Flow<List<InventoryCountItem>> =
    database.inventoryCountDao()
        .getItemsByInventoryCount(inventoryCountId)

suspend fun getInventoryItemsOnce(
    inventoryCountId: Int
): List<InventoryCountItem> =
    database.inventoryCountDao()
        .getItemsOnce(inventoryCountId)

suspend fun addInventoryItems(
    items: List<InventoryCountItem>
) {
    database.inventoryCountDao().insertItems(items)
}

suspend fun updateInventoryItem(
    item: InventoryCountItem
) {
    require(item.systemQuantity >= 0) {
        "كمية النظام غير صحيحة"
    }

    require(item.actualQuantity >= 0) {
        "الكمية الفعلية لا يمكن أن تكون سالبة"
    }

    database.inventoryCountDao().updateItem(item)
}

suspend fun deleteInventoryItem(
    item: InventoryCountItem
) {
    database.inventoryCountDao().deleteItem(item)
}

// ==============================
// حساب نتائج الجرد
// ==============================

suspend fun getInventoryCountSummary(
    inventoryCountId: Int
): InventoryCountSummary {

    val items = getInventoryItemsOnce(inventoryCountId)

    val countedItems = items.filter {
        it.isCounted
    }

    return InventoryCountSummary(
        totalProducts = items.size,
        countedProducts = countedItems.size,
        uncountedProducts = items.size - countedItems.size,
        systemQuantity = countedItems.sumOf {
            it.systemQuantity
        },
        actualQuantity = countedItems.sumOf {
            it.actualQuantity
        },
        totalDifference = countedItems.sumOf {
            it.difference
        },
        shortageProducts = countedItems.count {
            it.difference < 0
        },
        surplusProducts = countedItems.count {
            it.difference > 0
        },
        matchingProducts = countedItems.count {
            it.difference == 0.0
        }
    )
}

// ==============================
// حركة المخزون
// ==============================

fun getAllMovements(): Flow<List<StockMovement>> =
    database.stockMovementDao().getAllMovements()

fun getProductMovements(
    productId: Int
): Flow<List<StockMovement>> =
    database.stockMovementDao()
        .getMovementsByProduct(productId)

suspend fun getMovementsCount(): Int =
    database.stockMovementDao().getMovementsCount()

}

// ==============================
// ملخص نتائج الجرد
// ==============================

data class InventoryCountSummary(

val totalProducts: Int,

val countedProducts: Int,

val uncountedProducts: Int,

val systemQuantity: Double,

val actualQuantity: Double,

val totalDifference: Double,

val shortageProducts: Int,

val surplusProducts: Int,

val matchingProducts: Int

)
