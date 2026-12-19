package com.makhzooni.app.expiry

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.makhzooni.app.data.AppDatabase
import kotlinx.coroutines.flow.first

class ExpiryCheckWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {

        return try {

            val database = AppDatabase.getDatabase(
                applicationContext
            )

            // جلب الدفعات والمنتجات مرة واحدة.
            val batches = database.stockBatchDao()
                .getAllBatches()
                .first()

            val products = database.productDao()
                .getAllProducts()
                .first()

            val productMap = products.associateBy {
                it.id
            }

            val preferences = applicationContext
                .getSharedPreferences(
                    "makhzooni_expiry_notifications",
                    Context.MODE_PRIVATE
                )

            for (batch in batches) {

                // تجاهل الدفعات التي لا تحتوي على تاريخ صلاحية.
                val expiryDate = batch.expiryDate ?: continue

                // تجاهل الدفعات التي نفدت كميتها.
                if (batch.quantity <= 0.0) continue

                // البحث عن المنتج المرتبط بالدفعة.
                val product = productMap[batch.productId]
                    ?: continue

                val expired = ExpiryManager.isExpired(
                    expiryDate
                )

                val nearExpiry = ExpiryManager.needsWarning(
                    expiryDate
                )

                // لا حاجة لإرسال تنبيه إذا كانت الصلاحية بعيدة.
                if (!expired && !nearExpiry) continue

                val notificationType = if (expired) {
                    "expired"
                } else {
                    "near"
                }

                // مفتاح مستقل لكل دفعة ونوع تنبيه.
                val notificationKey =
                    "batch_${batch.id}_${expiryDate}_$notificationType"

                // منع تكرار التنبيه نفسه.
                if (
                    preferences.getBoolean(
                        notificationKey,
                        false
                    )
                ) {
                    continue
                }

                val notificationSent =
                    ExpiryNotificationHelper.showExpiryNotification(
                        context = applicationContext,
                        batchId = batch.id,
                        productName = product.name,
                        quantity = batch.quantity,
                        expiryDate = expiryDate,
                        isExpired = expired
                    )

                // حفظ حالة التنبيه عند نجاح إرساله.
                if (notificationSent) {

                    preferences.edit()
                        .putBoolean(notificationKey, true)
                        .apply()
                }
            }

            Result.success()

        } catch (exception: Exception) {

            Result.retry()
        }
    }
}
