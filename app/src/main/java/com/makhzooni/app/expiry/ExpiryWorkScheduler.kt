package com.makhzooni.app.expiry

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ExpiryWorkScheduler {

    private const val WORK_NAME = "makhzooni_expiry_daily_check"

    /**
     * جدولة فحص الصلاحية مرة كل 24 ساعة.
     */
    fun schedule(context: Context) {

        val workRequest =
            PeriodicWorkRequestBuilder<ExpiryCheckWorker>(
                1,
                TimeUnit.DAYS
            ).build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
    }

    /**
     * إلغاء جدولة فحص الصلاحية.
     */
    fun cancel(context: Context) {

        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(WORK_NAME)
    }
}
