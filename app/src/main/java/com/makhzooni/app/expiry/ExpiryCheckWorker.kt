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

            val database =
                AppDatabase.getDatabase(applicationContext)

            val batches = database.stockBatchDao()
                .getAllBatches()
                .first()

            val preferences =
                applicationContext.getSharedPreferences(
                    "makhzooni_expiry_notifications",
                    Context.MODE_PRIVATE
                )

            for (batch in batches) {

                val expiryDate = batch.expiryDate ?: continue

                if (batch.quantity <= 0.0) continue

                val product = database.productDao()
                    .getProductById(batch.productId)
                    ?: continue

                val expired =
                    ExpiryManager.isExpired(expiryDate)

                val nearExpiry =
                    ExpiryManager.needsWarning(expiryDate)

                if (!expired && !nearExpiry) continue

                val notificationType =
                    if (expired) "expired" else "near"

                val notificationKey =
                    "batch_${batch.id}_${expiryDate}_$notificationType"

                // منع تكرار الإشعار للدفعة نفسها.
                if (preferences.getBoolean(notificationKey, false)) {
                    continue
                }

                val sent =
                    ExpiryNotificationHelper.showExpiryNotification(
                        context = applicationContext,
                        batchId = batch.id,
                        productName = product.name,
                        quantity = batch.quantity,
                        expiryDate = expiryDate,
                        isExpired = expired
                    )

                // تسجيل الإشعار بعد نجاح إرساله فقط.
                if (sent) {
                    preferences.edit()
                        .putBoolean(notificationKey, true)
                        .apply()
                }
            }

            Result.success()

        } catch (e: Exception) {

            Result.retry()
        }
    }
}
