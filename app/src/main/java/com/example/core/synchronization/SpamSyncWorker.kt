package com.example.core.synchronization

import android.content.Context
import androidx.work.Configuration
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.SscmApplication
import java.util.concurrent.TimeUnit

class SpamSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SscmApplication ?: return Result.success()
        return try {
            app.container.repository.ensureSeeded()
            app.container.repository.runMaintenanceAndSync()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "sscm_periodic_maintenance_sync"

        fun schedulePeriodic(context: Context) {
            val appContext = context.applicationContext
            if (!WorkManager.isInitialized()) {
                runCatching {
                    WorkManager.initialize(
                        appContext,
                        Configuration.Builder().build()
                    )
                }
            }
            val request = PeriodicWorkRequestBuilder<SpamSyncWorker>(12, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
